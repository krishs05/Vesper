package com.assistant.data.datasource

import android.content.Context
import android.provider.CalendarContract
import android.util.Log
import com.assistant.data.ai.EmbeddingGenerator
import com.assistant.domain.model.ContextSource
import com.assistant.domain.repository.EmbeddingRepository
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.text.SimpleDateFormat
import java.util.*
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Data source for accessing calendar events
 */
@Singleton
class CalendarDataSource @Inject constructor(
    @ApplicationContext private val context: Context,
    private val embeddingGenerator: EmbeddingGenerator,
    private val embeddingRepository: EmbeddingRepository
) {
    companion object {
        private const val TAG = "CalendarDataSource"
    }
    
    /**
     * Retrieve calendar events within a time range
     */
    suspend fun getEvents(
        startTime: Long = System.currentTimeMillis(),
        endTime: Long = System.currentTimeMillis() + (30L * 24 * 60 * 60 * 1000) // 30 days
    ): List<CalendarEvent> = withContext(Dispatchers.IO) {
        val events = mutableListOf<CalendarEvent>()
        
        try {
            val projection = arrayOf(
                CalendarContract.Events._ID,
                CalendarContract.Events.TITLE,
                CalendarContract.Events.DESCRIPTION,
                CalendarContract.Events.DTSTART,
                CalendarContract.Events.DTEND,
                CalendarContract.Events.EVENT_LOCATION
            )
            
            val selection = "(${CalendarContract.Events.DTSTART} >= ? AND ${CalendarContract.Events.DTSTART} <= ?)"
            val selectionArgs = arrayOf(startTime.toString(), endTime.toString())
            
            context.contentResolver.query(
                CalendarContract.Events.CONTENT_URI,
                projection,
                selection,
                selectionArgs,
                "${CalendarContract.Events.DTSTART} ASC"
            )?.use { cursor ->
                val idColumn = cursor.getColumnIndexOrThrow(CalendarContract.Events._ID)
                val titleColumn = cursor.getColumnIndexOrThrow(CalendarContract.Events.TITLE)
                val descColumn = cursor.getColumnIndex(CalendarContract.Events.DESCRIPTION)
                val startColumn = cursor.getColumnIndexOrThrow(CalendarContract.Events.DTSTART)
                val endColumn = cursor.getColumnIndexOrThrow(CalendarContract.Events.DTEND)
                val locationColumn = cursor.getColumnIndex(CalendarContract.Events.EVENT_LOCATION)
                
                while (cursor.moveToNext()) {
                    events.add(
                        CalendarEvent(
                            id = cursor.getString(idColumn),
                            title = cursor.getString(titleColumn) ?: "",
                            description = if (descColumn >= 0) cursor.getString(descColumn) else null,
                            startTime = cursor.getLong(startColumn),
                            endTime = cursor.getLong(endColumn),
                            location = if (locationColumn >= 0) cursor.getString(locationColumn) else null
                        )
                    )
                }
            }
        } catch (e: SecurityException) {
            Log.e(TAG, "Calendar permission not granted", e)
        } catch (e: Exception) {
            Log.e(TAG, "Error querying calendar", e)
        }
        
        events
    }
    
    /**
     * Index calendar events for semantic search
     */
    suspend fun indexEvents() = withContext(Dispatchers.IO) {
        try {
            val events = getEvents()
            
            for (event in events) {
                val content = buildEventContent(event)
                val embeddingResult = embeddingGenerator.generateEmbedding(content)
                
                embeddingResult.onSuccess { embedding ->
                    embeddingRepository.storeEmbedding(
                        sourceType = ContextSource.CALENDAR,
                        sourceId = event.id,
                        content = content,
                        embedding = embedding,
                        metadata = mapOf(
                            "title" to event.title,
                            "startTime" to event.startTime.toString()
                        )
                    )
                }
            }
            
            Log.d(TAG, "Indexed ${events.size} calendar events")
        } catch (e: Exception) {
            Log.e(TAG, "Error indexing calendar events", e)
        }
    }
    
    private fun buildEventContent(event: CalendarEvent): String {
        val dateFormat = SimpleDateFormat("MMM dd, yyyy HH:mm", Locale.getDefault())
        return buildString {
            append("Calendar Event: ${event.title}")
            append(" on ${dateFormat.format(Date(event.startTime))}")
            event.location?.let { append(" at $it") }
            event.description?.let { append(". $it") }
        }
    }
}

/**
 * Data class representing a calendar event
 */
data class CalendarEvent(
    val id: String,
    val title: String,
    val description: String?,
    val startTime: Long,
    val endTime: Long,
    val location: String?
)

