package com.dogear.app.util

import com.dogear.app.data.local.entity.BookmarkWithRelations
import com.dogear.app.data.model.SmartCategory
import java.util.Locale

/**
 * Lightweight, 100% offline, weighted bookmark classifier.
 * Prioritizes content signals (title, tags, description, note) over social domains
 * so e.g. an Instagram reel about a cafe lands in Cafes rather than Social.
 */
object BookmarkCategorizer {

    private data class CategoryRule(
        val category: SmartCategory,
        val strongDomains: List<String> = emptyList(),
        val keywords: List<String> = emptyList(),
        val baseThreshold: Int = 2
    )

    private val contentRules = listOf(
        CategoryRule(
            category = SmartCategory.HOTELS,
            strongDomains = listOf(
                "booking.com", "airbnb.", "agoda.", "expedia.", "hotels.com",
                "tripadvisor.", "makemytrip.", "goibibo.", "oyorooms.", "hostelworld.", "trivago."
            ),
            keywords = listOf(
                "hotel", "resort", "palace hotel", "boutique hotel", "homestay", "villa",
                "hostel", "motel", "inn", "lodge", "suite", "star hotel", "check-in",
                "marriott", "hilton", "hyatt", "taj ", "oberoi", "staycation", "lodging"
            )
        ),
        CategoryRule(
            category = SmartCategory.CAFES,
            strongDomains = listOf("starbucks.", "bluetokaicoffee.", "thirdwavecoffee."),
            keywords = listOf(
                "cafe", "café", "coffee", "roastery", "espresso", "latte", "cappuccino",
                "matcha", "bakery", "bakeshop", "patisserie", "tea house", "boba", "brunch"
            )
        ),
        CategoryRule(
            category = SmartCategory.RESTAURANTS,
            strongDomains = listOf(
                "zomato.", "swiggy.", "yelp.", "opentable.", "resy.", "eater.", "dineout."
            ),
            keywords = listOf(
                "restaurant", "bistro", "diner", "eatery", "trattoria", "pizzeria",
                "steakhouse", "brasserie", "dhaba", "thali", "biryani", "ramen", "sushi",
                "burger", "tacos", "dining", "fine dining", "rooftop bar", "pub", "brewery",
                "menu", "cuisine", "buffet", "street food", "kitchen"
            )
        ),
        CategoryRule(
            category = SmartCategory.FOOD,
            strongDomains = listOf(
                "allrecipes.", "bonappetit.", "seriouseats.", "tasty.", "foodnetwork.", "epicurious."
            ),
            keywords = listOf(
                "recipe", "ingredients", "cooking", "baking", "dessert", "cake", "cookie",
                "pasta", "salad", "curry", "soup", "smoothie", "snack", "breakfast",
                "lunch", "dinner", "meal prep", "food", "chef", "flavor", "spicy"
            )
        ),
        CategoryRule(
            category = SmartCategory.TRAVEL,
            strongDomains = listOf(
                "lonelyplanet.", "wikivoyage.", "nomadicmatt.", "skyscanner.", "kayak.", "trip.com"
            ),
            keywords = listOf(
                "travel", "trip", "itinerary", "flight", "airport", "visa", "beach",
                "mountain", "trek", "hiking", "waterfall", "temple", "fort", "museum",
                "palace", "city guide", "places to visit", "things to do", "vacation",
                "holiday", "backpacking", "tour", "udaipur", "jaipur", "goa", "italy",
                "japan", "bali", "paris", "tokyo", "resort town"
            )
        ),
        CategoryRule(
            category = SmartCategory.SHOPPING,
            strongDomains = listOf(
                "amazon.", "flipkart.", "myntra.", "ajio.", "etsy.", "ebay.", "shopify.",
                "nykaa.", "meesho.", "target.", "walmart.", "apple.com/shop", "uniqlo.", "zara.", "hm.com"
            ),
            keywords = listOf(
                "shop", "buy", "store", "price", "discount", "sale", "deal", "sneaker",
                "shoes", "jacket", "shirt", "dress", "jeans", "watch", "perfume",
                "fragrance", "parfum", "skincare", "serum", "headphone", "earbuds",
                "laptop", "gadget", "product", "wishlist", "cart", "scent", "clothes"
            )
        ),
        CategoryRule(
            category = SmartCategory.TECH,
            strongDomains = listOf(
                "github.", "gitlab.", "stackoverflow.", "developer.android.", "kotlinlang.",
                "huggingface.", "arxiv.", "openai.", "anthropic.", "npmjs.", "pypi.",
                "news.ycombinator.", "dev.to", "hashnode.", "figma."
            ),
            keywords = listOf(
                "kotlin", "android", "jetpack", "compose", "python", "javascript", "typescript",
                "react", "flutter", "golang", "rust", "docker", "kubernetes", "linux",
                "api", "sdk", "open source", "repo", "github", "coding", "programming",
                "software", "ai ", "llm", "machine learning", "prompt", "workflow",
                "video editing", "aivideo", "tutorial", "framework", "database"
            )
        ),
        CategoryRule(
            category = SmartCategory.BOOKS,
            strongDomains = listOf("goodreads.", "storygraph.", "openlibrary.", "audible."),
            keywords = listOf(
                "book", "novel", "author", "isbn", "paperback", "hardcover", "kindle",
                "ebook", "chapter", "reading list", "biography", "fiction", "audiobook"
            )
        ),
        CategoryRule(
            category = SmartCategory.VIDEOS,
            strongDomains = listOf(
                "youtube.", "youtu.be", "vimeo.", "twitch.", "netflix.", "primevideo.", "hotstar."
            ),
            keywords = listOf(
                "trailer", "episode", "documentary", "full movie", "watch now", "podcast", "vlog"
            )
        ),
        CategoryRule(
            category = SmartCategory.ARTICLES,
            strongDomains = listOf(
                "medium.", "substack.", "wikipedia.", "theverge.", "techcrunch.",
                "nytimes.", "bbc.", "theguardian.", "wired.", "arstechnica.", "reuters."
            ),
            keywords = listOf(
                "article", "essay", "guide", "news", "review", "explained", "analysis",
                "report", "interview", "opinion", "blog"
            )
        )
    )

