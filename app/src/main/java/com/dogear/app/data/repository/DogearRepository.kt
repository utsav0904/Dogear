package com.dogear.app.data.repository

import androidx.room.withTransaction
import com.dogear.app.data.local.DogearDatabase
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.shareIn
import com.dogear.app.data.local.dao.BookmarkDao
import com.dogear.app.data.local.dao.CollectionDao
import com.dogear.app.data.local.dao.TagDao
import com.dogear.app.data.local.entity.BookmarkCollectionCrossRef
import com.dogear.app.data.local.entity.BookmarkEntity
import com.dogear.app.data.local.entity.BookmarkTagCrossRef
import com.dogear.app.data.local.entity.BookmarkWithRelations
import com.dogear.app.data.local.entity.CollectionEntity
import com.dogear.app.data.local.entity.TagEntity
import com.dogear.app.data.model.AppSettings
import com.dogear.app.data.model.BackupBookmark
import com.dogear.app.data.model.BackupCollection
import com.dogear.app.data.model.BackupPayload
import com.dogear.app.data.model.BackupTag
import com.dogear.app.data.model.CollectionWithPreview
import com.dogear.app.data.model.RestoreSummary
import com.dogear.app.data.model.primaryImage
import com.dogear.app.data.model.toBackupSettings
import com.dogear.app.data.remote.MetadataScraper
import com.dogear.app.util.HtmlBookmarkCodec
import com.dogear.app.util.UrlUtils
import com.dogear.app.worker.BookmarkWorkScheduler
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class DogearRepository @Inject constructor(
    private val database: DogearDatabase,
    private val bookmarkDao: BookmarkDao,
    private val collectionDao: CollectionDao,
    private val tagDao: TagDao,
    private val metadataScraper: MetadataScraper,
    private val workScheduler: BookmarkWorkScheduler,
    private val json: Json
) {
    // All tabs share one Room observer. Drop retained library data when the UI stops.
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
    private val sharing = SharingStarted.WhileSubscribed(5_000, replayExpirationMillis = 0)
    private val bookmarksFlow = bookmarkDao.observeAllWithRelations()
        .distinctUntilChanged()
        .shareIn(scope, sharing, replay = 1)

    fun observeAllBookmarks(): Flow<List<BookmarkWithRelations>> = bookmarksFlow
    fun observeBookmarkCount() = bookmarkDao.observeCount().distinctUntilChanged()
    fun observeCollectionCount() = collectionDao.observeCount().distinctUntilChanged()

    fun observeBookmark(id: Long): Flow<BookmarkWithRelations?> =
        bookmarkDao.observeByIdWithRelations(id)

    fun observeAllCollections(): Flow<List<CollectionEntity>> =
        collectionDao.observeAll()

    fun observeAllTags(): Flow<List<TagEntity>> =
        tagDao.observeAll()

    private val previews = combine(collectionDao.observeAll(), bookmarksFlow) { collections, bookmarks ->
        val children = collections.groupingBy { it.parentId }.eachCount()
        val counts = mutableMapOf<Long, Int>()
        val images = mutableMapOf<Long, MutableSet<String>>()
        for (item in bookmarks) {
            val image = item.bookmark.primaryImage()
            for (folder in item.collections) {
                counts[folder.id] = counts.getOrDefault(folder.id, 0) + 1
                if (image != null) {
                    val urls = images.getOrPut(folder.id) { linkedSetOf() }
                    if (urls.size < 3) urls.add(image)
                }
            }
        }
        collections.map { folder ->
            CollectionWithPreview(
                collection = folder,
                itemCount = counts[folder.id] ?: 0,
                subCollectionCount = children[folder.id] ?: 0,
                previewImages = images[folder.id].orEmpty().toList()
            )
        }
    }.distinctUntilChanged().shareIn(scope, sharing, replay = 1)

    fun observeCollectionsWithPreviews(): Flow<List<CollectionWithPreview>> = previews

    fun observeBookmarksInCollection(collectionId: Long): Flow<List<BookmarkWithRelations>> =
        bookmarkDao.observeByCollectionId(collectionId)

    suspend fun getBookmarkById(id: Long): BookmarkWithRelations? =
        bookmarkDao.getByIdWithRelations(id)

    suspend fun scrapeMetadata(url: String, hintTitle: String? = null) =
        metadataScraper.scrape(url, hintTitle)

    suspend fun refreshBookmarkMetadata(id: Long): Boolean {
        val existing = bookmarkDao.getByIdWithRelations(id) ?: return false
        val bm = existing.bookmark
        val fresh = metadataScraper.scrape(bm.url, hintTitle = bm.title)
        val hasNewImage = fresh.imageUrls.isNotEmpty()
        val badTitles = setOf("google search", "search results", "web results", "search", "google maps", "google")
        val hasBetterTitle = fresh.title.isNotBlank() &&
            fresh.title.trim().lowercase() !in badTitles &&
            !fresh.title.equals(fresh.domain, ignoreCase = true)
        bookmarkDao.update(
            bm.copy(
                domain = fresh.domain.ifBlank { bm.domain },
                title = if (hasBetterTitle) fresh.title else bm.title,
                description = fresh.description.ifBlank { bm.description },
                imageUrl = if (hasNewImage) fresh.imageUrl else bm.imageUrl,
                imageUrls = if (hasNewImage) fresh.imageUrls else bm.imageUrls,
                faviconUrl = fresh.faviconUrl ?: bm.faviconUrl,
                rating = fresh.rating ?: bm.rating,
                reviewCount = fresh.reviewCount ?: bm.reviewCount,
                aspectRatio = if (hasNewImage) fresh.suggestedAspectRatio else bm.aspectRatio,
                updatedAt = System.currentTimeMillis()
            )
        )
        return hasNewImage || hasBetterTitle
    }

    suspend fun saveBookmark(
        bookmark: BookmarkEntity,
        collectionIds: List<Long>,
        tagIds: List<Long>
    ): Long {
        val now = System.currentTimeMillis()
        val toSave = bookmark.copy(
            url = UrlUtils.normalizeUrl(bookmark.url),
            domain = bookmark.domain.ifBlank { UrlUtils.extractDomain(bookmark.url) },
            title = bookmark.title.ifBlank { UrlUtils.extractDomain(bookmark.url) },
            updatedAt = now
        )
        val id = database.withTransaction {
            val id = bookmarkDao.insert(toSave)

            bookmarkDao.clearCollectionsForBookmark(id)
            collectionIds.distinct().forEach { colId ->
                bookmarkDao.insertCollectionCrossRef(BookmarkCollectionCrossRef(id, colId))
            }
            if (collectionIds.isNotEmpty()) {
                collectionDao.touchCollections(collectionIds.distinct(), now)
            }

            bookmarkDao.clearTagsForBookmark(id)
            tagIds.distinct().forEach { tagId ->
                bookmarkDao.insertTagCrossRef(BookmarkTagCrossRef(id, tagId))
            }
            id
        }

        if (toSave.reminderAt != null && toSave.reminderAt > now) {
            workScheduler.scheduleReminder(id, toSave.title, toSave.domain, toSave.reminderAt)
        } else {
            workScheduler.cancelReminder(id)
        }

        if (toSave.expiresAt != null && toSave.expiresAt > now) {
            workScheduler.scheduleExpiration(id, toSave.title, toSave.expiresAt)
        } else {
            workScheduler.cancelExpiration(id)
        }

        return id
    }

    suspend fun updateBookmarkDetails(
        id: Long,
        title: String,
        url: String,
        description: String
    ) {
        val existing = bookmarkDao.getById(id) ?: return
        val normalized = UrlUtils.normalizeUrl(url)
        bookmarkDao.update(
            existing.copy(
                title = title.trim().ifBlank { UrlUtils.extractDomain(normalized) },
                url = normalized,
                domain = UrlUtils.extractDomain(normalized),
                description = description.trim(),
                updatedAt = System.currentTimeMillis()
            )
        )
    }

    suspend fun deleteBookmark(id: Long) {
        workScheduler.cancelReminder(id)
        workScheduler.cancelExpiration(id)
        bookmarkDao.deleteById(id)
    }

    suspend fun deleteBookmarks(ids: Collection<Long>) {
        ids.distinct().forEach { id ->
            workScheduler.cancelReminder(id)
            workScheduler.cancelExpiration(id)
        }
        database.withTransaction {
            ids.distinct().forEach { bookmarkDao.deleteById(it) }
        }
    }

    suspend fun setPinned(id: Long, isPinned: Boolean) {
        bookmarkDao.setPinned(id, isPinned)
    }

    suspend fun setPinnedBatch(ids: Collection<Long>, isPinned: Boolean): Unit = database.withTransaction {
        val now = System.currentTimeMillis()
        ids.distinct().forEach { id ->
            bookmarkDao.setPinned(id, isPinned, now)
        }
    }

    suspend fun updateNote(id: Long, note: String) {
        bookmarkDao.updateNote(id, note.trim())
    }

    suspend fun updateReminder(id: Long, reminderAt: Long?) {
        val bookmark = bookmarkDao.getById(id) ?: return
        bookmarkDao.updateReminder(id, reminderAt)
        if (reminderAt != null && reminderAt > System.currentTimeMillis()) {
            workScheduler.scheduleReminder(id, bookmark.title, bookmark.domain, reminderAt)
        } else {
            workScheduler.cancelReminder(id)
        }
    }

    suspend fun updateExpiration(id: Long, expiresAt: Long?) {
        val bookmark = bookmarkDao.getById(id) ?: return
        bookmarkDao.updateExpiration(id, expiresAt)
        if (expiresAt != null && expiresAt > System.currentTimeMillis()) {
            workScheduler.scheduleExpiration(id, bookmark.title, expiresAt)
        } else {
            workScheduler.cancelExpiration(id)
        }
    }

    suspend fun updateDominantColor(id: Long, colorArgb: Int) {
        bookmarkDao.updateDominantColor(id, colorArgb)
    }

    suspend fun updateManualCategory(id: Long, category: String?) {
        bookmarkDao.updateManualCategory(id, category)
    }

    suspend fun clearManualCategory(categoryKey: String) {
        bookmarkDao.clearManualCategory(categoryKey)
    }

    suspend fun setBookmarkCollections(bookmarkId: Long, collectionIds: List<Long>): Unit = database.withTransaction {
        bookmarkDao.clearCollectionsForBookmark(bookmarkId)
        val distinct = collectionIds.distinct()
        distinct.forEach { colId ->
            bookmarkDao.insertCollectionCrossRef(BookmarkCollectionCrossRef(bookmarkId, colId))
        }
        if (distinct.isNotEmpty()) {
            collectionDao.touchCollections(distinct)
        }
    }

    suspend fun moveBookmarksToCollections(bookmarkIds: Collection<Long>, collectionIds: Collection<Long>): Unit = database.withTransaction {
        val distinctBookmarks = bookmarkIds.distinct()
        val distinctCols = collectionIds.distinct()
        val now = System.currentTimeMillis()
        distinctBookmarks.forEach { bookmarkId ->
            bookmarkDao.clearCollectionsForBookmark(bookmarkId)
            distinctCols.forEach { colId ->
                bookmarkDao.insertCollectionCrossRef(BookmarkCollectionCrossRef(bookmarkId, colId))
            }
        }
        if (distinctCols.isNotEmpty()) {
            collectionDao.touchCollections(distinctCols, now)
        }
    }

    suspend fun setBookmarkTags(bookmarkId: Long, tagIds: List<Long>): Unit = database.withTransaction {
        bookmarkDao.clearTagsForBookmark(bookmarkId)
        tagIds.distinct().forEach { tagId ->
            bookmarkDao.insertTagCrossRef(BookmarkTagCrossRef(bookmarkId, tagId))
        }
    }

    suspend fun purgeExpiredBookmarks(): Int =
        bookmarkDao.deleteExpired(System.currentTimeMillis())

    // Collections CRUD
    suspend fun createCollection(name: String, parentId: Long? = null): Long {
        val clean = name.trim()
        if (clean.isEmpty()) return -1L
        val now = System.currentTimeMillis()
        return collectionDao.insert(
            CollectionEntity(
                name = clean,
                parentId = parentId,
                createdAt = now,
                updatedAt = now
            )
        )
    }

    suspend fun renameCollection(id: Long, newName: String, newParentId: Long? = null, updateParent: Boolean = false) {
        val existing = collectionDao.getById(id) ?: return
        val safeParentId = if (updateParent) {
            if (newParentId == id || (newParentId != null && isDescendant(id, newParentId))) {
                existing.parentId
            } else {
                newParentId
            }
        } else {
            existing.parentId
        }
        collectionDao.update(
            existing.copy(
                name = newName.trim().ifEmpty { existing.name },
                parentId = safeParentId,
                updatedAt = System.currentTimeMillis()
            )
        )
    }

    private suspend fun isDescendant(ancestorId: Long, candidateId: Long): Boolean {
        var current: Long? = candidateId
        val visited = mutableSetOf<Long>()
        while (current != null && visited.add(current)) {
            val col = collectionDao.getById(current) ?: return false
            if (col.parentId == ancestorId) return true
            current = col.parentId
        }
        return false
    }

    suspend fun deleteCollection(id: Long) {
        collectionDao.deleteById(id)
    }

    suspend fun getBreadcrumb(collectionId: Long?): List<CollectionEntity> {
        if (collectionId == null) return emptyList()
        val trail = mutableListOf<CollectionEntity>()
        var current: Long? = collectionId
        val visited = mutableSetOf<Long>()
        while (current != null && visited.add(current)) {
            val col = collectionDao.getById(current) ?: break
            trail.add(col)
            current = col.parentId
        }
        return trail.reversed()
    }

    // Tags CRUD
    suspend fun createTag(name: String, colorHex: Long = 0xFF6A8A4B): Long {
        val clean = name.trim().removePrefix("#").lowercase()
        if (clean.isEmpty()) return -1L
        val existing = tagDao.findByName(clean)
        if (existing != null) return existing.id
        return tagDao.insert(TagEntity(name = clean, colorHex = colorHex))
    }

    suspend fun updateTag(id: Long, name: String, colorHex: Long) {
        val existing = tagDao.getById(id) ?: return
        val clean = name.trim().removePrefix("#").lowercase().ifEmpty { existing.name }
        tagDao.update(existing.copy(name = clean, colorHex = colorHex))
    }

    suspend fun deleteTag(id: Long) {
        tagDao.deleteById(id)
    }

    // Full Backup & Restore (JSON: collections, tags, categories, bookmarks, schedules & settings)
    suspend fun exportBackupJson(settings: AppSettings? = null): String {
        val collections = collectionDao.getAll()
        val tags = tagDao.getAll()
        val bookmarks = bookmarkDao.getAllWithRelations()
        val payload = BackupPayload(
            version = 2,
            exportedAt = System.currentTimeMillis(),
            collections = collections.map {
                BackupCollection(it.id, it.name, it.parentId, it.colorAccent, it.sortOrder, it.createdAt, it.updatedAt)
            },
            tags = tags.map { BackupTag(it.id, it.name, it.colorHex, it.createdAt) },
            bookmarks = bookmarks.map { rel ->
                val b = rel.bookmark
                BackupBookmark(
                    id = b.id,
                    url = b.url,
                    domain = b.domain,
                    title = b.title,
                    description = b.description,
                    note = b.note,
                    imageUrl = b.imageUrl,
                    imageUrls = b.imageUrls,
                    faviconUrl = b.faviconUrl,
                    rating = b.rating,
                    reviewCount = b.reviewCount,
                    aspectRatio = b.aspectRatio,
                    dominantColor = b.dominantColor,
                    manualCategory = b.manualCategory,
                    isPinned = b.isPinned,
                    reminderAt = b.reminderAt,
                    expiresAt = b.expiresAt,
                    createdAt = b.createdAt,
                    updatedAt = b.updatedAt,
                    collectionIds = rel.collections.map { it.id },
                    tagIds = rel.tags.map { it.id }
                )
            },
            settings = settings?.toBackupSettings()
        )
        return json.encodeToString(payload)
    }

    suspend fun restoreBackupJson(rawJson: String): Result<RestoreSummary> = runCatching {
        val payload = json.decodeFromString<BackupPayload>(rawJson)
        val colMap = mutableMapOf<Long, Long>()
        // Insert parents before children
        val pendingCols = payload.collections.toMutableList()
        var guard = 0
        while (pendingCols.isNotEmpty() && guard < 100) {
            guard++
            val iterator = pendingCols.iterator()
            var progressed = false
            while (iterator.hasNext()) {
                val c = iterator.next()
                if (c.parentId == null || colMap.containsKey(c.parentId)) {
                    val mappedParent = c.parentId?.let { colMap[it] }
                    val existing = collectionDao.findByName(c.name)
                    val newId = existing?.id ?: collectionDao.insert(
                        CollectionEntity(
                            name = c.name,
                            parentId = mappedParent,
                            colorAccent = c.colorAccent,
                            sortOrder = c.sortOrder,
                            createdAt = c.createdAt.takeIf { it > 0 } ?: System.currentTimeMillis(),
                            updatedAt = c.updatedAt.takeIf { it > 0 } ?: System.currentTimeMillis()
                        )
                    )
                    colMap[c.id] = newId
                    iterator.remove()
                    progressed = true
                }
            }
            if (!progressed) break
        }

        val tagMap = mutableMapOf<Long, Long>()
        payload.tags.forEach { t ->
            val existing = tagDao.findByName(t.name)
            val newId = existing?.id ?: tagDao.insert(
                TagEntity(
                    name = t.name,
                    colorHex = t.colorHex,
                    createdAt = t.createdAt.takeIf { it > 0 } ?: System.currentTimeMillis()
                )
            )
            tagMap[t.id] = newId
        }

        val now = System.currentTimeMillis()
        var restoredCount = 0
        payload.bookmarks.forEach { b ->
            val existing = bookmarkDao.findByUrl(b.url)
            val newId = if (existing != null) {
                if (b.manualCategory != null && existing.manualCategory != b.manualCategory) {
                    bookmarkDao.updateManualCategory(existing.id, b.manualCategory)
                }
                existing.id
            } else {
                val insertedId = bookmarkDao.insert(
                    BookmarkEntity(
                        url = b.url,
                        domain = b.domain,
                        title = b.title,
                        description = b.description,
                        note = b.note,
                        imageUrl = b.imageUrl,
                        imageUrls = b.imageUrls,
                        faviconUrl = b.faviconUrl,
                        rating = b.rating,
                        reviewCount = b.reviewCount,
                        aspectRatio = b.aspectRatio,
                        dominantColor = b.dominantColor,
                        manualCategory = b.manualCategory,
                        isPinned = b.isPinned,
                        reminderAt = b.reminderAt,
                        expiresAt = b.expiresAt,
                        createdAt = b.createdAt.takeIf { it > 0 } ?: now,
                        updatedAt = b.updatedAt.takeIf { it > 0 } ?: now
                    )
                )
                b.reminderAt?.takeIf { it > now }?.let { ts ->
                    workScheduler.scheduleReminder(insertedId, b.title, b.domain, ts)
                }
                b.expiresAt?.takeIf { it > now }?.let { ts ->
                    workScheduler.scheduleExpiration(insertedId, b.title, ts)
                }
                insertedId
            }
            b.collectionIds.mapNotNull { colMap[it] }.forEach { colId ->
                bookmarkDao.insertCollectionCrossRef(BookmarkCollectionCrossRef(newId, colId))
            }
            b.tagIds.mapNotNull { tagMap[it] }.forEach { tagId ->
                bookmarkDao.insertTagCrossRef(BookmarkTagCrossRef(newId, tagId))
            }
            restoredCount++
        }
        RestoreSummary(
            bookmarkCount = restoredCount,
            collectionCount = colMap.size,
            tagCount = tagMap.size,
            restoredSettings = payload.settings
        )
    }

    // Netscape HTML Browser Import / Export
    suspend fun exportBrowserHtml(): String {
        val all = bookmarkDao.getAllWithRelations()
        val exportItems = all.map { rel ->
            HtmlBookmarkCodec.ExportBookmark(
                url = rel.bookmark.url,
                title = rel.bookmark.title,
                addDateEpochSeconds = rel.bookmark.createdAt / 1000L,
                iconUrl = rel.bookmark.faviconUrl,
                folderName = rel.collections.firstOrNull()?.name
            )
        }
        return HtmlBookmarkCodec.export(exportItems)
    }

    suspend fun importBrowserHtml(html: String): Result<Int> = runCatching {
        val parsed = HtmlBookmarkCodec.parse(html)
        val colCache = mutableMapOf<String, Long>()
        var imported = 0

        for (item in parsed) {
            if (bookmarkDao.findByUrl(item.url) != null) continue
            var parentId: Long? = null
            val colIds = mutableListOf<Long>()
            for (folderName in item.folderPath) {
                val key = "${parentId ?: -1}:${folderName.lowercase()}"
                val id = colCache[key] ?: run {
                    val existing = collectionDao.findByName(folderName)
                    val created = existing?.id ?: collectionDao.insert(
                        CollectionEntity(name = folderName, parentId = parentId)
                    )
                    colCache[key] = created
                    created
                }
                colIds.add(id)
                parentId = id
            }

            val domain = UrlUtils.extractDomain(item.url)
            val id = bookmarkDao.insert(
                BookmarkEntity(
                    url = item.url,
                    domain = domain,
                    title = item.title,
                    faviconUrl = UrlUtils.faviconFor(item.url),
                    createdAt = item.addedAtMillis ?: System.currentTimeMillis()
                )
            )
            colIds.lastOrNull()?.let { leafColId ->
                bookmarkDao.insertCollectionCrossRef(BookmarkCollectionCrossRef(id, leafColId))
            }
            imported++
        }
        imported
    }
}
