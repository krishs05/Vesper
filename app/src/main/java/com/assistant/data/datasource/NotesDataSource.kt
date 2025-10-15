package com.assistant.data.datasource

import android.util.Log
import com.assistant.data.ai.EmbeddingGenerator
import com.assistant.data.local.dao.UserContextDao
import com.assistant.data.local.entity.UserContextEntity
import com.assistant.domain.model.ContextSource
import com.assistant.domain.repository.EmbeddingRepository
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext
import java.util.UUID
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Data source for managing notes
 */
@Singleton
class NotesDataSource @Inject constructor(
    private val userContextDao: UserContextDao,
    private val embeddingGenerator: EmbeddingGenerator,
    private val embeddingRepository: EmbeddingRepository
) {
    companion object {
        private const val TAG = "NotesDataSource"
        private const val TYPE_NOTE = "NOTE"
    }
    
    /**
     * Get all notes
     */
    fun getAllNotes(): Flow<List<Note>> {
        return userContextDao.getContextByType(TYPE_NOTE).map { entities ->
            entities.map { it.toNote() }
        }
    }
    
    /**
     * Get a note by ID
     */
    suspend fun getNoteById(id: String): Note? = withContext(Dispatchers.IO) {
        userContextDao.getContextById(id)?.toNote()
    }
    
    /**
     * Create a new note
     */
    suspend fun createNote(title: String, content: String): Note = withContext(Dispatchers.IO) {
        val note = Note(
            id = UUID.randomUUID().toString(),
            title = title,
            content = content,
            timestamp = System.currentTimeMillis()
        )
        
        userContextDao.insertContext(note.toEntity())
        
        // Generate and store embedding
        indexNote(note)
        
        note
    }
    
    /**
     * Update an existing note
     */
    suspend fun updateNote(note: Note) = withContext(Dispatchers.IO) {
        userContextDao.updateContext(note.toEntity())
        
        // Update embedding
        indexNote(note)
    }
    
    /**
     * Delete a note
     */
    suspend fun deleteNote(note: Note) = withContext(Dispatchers.IO) {
        userContextDao.deleteContext(note.toEntity())
    }
    
    /**
     * Search notes by query
     */
    suspend fun searchNotes(query: String): List<Note> = withContext(Dispatchers.IO) {
        userContextDao.searchContext(query).map { it.toNote() }
    }
    
    /**
     * Index all notes for semantic search
     */
    suspend fun indexAllNotes() = withContext(Dispatchers.IO) {
        try {
            val notes = userContextDao.getContextByType(TYPE_NOTE)
            val notesList = mutableListOf<Note>()
            
            notes.collect { entities ->
                notesList.addAll(entities.map { it.toNote() })
            }
            
            for (note in notesList) {
                indexNote(note)
            }
            
            Log.d(TAG, "Indexed ${notesList.size} notes")
        } catch (e: Exception) {
            Log.e(TAG, "Error indexing notes", e)
        }
    }
    
    private suspend fun indexNote(note: Note) {
        val content = "Note: ${note.title}. ${note.content}"
        val embeddingResult = embeddingGenerator.generateEmbedding(content)
        
        embeddingResult.onSuccess { embedding ->
            embeddingRepository.storeEmbedding(
                sourceType = ContextSource.NOTES,
                sourceId = note.id,
                content = content,
                embedding = embedding,
                metadata = mapOf("title" to note.title)
            )
        }
    }
    
    private fun UserContextEntity.toNote(): Note {
        return Note(
            id = id,
            title = title,
            content = content,
            timestamp = timestamp,
            lastModified = lastModified
        )
    }
    
    private fun Note.toEntity(): UserContextEntity {
        return UserContextEntity(
            id = id,
            type = TYPE_NOTE,
            title = title,
            content = content,
            timestamp = timestamp,
            lastModified = lastModified
        )
    }
}

/**
 * Data class representing a note
 */
data class Note(
    val id: String,
    val title: String,
    val content: String,
    val timestamp: Long = System.currentTimeMillis(),
    val lastModified: Long = System.currentTimeMillis()
)

