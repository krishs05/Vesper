package com.assistant.data.worker

import android.app.NotificationChannel
import android.app.NotificationManager
import android.content.Context
import android.util.Log
import androidx.core.app.NotificationCompat
import androidx.hilt.work.HiltWorker
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import com.assistant.R
import com.assistant.domain.usecase.GenerateSuggestionUseCase
import dagger.assisted.Assisted
import dagger.assisted.AssistedInject
import androidx.work.ListenableWorker.Result as ListenableWorkerResult

/**
 * Background worker for generating proactive suggestions
 */
@HiltWorker
class ProactiveSuggestionWorker @AssistedInject constructor(
    @Assisted context: Context,
    @Assisted workerParams: WorkerParameters,
    private val generateSuggestionUseCase: GenerateSuggestionUseCase
) : CoroutineWorker(context, workerParams) {
    
    companion object {
        private const val TAG = "ProactiveSuggestionWorker"
        private const val CHANNEL_ID = "proactive_suggestions"
        private const val NOTIFICATION_ID = 1001
        const val WORK_NAME = "proactive_suggestion_work"
    }
    
    override suspend fun doWork(): ListenableWorkerResult {
        Log.d(TAG, "Generating proactive suggestion...")
        
        return try {
            val suggestionType = inputData.getString("suggestion_type") ?: "contextual"
            
            val suggestionResult = when (suggestionType) {
                "morning" -> generateSuggestionUseCase.generateMorningBriefing()
                else -> generateSuggestionUseCase.generateContextualSuggestion()
            }
            
            when (suggestionResult) {
                is com.assistant.domain.model.Result.Success -> {
                    showNotification(suggestionResult.data)
                    ListenableWorkerResult.success()
                }
                is com.assistant.domain.model.Result.Error -> {
                    Log.e(TAG, "Failed to generate suggestion", suggestionResult.exception)
                    ListenableWorkerResult.failure()
                }
                else -> ListenableWorkerResult.failure()
            }
        } catch (e: Exception) {
            Log.e(TAG, "Error in proactive suggestion worker", e)
            ListenableWorkerResult.failure()
        }
    }
    
    private fun showNotification(suggestion: String) {
        val notificationManager = applicationContext.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        
        // Create notification channel for Android O and above
        createNotificationChannel(notificationManager)
        
        val notification = NotificationCompat.Builder(applicationContext, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_launcher_foreground)
            .setContentTitle("AI Assistant Suggestion")
            .setContentText(suggestion)
            .setStyle(NotificationCompat.BigTextStyle().bigText(suggestion))
            .setPriority(NotificationCompat.PRIORITY_DEFAULT)
            .setAutoCancel(true)
            .build()
        
        notificationManager.notify(NOTIFICATION_ID, notification)
    }
    
    private fun createNotificationChannel(notificationManager: NotificationManager) {
        val channel = NotificationChannel(
            CHANNEL_ID,
            "Proactive Suggestions",
            NotificationManager.IMPORTANCE_DEFAULT
        ).apply {
            description = "Notifications for AI assistant proactive suggestions"
        }
        notificationManager.createNotificationChannel(channel)
    }
}

