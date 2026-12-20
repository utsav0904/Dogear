package com.dogear.app.util

import org.jsoup.Jsoup

/**
 * Netscape Bookmark HTML codec compatible with Chrome, Safari, Firefox, and Edge.
 */
object HtmlBookmarkCodec {

    data class ImportedBookmark(
        val url: String,
        val title: String,
        val folderPath: List<String>,
        val addedAtMillis: Long?
    )

    data class ExportBookmark(
        val url: String,
        val title: String,
        val addDateEpochSeconds: Long,
        val iconUrl: String?,
        val folderName: String?
    )

    fun parse(html: String): List<ImportedBookmark> {
        val doc = Jsoup.parse(html)
        val results = mutableListOf<ImportedBookmark>()
        val rootDl = doc.selectFirst("dl") ?: return emptyList()
        walkDl(rootDl, emptyList(), results)
        return results
    }

    private fun walkDl(
        dlElement: org.jsoup.nodes.Element,
        currentPath: List<String>,
        results: MutableList<ImportedBookmark>
    ) {
        var lastFolderName: String? = null
        for (child in dlElement.children()) {
            when (child.tagName().lowercase()) {
                "dt" -> {
                    val h3 = child.children().firstOrNull { it.tagName().equals("h3", true) }
                    val anchor = child.children().firstOrNull { it.tagName().equals("a", true) }
                    val nestedDl = child.children().firstOrNull { it.tagName().equals("dl", true) }

                    if (h3 != null) {
                        val name = h3.text().trim()
                        lastFolderName = name.ifBlank { null }
                        if (nestedDl != null) {
                            val nextPath = if (lastFolderName != null) currentPath + lastFolderName else currentPath
                            walkDl(nestedDl, nextPath, results)
                            lastFolderName = null
                        }
                    } else if (anchor != null) {
                        val href = anchor.attr("href").trim()
                        if (href.startsWith("http://", true) || href.startsWith("https://", true)) {
                            val title = anchor.text().trim().ifBlank { UrlUtils.extractDomain(href) }
                            val addDate = anchor.attr("add_date").toLongOrNull()?.let { it * 1000L }
                            results.add(
                                ImportedBookmark(
                                    url = href,
                                    title = title,
                                    folderPath = currentPath,
                                    addedAtMillis = addDate
                                )
                            )
                        }
                    }
                }
                "dl" -> {
                    val nextPath = if (lastFolderName != null) currentPath + lastFolderName else currentPath
                    walkDl(child, nextPath, results)
                    lastFolderName = null
                }
            }
        }
    }

    fun export(bookmarks: List<ExportBookmark>): String {
        val sb = StringBuilder()
        sb.appendLine("<!DOCTYPE NETSCAPE-Bookmark-file-1>")
        sb.appendLine("<!-- This is an automatically generated file by Dogear. -->")
        sb.appendLine("<META HTTP-EQUIV=\"Content-Type\" CONTENT=\"text/html; charset=UTF-8\">")
        sb.appendLine("<TITLE>Dogear Bookmarks</TITLE>")
        sb.appendLine("<H1>Dogear Bookmarks</H1>")
        sb.appendLine("<DL><p>")

        val grouped = bookmarks.groupBy { it.folderName?.takeIf { name -> name.isNotBlank() } }
        val uncategorized = grouped[null].orEmpty()
        val folders = grouped.filterKeys { it != null }.entries.sortedBy { it.key?.lowercase() }

        for ((folderName, items) in folders) {
            sb.appendLine("    <DT><H3>${escapeHtml(folderName!!)}</H3>")
            sb.appendLine("    <DL><p>")
            items.forEach { item ->
                val iconAttr = item.iconUrl?.let { " ICON=\"${escapeHtml(it)}\"" } ?: ""
                sb.appendLine(
                    "        <DT><A HREF=\"${escapeHtml(item.url)}\" ADD_DATE=\"${item.addDateEpochSeconds}\"$iconAttr>${escapeHtml(item.title)}</A>"
                )
            }
            sb.appendLine("    </DL><p>")
        }

        uncategorized.forEach { item ->
            val iconAttr = item.iconUrl?.let { " ICON=\"${escapeHtml(it)}\"" } ?: ""
            sb.appendLine(
                "    <DT><A HREF=\"${escapeHtml(item.url)}\" ADD_DATE=\"${item.addDateEpochSeconds}\"$iconAttr>${escapeHtml(item.title)}</A>"
            )
        }

        sb.appendLine("</DL><p>")
        return sb.toString()
    }

    private fun escapeHtml(text: String): String =
        text.replace("&", "&amp;")
            .replace("<", "&lt;")
            .replace(">", "&gt;")
            .replace("\"", "&quot;")
}
