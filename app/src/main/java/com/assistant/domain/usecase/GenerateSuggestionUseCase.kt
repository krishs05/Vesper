package com.assistant.domain.usecase

import android.util.Log
import com.assistant.data.ai.GeminiNanoClient
import com.assistant.data.datasource.CalendarEvent
import com.assistant.data.datasource.CalendarDataSource
import com.assistant.domain.model.AIRequest
import com.assistant.domain.model.Result
import java.text.SimpleDateFormat
import java.util.*
import javax.inject.Inject

/**
 * Use case for generating proactive suggestions
 */
class GenerateSuggestionUseCase @Inject constructor(
    private val geminiNanoClient: GeminiNanoClient,
    private val calendarDataSource: CalendarDataSource
) {
    companion object {
        private const val TAG = "GenerateSuggestionUseCase"
    }
    
    /**
     * Generate morning briefing
     */
    suspend fun generateMorningBriefing(): Result<String> {
        return try {
            // Get today's events
            val today = Calendar.getInstance().apply {
                set(Calendar.HOUR_OF_DAY, 0)
                set(Calendar.MINUTE, 0)
                set(Calendar.SECOND, 0)
            }.timeInMillis
            
            val endOfDay = Calendar.getInstance().apply {
                set(Calendar.HOUR_OF_DAY, 23)
                set(Calendar.MINUTE, 59)
                set(Calendar.SECOND, 59)
            }.timeInMillis
            
            val events = calendarDataSource.getEvents(today, endOfDay)
            
            val prompt = buildMorningBriefingPrompt(events)
            val request = AIRequest(
                prompt = prompt,
                systemPrompt = "You are a helpful assistant providing a morning briefing."
            )
            
            val response = geminiNanoClient.generate(request)
            
            response.fold(
                onSuccess = { Result.Success(it.text) },
                onFailure = { Result.Error(it as Throwable, "Failed to generate briefing") }
            )
        } catch (e: Exception) {
            Log.e(TAG, "Failed to generate morning briefing", e)
            Result.Error(e, "Failed to generate morning briefing")
        }
    }
    
    /**
     * Generate contextual suggestion based on time and context
     */
    suspend fun generateContextualSuggestion(): Result<String> {
        return try {
            val hour = Calendar.getInstance().get(Calendar.HOUR_OF_DAY)
            
            val prompt = when {
                hour in 6..8 -> "Suggest a productive morning routine"
                hour in 12..13 -> "Suggest lunch break activities"
                hour in 17..19 -> "Suggest evening wind-down activities"
                else -> "Suggest something helpful for the user"
            }
            
            val request = AIRequest(
                prompt = prompt,
                systemPrompt = "You are a helpful assistant providing contextual suggestions."
            )
            
            val response = geminiNanoClient.generate(request)
            
            response.fold(
                onSuccess = { Result.Success(it.text) },
                onFailure = { Result.Error(it as Throwable, "Failed to generate suggestion") }
            )
        } catch (e: Exception) {
            Log.e(TAG, "Failed to generate suggestion", e)
            Result.Error(e, "Failed to generate suggestion")
        }
    }
    
    private fun buildMorningBriefingPrompt(events: List<CalendarEvent>): String {
        val dateFormat = SimpleDateFormat("HH:mm", Locale.getDefault())
        
        return buildString {
            append("Good morning! Here's your briefing for today:\n\n")
            
            if (events.isEmpty()) {
                append("You have no scheduled events today. It's a free day!")
            } else {
                append("You have ${events.size} event(s) scheduled:\n")
                events.forEach { event ->
                    append("- ${event.title} at ${dateFormat.format(Date(event.startTime))}")
                    event.location?.let { append(" at $it") }
                    append("\n")
                }
            }
            
            append("\nProvide a brief, encouraging summary and any relevant reminders.")
        }
    }
}

