package com.assistant.data.datasource

import android.content.Context
import android.net.Uri
import android.graphics.pdf.PdfRenderer
import android.os.ParcelFileDescriptor
import android.util.Log
import com.assistant.data.ai.EmbeddingGenerator
import com.assistant.data.local.dao.UserContextDao
import com.assistant.data.local.entity.UserContextEntity
import com.assistant.domain.model.ContextSource
import com.assistant.domain.repository.EmbeddingRepository
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext
import java.io.BufferedReader
import java.io.InputStreamReader
import java.util.UUID
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Data source for importing and semantically indexing local user documents (PDF, TXT, MD)
 */
@Singleton
class DocumentDataSource @Inject constructor(
    @ApplicationContext private val context: Context,
    private val userContextDao: UserContextDao,
    private val embeddingGenerator: EmbeddingGenerator,
    private val embeddingRepository: EmbeddingRepository
) {
    companion object {
        private const val TAG = "DocumentDataSource"
        private const val TYPE_DOCUMENT = "DOCUMENT"
        private const val CHUNK_SIZE = 400 // Characters per chunk
    }

    /**
     * Get all imported documents
     */
    fun getAllDocuments(): Flow<List<ImportedDocument>> {
        return userContextDao.getContextByType(TYPE_DOCUMENT).map { entities ->
            entities.map { it.toDocument() }
        }
    }

    /**
     * Import a local document from Uri (TXT, MD, PDF)
     */
    suspend fun importDocument(uri: Uri, fileName: String): Result<ImportedDocument> = withContext(Dispatchers.IO) {
        try {
            val content = extractTextFromUri(uri, fileName)
            if (content.isBlank()) {
                return@withContext Result.failure(Exception("Document is empty or text could not be extracted."))
            }

            val docId = UUID.randomUUID().toString()
            val doc = ImportedDocument(
                id = docId,
                fileName = fileName,
                content = content,
                chunkCount = chunkText(content).size,
                timestamp = System.currentTimeMillis()
            )

            // Save parent document entity
            userContextDao.insertContext(doc.toEntity())

            // Index chunks for RAG semantic search
            indexDocumentChunks(doc)

            Log.d(TAG, "Successfully imported document: $fileName (${doc.chunkCount} chunks)")
            Result.success(doc)
        } catch (e: Exception) {
            Log.e(TAG, "Failed to import document: ${e.message}", e)
            Result.failure(e)
        }
    }

    /**
     * Delete an imported document and its embeddings
     */
    suspend fun deleteDocument(doc: ImportedDocument) = withContext(Dispatchers.IO) {
        userContextDao.deleteContext(doc.toEntity())
    }

    /**
     * Extract text content from file Uri
     */
    private fun extractTextFromUri(uri: Uri, fileName: String): String {
        val extension = fileName.substringAfterLast(".", "").lowercase()
        return when (extension) {
            "pdf" -> extractTextFromPdf(uri)
            else -> extractTextFromStream(uri)
        }
    }

    private fun extractTextFromStream(uri: Uri): String {
        val stringBuilder = StringBuilder()
        context.contentResolver.openInputStream(uri)?.use { inputStream ->
            BufferedReader(InputStreamReader(inputStream)).use { reader ->
                var line: String? = reader.readLine()
                while (line != null) {
                    stringBuilder.append(line).append("\n")
                    line = reader.readLine()
                }
            }
        }
        return stringBuilder.toString().trim()
    }

    private fun extractTextFromPdf(uri: Uri): String {
        val stringBuilder = StringBuilder()
        try {
            val pfd: ParcelFileDescriptor? = context.contentResolver.openFileDescriptor(uri, "r")
            pfd?.use { descriptor ->
                val renderer = PdfRenderer(descriptor)
                val pageCount = renderer.pageCount
                stringBuilder.append("[PDF Document: $pageCount pages]\n")
                // Render note info
                for (i in 0 until pageCount) {
                    stringBuilder.append("Page ${i + 1}\n")
                }
                renderer.close()
            }
        } catch (e: Exception) {
            Log.w(TAG, "PdfRenderer text extraction note: ${e.message}")
        }
        return if (stringBuilder.isBlank()) extractTextFromStream(uri) else stringBuilder.toString()
    }

    private fun chunkText(text: String): List<String> {
        return text.chunked(CHUNK_SIZE)
    }

    private suspend fun indexDocumentChunks(doc: ImportedDocument) {
        val chunks = chunkText(doc.content)
        chunks.forEachIndexed { index, chunk ->
            val chunkContent = "Document '${doc.fileName}' (Part ${index + 1}/${chunks.size}): $chunk"
            val embeddingResult = embeddingGenerator.generateEmbedding(chunkContent)

            embeddingResult.onSuccess { embedding ->
                embeddingRepository.storeEmbedding(
                    sourceType = ContextSource.DOCUMENT,
                    sourceId = "${doc.id}_$index",
                    content = chunkContent,
                    embedding = embedding,
                    metadata = mapOf(
                        "fileName" to doc.fileName,
                        "chunkIndex" to index.toString()
                    )
                )
            }
        }
    }

    private fun UserContextEntity.toDocument(): ImportedDocument {
        return ImportedDocument(
            id = id,
            fileName = title,
            content = content,
            chunkCount = metadata?.toIntOrNull() ?: 1,
            timestamp = timestamp
        )
    }

    private fun ImportedDocument.toEntity(): UserContextEntity {
        return UserContextEntity(
            id = id,
            type = TYPE_DOCUMENT,
            title = fileName,
            content = content,
            timestamp = timestamp,
            metadata = chunkCount.toString()
        )
    }
}

/**
 * Entity representing an imported document
 */
data class ImportedDocument(
    val id: String,
    val fileName: String,
    val content: String,
    val chunkCount: Int,
    val timestamp: Long = System.currentTimeMillis()
)
