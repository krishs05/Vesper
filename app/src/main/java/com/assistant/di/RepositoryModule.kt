package com.assistant.di

import com.assistant.data.repository.ConversationRepositoryImpl
import com.assistant.data.repository.EmbeddingRepositoryImpl
import com.assistant.domain.repository.ConversationRepository
import com.assistant.domain.repository.EmbeddingRepository
import dagger.Binds
import dagger.Module
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

/**
 * Module for binding repository implementations
 */
@Module
@InstallIn(SingletonComponent::class)
abstract class RepositoryModule {
    
    @Binds
    @Singleton
    abstract fun bindConversationRepository(
        impl: ConversationRepositoryImpl
    ): ConversationRepository
    
    @Binds
    @Singleton
    abstract fun bindEmbeddingRepository(
        impl: EmbeddingRepositoryImpl
    ): EmbeddingRepository
}

