package com.assistant.domain.usecase

import android.util.Log
import com.assistant.data.ai.EmbeddingGenerator
import com.assistant.domain.model.ContextSource
import com.assistant.domain.model.RetrievedContext
import com.assistant.domain.model.Result
import com.assistant.domain.repository.EmbeddingRepository
import javax.inject.Inject

/**
 * Use case for retrieving relevant context using RAG
 */
class RetrieveContextUseCase @Inject constructor(
    private val embeddingGenerator: EmbeddingGenerator,
    private val embeddingRepository: EmbeddingRepository
) {
    companion object {
        private const val TAG = "RetrieveContextUseCase"
        private const val DEFAULT_TOP_K = 5
        private const val MIN_RELEVANCE_SCORE = 0.3f
    }
    
    /**
     * Retrieve relevant context for a query
     */
    suspend operator fun invoke(
        query: String,
        topK: Int = DEFAULT_TOP_K,
        sourceTypes: List<ContextSource>? = null,
        minRelevanceScore: Float = MIN_RELEVANCE_SCORE
    ): Result<List<RetrievedContext>> {
        return try {
            // Generate embedding for the query
            val embeddingResult = embeddingGenerator.generateEmbedding(query)
            
            if (embeddingResult.isFailure) {
                return Result.Error(
                    embeddingResult.exceptionOrNull() as Throwable,
                    "Failed to generate query embedding"
                )
            }
            
            val queryEmbedding = embeddingResult.getOrThrow()
            
            // Search for similar embeddings
            val results = embeddingRepository.searchSimilar(
                queryEmbedding = queryEmbedding,
                topK = topK,
                sourceTypes = sourceTypes
            )
            
            // Filter by minimum relevance score
            val filteredResults = results.filter { it.relevanceScore >= minRelevanceScore }
            
            Log.d(TAG, "Retrieved ${filteredResults.size} relevant contexts for query: $query")
            
            Result.Success(filteredResults)
        } catch (e: Exception) {
            Log.e(TAG, "Failed to retrieve context", e)
            Result.Error(e, "Failed to retrieve context: ${e.message}")
        }
    }
}

