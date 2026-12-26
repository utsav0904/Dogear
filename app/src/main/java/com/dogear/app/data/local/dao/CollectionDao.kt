package com.dogear.app.data.local.dao

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import com.dogear.app.data.local.entity.CollectionEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface CollectionDao {
    @Query("SELECT COUNT(*) FROM collections")
    fun observeCount(): Flow<Int>

    @Query("SELECT * FROM collections ORDER BY sortOrder ASC, updatedAt DESC")
    fun observeAll(): Flow<List<CollectionEntity>>

    @Query("SELECT * FROM collections ORDER BY sortOrder ASC, name COLLATE NOCASE ASC")
    suspend fun getAll(): List<CollectionEntity>

    @Query("SELECT * FROM collections WHERE id = :id")
    suspend fun getById(id: Long): CollectionEntity?

    @Query("SELECT * FROM collections WHERE parentId IS NULL ORDER BY sortOrder ASC, updatedAt DESC")
    fun observeRootCollections(): Flow<List<CollectionEntity>>

    @Query("SELECT * FROM collections WHERE parentId = :parentId ORDER BY sortOrder ASC, updatedAt DESC")
    fun observeChildren(parentId: Long): Flow<List<CollectionEntity>>

    @Query("SELECT * FROM collections WHERE LOWER(name) = LOWER(:name) LIMIT 1")
    suspend fun findByName(name: String): CollectionEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(collection: CollectionEntity): Long

    @Update
    suspend fun update(collection: CollectionEntity)

    @Delete
    suspend fun delete(collection: CollectionEntity)

    @Query("DELETE FROM collections WHERE id = :id")
    suspend fun deleteById(id: Long)

    @Query("UPDATE collections SET updatedAt = :updatedAt WHERE id IN (:ids)")
    suspend fun touchCollections(ids: List<Long>, updatedAt: Long = System.currentTimeMillis())
}
