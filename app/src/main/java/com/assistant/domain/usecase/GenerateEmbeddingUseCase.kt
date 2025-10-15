package com.assistant.domain.usecase

import com.assistant.data.ai.EmbeddingGenerator
import com.assistant.domain.model.Result
import javax.inject.Inject

/**
 * Use case for generating text embeddings
 */
class GenerateEmbeddingUseCase @Inject constructor(
    private val embeddingGenerator: EmbeddingGenerator
) {
    suspend operator fun invoke(text: String): Result<FloatArray> {
        return embeddingGenerator.generateEmbedding(text).fold(
            onSuccess = { Result.Success(it) },
            onFailure = { Result.Error(it as Throwable, "Failed to generate embedding") }
        )
    }
    
    suspend fun generateBatch(texts: List<String>): Result<List<FloatArray>> {
        return embeddingGenerator.generateEmbeddings(texts).fold(
            onSuccess = { Result.Success(it) },
            onFailure = { Result.Error(it as Throwable, "Failed to generate embeddings") }
        )
    }
}

