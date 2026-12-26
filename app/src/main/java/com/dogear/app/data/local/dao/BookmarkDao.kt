package com.dogear.app.data.local.dao

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import androidx.room.Update
import com.dogear.app.data.local.entity.BookmarkCollectionCrossRef
import com.dogear.app.data.local.entity.BookmarkEntity
import com.dogear.app.data.local.entity.BookmarkTagCrossRef
import com.dogear.app.data.local.entity.BookmarkWithRelations
import kotlinx.coroutines.flow.Flow

@Dao
interface BookmarkDao {
    @Query("SELECT COUNT(*) FROM bookmarks")
    fun observeCount(): Flow<Int>

    @Transaction
    @Query("SELECT * FROM bookmarks ORDER BY isPinned DESC, createdAt DESC")
    fun observeAllWithRelations(): Flow<List<BookmarkWithRelations>>

    @Transaction
    @Query("SELECT * FROM bookmarks WHERE id = :id")
    fun observeByIdWithRelations(id: Long): Flow<BookmarkWithRelations?>

    @Transaction
    @Query("SELECT * FROM bookmarks WHERE id = :id")
    suspend fun getByIdWithRelations(id: Long): BookmarkWithRelations?

    @Query("SELECT * FROM bookmarks WHERE id = :id")
    suspend fun getById(id: Long): BookmarkEntity?

    @Query("SELECT * FROM bookmarks ORDER BY isPinned DESC, createdAt DESC")
    suspend fun getAll(): List<BookmarkEntity>

    @Transaction
    @Query("SELECT * FROM bookmarks ORDER BY isPinned DESC, createdAt DESC")
    suspend fun getAllWithRelations(): List<BookmarkWithRelations>

    @Transaction
    @Query(
        """
        SELECT b.* FROM bookmarks b
        INNER JOIN bookmark_collection_cross_ref ref ON ref.bookmarkId = b.id
        WHERE ref.collectionId = :collectionId
        ORDER BY b.isPinned DESC, b.createdAt DESC
        """
    )
    fun observeByCollectionId(collectionId: Long): Flow<List<BookmarkWithRelations>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(bookmark: BookmarkEntity): Long

    @Update
    suspend fun update(bookmark: BookmarkEntity)

    @Delete
    suspend fun delete(bookmark: BookmarkEntity)

    @Query("DELETE FROM bookmarks WHERE id = :id")
    suspend fun deleteById(id: Long)

    @Query("UPDATE bookmarks SET isPinned = :isPinned, updatedAt = :updatedAt WHERE id = :id")
    suspend fun setPinned(id: Long, isPinned: Boolean, updatedAt: Long = System.currentTimeMillis())

    @Query("UPDATE bookmarks SET note = :note, updatedAt = :updatedAt WHERE id = :id")
    suspend fun updateNote(id: Long, note: String, updatedAt: Long = System.currentTimeMillis())

    @Query("UPDATE bookmarks SET reminderAt = :reminderAt, updatedAt = :updatedAt WHERE id = :id")
    suspend fun updateReminder(id: Long, reminderAt: Long?, updatedAt: Long = System.currentTimeMillis())

    @Query("UPDATE bookmarks SET expiresAt = :expiresAt, updatedAt = :updatedAt WHERE id = :id")
    suspend fun updateExpiration(id: Long, expiresAt: Long?, updatedAt: Long = System.currentTimeMillis())

    @Query("UPDATE bookmarks SET dominantColor = :color WHERE id = :id")
    suspend fun updateDominantColor(id: Long, color: Int)

    @Query("UPDATE bookmarks SET manualCategory = :category, updatedAt = :updatedAt WHERE id = :id")
    suspend fun updateManualCategory(id: Long, category: String?, updatedAt: Long = System.currentTimeMillis())

    @Query("UPDATE bookmarks SET manualCategory = NULL, updatedAt = :updatedAt WHERE manualCategory = :category")
    suspend fun clearManualCategory(category: String, updatedAt: Long = System.currentTimeMillis())

    @Query("DELETE FROM bookmarks WHERE expiresAt IS NOT NULL AND expiresAt <= :now")
    suspend fun deleteExpired(now: Long): Int

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertCollectionCrossRef(crossRef: BookmarkCollectionCrossRef)

    @Query("DELETE FROM bookmark_collection_cross_ref WHERE bookmarkId = :bookmarkId")
    suspend fun clearCollectionsForBookmark(bookmarkId: Long)

    @Query("DELETE FROM bookmark_collection_cross_ref WHERE bookmarkId = :bookmarkId AND collectionId = :collectionId")
    suspend fun removeCollectionCrossRef(bookmarkId: Long, collectionId: Long)

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertTagCrossRef(crossRef: BookmarkTagCrossRef)

    @Query("DELETE FROM bookmark_tag_cross_ref WHERE bookmarkId = :bookmarkId")
    suspend fun clearTagsForBookmark(bookmarkId: Long)

    @Query("SELECT * FROM bookmark_collection_cross_ref")
    suspend fun getAllCollectionCrossRefs(): List<BookmarkCollectionCrossRef>

    @Query("SELECT * FROM bookmark_tag_cross_ref")
    suspend fun getAllTagCrossRefs(): List<BookmarkTagCrossRef>

    @Query("SELECT COUNT(*) FROM bookmarks")
    suspend fun count(): Int

    @Query("SELECT DISTINCT collectionId FROM bookmark_collection_cross_ref WHERE bookmarkId = :bookmarkId")
    suspend fun getCollectionIdsForBookmark(bookmarkId: Long): List<Long>

    @Query("SELECT * FROM bookmarks WHERE url = :url LIMIT 1")
    suspend fun findByUrl(url: String): BookmarkEntity?
}
