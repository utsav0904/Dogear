package com.dogear.app.util

import com.dogear.app.data.local.entity.BookmarkWithRelations
import com.dogear.app.data.local.entity.CollectionEntity

object FuzzySearch {
    fun filterBookmarks(
        items: List<BookmarkWithRelations>,
        query: String
    ): List<BookmarkWithRelations> {
        val trimmed = query.trim().lowercase()
        if (trimmed.isEmpty()) return items
        val tokens = trimmed.split("\\s+".toRegex()).filter { it.isNotBlank() }

        return items.mapNotNull { item ->
            val score = scoreBookmark(item, trimmed, tokens)
            if (score > 0) item to score else null
        }.sortedByDescending { it.second }
            .map { it.first }
    }

    private fun scoreBookmark(
        item: BookmarkWithRelations,
        fullQuery: String,
        tokens: List<String>
    ): Int {
        val title = item.bookmark.title.lowercase()
        val domain = item.bookmark.domain.lowercase()
        val url = item.bookmark.url.lowercase()
        val desc = item.bookmark.description.lowercase()
        val note = item.bookmark.note.lowercase()
        val tags = item.tags.joinToString(" ") { it.name.lowercase() }
        val collections = item.collections.joinToString(" ") { it.name.lowercase() }

        var total = 0
        for (token in tokens) {
            val tokenScore = when {
                title.startsWith(token) -> 100
                title.contains(token) -> 75
                domain.contains(token) -> 60
                tags.contains(token) -> 55
                collections.contains(token) -> 45
                note.contains(token) -> 40
                desc.contains(token) -> 25
                url.contains(token) -> 20
                isSubsequence(token, title) -> 12
                isSubsequence(token, domain) -> 10
                else -> 0
            }
            if (tokenScore == 0) return 0
            total += tokenScore
        }
        if (title.contains(fullQuery)) total += 40
        if (item.bookmark.isPinned) total += 5
        return total
    }

    fun filterCollections(
        collections: List<CollectionEntity>,
        query: String
    ): List<CollectionEntity> {
        val trimmed = query.trim().lowercase()
        if (trimmed.isEmpty()) return collections
        return collections.filter { col ->
            val name = col.name.lowercase()
            name.contains(trimmed) || isSubsequence(trimmed, name)
        }
    }

    private fun isSubsequence(needle: String, haystack: String): Boolean {
        if (needle.length < 2) return false
        var ni = 0
        for (c in haystack) {
            if (c == needle[ni]) {
                ni++
                if (ni == needle.length) return true
            }
        }
        return false
    }
}
