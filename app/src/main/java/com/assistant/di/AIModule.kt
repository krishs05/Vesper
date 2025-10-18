package com.assistant.di

import android.content.Context
import com.assistant.data.ai.EmbeddingGenerator
import com.assistant.data.ai.GGUFModelManager
import com.assistant.data.ai.GeminiNanoClient
import com.assistant.data.preferences.ModelPreferences
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

/**
 * Module providing AI-related dependencies
 */
@Module
@InstallIn(SingletonComponent::class)
object AIModule {

    @Provides
    @Singleton
    fun provideModelPreferences(
        @ApplicationContext context: Context
    ): ModelPreferences {
        return ModelPreferences(context)
    }

    @Provides
    @Singleton
    fun provideGGUFModelManager(
        @ApplicationContext context: Context,
        modelPreferences: ModelPreferences
    ): GGUFModelManager {
        return GGUFModelManager(context, modelPreferences)
    }

    @Provides
    @Singleton
    fun provideGeminiNanoClient(
        @ApplicationContext context: Context,
        ggufModelManager: GGUFModelManager
    ): GeminiNanoClient {
        return GeminiNanoClient(context, ggufModelManager)
    }

    @Provides
    @Singleton
    fun provideEmbeddingGenerator(
        @ApplicationContext context: Context
    ): EmbeddingGenerator {
        return EmbeddingGenerator(context)
    }
}

