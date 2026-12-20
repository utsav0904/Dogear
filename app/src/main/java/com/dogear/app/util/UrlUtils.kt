package com.dogear.app.util

import java.net.URI
import java.net.URLDecoder
import java.util.regex.Pattern

object UrlUtils {
    private val urlPattern = Pattern.compile(
        "(https?://[\\w\\-._~:/?#\\[\\]@!$&'()*+,;=%]+)",
        Pattern.CASE_INSENSITIVE
    )

    private val youtubeWatchPattern = Pattern.compile(
        "(?:youtube\\.com/(?:watch\\?.*?v=|shorts/|embed/|live/)|youtu\\.be/)([A-Za-z0-9_-]{11})",
        Pattern.CASE_INSENSITIVE
    )

    private val googleMapsPlacePattern = Pattern.compile(
        "/maps/place/([^/@?]+)",
        Pattern.CASE_INSENSITIVE
    )

    fun extractFirstUrl(rawText: String?): String? {
        if (rawText.isNullOrBlank()) return null
        val matcher = urlPattern.matcher(rawText)
        if (matcher.find()) {
            return matcher.group(1)?.trimEnd('.', ',', ')', ']', ';', '"', '\'', '>', '}', '!')
        }
        val trimmed = rawText.trim()
        if (!trimmed.contains(' ') && !trimmed.contains('\n') && trimmed.contains('.') && trimmed.length >= 4) {
            return normalizeUrl(trimmed)
        }
        return null
    }

    /**
     * Extracts a usable fallback title from Android Share Sheet extras:
     * prefers EXTRA_SUBJECT, otherwise uses text surrounding the shared URL.
     */
    fun extractHintTitle(rawText: String?, extractedUrl: String, subject: String? = null): String? {
        val cleanSubject = subject?.trim()
            ?.takeIf { it.isNotBlank() && !it.startsWith("http", ignoreCase = true) && it != extractedUrl }
        if (cleanSubject != null) return cleanSubject.take(160)

        if (!rawText.isNullOrBlank()) {
            val stripped = rawText
                .replace(extractedUrl, "")
                .replace(Regex("https?://\\S+"), "")
                .lines()
                .map { it.trim().trim('-', '|', ':', '•', '"', '\'') }
                .firstOrNull { it.length >= 3 }
            if (stripped != null) return stripped.take(160)
        }
        return null
    }

    fun extractYouTubeVideoId(url: String): String? {
        val matcher = youtubeWatchPattern.matcher(url)
        return if (matcher.find()) matcher.group(1) else null
    }

    fun extractGoogleMapsPlaceName(url: String): String? {
        val matcher = googleMapsPlacePattern.matcher(url)
        if (!matcher.find()) return null
        val raw = matcher.group(1) ?: return null
        return runCatching {
            URLDecoder.decode(raw.replace('+', ' '), "UTF-8")
                .trim()
                .takeIf { it.length >= 2 }
        }.getOrNull()
    }

    fun extractGoogleSearchQuery(url: String): String? {
        val lower = url.lowercase()
        if (!lower.contains("google.") || !lower.contains("q=")) return null
        val match = Regex("[?&]q=([^&#]+)").find(url) ?: return null
        return runCatching {
            URLDecoder.decode(match.groupValues[1].replace('+', ' '), "UTF-8")
                .trim()
                .takeIf { it.length >= 2 && !it.startsWith("http", ignoreCase = true) }
        }.getOrNull()
    }

    fun normalizeUrl(raw: String): String {
        val trimmed = raw.trim()
        return when {
            trimmed.startsWith("http://", ignoreCase = true) ||
                trimmed.startsWith("https://", ignoreCase = true) -> trimmed
            else -> "https://$trimmed"
        }
    }

    fun extractDomain(url: String): String {
        return runCatching {
            val host = URI(normalizeUrl(url)).host ?: return url
            host.removePrefix("www.").removePrefix("m.").removePrefix("mobile.")
        }.getOrDefault(
            url.removePrefix("https://")
                .removePrefix("http://")
                .removePrefix("www.")
                .substringBefore("/")
                .substringBefore("?")
        )
    }

    fun shortenUrl(url: String, maxLength: Int = 34): String {
        val clean = url.removePrefix("https://").removePrefix("http://").removePrefix("www.")
        return if (clean.length <= maxLength) clean else clean.take(maxLength - 1) + "…"
    }

    fun faviconFor(url: String): String {
        val domain = extractDomain(url)
        return "https://www.google.com/s2/favicons?domain=$domain&sz=128"
    }

    fun resolveRelative(baseUrl: String, candidate: String?): String? {
        if (candidate.isNullOrBlank()) return null
        val trimmed = candidate.trim()
        if (trimmed.startsWith("data:", ignoreCase = true) ||
            trimmed.startsWith("blob:", ignoreCase = true) ||
            trimmed.startsWith("javascript:", ignoreCase = true)
        ) {
            return null
        }
        if (trimmed.startsWith("//")) return "https:$trimmed"
        if (trimmed.startsWith("http://", ignoreCase = true) ||
            trimmed.startsWith("https://", ignoreCase = true)
        ) {
            return trimmed
        }
        return runCatching {
            URI(baseUrl).resolve(trimmed).toString()
        }.getOrNull()
    }
}
