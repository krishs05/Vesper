package com.assistant.data.local.dao

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import com.assistant.data.local.entity.EmbeddingEntity

/**
 * DAO for vector embeddings
 */
@Dao
interface EmbeddingDao {

    @Query("SELECT * FROM embeddings")
    suspend fun getAllEmbeddings(): List<EmbeddingEntity>

    @Query("SELECT * FROM embeddings WHERE sourceType = :sourceType")
    suspend fun getEmbeddingsBySource(sourceType: String): List<EmbeddingEntity>

    @Query("SELECT * FROM embeddings WHERE sourceId = :sourceId")
    suspend fun getEmbeddingBySourceId(sourceId: String): EmbeddingEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertEmbedding(embedding: EmbeddingEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertEmbeddings(embeddings: List<EmbeddingEntity>)

    @Delete
    suspend fun deleteEmbedding(embedding: EmbeddingEntity)

    @Query("DELETE FROM embeddings WHERE sourceType = :sourceType")
    suspend fun deleteEmbeddingsBySource(sourceType: String)

    @Query("DELETE FROM embeddings")
    suspend fun deleteAllEmbeddings()

    @Query("SELECT COUNT(*) FROM embeddings")
    suspend fun getEmbeddingCount(): Int

    @Query("DELETE FROM embeddings WHERE timestamp < :timestampBefore")
    suspend fun deleteOldEmbeddings(timestampBefore: Long)
}

