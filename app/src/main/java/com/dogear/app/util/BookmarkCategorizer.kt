package com.dogear.app.util

import com.dogear.app.data.local.entity.BookmarkWithRelations
import com.dogear.app.data.model.CategoryOption
import com.dogear.app.data.model.SmartCategory
import java.util.Locale

/**
 * Deterministic, 100% offline bookmark classifier with strict whole-word matching,
 * deduplicated best-field scoring, URL query stripping, and manual override priority.
 *
 * Content signals (authoritative domains, Google Places cues, explicit tags, title phrases)
 * beat social domains only when intent is genuinely clear — preventing stray words like
 * "watch", "guide", "review", or "store" from pulling Instagram/X/Reddit posts out of Social.
 */
object BookmarkCategorizer {

    private data class CategoryRule(
        val category: SmartCategory,
        val strongDomains: List<String> = emptyList(),
        val strongPhrases: List<String> = emptyList(),
        val keywords: List<String> = emptyList(),
        val tagAliases: Set<String> = emptySet(),
        val threshold: Int = 3
    )

    private val contentRules = listOf(
        CategoryRule(
            category = SmartCategory.HOTELS,
            strongDomains = listOf(
                "booking.com", "airbnb.", "agoda.", "expedia.", "hotels.com",
                "tripadvisor.", "makemytrip.", "goibibo.", "oyorooms.", "hostelworld.", "trivago."
            ),
            strongPhrases = listOf(
                "star hotel", "boutique hotel", "luxury hotel", "palace hotel", "heritage hotel",
                "beach resort", "ski resort", "guest house", "bed and breakfast", "vacation rental"
            ),
            keywords = listOf(
                "hotel", "hotels", "resort", "resorts", "homestay", "villa", "hostel",
                "motel", "lodging", "staycation", "marriott", "hilton", "hyatt", "oberoi", "taj", "bnb"
            ),
            tagAliases = setOf("hotel", "hotels", "stay", "resort", "lodging", "accommodation")
        ),
        CategoryRule(
            category = SmartCategory.CAFES,
            strongDomains = listOf("starbucks.", "bluetokaicoffee.", "thirdwavecoffee."),
            strongPhrases = listOf(
                "coffee shop", "coffee house", "tea house", "specialty coffee", "coffee roaster"
            ),
            keywords = listOf(
                "cafe", "café", "cafes", "coffee", "roastery", "espresso", "latte",
                "cappuccino", "matcha", "bakery", "bakeshop", "patisserie", "boba", "brunch", "chai"
            ),
            tagAliases = setOf("cafe", "cafes", "coffee", "bakery", "brunch")
        ),
        CategoryRule(
            category = SmartCategory.RESTAURANTS,
            strongDomains = listOf(
                "zomato.", "swiggy.", "yelp.", "opentable.", "resy.", "eater.", "dineout."
            ),
            strongPhrases = listOf(
                "fine dining", "rooftop bar", "street food", "bar and grill", "bar & grill",
                "italian restaurant", "indian restaurant", "japanese restaurant", "thai restaurant",
                "mexican restaurant", "chinese restaurant", "seafood restaurant", "fast food"
            ),
            keywords = listOf(
                "restaurant", "restaurants", "bistro", "diner", "eatery", "trattoria", "pizzeria",
                "steakhouse", "brasserie", "dhaba", "thali", "biryani", "ramen", "sushi",
                "burger", "pizza", "tacos", "dining", "brewery", "cocktail", "tapas", "noodles"
            ),
            tagAliases = setOf("restaurant", "restaurants", "dining", "eats")
        ),
        CategoryRule(
            category = SmartCategory.FOOD,
            strongDomains = listOf(
                "allrecipes.", "bonappetit.", "seriouseats.", "tasty.", "foodnetwork.", "epicurious."
            ),
            strongPhrases = listOf(
                "meal prep", "how to cook", "how to bake", "easy recipe", "quick recipe", "ice cream"
            ),
            keywords = listOf(
                "recipe", "recipes", "ingredients", "baking", "dessert", "cake", "cookie",
                "cookies", "pasta", "salad", "curry", "soup", "smoothie", "brownie", "pastry", "cook"
            ),
            tagAliases = setOf("food", "recipe", "recipes", "cooking", "baking", "dessert")
        ),
        CategoryRule(
            category = SmartCategory.TRAVEL,
            strongDomains = listOf(
                "lonelyplanet.", "wikivoyage.", "nomadicmatt.", "skyscanner.", "kayak.", "trip.com", "rome2rio."
            ),
            strongPhrases = listOf(
                "places to visit", "things to do", "travel guide", "city guide",
                "day trip", "road trip", "travel itinerary", "best places"
            ),
            keywords = listOf(
                "travel", "itinerary", "flight", "flights", "airport", "visa", "beach",
                "mountain", "mountains", "trek", "trekking", "hiking", "waterfall", "temple",
                "fort", "museum", "vacation", "backpacking", "sightseeing", "tourism", "landmark"
            ),
            tagAliases = setOf("travel", "places", "trip", "itinerary", "destination")
        ),
        CategoryRule(
            category = SmartCategory.SHOPPING,
            strongDomains = listOf(
                "amazon.", "flipkart.", "myntra.", "ajio.", "etsy.", "ebay.",
                "nykaa.", "meesho.", "target.", "walmart.", "uniqlo.", "zara.", "hm.com", "ikea."
            ),
            strongPhrases = listOf(
                "add to cart", "free shipping", "eau de parfum", "eau de toilette"
            ),
            keywords = listOf(
                "sneaker", "sneakers", "jacket", "shirt", "tshirt", "dress", "jeans", "hoodie",
                "perfume", "fragrance", "parfum", "cologne", "skincare", "serum", "moisturizer",
                "headphone", "headphones", "earbuds", "keyboard", "laptop", "wishlist", "scent", "apparel"
            ),
            tagAliases = setOf("shopping", "clothes", "items", "perfume", "perfumes", "scent", "fashion", "gear")
        ),
        CategoryRule(
            category = SmartCategory.TECH,
            strongDomains = listOf(
                "github.", "gitlab.", "stackoverflow.", "developer.android.", "kotlinlang.",
                "huggingface.", "arxiv.", "openai.", "anthropic.", "npmjs.", "pypi.",
                "news.ycombinator.", "dev.to", "hashnode.", "figma.", "docs.python.", "react.dev"
            ),
            strongPhrases = listOf(
                "open source", "pull request", "machine learning", "deep learning",
                "jetpack compose", "android studio", "command line", "video editing"
            ),
            keywords = listOf(
                "kotlin", "android", "jetpack", "python", "javascript", "typescript",
                "react", "flutter", "golang", "rust", "docker", "kubernetes", "linux",
                "sdk", "github", "coding", "programming", "software", "developer",
                "llm", "chatgpt", "gemini", "claude", "framework", "database", "algorithm", "devops"
            ),
            tagAliases = setOf("tech", "dev", "code", "coding", "programming", "ai", "software", "aivideoediting", "aifilmmaking")
        ),
        CategoryRule(
            category = SmartCategory.BOOKS,
            strongDomains = listOf("goodreads.", "storygraph.", "openlibrary.", "audible."),
            strongPhrases = listOf("reading list", "book club", "new york times bestseller"),
            keywords = listOf(
                "book", "books", "novel", "author", "isbn", "paperback", "hardcover",
                "kindle", "ebook", "biography", "fiction", "audiobook", "memoir"
            ),
            tagAliases = setOf("book", "books", "reading", "novel")
        ),
        CategoryRule(
            category = SmartCategory.VIDEOS,
            strongDomains = listOf(
                "youtube.", "youtu.be", "vimeo.", "twitch.", "netflix.", "primevideo.", "hotstar."
            ),
            strongPhrases = listOf("full movie", "official trailer", "watch online"),
            keywords = listOf("trailer", "episode", "documentary", "podcast", "vlog", "livestream"),
            tagAliases = setOf("video", "videos", "youtube", "podcast", "movie")
        ),
        CategoryRule(
            category = SmartCategory.ARTICLES,
            strongDomains = listOf(
                "medium.", "substack.", "wikipedia.", "theverge.", "techcrunch.",
                "nytimes.", "bbc.", "theguardian.", "wired.", "arstechnica.", "reuters.", "bloomberg."
            ),
            strongPhrases = listOf("deep dive", "case study"),
            keywords = listOf("essay", "newsletter", "journal", "editorial"),
            tagAliases = setOf("article", "articles", "reading", "essay", "newsletter")
        )
    )

