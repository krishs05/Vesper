package com.assistant.data.local.dao

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import com.assistant.data.local.entity.ConversationEntity
import kotlinx.coroutines.flow.Flow

/**
 * DAO for conversation messages
 */
@Dao
interface ConversationDao {

    @Query("SELECT * FROM conversations ORDER BY timestamp DESC")
    fun getAllMessages(): Flow<List<ConversationEntity>>

    @Query("SELECT * FROM conversations ORDER BY timestamp DESC LIMIT :limit")
    fun getRecentMessages(limit: Int): Flow<List<ConversationEntity>>

    @Query("SELECT * FROM conversations WHERE id = :messageId")
    suspend fun getMessageById(messageId: String): ConversationEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertMessage(message: ConversationEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertMessages(messages: List<ConversationEntity>)

    @Update
    suspend fun updateMessage(message: ConversationEntity)

    @Delete
    suspend fun deleteMessage(message: ConversationEntity)

    @Query("DELETE FROM conversations")
    suspend fun deleteAllMessages()

    @Query("SELECT COUNT(*) FROM conversations")
    suspend fun getMessageCount(): Int

    @Query("SELECT * FROM conversations WHERE timestamp >= :startTime AND timestamp <= :endTime ORDER BY timestamp DESC")
    fun getMessagesByTimeRange(startTime: Long, endTime: Long): Flow<List<ConversationEntity>>
}

