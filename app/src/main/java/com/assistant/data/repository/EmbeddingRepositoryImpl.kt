package com.assistant.data.repository

import com.assistant.data.ai.EmbeddingGenerator
import com.assistant.data.local.dao.EmbeddingDao
import com.assistant.data.local.entity.EmbeddingEntity
import com.assistant.data.local.entity.toByteArray
import com.assistant.data.local.entity.toFloatArray
import com.assistant.domain.model.ContextSource
import com.assistant.domain.model.RetrievedContext
import com.assistant.domain.repository.EmbeddingRepository
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Implementation of EmbeddingRepository
 * Handles vector storage and semantic search
 */
@Singleton
class EmbeddingRepositoryImpl @Inject constructor(
    private val embeddingDao: EmbeddingDao,
    private val embeddingGenerator: EmbeddingGenerator
) : EmbeddingRepository {
    
    override suspend fun storeEmbedding(
        sourceType: ContextSource,
        sourceId: String,
        content: String,
        embedding: FloatArray,
        metadata: Map<String, String>
    ) {
        withContext(Dispatchers.IO) {
            val entity = EmbeddingEntity(
                sourceType = sourceType.name,
                sourceId = sourceId,
                content = content,
                embeddingBlob = embedding.toByteArray(),
                metadata = metadata.entries.joinToString(",") { "${it.key}=${it.value}" }
            )
            embeddingDao.insertEmbedding(entity)
        }
    }
    
    override suspend fun searchSimilar(
        queryEmbedding: FloatArray,
        topK: Int,
        sourceTypes: List<ContextSource>?
    ): List<RetrievedContext> = withContext(Dispatchers.IO) {
        // Get all embeddings (filtered by source type if specified)
        val embeddings = if (sourceTypes != null) {
            sourceTypes.flatMap { source ->
                embeddingDao.getEmbeddingsBySource(source.name)
            }
        } else {
            embeddingDao.getAllEmbeddings()
        }
        
        // Calculate similarities and sort
        val similarities = embeddings.map { entity ->
            val storedEmbedding = entity.embeddingBlob.toFloatArray()
            val similarity = embeddingGenerator.cosineSimilarity(queryEmbedding, storedEmbedding)
            
            RetrievedContext(
                source = ContextSource.valueOf(entity.sourceType),
                content = entity.content,
                relevanceScore = similarity,
                metadata = parseMetadata(entity.metadata)
            )
        }
        
        // Return top K results
        similarities
            .sortedByDescending { it.relevanceScore }
            .take(topK)
    }
    
    override suspend fun deleteEmbeddingsBySource(sourceType: ContextSource) {
        embeddingDao.deleteEmbeddingsBySource(sourceType.name)
    }
    
    override suspend fun clearAllEmbeddings() {
        embeddingDao.deleteAllEmbeddings()
    }
    
    override suspend fun getEmbeddingCount(): Int {
        return embeddingDao.getEmbeddingCount()
    }
    
    private fun parseMetadata(metadataString: String?): Map<String, String> {
        if (metadataString.isNullOrBlank()) return emptyMap()
        
        return metadataString.split(",")
            .mapNotNull { pair ->
                val parts = pair.split("=")
                if (parts.size == 2) parts[0] to parts[1] else null
            }
            .toMap()
    }
}