    private val socialDomains = listOf(
        "instagram.", "x.com", "twitter.", "reddit.", "threads.net",
        "facebook.", "fb.watch", "linkedin.", "pinterest.", "pin.it", "snapchat.", "tiktok."
    )

    const val CUSTOM_PREFIX = "CUSTOM:"

    fun customKey(name: String): String = "$CUSTOM_PREFIX${name.trim()}"

    fun isCustomKey(raw: String?): Boolean =
        !raw.isNullOrBlank() && raw.startsWith(CUSTOM_PREFIX) && raw.removePrefix(CUSTOM_PREFIX).isNotBlank()

    fun customLabel(raw: String): String = raw.removePrefix(CUSTOM_PREFIX).trim()

    /**
     * Parses a persisted manual category string (built-in SmartCategory name OR CUSTOM:<name>).
     */
    fun parseManualOption(raw: String?): CategoryOption? {
        if (raw.isNullOrBlank()) return null
        if (isCustomKey(raw)) {
            return CategoryOption(key = raw, label = customLabel(raw), builtIn = null, isCustom = true)
        }
        return runCatching { SmartCategory.valueOf(raw) }
            .getOrNull()
            ?.takeIf { it != SmartCategory.ALL }
            ?.let { CategoryOption(key = it.name, label = it.label, builtIn = it, isCustom = false) }
    }