    private val socialDomains = listOf(
        "instagram.", "x.com", "twitter.", "reddit.", "threads.net",
        "facebook.", "fb.watch", "linkedin.", "pinterest.", "pin.it", "snapchat.", "tiktok."
    )

    fun categorize(item: BookmarkWithRelations): SmartCategory {
        val bm = item.bookmark
        val domain = bm.domain.lowercase(Locale.ROOT)
        val url = bm.url.lowercase(Locale.ROOT)
        val title = bm.title.lowercase(Locale.ROOT)
        val desc = bm.description.lowercase(Locale.ROOT)
        val note = bm.note.lowercase(Locale.ROOT)
        val tagText = item.tags.joinToString(" ") { it.name.lowercase(Locale.ROOT) }

        val isSocialPlatform = socialDomains.any { domain.contains(it) || url.contains(it) }

        var bestCategory = SmartCategory.OTHER
        var bestScore = 0

        for (rule in contentRules) {
            var score = 0
            if (rule.strongDomains.any { domain.contains(it) }) {
                score += 5
            }
            for (kw in rule.keywords) {
                if (containsTerm(title, kw)) score += 3
                if (containsTerm(tagText, kw)) score += 3
                if (containsTerm(note, kw)) score += 2
                if (containsTerm(desc, kw)) score += 1
                if (containsTerm(url, kw)) score += 1
            }
            // Google Maps / kgmid hotel & restaurant links often carry ratings + strong subtitle cues
            if (rule.category == SmartCategory.HOTELS && bm.rating != null &&
                (desc.contains("hotel") || desc.contains("resort") || title.contains("palace"))
            ) {
                score += 3
            }

            // Require slightly higher confidence on social posts so incidental words don't misclassify
            val threshold = if (isSocialPlatform && rule.strongDomains.none { domain.contains(it) }) 3 else rule.baseThreshold
            if (score >= threshold && score > bestScore) {
                bestScore = score
                bestCategory = rule.category
            }
        }

        return when {
            bestCategory != SmartCategory.OTHER -> bestCategory
            isSocialPlatform -> SmartCategory.SOCIAL
            else -> SmartCategory.OTHER
        }
    }

    private fun containsTerm(haystack: String, term: String): Boolean {
        if (haystack.isEmpty() || term.isEmpty()) return false
        // Single short words like "inn" or "pub" or "ai " should match at word boundaries
        return if (term.length <= 4 && !term.contains(' ') && !term.contains('.')) {
            var start = haystack.indexOf(term)
            while (start >= 0) {
                val beforeOk = start == 0 || !haystack[start - 1].isLetterOrDigit()
                val end = start + term.length
                val afterOk = end >= haystack.length || !haystack[end].isLetterOrDigit()
                if (beforeOk && afterOk) return true
                start = haystack.indexOf(term, start + 1)
            }
            false
        } else {
            haystack.contains(term)
        }
    }
}
