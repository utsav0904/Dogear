package com.dogear.app.data.local

import com.dogear.app.data.local.entity.BookmarkCollectionCrossRef
import com.dogear.app.data.local.entity.BookmarkEntity
import com.dogear.app.data.local.entity.BookmarkTagCrossRef
import com.dogear.app.data.local.entity.CollectionEntity
import com.dogear.app.data.local.entity.TagEntity

/**
 * Rich initial sample data modeled closely after the reference screenshots:
 * travel (with nested sub-collection), places, perfumes, books, clothes, others, items
 * plus varied aspect-ratio bookmarks (landscape, square, portrait, collage hotels/places).
 */
object SeedData {
    suspend fun populate(database: DogearDatabase) {
        val now = System.currentTimeMillis()
        val hour = 3_600_000L
        val day = 24 * hour

        val collectionDao = database.collectionDao()
        val tagDao = database.tagDao()
        val bookmarkDao = database.bookmarkDao()

        val travelId = collectionDao.insert(
            CollectionEntity(name = "travel", sortOrder = 1, createdAt = now - 7 * day, updatedAt = now - 1 * hour)
        )
        val placesId = collectionDao.insert(
            CollectionEntity(name = "places", sortOrder = 2, createdAt = now - 6 * day, updatedAt = now - 2 * hour)
        )
        val perfumesId = collectionDao.insert(
            CollectionEntity(name = "perfumes", sortOrder = 3, createdAt = now - 5 * day, updatedAt = now - 5 * hour)
        )
        val booksId = collectionDao.insert(
            CollectionEntity(name = "books", sortOrder = 4, createdAt = now - 5 * day, updatedAt = now - 10 * hour)
        )
        val clothesId = collectionDao.insert(
            CollectionEntity(name = "clothes", sortOrder = 5, createdAt = now - 4 * day, updatedAt = now - 12 * hour)
        )
        val othersId = collectionDao.insert(
            CollectionEntity(name = "others", sortOrder = 6, createdAt = now - 3 * day, updatedAt = now - 1 * day)
        )
        val itemsId = collectionDao.insert(
            CollectionEntity(name = "items", sortOrder = 7, createdAt = now - 2 * day, updatedAt = now - 2 * day)
        )
        // Nested sub-collection under travel to demonstrate breadcrumb navigation
        val italyId = collectionDao.insert(
            CollectionEntity(
                name = "italy",
                parentId = travelId,
                sortOrder = 1,
                createdAt = now - 3 * day,
                updatedAt = now - 3 * hour
            )
        )

        val tagHotel = tagDao.insert(TagEntity(name = "hotel", colorHex = 0xFF8FA86B))
        val tagInspo = tagDao.insert(TagEntity(name = "inspo", colorHex = 0xFF6B998F))
        val tagRead = tagDao.insert(TagEntity(name = "to-read", colorHex = 0xFFB89B5E))
        val tagRecipe = tagDao.insert(TagEntity(name = "recipe", colorHex = 0xFFA67B65))
        val tagShop = tagDao.insert(TagEntity(name = "wishlist", colorHex = 0xFF8A7BA8))
        val tagDesign = tagDao.insert(TagEntity(name = "design", colorHex = 0xFF6F8F54))
        val tagScent = tagDao.insert(TagEntity(name = "scent", colorHex = 0xFFB08D6E))

        data class SeedBookmark(
            val entity: BookmarkEntity,
            val collections: List<Long>,
            val tags: List<Long>
        )

        val items = listOf(
            SeedBookmark(
                entity = BookmarkEntity(
                    url = "https://www.boutiquehotels.com/olive-and-sun-puglia",
                    domain = "boutiquehotels.com",
                    title = "The Olive & Sun",
                    description = "Mid-century courtyard pool retreat framed by ancient olive groves in Puglia, southern Italy. Calm terracotta terraces and morning espresso under fig trees.",
                    note = "Check availability for late September.",
                    imageUrl = "https://images.unsplash.com/photo-1582719508461-905c673771fd?w=900&q=80",
                    imageUrls = listOf(
                        "https://images.unsplash.com/photo-1582719508461-905c673771fd?w=900&q=80",
                        "https://images.unsplash.com/photo-1566073771259-6a8506099945?w=900&q=80",
                        "https://images.unsplash.com/photo-1520250497591-112f2f40a3f4?w=900&q=80"
                    ),
                    faviconUrl = "https://www.google.com/s2/favicons?domain=boutiquehotels.com&sz=64",
                    rating = 4.8f,
                    reviewCount = 248,
                    aspectRatio = 1.25f,
                    isPinned = true,
                    createdAt = now - 2 * hour
                ),
                collections = listOf(travelId, placesId, italyId),
                tags = listOf(tagHotel, tagInspo)
            ),
            SeedBookmark(
                entity = BookmarkEntity(
                    url = "https://cafelife.org/daily-brew-corner",
                    domain = "cafelife.org",
                    title = "Daily Brew Corner",
                    description = "Quiet wooden window nook for reading and slow pour-over mornings. Best visited before 9 AM when sunlight hits the oak tables.",
                    imageUrl = "https://images.unsplash.com/photo-1495474472287-4d71bcdd2085?w=900&q=80",
                    faviconUrl = "https://www.google.com/s2/favicons?domain=cafelife.org&sz=64",
                    rating = 4.6f,
                    reviewCount = 94,
                    aspectRatio = 0.88f,
                    createdAt = now - 4 * hour
                ),
                collections = listOf(placesId),
                tags = listOf(tagInspo)
            ),
            SeedBookmark(
                entity = BookmarkEntity(
                    url = "https://www.google.com/travel/hotels/heritage-palace-hotel",
                    domain = "google.com",
                    title = "Heritage Palace Hotel",
                    description = "Restored sandstone palace courtyard with arched colonnades, serene turquoise pool, and hand-carved suites blending heritage craft with modern comfort.",
                    note = "Ask for an upper courtyard suite with balcony.",
                    imageUrl = "https://images.unsplash.com/photo-1542314831-068cd1dbfeeb?w=900&q=80",
                    imageUrls = listOf(
                        "https://images.unsplash.com/photo-1542314831-068cd1dbfeeb?w=900&q=80",
                        "https://images.unsplash.com/photo-1590490360182-c33d57733427?w=900&q=80",
                        "https://images.unsplash.com/photo-1618773928121-c32242e63f39?w=900&q=80",
                        "https://images.unsplash.com/photo-1571896349842-33c89424de2d?w=900&q=80"
                    ),
                    faviconUrl = "https://www.google.com/s2/favicons?domain=google.com&sz=64",
                    rating = 4.1f,
                    reviewCount = 1280,
                    aspectRatio = 1.32f,
                    createdAt = now - 6 * hour
                ),
                collections = listOf(travelId, placesId),
                tags = listOf(tagHotel)
            ),
            SeedBookmark(
                entity = BookmarkEntity(
                    url = "https://archdigest.io/ancient-portals",
                    domain = "archdigest.io",
                    title = "Ancient Portals",
                    description = "Preserved Romanesque sandstone arches draped in wild ivy leading into hushed medieval cloisters across Tuscany and Umbria.",
                    imageUrl = "https://images.unsplash.com/photo-1523906834658-6e24ef2386f9?w=900&q=80",
                    faviconUrl = "https://www.google.com/s2/favicons?domain=archdigest.io&sz=64",
                    aspectRatio = 0.78f,
                    createdAt = now - 9 * hour
                ),
                collections = listOf(placesId, italyId),
                tags = listOf(tagDesign, tagInspo)
            ),
            SeedBookmark(
                entity = BookmarkEntity(
                    url = "https://bakingnotes.com/salted-dark-fudge-cake",
                    domain = "bakingnotes.com",
                    title = "Salted Dark Fudge",
                    description = "Decadent 70% cacao layered cake recipe finished with flaky Maldon sea salt and velvety espresso ganache.",
                    imageUrl = "https://images.unsplash.com/photo-1578985545062-69928b1d9587?w=900&q=80",
                    faviconUrl = "https://www.google.com/s2/favicons?domain=bakingnotes.com&sz=64",
                    rating = 4.9f,
                    reviewCount = 312,
                    aspectRatio = 1.05f,
                    createdAt = now - 14 * hour
                ),
                collections = listOf(othersId),
                tags = listOf(tagRecipe)
            ),
            SeedBookmark(
                entity = BookmarkEntity(
                    url = "https://scentjournal.co/vetiver-and-cedar",
                    domain = "scentjournal.co",
                    title = "Vetiver & Smoked Cedar",
                    description = "Dry grassy Haitian vetiver layered over damp mossy cedarwood and bitter bergamot peel. Ideal autumn daily wear.",
                    imageUrl = "https://images.unsplash.com/photo-1541643600914-78b084683601?w=900&q=80",
                    faviconUrl = "https://www.google.com/s2/favicons?domain=scentjournal.co&sz=64",
                    rating = 4.7f,
                    reviewCount = 58,
                    aspectRatio = 0.85f,
                    createdAt = now - 1 * day
                ),
                collections = listOf(perfumesId),
                tags = listOf(tagScent, tagShop)
            ),
            SeedBookmark(
                entity = BookmarkEntity(
                    url = "https://parfumnotes.com/amber-fig-extrait",
                    domain = "parfumnotes.com",
                    title = "Amber Fig Extrait",
                    description = "Crisp green fig leaf mellowed by warm tonka bean and pale sandalwood. Long-lasting skin scent with subtle projection.",
                    imageUrl = "https://images.unsplash.com/photo-1594035910387-fea47794261f?w=900&q=80",
                    faviconUrl = "https://www.google.com/s2/favicons?domain=parfumnotes.com&sz=64",
                    rating = 4.5f,
                    aspectRatio = 1.15f,
                    createdAt = now - 2 * day
                ),
                collections = listOf(perfumesId),
                tags = listOf(tagScent)
            ),
            SeedBookmark(
                entity = BookmarkEntity(
                    url = "https://minimalwardrobe.com/linen-overshirt",
                    domain = "minimalwardrobe.com",
                    title = "Heavy Linen Overshirt",
                    description = "Boxy olive-drab chore jacket woven from 260gsm Belgian flax linen with corozo nut buttons and French seams.",
                    imageUrl = "https://images.unsplash.com/photo-1591047139829-d91aecb6caea?w=900&q=80",
                    faviconUrl = "https://www.google.com/s2/favicons?domain=minimalwardrobe.com&sz=64",
                    aspectRatio = 0.76f,
                    createdAt = now - 2 * day - 4 * hour
                ),
                collections = listOf(clothesId),
                tags = listOf(tagShop)
            ),
            SeedBookmark(
                entity = BookmarkEntity(
                    url = "https://nordicthreads.io/merino-knit-stack",
                    domain = "nordicthreads.io",
                    title = "Merino Ribbed Knits",
                    description = "Undyed oatmeal and forest moss knitwear crafted from traceable extra-fine merino wool.",
                    imageUrl = "https://images.unsplash.com/photo-1489987707025-afc232f7ea0f?w=900&q=80",
                    faviconUrl = "https://www.google.com/s2/favicons?domain=nordicthreads.io&sz=64",
                    aspectRatio = 1.28f,
                    createdAt = now - 3 * day
                ),
                collections = listOf(clothesId),
                tags = listOf(tagShop, tagInspo)
            ),
            SeedBookmark(
                entity = BookmarkEntity(
                    url = "https://bookshop.org/the-nature-of-order",
                    domain = "bookshop.org",
                    title = "The Timeless Way",
                    description = "Essays on living architecture, quiet rooms, and how human spaces earn warmth over decades of use.",
                    imageUrl = "https://images.unsplash.com/photo-1544716278-ca5e3f4abd8c?w=900&q=80",
                    faviconUrl = "https://www.google.com/s2/favicons?domain=bookshop.org&sz=64",
                    rating = 4.9f,
                    reviewCount = 415,
                    aspectRatio = 0.92f,
                    createdAt = now - 3 * day - 6 * hour
                ),
                collections = listOf(booksId),
                tags = listOf(tagRead, tagDesign)
            ),
            SeedBookmark(
                entity = BookmarkEntity(
                    url = "https://readinglist.dev/small-press-editions",
                    domain = "readinglist.dev",
                    title = "Small Press Editions",
                    description = "Curated index of independent typography monographs and Japanese photography books worth collecting.",
                    imageUrl = "https://images.unsplash.com/photo-1512820790803-83ca734da794?w=900&q=80",
                    faviconUrl = "https://www.google.com/s2/favicons?domain=readinglist.dev&sz=64",
                    aspectRatio = 1.3f,
                    createdAt = now - 4 * day
                ),
                collections = listOf(booksId),
                tags = listOf(tagRead)
            ),
            SeedBookmark(
                entity = BookmarkEntity(
                    url = "https://everydaycarry.org/matte-field-kit",
                    domain = "everydaycarry.org",
                    title = "Matte Black Field Kit",
                    description = "Compact anodized aluminum pen, titanium pocket knife, and weatherproof memo notebook for travel days.",
                    imageUrl = "https://images.unsplash.com/photo-1523275335684-37898b6baf30?w=900&q=80",
                    faviconUrl = "https://www.google.com/s2/favicons?domain=everydaycarry.org&sz=64",
                    aspectRatio = 1.0f,
                    createdAt = now - 4 * day - 5 * hour
                ),
                collections = listOf(itemsId),
                tags = listOf(tagShop, tagDesign)
            ),
            SeedBookmark(
                entity = BookmarkEntity(
                    url = "https://crafttools.co/walnut-desk-tray",
                    domain = "crafttools.co",
                    title = "Walnut Valet Tray",
                    description = "CNC-milled American black walnut catchall tray finished in hand-rubbed matte tung oil.",
                    imageUrl = "https://images.unsplash.com/photo-1505740420928-5e560c06d30e?w=900&q=80",
                    faviconUrl = "https://www.google.com/s2/favicons?domain=crafttools.co&sz=64",
                    aspectRatio = 1.22f,
                    createdAt = now - 5 * day
                ),
                collections = listOf(itemsId),
                tags = listOf(tagDesign)
            ),
            SeedBookmark(
                entity = BookmarkEntity(
                    url = "https://coastalnotes.com/amalfi-sunrise-guide",
                    domain = "coastalnotes.com",
                    title = "Amalfi Coast Walk",
                    description = "Trail map and cliffside lemon grove stops along the Path of the Gods from Bomerano down to Positano.",
                    imageUrl = "https://images.unsplash.com/photo-1533105079780-92b9be482077?w=900&q=80",
                    faviconUrl = "https://www.google.com/s2/favicons?domain=coastalnotes.com&sz=64",
                    rating = 4.7f,
                    aspectRatio = 0.8f,
                    createdAt = now - 6 * day
                ),
                collections = listOf(travelId, italyId),
                tags = listOf(tagInspo)
            )
        )

        items.forEach { seed ->
            val id = bookmarkDao.insert(seed.entity)
            seed.collections.forEach { colId ->
                bookmarkDao.insertCollectionCrossRef(BookmarkCollectionCrossRef(id, colId))
            }
            seed.tags.forEach { tagId ->
                bookmarkDao.insertTagCrossRef(BookmarkTagCrossRef(id, tagId))
            }
        }
    }
}