    /**
     * Returns all selectable categories (built-ins + user-created custom categories).
     */
    fun allOptions(customCategories: List<String>): List<CategoryOption> {
        val builtIns = SmartCategory.entries
            .filter { it != SmartCategory.ALL }
            .map { CategoryOption(key = it.name, label = it.label, builtIn = it, isCustom = false) }
        val builtInLabels = builtIns.map { it.label.lowercase(Locale.ROOT) }.toSet()
        val customs = customCategories
            .map { it.trim() }
            .filter { it.isNotEmpty() && it.lowercase(Locale.ROOT) !in builtInLabels }
            .distinctBy { it.lowercase(Locale.ROOT) }
            .map { CategoryOption(key = customKey(it), label = it, builtIn = null, isCustom = true) }
        return builtIns + customs
    }

    /**
     * Parses a persisted manual category string if it matches a built-in SmartCategory.
     */
    fun parseManualOverride(raw: String?): SmartCategory? = parseManualOption(raw)?.builtIn

    /**
     * Returns the effective CategoryOption (manual user override if set, otherwise auto-detected).
     */
    fun resolveCategory(item: BookmarkWithRelations): CategoryOption {
        parseManualOption(item.bookmark.manualCategory)?.let { return it }
        val auto = autoCategorize(item)
        return CategoryOption(key = auto.name, label = auto.label, builtIn = auto, isCustom = false)
    }

    /**
     * Returns the effective built-in category (manual override if built-in, otherwise auto-detected).
     */
    fun categorize(item: BookmarkWithRelations): SmartCategory {
        parseManualOverride(item.bookmark.manualCategory)?.let { return it }
        return autoCategorize(item)
    }

