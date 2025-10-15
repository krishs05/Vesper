package com.assistant.data.worker

import android.content.Context
import android.util.Log
import androidx.hilt.work.HiltWorker
import androidx.work.CoroutineWorker
import androidx.work.ListenableWorker
import androidx.work.WorkerParameters
import com.assistant.data.datasource.CalendarDataSource
import com.assistant.data.datasource.ContactsDataSource
import com.assistant.data.datasource.NotesDataSource
import dagger.assisted.Assisted
import dagger.assisted.AssistedInject

/**
 * Background worker for indexing user data
 * Generates embeddings for calendar events, contacts, and notes
 */
@HiltWorker
class DataIndexWorker @AssistedInject constructor(
    @Assisted context: Context,
    @Assisted workerParams: WorkerParameters,
    private val calendarDataSource: CalendarDataSource,
    private val contactsDataSource: ContactsDataSource,
    private val notesDataSource: NotesDataSource
) : CoroutineWorker(context, workerParams) {
    
    companion object {
        private const val TAG = "DataIndexWorker"
        const val WORK_NAME = "data_index_work"
    }
    
    override suspend fun doWork(): ListenableWorker.Result {
        Log.d(TAG, "Starting data indexing...")
        
        return try {
            val indexType = inputData.getString("index_type") ?: "all"
            
            when (indexType) {
                "calendar" -> indexCalendar()
                "contacts" -> indexContacts()
                "notes" -> indexNotes()
                "all" -> indexAll()
                else -> {
                    Log.w(TAG, "Unknown index type: $indexType")
                }
            }
            
            Log.d(TAG, "Data indexing completed successfully")
            ListenableWorker.Result.success()
        } catch (e: Exception) {
            Log.e(TAG, "Error during data indexing", e)
            ListenableWorker.Result.retry()
        }
    }
    
    private suspend fun indexAll() {
        indexCalendar()
        indexContacts()
        indexNotes()
    }
    
    private suspend fun indexCalendar() {
        try {
            Log.d(TAG, "Indexing calendar events...")
            calendarDataSource.indexEvents()
        } catch (e: Exception) {
            Log.e(TAG, "Failed to index calendar", e)
        }
    }
    
    private suspend fun indexContacts() {
        try {
            Log.d(TAG, "Indexing contacts...")
            contactsDataSource.indexContacts()
        } catch (e: Exception) {
            Log.e(TAG, "Failed to index contacts", e)
        }
    }
    
    private suspend fun indexNotes() {
        try {
            Log.d(TAG, "Indexing notes...")
            notesDataSource.indexAllNotes()
        } catch (e: Exception) {
            Log.e(TAG, "Failed to index notes", e)
        }
    }
}

