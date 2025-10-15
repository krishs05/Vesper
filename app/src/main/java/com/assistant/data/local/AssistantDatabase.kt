package com.assistant.data.local

import androidx.room.Database
import androidx.room.RoomDatabase
import com.assistant.data.local.dao.ConversationDao
import com.assistant.data.local.dao.EmbeddingDao
import com.assistant.data.local.dao.UserContextDao
import com.assistant.data.local.entity.ConversationEntity
import com.assistant.data.local.entity.EmbeddingEntity
import com.assistant.data.local.entity.UserContextEntity

/**
 * Room database for AI Assistant
 */
@Database(
    entities = [
        ConversationEntity::class,
        EmbeddingEntity::class,
        UserContextEntity::class
    ],
    version = 1,
    exportSchema = true
)
abstract class AssistantDatabase : RoomDatabase() {
    abstract fun conversationDao(): ConversationDao
    abstract fun embeddingDao(): EmbeddingDao
    abstract fun userContextDao(): UserContextDao
    
    companion object {
        const val DATABASE_NAME = "assistant_database"
    }
}

