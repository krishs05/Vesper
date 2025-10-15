package com.assistant.di

import android.content.Context
import androidx.room.Room
import com.assistant.data.local.AssistantDatabase
import com.assistant.data.local.dao.ConversationDao
import com.assistant.data.local.dao.EmbeddingDao
import com.assistant.data.local.dao.UserContextDao
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

/**
 * Module providing database dependencies
 */
@Module
@InstallIn(SingletonComponent::class)
object DatabaseModule {
    
    @Provides
    @Singleton
    fun provideAssistantDatabase(
        @ApplicationContext context: Context
    ): AssistantDatabase {
        return Room.databaseBuilder(
            context,
            AssistantDatabase::class.java,
            AssistantDatabase.DATABASE_NAME
        )
            .fallbackToDestructiveMigration()
            .build()
    }
    
    @Provides
    fun provideConversationDao(database: AssistantDatabase): ConversationDao {
        return database.conversationDao()
    }
    
    @Provides
    fun provideEmbeddingDao(database: AssistantDatabase): EmbeddingDao {
        return database.embeddingDao()
    }
    
    @Provides
    fun provideUserContextDao(database: AssistantDatabase): UserContextDao {
        return database.userContextDao()
    }
}

