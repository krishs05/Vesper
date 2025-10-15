package com.assistant.data.action

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.util.Log
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Manages reminders using AlarmManager
 */
@Singleton
class ReminderManager @Inject constructor(
    @ApplicationContext private val context: Context
) {
    companion object {
        private const val TAG = "ReminderManager"
        private const val ACTION_REMINDER = "com.assistant.ACTION_REMINDER"
    }
    
    private val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
    
    /**
     * Set a reminder
     */
    fun setReminder(
        title: String,
        timeMillis: Long,
        description: String? = null
    ) {
        try {
            val intent = Intent(ACTION_REMINDER).apply {
                putExtra("title", title)
                putExtra("description", description)
                putExtra("time", timeMillis)
            }
            
            val pendingIntent = PendingIntent.getBroadcast(
                context,
                title.hashCode(),
                intent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
            
            // Use setExactAndAllowWhileIdle for precise timing
            alarmManager.setExactAndAllowWhileIdle(
                AlarmManager.RTC_WAKEUP,
                timeMillis,
                pendingIntent
            )
            
            Log.d(TAG, "Reminder set for $title at $timeMillis")
        } catch (e: SecurityException) {
            Log.e(TAG, "Permission denied for setting exact alarm", e)
            throw e
        } catch (e: Exception) {
            Log.e(TAG, "Failed to set reminder", e)
            throw e
        }
    }
    
    /**
     * Cancel a reminder
     */
    fun cancelReminder(title: String) {
        try {
            val intent = Intent(ACTION_REMINDER)
            val pendingIntent = PendingIntent.getBroadcast(
                context,
                title.hashCode(),
                intent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
            
            alarmManager.cancel(pendingIntent)
            Log.d(TAG, "Reminder cancelled for $title")
        } catch (e: Exception) {
            Log.e(TAG, "Failed to cancel reminder", e)
        }
    }
}

