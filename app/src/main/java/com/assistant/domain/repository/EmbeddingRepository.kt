package com.assistant.domain.repository

import com.assistant.domain.model.ContextSource
import com.assistant.domain.model.RetrievedContext

/**
 * Repository interface for embedding storage and semantic search
 */
interface EmbeddingRepository {
    suspend fun storeEmbedding(
        sourceType: ContextSource,
        sourceId: String,
        content: String,
        embedding: FloatArray,
        metadata: Map<String, String> = emptyMap()
    )
    
    suspend fun searchSimilar(
        queryEmbedding: FloatArray,
        topK: Int = 5,
        sourceTypes: List<ContextSource>? = null
    ): List<RetrievedContext>
    
    suspend fun deleteEmbeddingsBySource(sourceType: ContextSource)
    suspend fun clearAllEmbeddings()
    suspend fun getEmbeddingCount(): Int
}

