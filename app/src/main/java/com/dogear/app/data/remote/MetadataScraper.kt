package com.dogear.app.data.remote

import android.util.Log
import com.dogear.app.data.model.ScrapedMetadata
import com.dogear.app.util.UrlUtils
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.floatOrNull
import kotlinx.serialization.json.intOrNull
import okhttp3.OkHttpClient
import okhttp3.Request
import org.jsoup.Jsoup
import org.jsoup.nodes.Document
import java.net.URLEncoder
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class MetadataScraper @Inject constructor(
    private val okHttpClient: OkHttpClient,
    private val json: Json,
    private val webViewExtractor: WebViewMetadataExtractor
) {
    private val desktopUserAgent =
        "Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/131.0.0.0 Safari/537.36"
    private val mobileUserAgent =
        "Mozilla/5.0 (Linux; Android 14; Pixel 8) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/131.0.0.0 Mobile Safari/537.36"

    suspend fun scrape(rawUrl: String, hintTitle: String? = null): ScrapedMetadata =
        withContext(Dispatchers.IO) {
            val startUrl = UrlUtils.normalizeUrl(rawUrl)
            val startDomain = UrlUtils.extractDomain(startUrl)
            val cleanHintTitle = hintTitle?.trim()?.takeIf { it.isNotBlank() && !it.startsWith("http", true) }

            val baseFallback = ScrapedMetadata(
                url = startUrl,
                domain = startDomain,
                title = cleanHintTitle ?: UrlUtils.extractGoogleMapsPlaceName(startUrl) ?: startDomain,
                description = "",
                faviconUrl = UrlUtils.faviconFor(startUrl),
                suggestedAspectRatio = detectAspectRatio(startDomain, startUrl, 0)
            )

            // 1. Try instant public oEmbed metadata for well-known platforms (YouTube, Vimeo, TikTok, Reddit, etc.)
            val oembed = fetchOEmbed(startUrl)
            val ytVideoId = UrlUtils.extractYouTubeVideoId(startUrl)
            val ytThumbnail = ytVideoId?.let { "https://i.ytimg.com/vi/$it/hqdefault.jpg" }

            ensureActive()
            // 2. Fetch HTML with standard desktop Chrome UA, following redirects & meta-refresh
            var scraped = runCatching {
                fetchAndParseHtml(startUrl, desktopUserAgent, followMetaRefresh = true)
            }.onFailure {
                Log.w(TAG, "Desktop HTML fetch failed for $startUrl: ${it.message}")
            }.getOrNull()

            ensureActive()
            // 3. If image or title is still missing, retry once with mobile Chrome UA
            if (scraped == null || scraped.imageUrl.isNullOrBlank() || scraped.title == scraped.domain) {
                val mobileAttempt = runCatching {
                    fetchAndParseHtml(startUrl, mobileUserAgent, followMetaRefresh = true)
                }.onFailure {
                    Log.w(TAG, "Mobile HTML fetch failed for $startUrl: ${it.message}")
                }.getOrNull()

                if (mobileAttempt != null) {
                    scraped = mergeMetadata(scraped, mobileAttempt)
                }
            }

            ensureActive()
            // 4. If this is a JS-rendered link (share.google, google.com/search?kgmid=..., SPA)
            //    or HTTP scraping still lacks a real title/thumbnail, use headless WebView fallback.
            val looksJsHeavy = startUrl.contains("share.google", ignoreCase = true) ||
                (startDomain.contains("google.") && startUrl.contains("/search")) ||
                (startDomain.contains("google.") && startUrl.contains("kgmid=")) ||
                (scraped?.url?.contains("google.") == true && scraped?.url?.contains("/search") == true)

            val needsWebView = looksJsHeavy ||
                scraped == null ||
                isGenericTitle(scraped.title, scraped.domain) ||
                (scraped.imageUrls.isEmpty() && oembed?.thumbnailUrl.isNullOrBlank() && ytThumbnail == null)

            if (needsWebView) {
                val targetUrl = scraped?.url ?: startUrl
                val wvResult = runCatching {
                    webViewExtractor.extract(targetUrl)
                }.onFailure {
                    Log.w(TAG, "WebView extraction failed for $targetUrl: ${it.message}")
                }.getOrNull()
                if (wvResult != null) {
                    scraped = mergeMetadata(wvResult, scraped ?: wvResult)
                }
            }

            ensureActive()
            // 5. Merge HTML + WebView + oEmbed + YouTube thumbnail + Share-Sheet hintTitle
            val finalUrl = scraped?.url ?: startUrl
            val finalDomain = UrlUtils.extractDomain(finalUrl)
            val mapsPlace = UrlUtils.extractGoogleMapsPlaceName(finalUrl)
                ?: UrlUtils.extractGoogleMapsPlaceName(startUrl)
            val searchQueryTitle = UrlUtils.extractGoogleSearchQuery(finalUrl)
                ?: UrlUtils.extractGoogleSearchQuery(startUrl)

            val allImages = linkedSetOf<String>()
            scraped?.imageUrls?.forEach(allImages::add)
            scraped?.imageUrl?.let(allImages::add)
            oembed?.thumbnailUrl?.let(allImages::add)
            ytThumbnail?.let(allImages::add)
            val finalImages = allImages.filter(::isUsefulImageUrl).toList().take(6)

            val rawChosenTitle = listOfNotNull(
                oembed?.title?.takeIf { !isGenericTitle(it, finalDomain) },
                scraped?.title?.takeIf { !isGenericTitle(it, finalDomain) },
                mapsPlace?.takeIf { !isGenericTitle(it, finalDomain) },
                searchQueryTitle?.takeIf { !isGenericTitle(it, finalDomain) },
                cleanHintTitle?.takeIf { !isGenericTitle(it, finalDomain) },
                oembed?.title,
                scraped?.title,
                cleanHintTitle,
                baseFallback.title
            ).firstOrNull { it.isNotBlank() && !isGenericTitle(it, finalDomain) }
                ?.trim()
                ?.ifBlank { finalDomain }
                ?: finalDomain

            val chosenTitle = cleanProminentTitle(rawChosenTitle, finalDomain)

            val chosenDescription = firstNonBlank(
                scraped?.description,
                oembed?.description,
                ""
            ).take(400)

            val chosenFavicon = firstNonBlank(
                scraped?.faviconUrl,
                UrlUtils.faviconFor(finalUrl)
            )

            val suggestedTags = linkedSetOf<String>()
            scraped?.suggestedTags?.forEach { if (it.isNotBlank()) suggestedTags.add(it.lowercase()) }
            inferCategoryTags(finalDomain, finalUrl, chosenTitle, chosenDescription).forEach(suggestedTags::add)

            ScrapedMetadata(
                url = finalUrl,
                domain = finalDomain,
                title = chosenTitle.take(180),
                description = chosenDescription,
                imageUrl = finalImages.firstOrNull(),
                imageUrls = finalImages,
                faviconUrl = chosenFavicon,
                rating = scraped?.rating,
                reviewCount = scraped?.reviewCount,
                suggestedAspectRatio = detectAspectRatio(finalDomain, finalUrl, finalImages.size),
                suggestedTags = suggestedTags.toList().take(4),
                subtitle = scraped?.subtitle
            )
        }

    private fun fetchAndParseHtml(
        url: String,
        userAgent: String,
        followMetaRefresh: Boolean,
        depth: Int = 0
    ): ScrapedMetadata? {
        val request = Request.Builder()
            .url(url)
            .header("User-Agent", userAgent)
            .header("Accept", "text/html,application/xhtml+xml,application/xml;q=0.9,image/avif,image/webp,*/*;q=0.8")
            .header("Accept-Language", "en-US,en;q=0.9")
            .header("Upgrade-Insecure-Requests", "1")
            .build()

        val (html, finalUrl) = okHttpClient.newCall(request).execute().use { response ->
            val resolvedUrl = response.request.url.toString()
            val contentType = response.header("Content-Type").orEmpty()
            if (!response.isSuccessful) {
                Log.d(TAG, "HTTP ${response.code} for $resolvedUrl")
                return null
            }
            if (contentType.startsWith("image/", ignoreCase = true)) {
                val domain = UrlUtils.extractDomain(resolvedUrl)
                return ScrapedMetadata(
                    url = resolvedUrl,
                    domain = domain,
                    title = resolvedUrl.substringAfterLast('/').substringBefore('?').ifBlank { domain },
                    imageUrl = resolvedUrl,
                    imageUrls = listOf(resolvedUrl),
                    faviconUrl = UrlUtils.faviconFor(resolvedUrl)
                )
            }
            if (contentType.isNotBlank() &&
                !contentType.contains("html", true) &&
                !contentType.contains("xml", true) &&
                !contentType.contains("text/plain", true)
            ) {
                return null
            }
            val body = response.body ?: return null
            val bytes = readBoundedBytes(body.byteStream(), MAX_HTML_BYTES)
            val charsetName = body.contentType()?.charset(Charsets.UTF_8) ?: Charsets.UTF_8
            String(bytes, charsetName) to resolvedUrl
        }

        if (html.isBlank()) return null

        val doc = Jsoup.parse(html, finalUrl)

        // Follow <meta http-equiv="refresh" content="0;url=..."> redirects (common on short links)
        if (followMetaRefresh && depth < 2) {
            val refresh = doc.selectFirst("meta[http-equiv=refresh i]")?.attr("content").orEmpty()
            val targetRaw = Regex("url\\s*=\\s*['\"]?([^'\";\\s]+)", RegexOption.IGNORE_CASE)
                .find(refresh)?.groupValues?.getOrNull(1)
            val targetUrl = UrlUtils.resolveRelative(finalUrl, targetRaw)
            if (targetUrl != null && targetUrl != finalUrl) {
                return fetchAndParseHtml(targetUrl, userAgent, followMetaRefresh = true, depth = depth + 1)
            }
        }

        val resolvedDomain = UrlUtils.extractDomain(finalUrl)
        val jsonLdData = parseJsonLd(doc, finalUrl)

        val kpTitle = doc.selectFirst("[data-attrid=title], h2[data-attrid=title], .qrShPb, .SPZz6b h2")
            ?.text()?.trim()?.takeIf { it.length in 2..140 && !isGenericTitle(it, resolvedDomain) }
        val prominentHeading = doc.select("h1, h2[role=heading], h2")
            .asSequence()
            .map { it.text().trim() }
            .firstOrNull { it.length in 3..140 && !isGenericTitle(it, resolvedDomain) }
        val docTitleClean = doc.title()
            .replace(Regex("\\s*[-|–]\\s*Google Search$", RegexOption.IGNORE_CASE), "")
            .trim()
            .takeIf { it.isNotBlank() && !isGenericTitle(it, resolvedDomain) }
        val title = firstNonBlank(
            kpTitle,
            meta(doc, "meta[property=og:title i]")?.takeIf { !isGenericTitle(it, resolvedDomain) },
            meta(doc, "meta[name=og:title i]")?.takeIf { !isGenericTitle(it, resolvedDomain) },
            meta(doc, "meta[name=twitter:title i]")?.takeIf { !isGenericTitle(it, resolvedDomain) },
            meta(doc, "meta[property=twitter:title i]")?.takeIf { !isGenericTitle(it, resolvedDomain) },
            meta(doc, "meta[itemprop=name i]")?.takeIf { !isGenericTitle(it, resolvedDomain) },
            jsonLdData.title?.takeIf { !isGenericTitle(it, resolvedDomain) },
            docTitleClean,
            prominentHeading,
            UrlUtils.extractGoogleSearchQuery(finalUrl),
            resolvedDomain
        )

        val description = firstNonBlank(
            meta(doc, "meta[property=og:description i]"),
            meta(doc, "meta[name=og:description i]"),
            meta(doc, "meta[name=twitter:description i]"),
            meta(doc, "meta[property=twitter:description i]"),
            meta(doc, "meta[name=description i]"),
            meta(doc, "meta[itemprop=description i]"),
            jsonLdData.description,
            ""
        ).take(400)

        val images = linkedSetOf<String>()

        // 1. Open Graph / Twitter Card / itemprop / link rel="image_src"
        val metaImageSelectors = listOf(
            "meta[property=og:image i]",
            "meta[property=og:image:secure_url i]",
            "meta[property=og:image:url i]",
            "meta[name=og:image i]",
            "meta[name=twitter:image i]",
            "meta[property=twitter:image i]",
            "meta[name=twitter:image:src i]",
            "meta[property=twitter:image:src i]",
            "meta[itemprop=image i]"
        )
        metaImageSelectors.forEach { selector ->
            doc.select(selector)
                .mapNotNull { UrlUtils.resolveRelative(finalUrl, it.attr("content")) }
                .filter(::isUsefulImageUrl)
                .forEach(images::add)
        }
        doc.select("link[rel=image_src i]")
            .mapNotNull { UrlUtils.resolveRelative(finalUrl, it.attr("href")) }
            .filter(::isUsefulImageUrl)
            .forEach(images::add)

        // 2. JSON-LD images (hotels, products, recipes, articles)
        jsonLdData.images
            .filter(::isUsefulImageUrl)
            .forEach(images::add)

        // 3. Fallback large content images (checking src, data-src, data-lazy-src, data-original, srcset)
        if (images.size < 3) {
            doc.select("img")
                .asSequence()
                .mapNotNull { img ->
                    val width = img.attr("width").filter(Char::isDigit).toIntOrNull()
                    val height = img.attr("height").filter(Char::isDigit).toIntOrNull()
                    if ((width != null && width < 140) || (height != null && height < 100)) {
                        return@mapNotNull null
                    }
                    val candidate = firstNonBlank(
                        img.attr("data-src"),
                        img.attr("data-lazy-src"),
                        img.attr("data-original"),
                        pickLargestFromSrcset(img.attr("srcset")),
                        img.attr("src")
                    )
                    UrlUtils.resolveRelative(finalUrl, candidate)
                }
                .filter(::isUsefulImageUrl)
                .take(6)
                .forEach(images::add)
        }

        val favicon = firstNonBlank(
            UrlUtils.resolveRelative(
                finalUrl,
                doc.selectFirst("link[rel=apple-touch-icon i], link[rel~=icon i]")?.attr("href")
            ),
            UrlUtils.faviconFor(finalUrl)
        )

        val imageList = images.toList().take(6)
        return ScrapedMetadata(
            url = finalUrl,
            domain = resolvedDomain,
            title = title.take(180),
            description = description,
            imageUrl = imageList.firstOrNull(),
            imageUrls = imageList,
            faviconUrl = favicon,
            rating = jsonLdData.rating,
            reviewCount = jsonLdData.reviewCount,
            suggestedAspectRatio = detectAspectRatio(resolvedDomain, finalUrl, imageList.size)
        )
    }

    private data class OEmbedResult(
        val title: String? = null,
        val thumbnailUrl: String? = null,
        val description: String? = null
    )

    private fun fetchOEmbed(url: String): OEmbedResult? {
        val domain = UrlUtils.extractDomain(url).lowercase()
        val encoded = runCatching { URLEncoder.encode(url, "UTF-8") }.getOrNull() ?: return null
        val endpoint = when {
            domain.contains("youtube.com") || domain.contains("youtu.be") ->
                "https://www.youtube.com/oembed?url=$encoded&format=json"
            domain.contains("vimeo.com") ->
                "https://vimeo.com/api/oembed.json?url=$encoded"
            domain.contains("tiktok.com") ->
                "https://www.tiktok.com/oembed?url=$encoded"
            domain.contains("reddit.com") ->
                "https://www.reddit.com/oembed?url=$encoded"
            domain.contains("open.spotify.com") ->
                "https://open.spotify.com/oembed?url=$encoded"
            domain.contains("soundcloud.com") ->
                "https://soundcloud.com/oembed?format=json&url=$encoded"
            else -> return null
        }

        return runCatching {
            val req = Request.Builder()
                .url(endpoint)
                .header("User-Agent", desktopUserAgent)
                .header("Accept", "application/json")
                .build()
            okHttpClient.newCall(req).execute().use { resp ->
                if (!resp.isSuccessful) return@runCatching null
                val raw = resp.body?.string().orEmpty()
                if (raw.isBlank()) return@runCatching null
                val obj = json.parseToJsonElement(raw) as? JsonObject ?: return@runCatching null
                val title = (obj["title"] as? JsonPrimitive)?.contentOrNull?.trim()
                val thumb = (obj["thumbnail_url"] as? JsonPrimitive)?.contentOrNull?.trim()
                val author = (obj["author_name"] as? JsonPrimitive)?.contentOrNull?.trim()
                OEmbedResult(
                    title = title?.takeIf { it.isNotBlank() },
                    thumbnailUrl = thumb?.takeIf { it.isNotBlank() },
                    description = author?.takeIf { it.isNotBlank() }?.let { "By $it" }
                )
            }
        }.getOrNull()
    }

    private fun mergeMetadata(primary: ScrapedMetadata?, secondary: ScrapedMetadata): ScrapedMetadata {
        if (primary == null) return secondary
        val mergedImages = (primary.imageUrls + secondary.imageUrls).distinct().take(6)
        val betterTitle = if (!isGenericTitle(primary.title, primary.domain)) primary.title else secondary.title
        return primary.copy(
            title = betterTitle,
            description = primary.description.ifBlank { secondary.description },
            imageUrl = primary.imageUrl ?: secondary.imageUrl ?: mergedImages.firstOrNull(),
            imageUrls = mergedImages,
            faviconUrl = primary.faviconUrl ?: secondary.faviconUrl,
            rating = primary.rating ?: secondary.rating,
            reviewCount = primary.reviewCount ?: secondary.reviewCount
        )
    }

    private fun isGenericTitle(title: String, domain: String): Boolean {
        val clean = title.trim().lowercase()
        if (clean.length < 2) return true
        if (clean == domain.lowercase()) return true
        if (clean.startsWith("http://") || clean.startsWith("https://")) return true
        return clean in setOf(
            "google search",
            "search results",
            "web results",
            "search",
            "results",
            "google",
            "google maps",
            "share.google",
            "accessibility links",
            "skip to main content",
            "just a moment...",
            "attention required!",
            "access denied",
            "redirecting",
            "untitled",
            "loading...",
            "sign in",
            "log in"
        )
    }

    /**
     * Strips trailing hashtag walls from social/reel titles (e.g., Instagram captions)
     * so titles stay clean while the full caption remains preserved in description.
     */
    private fun cleanProminentTitle(rawTitle: String, fallbackDomain: String): String {
        var t = rawTitle.trim()
            .replace(Regex("\\s*[-|–]\\s*Google Search$", RegexOption.IGNORE_CASE), "")
            .trim()
        // If there are 3+ hashtags at the end and meaningful text precedes them, strip the hashtag tail
        val hashIndex = t.indexOf(" #")
        if (hashIndex >= 8) {
            val tail = t.substring(hashIndex)
            val hashCount = tail.count { it == '#' }
            if (hashCount >= 2) {
                t = t.substring(0, hashIndex).trim().trimEnd('"', '\'', '-', '|', ':', ',')
            }
        }
        return t.ifBlank { fallbackDomain }.take(140)
    }

    private fun inferCategoryTags(
        domain: String,
        url: String,
        title: String,
        description: String
    ): List<String> {
        val blob = "$domain $url $title $description".lowercase()
        val tags = mutableListOf<String>()
        when {
            blob.contains("hotel") || blob.contains("resort") || blob.contains("palace") -> tags.add("hotel")
            blob.contains("cafe") || blob.contains("coffee") || blob.contains("roastery") -> tags.add("cafe")
            blob.contains("restaurant") || blob.contains("kitchen") || blob.contains("pizza") || blob.contains("dining") -> tags.add("food")
            blob.contains("perfume") || blob.contains("fragrance") || blob.contains("parfum") -> tags.add("scent")
            blob.contains("recipe") || blob.contains("baking") || blob.contains("cake") -> tags.add("recipe")
            blob.contains("book") || blob.contains("goodreads") -> tags.add("to-read")
            blob.contains("kurta") || blob.contains("shirt") || blob.contains("jacket") || blob.contains("fashion") -> tags.add("style")
            blob.contains("youtube") || blob.contains("youtu.be") -> tags.add("video")
        }
        return tags.take(2)
    }

    private fun pickLargestFromSrcset(srcset: String): String? {
        if (srcset.isBlank()) return null
        return srcset.split(",")
            .map { it.trim() }
            .mapNotNull { entry ->
                val parts = entry.split(Regex("\\s+"))
                val url = parts.firstOrNull()?.takeIf { it.isNotBlank() } ?: return@mapNotNull null
                val weight = parts.getOrNull(1)?.filter(Char::isDigit)?.toIntOrNull() ?: 0
                url to weight
            }
            .maxByOrNull { it.second }
            ?.first
    }

    private fun readBoundedBytes(input: java.io.InputStream, maxBytes: Int): ByteArray {
        val buffer = ByteArray(8192)
        val out = java.io.ByteArrayOutputStream()
        var total = 0
        while (total < maxBytes) {
            val read = input.read(buffer, 0, minOf(buffer.size, maxBytes - total))
            if (read <= 0) break
            out.write(buffer, 0, read)
            total += read
        }
        return out.toByteArray()
    }

    private fun meta(doc: Document, selector: String): String? =
        doc.selectFirst(selector)?.attr("content")?.trim()?.takeIf { it.isNotBlank() }

    private fun firstNonBlank(vararg values: String?): String =
        values.firstOrNull { !it.isNullOrBlank() }?.trim().orEmpty()

    private fun isUsefulImageUrl(url: String): Boolean {
        val lower = url.lowercase()
        if (lower.startsWith("data:") || lower.endsWith(".svg") ||
            lower.contains("sprite") || lower.contains("1x1") ||
            lower.contains("blank.gif") || lower.contains("spacer")
        ) {
            return false
        }
        if (lower.contains("favicon") && !lower.contains("gstatic")) return false
        return lower.startsWith("http://") || lower.startsWith("https://")
    }

    private fun detectAspectRatio(domain: String, url: String, imageCount: Int): Float = when {
        imageCount >= 3 -> 1.28f
        domain.contains("instagram") || url.contains("/reel") -> 0.80f
        domain.contains("pinterest") || domain.contains("tiktok") -> 0.78f
        domain.contains("youtube") || domain.contains("youtu.be") -> 1.50f
        domain.contains("amazon") || domain.contains("etsy") || domain.contains("flipkart") -> 1.0f
        else -> 1.15f
    }

    private data class JsonLdExtract(
        val title: String? = null,
        val description: String? = null,
        val images: List<String> = emptyList(),
        val rating: Float? = null,
        val reviewCount: Int? = null
    )

    private fun parseJsonLd(doc: Document, baseUrl: String): JsonLdExtract {
        var title: String? = null
        var description: String? = null
        val images = linkedSetOf<String>()
        var rating: Float? = null
        var reviewCount: Int? = null

        val scripts = doc.select("script[type=application/ld+json i]")
        for (script in scripts) {
            val raw = script.data().trim()
            if (raw.isBlank()) continue
            val root = runCatching { json.parseToJsonElement(raw) }.getOrNull() ?: continue
            val objects = mutableListOf<JsonObject>()
            collectObjects(root, objects)

            for (obj in objects) {
                if (title == null) {
                    title = (obj["headline"] as? JsonPrimitive)?.contentOrNull
                        ?: (obj["name"] as? JsonPrimitive)?.contentOrNull
                }
                if (description == null) {
                    description = (obj["description"] as? JsonPrimitive)?.contentOrNull
                }
                collectImages(obj["image"], baseUrl, images)

                val aggRating = obj["aggregateRating"] as? JsonObject
                if (aggRating != null && rating == null) {
                    val rv = aggRating["ratingValue"] as? JsonPrimitive
                    rating = rv?.floatOrNull ?: rv?.contentOrNull?.toFloatOrNull()
                    val rc = (aggRating["reviewCount"] ?: aggRating["ratingCount"]) as? JsonPrimitive
                    reviewCount = rc?.intOrNull ?: rc?.contentOrNull?.filter(Char::isDigit)?.toIntOrNull()
                }
            }
        }

        return JsonLdExtract(
            title = title?.takeIf { it.isNotBlank() },
            description = description?.takeIf { it.isNotBlank() },
            images = images.toList(),
            rating = rating?.takeIf { it in 0.5f..5.0f },
            reviewCount = reviewCount?.takeIf { it > 0 }
        )
    }

    private fun collectObjects(element: JsonElement, out: MutableList<JsonObject>) {
        when (element) {
            is JsonObject -> {
                out.add(element)
                element["@graph"]?.let { collectObjects(it, out) }
            }
            is JsonArray -> element.forEach { collectObjects(it, out) }
            else -> Unit
        }
    }

    private fun collectImages(element: JsonElement?, baseUrl: String, out: MutableSet<String>) {
        when (element) {
            is JsonPrimitive -> {
                UrlUtils.resolveRelative(baseUrl, element.contentOrNull)?.let(out::add)
            }
            is JsonObject -> {
                val url = (element["url"] as? JsonPrimitive)?.contentOrNull
                    ?: (element["contentUrl"] as? JsonPrimitive)?.contentOrNull
                UrlUtils.resolveRelative(baseUrl, url)?.let(out::add)
            }
            is JsonArray -> element.forEach { collectImages(it, baseUrl, out) }
            null -> Unit
        }
    }

    private companion object {
        const val TAG = "MetadataScraper"
        const val MAX_HTML_BYTES = 1_500_000
    }
}
