package com.dogear.app.data.remote

import android.annotation.SuppressLint
import android.content.Context
import android.os.Handler
import android.os.Looper
import android.util.Log
import android.webkit.WebResourceRequest
import android.webkit.WebSettings
import android.webkit.WebView
import android.webkit.WebViewClient
import com.dogear.app.data.model.ScrapedMetadata
import com.dogear.app.util.UrlUtils
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull
import org.json.JSONObject
import javax.inject.Inject
import javax.inject.Singleton
import kotlin.coroutines.resume

/**
 * Offscreen Android WebView metadata extractor used as a fallback for JS-rendered pages
 * (such as share.google, google.com/search?kgmid=..., SPAs, and shopping galleries).
 *
 * Only reads standard DOM / Open Graph / JSON-LD metadata after rendering.
 * Immediately aborts if any CAPTCHA or anti-bot challenge page is encountered.
 */
@Singleton
class WebViewMetadataExtractor @Inject constructor(
    @ApplicationContext private val context: Context
) {
    @SuppressLint("SetJavaScriptEnabled")
    suspend fun extract(url: String, timeoutMs: Long = 7_500L): ScrapedMetadata? {
        return withTimeoutOrNull(timeoutMs) {
            withContext(Dispatchers.Main.immediate) {
                suspendCancellableCoroutine { continuation ->
                    val mainHandler = Handler(Looper.getMainLooper())
                    var webView: WebView? = null
                    var settled = false
                    var pollAttempts = 0
                    var pageStartedPolling = false

                    fun cleanup() {
                        mainHandler.removeCallbacksAndMessages(null)
                        webView?.let { wv ->
                            runCatching {
                                wv.stopLoading()
                                wv.webViewClient = WebViewClient()
                                wv.loadUrl("about:blank")
                                wv.clearHistory()
                                wv.removeAllViews()
                                wv.destroy()
                            }
                        }
                        webView = null
                    }

                    fun finish(result: ScrapedMetadata?) {
                        if (settled) return
                        settled = true
                        cleanup()
                        if (continuation.isActive) {
                            continuation.resume(result)
                        }
                    }

                    continuation.invokeOnCancellation {
                        mainHandler.post { cleanup() }
                    }

                    fun runProbe(wv: WebView) {
                        if (settled) return
                        pollAttempts++
                        wv.evaluateJavascript(EXTRACTION_JS) { raw ->
                            if (settled) return@evaluateJavascript
                            val parsed = parseJsResult(raw, url)
                            if (parsed?.isBlocked == true) {
                                Log.d(TAG, "Challenge page detected for $url; aborting WebView fallback.")
                                finish(null)
                                return@evaluateJavascript
                            }
                            val hasGoodTitle = parsed != null &&
                                parsed.metadata.title.isNotBlank() &&
                                !isPlaceholderTitle(parsed.metadata.title, parsed.metadata.domain)
                            val hasImages = parsed != null && parsed.metadata.imageUrls.isNotEmpty()
                            val hasEnough = hasGoodTitle && hasImages && parsed.metadata.imageUrls.size >= 2

                            if (hasEnough || (hasGoodTitle && hasImages && pollAttempts >= 2) || pollAttempts >= 5) {
                                finish(parsed?.metadata)
                            } else {
                                mainHandler.postDelayed({
                                    webView?.let(::runProbe)
                                }, 550L)
                            }
                        }
                    }

                    runCatching {
                        val wv = WebView(context).apply {
                            settings.javaScriptEnabled = true
                            settings.domStorageEnabled = true
                            settings.databaseEnabled = true
                            settings.loadsImagesAutomatically = false
                            settings.blockNetworkImage = true
                            settings.cacheMode = WebSettings.LOAD_DEFAULT
                            settings.mixedContentMode = WebSettings.MIXED_CONTENT_COMPATIBILITY_MODE
                            settings.userAgentString = MOBILE_UA

                            webViewClient = object : WebViewClient() {
                                override fun shouldOverrideUrlLoading(
                                    view: WebView?,
                                    request: WebResourceRequest?
                                ): Boolean {
                                    val scheme = request?.url?.scheme?.lowercase().orEmpty()
                                    return scheme != "http" && scheme != "https"
                                }

                                override fun onPageFinished(view: WebView?, finishedUrl: String?) {
                                    super.onPageFinished(view, finishedUrl)
                                    val u = finishedUrl.orEmpty().lowercase()
                                    if (u.contains("/sorry/") || u.contains("challenge") || u.contains("captcha")) {
                                        finish(null)
                                        return
                                    }
                                    if (!pageStartedPolling && view != null) {
                                        pageStartedPolling = true
                                        mainHandler.postDelayed({
                                            webView?.let(::runProbe)
                                        }, 750L)
                                    }
                                }
                            }
                        }
                        webView = wv
                        wv.loadUrl(url)
                    }.onFailure {
                        Log.w(TAG, "WebView init failed: ${it.message}")
                        finish(null)
                    }
                }
            }
        }
    }

    private data class JsParseResult(
        val metadata: ScrapedMetadata,
        val isBlocked: Boolean
    )

    private fun parseJsResult(raw: String?, fallbackUrl: String): JsParseResult? {
        if (raw.isNullOrBlank() || raw == "null") return null
        return runCatching {
            // evaluateJavascript returns a JSON-encoded string literal
            val unescaped = if (raw.startsWith("\"")) {
                org.json.JSONTokener(raw).nextValue().toString()
            } else {
                raw
            }
            val obj = JSONObject(unescaped)
            val isBlocked = obj.optBoolean("blocked", false)
            if (isBlocked) {
                return JsParseResult(
                    metadata = ScrapedMetadata(
                        url = fallbackUrl,
                        domain = UrlUtils.extractDomain(fallbackUrl),
                        title = UrlUtils.extractDomain(fallbackUrl)
                    ),
                    isBlocked = true
                )
            }

            val finalUrl = obj.optString("url").takeIf { it.startsWith("http", true) } ?: fallbackUrl
            val domain = UrlUtils.extractDomain(finalUrl)

            val rawTitle = obj.optString("title").trim()
            val subtitle = obj.optString("subtitle").trim()
            val location = obj.optString("location").trim()
            val rawDesc = obj.optString("description").trim()
            val ratingDouble = obj.optDouble("rating", -1.0)
            val rating = ratingDouble.toFloat().takeIf { it in 0.5f..5.0f }
            val reviewCount = obj.optInt("reviewCount", -1).takeIf { it > 0 }

            val images = linkedSetOf<String>()
            val imgArray = obj.optJSONArray("images")
            if (imgArray != null) {
                for (i in 0 until imgArray.length()) {
                    val candidate = UrlUtils.resolveRelative(finalUrl, imgArray.optString(i))
                    if (candidate != null && isGoodImageUrl(candidate)) {
                        images.add(upgradeGoogleImageSize(candidate))
                    }
                }
            }
            val imageList = images.toList().take(6)

            val title = buildString {
                append(rawTitle.ifBlank { domain })
                if (location.isNotBlank() &&
                    !rawTitle.contains(location, ignoreCase = true) &&
                    rawTitle.length < 52
                ) {
                    append(" · ")
                    append(location)
                }
            }.take(180)

            val description = when {
                rawDesc.isNotBlank() -> rawDesc.take(400)
                subtitle.isNotBlank() -> subtitle.take(200)
                else -> ""
            }

            val suggestedTags = mutableListOf<String>()
            val tagArr = obj.optJSONArray("tags")
            if (tagArr != null) {
                for (i in 0 until tagArr.length()) {
                    val t = tagArr.optString(i).trim().lowercase()
                    if (t.length in 2..20) suggestedTags.add(t)
                }
            }
            if (subtitle.isNotBlank()) {
                val lower = subtitle.lowercase()
                when {
                    lower.contains("hotel") || lower.contains("resort") -> suggestedTags.add("hotel")
                    lower.contains("cafe") || lower.contains("coffee") -> suggestedTags.add("cafe")
                    lower.contains("restaurant") || lower.contains("dining") || lower.contains("pizza") -> suggestedTags.add("food")
                    lower.contains("dessert") || lower.contains("bakery") -> suggestedTags.add("dessert")
                    lower.contains("park") || lower.contains("temple") || lower.contains("museum") -> suggestedTags.add("places")
                }
            }

            val aspectRatio = when {
                imageList.size >= 4 -> 1.15f
                imageList.size == 3 -> 1.25f
                domain.contains("instagram") || finalUrl.contains("/reel") -> 0.80f
                domain.contains("youtube") || domain.contains("youtu.be") -> 1.50f
                else -> 1.05f
            }

            JsParseResult(
                metadata = ScrapedMetadata(
                    url = finalUrl,
                    domain = domain,
                    title = title,
                    description = description,
                    imageUrl = imageList.firstOrNull(),
                    imageUrls = imageList,
                    faviconUrl = obj.optString("favicon").takeIf { it.startsWith("http", true) }
                        ?: UrlUtils.faviconFor(finalUrl),
                    rating = rating,
                    reviewCount = reviewCount,
                    suggestedAspectRatio = aspectRatio,
                    suggestedTags = suggestedTags.distinct().take(4),
                    subtitle = subtitle.takeIf { it.isNotBlank() }
                ),
                isBlocked = false
            )
        }.getOrNull()
    }

    private fun upgradeGoogleImageSize(url: String): String {
        return when {
            url.contains("googleusercontent.com") && url.contains("=w") ->
                url.replace(Regex("=w\\d+-h\\d+[^&\\s]*"), "=w720-h540-k-no")
            url.contains("googleusercontent.com") && url.contains("=s") ->
                url.replace(Regex("=s\\d+[^&\\s]*"), "=s720")
            else -> url
        }
    }

    private fun isGoodImageUrl(url: String): Boolean {
        val lower = url.lowercase()
        if (!lower.startsWith("http://") && !lower.startsWith("https://")) return false
        if (lower.endsWith(".svg") || lower.contains("sprite") || lower.contains("1x1") ||
            lower.contains("spacer") || lower.contains("blank.gif") ||
            lower.contains("googlelogo") || lower.contains("branding/product") ||
            lower.contains("gstatic.com/images/branding")
        ) return false
        if (lower.contains("favicon")) return false
        return true
    }

    private fun isPlaceholderTitle(title: String, domain: String): Boolean {
        val c = title.trim().lowercase()
        return c.isBlank() || c == domain.lowercase() || c == "google search" ||
            c == "search results" || c == "web results" || c == "search" ||
            c == "accessibility links" || c == "skip to main content" ||
            c == "google maps" || c == "google" || c == "redirecting" ||
            c == "loading..." || c == "sign in" || c == "log in" ||
            c.startsWith("http")
    }

    private companion object {
        const val TAG = "WebViewMetaExtractor"
        const val MOBILE_UA =
            "Mozilla/5.0 (Linux; Android 14; Pixel 8) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/131.0.0.0 Mobile Safari/537.36"

        val EXTRACTION_JS = """
            (function() {
              try {
                var bodyText = (document.body && document.body.innerText || '').toLowerCase();
                var path = (location.pathname || '').toLowerCase();
                if (path.indexOf('/sorry/') !== -1 ||
                    bodyText.indexOf('unusual traffic from your computer') !== -1 ||
                    bodyText.indexOf('verify you are human') !== -1 ||
                    document.querySelector('iframe[src*="recaptcha"]')) {
                  return JSON.stringify({ blocked: true });
                }

                function meta(sel) {
                  var el = document.querySelector(sel);
                  return el ? (el.getAttribute('content') || '').trim() : '';
                }

                function isBadTitle(t) {
                  if (!t) return true;
                  var c = String(t).trim().toLowerCase();
                  if (c.length < 2) return true;
                  if (c === 'google search' || c === 'search results' || c === 'web results' ||
                      c === 'search' || c === 'google' || c === 'google maps' ||
                      c === 'accessibility links' || c === 'skip to main content' ||
                      c === 'results' || c === 'sign in' || c === 'log in' ||
                      c === 'loading...' || c === 'redirecting' || c === 'untitled' ||
                      c === 'sponsored' || c === 'featured options' || c === 'images' ||
                      c === 'videos' || c === 'people also ask' || c === 'related searches' ||
                      c === 'more results' || c === 'overview' || c === 'reviews' ||
                      c === 'photos' || c === 'prices' || c === 'about' || c === 'menu') {
                    return true;
                  }
                  if (c.indexOf('http://') === 0 || c.indexOf('https://') === 0) return true;
                  return false;
                }

                function firstGoodText(selectors) {
                  for (var s = 0; s < selectors.length; s++) {
                    var els = document.querySelectorAll(selectors[s]);
                    for (var i = 0; i < els.length; i++) {
                      var el = els[i];
                      var tx = (el.innerText || el.textContent || '').trim().split('\n')[0].trim();
                      if (tx && tx.length >= 2 && tx.length <= 160 && !isBadTitle(tx)) {
                        return tx;
                      }
                    }
                  }
                  return '';
                }

                var title = '';
                var ogTitle = meta('meta[property="og:title"]') || meta('meta[name="twitter:title"]') || '';
                if (!isBadTitle(ogTitle)) title = ogTitle;

                // Priority order for Google Search / Places / Hotels / Restaurants / Products
                // (avoids Google's hidden accessibility <h1>Search Results</h1>!)
                var kpTitle = firstGoodText([
                  '[data-attrid="title"] span',
                  '[data-attrid="title"]',
                  'h2[data-attrid="title"]',
                  '.qrShPb',
                  '.SPZz6b h2',
                  '.PZPZlf.ssJ7i',
                  '.BNeawe.vvjwJb',
                  'div[role="heading"][aria-level="2"]',
                  '[itemprop="name"]'
                ]);
                if (kpTitle && (isBadTitle(title) || location.hostname.indexOf('google.') !== -1)) {
                  title = kpTitle;
                }

                // Fallback to any non-generic visible heading
                if (isBadTitle(title)) {
                  title = firstGoodText(['h1', 'h2[role="heading"]', 'h2', 'h3']);
                }

                // Fallback to document.title stripped of "- Google Search"
                if (isBadTitle(title)) {
                  var dt = (document.title || '').replace(/\s*[-|–]\s*Google Search$/i, '').trim();
                  if (!isBadTitle(dt)) title = dt;
                }

                // Fallback to Google ?q=... query parameter
                if (isBadTitle(title) && location.search) {
                  try {
                    var qp = new URLSearchParams(location.search).get('q');
                    if (qp && !isBadTitle(qp)) title = qp;
                  } catch(e) {}
                }

                var subtitleEl = document.querySelector('[data-attrid="subtitle"], .YhemCb, .E5BaQ');
                var subtitle = subtitleEl ? (subtitleEl.innerText || '').trim().split('\n')[0] : '';

                var addrEl = document.querySelector('[data-attrid*="address"] .LrzXr, [data-attrid*="kc:/location/location:address"] span.LrzXr');
                var locationText = '';
                if (addrEl) {
                  var parts = (addrEl.innerText || '').split(',').map(function(s){ return s.trim(); }).filter(Boolean);
                  if (parts.length >= 2) {
                    locationText = parts.slice(-3, -1).join(', ').replace(/\d{5,}/g, '').trim();
                  }
                }

                var description = meta('meta[property="og:description"]') ||
                                  meta('meta[name="twitter:description"]') ||
                                  meta('meta[name="description"]') || '';

                var rating = -1;
                var reviewCount = -1;
                var ldScripts = document.querySelectorAll('script[type="application/ld+json"]');
                for (var s = 0; s < ldScripts.length; s++) {
                  try {
                    var parsed = JSON.parse(ldScripts[s].textContent || '{}');
                    var list = Array.isArray(parsed) ? parsed : (parsed['@graph'] || [parsed]);
                    for (var i = 0; i < list.length; i++) {
                      var o = list[i];
                      if (!o) continue;
                      if (o.aggregateRating) {
                        var rv = parseFloat(o.aggregateRating.ratingValue);
                        if (!isNaN(rv) && rv > 0 && rv <= 5) rating = rv;
                        var rc = parseInt(o.aggregateRating.reviewCount || o.aggregateRating.ratingCount, 10);
                        if (!isNaN(rc) && rc > 0) reviewCount = rc;
                      }
                      if (!description && o.description) description = String(o.description);
                    }
                  } catch(e) {}
                }

                if (rating < 0) {
                  var ratingEl = document.querySelector('[aria-label*="Rated "], [aria-label*="out of 5"]');
                  if (ratingEl) {
                    var al = ratingEl.getAttribute('aria-label') || '';
                    var rm = al.match(/([0-5](?:\.\d)?)/);
                    if (rm) rating = parseFloat(rm[1]);
                  }
                }
                if (rating < 0) {
                  var spanMatch = bodyText.match(/\b([1-5]\.\d)\s*[★⭐]/);
                  if (spanMatch) rating = parseFloat(spanMatch[1]);
                }

                var seen = {};
                var images = [];
                function addImg(u) {
                  if (!u || typeof u !== 'string') return;
                  var t = u.trim();
                  if (t.indexOf('data:') === 0 || t.indexOf('blob:') === 0) return;
                  if (t.indexOf('//') === 0) t = 'https:' + t;
                  if (t.indexOf('http') !== 0) return;
                  var l = t.toLowerCase();
                  if (l.indexOf('.svg') !== -1 || l.indexOf('googlelogo') !== -1 ||
                      l.indexOf('branding') !== -1 || l.indexOf('favicon') !== -1) return;
                  if (!seen[t]) {
                    seen[t] = true;
                    images.push(t);
                  }
                }

                addImg(meta('meta[property="og:image"]'));
                addImg(meta('meta[property="og:image:secure_url"]'));
                addImg(meta('meta[name="twitter:image"]'));

                var imgs = document.querySelectorAll('img');
                for (var k = 0; k < imgs.length && images.length < 8; k++) {
                  var im = imgs[k];
                  var cand = im.getAttribute('data-src') ||
                             im.getAttribute('data-lazy-src') ||
                             im.getAttribute('data-iurl') ||
                             im.getAttribute('src') || '';
                  var w = parseInt(im.getAttribute('width') || '0', 10);
                  var h = parseInt(im.getAttribute('height') || '0', 10);
                  var isGPhoto = cand.indexOf('googleusercontent.com') !== -1 || cand.indexOf('encrypted-tbn0.gstatic.com') !== -1;
                  if (isGPhoto || (w === 0 && h === 0) || (w >= 140 && h >= 90)) {
                    addImg(cand);
                  }
                }

                var favEl = document.querySelector('link[rel="apple-touch-icon"], link[rel~="icon"]');
                var favicon = favEl ? (favEl.getAttribute('href') || '') : '';

                var tags = [];
                var kw = meta('meta[name="keywords"]');
                if (kw) {
                  kw.split(',').slice(0, 3).forEach(function(x){
                    var tx = x.trim();
                    if (tx && tx.length <= 18) tags.push(tx);
                  });
                }

                return JSON.stringify({
                  blocked: false,
                  url: location.href,
                  title: title,
                  subtitle: subtitle,
                  location: locationText,
                  description: description,
                  rating: rating,
                  reviewCount: reviewCount,
                  images: images.slice(0, 6),
                  favicon: favicon,
                  tags: tags
                });
              } catch (err) {
                return JSON.stringify({ blocked: false, url: location.href, title: document.title || '', images: [] });
              }
            })();
        """.trimIndent()
    }
}