    /**
     * Runs the rule engine ignoring any manual override (used for displaying "Auto" suggestion).
     */
    fun autoCategorize(item: BookmarkWithRelations): SmartCategory {
        val bm = item.bookmark
        val domain = bm.domain.lowercase(Locale.ROOT)
        // Strip query params & fragments to prevent ?utm_source / ?kgmid / search noise
        val urlPath = bm.url.lowercase(Locale.ROOT).substringBefore('?').substringBefore('#')
        val title = bm.title.lowercase(Locale.ROOT)
        val desc = bm.description.lowercase(Locale.ROOT)
        val note = bm.note.lowercase(Locale.ROOT)
        val tagSet = item.tags.map { it.name.lowercase(Locale.ROOT).removePrefix("#").trim() }.toSet()

        val isSocialPlatform = socialDomains.any { domain.contains(it) }
        val isGooglePlace = (domain.contains("google.") && (bm.url.contains("kgmid=", ignoreCase = true) || urlPath.contains("/maps"))) ||
            (bm.rating != null && bm.description.isNotBlank())

        var bestCategory = SmartCategory.OTHER
        var bestScore = 0

        for (rule in contentRules) {
            var score = 0

            // 1. Authoritative domain match (instant win over casual keywords)
            if (rule.strongDomains.any { domain.contains(it) }) {
                score += 8
            }

            // 2. Exact user/scraper tags (deduplicated: count each matching tag once)
            val matchedTags = rule.tagAliases.count { it in tagSet }
            if (matchedTags > 0) {
                score += (matchedTags * 4).coerceAtMost(8)
            }

            // 3. Google Places rating + subtitle cue (e.g. "4.1(4.5K)·4-star hotel")
            if (isGooglePlace) {
                when (rule.category) {
                    SmartCategory.HOTELS -> if (containsWhole(desc, "hotel") || containsWhole(desc, "resort") || containsWhole(desc, "hostel") || containsWhole(desc, "inn")) score += 6
                    SmartCategory.CAFES -> if (containsWhole(desc, "cafe") || containsWhole(desc, "café") || desc.contains("coffee shop") || containsWhole(desc, "bakery")) score += 6
                    SmartCategory.RESTAURANTS -> if (containsWhole(desc, "restaurant") || containsWhole(desc, "diner") || containsWhole(desc, "bistro") || containsWhole(desc, "pizzeria") || containsWhole(desc, "bar")) score += 6
                    else -> Unit
                }
            }

            // 4. Strong phrases (counted once per unique phrase at best-field weight)
            val matchedPhrases = mutableSetOf<String>()
            for (phrase in rule.strongPhrases) {
                val fieldScore = when {
                    title.contains(phrase) -> 5
                    note.contains(phrase) -> 4
                    desc.contains(phrase) -> 4
                    urlPath.contains(phrase.replace(' ', '-')) -> 3
                    else -> 0
                }
                if (fieldScore > 0 && matchedPhrases.add(phrase)) {
                    score += fieldScore
                }
            }

            // 5. Distinct whole-word keywords (each keyword counts ONCE at its highest-weight field,
            // capped at 3 keywords to prevent verbose descriptions from drowning out primary intent)
            var keywordScore = 0
            var keywordHits = 0
            for (kw in rule.keywords) {
                if (keywordHits >= 3) break
                val fieldScore = when {
                    containsWhole(title, kw) -> 4
                    containsWhole(note, kw) -> 3
                    containsWhole(desc, kw) -> 2
                    containsWhole(urlPath, kw) -> 1
                    else -> 0
                }
                if (fieldScore > 0) {
                    keywordScore += fieldScore
                    keywordHits++
                }
            }
            score += keywordScore

            // Require clear multi-signal intent before overriding a social platform's native bucket
            val hasStrongDomain = rule.strongDomains.any { domain.contains(it) }
            val threshold = if (isSocialPlatform && !hasStrongDomain) 6 else rule.threshold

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

    private fun containsWhole(haystack: String, word: String): Boolean {
        if (haystack.isEmpty() || word.isEmpty()) return false
        var start = haystack.indexOf(word)
        while (start >= 0) {
            val beforeOk = start == 0 || !haystack[start - 1].isLetterOrDigit()
            val end = start + word.length
            val afterOk = end >= haystack.length || !haystack[end].isLetterOrDigit()
            if (beforeOk && afterOk) return true
            start = haystack.indexOf(word, start + 1)
        }
        return false
    }
}
