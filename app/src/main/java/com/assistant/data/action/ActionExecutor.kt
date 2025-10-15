package com.assistant.data.action

import android.content.Context
import android.util.Log
import com.assistant.data.datasource.NotesDataSource
import com.assistant.domain.model.ActionResult
import com.assistant.domain.model.AssistantAction
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Executes parsed assistant actions
 */
@Singleton
class ActionExecutor @Inject constructor(
    @ApplicationContext private val context: Context,
    private val reminderManager: ReminderManager,
    private val appLauncher: AppLauncher,
    private val notesDataSource: NotesDataSource
) {
    companion object {
        private const val TAG = "ActionExecutor"
    }
    
    /**
     * Execute an action and return the result
     */
    suspend fun execute(action: AssistantAction): ActionResult {
        Log.d(TAG, "Executing action: ${action::class.simpleName}")
        
        return try {
            when (action) {
                is AssistantAction.SetReminder -> executeSetReminder(action)
                is AssistantAction.SendMessage -> executeSendMessage(action)
                is AssistantAction.OpenApp -> executeOpenApp(action)
                is AssistantAction.CreateNote -> executeCreateNote(action)
                is AssistantAction.AddCalendarEvent -> executeAddCalendarEvent(action)
                is AssistantAction.SearchContacts -> executeSearchContacts(action)
                is AssistantAction.MakeCall -> executeMakeCall(action)
                is AssistantAction.NoAction -> ActionResult(action, true, "No action required")
            }
        } catch (e: Exception) {
            Log.e(TAG, "Failed to execute action", e)
            ActionResult(
                action = action,
                success = false,
                message = "Failed: ${e.message}"
            )
        }
    }
    
    private suspend fun executeSetReminder(action: AssistantAction.SetReminder): ActionResult {
        return try {
            reminderManager.setReminder(
                title = action.title,
                timeMillis = action.timeMillis,
                description = action.description
            )
            ActionResult(
                action = action,
                success = true,
                message = "Reminder set for ${action.title}"
            )
        } catch (e: Exception) {
            ActionResult(action, false, "Failed to set reminder: ${e.message}")
        }
    }
    
    private fun executeSendMessage(action: AssistantAction.SendMessage): ActionResult {
        // In a real app, this would integrate with messaging APIs
        // For now, we'll just return a success indicator
        return ActionResult(
            action = action,
            success = true,
            message = "Message prepared for ${action.recipient}"
        )
    }
    
    private fun executeOpenApp(action: AssistantAction.OpenApp): ActionResult {
        return try {
            val launched = if (action.packageName.isNotEmpty()) {
                appLauncher.launchApp(action.packageName)
            } else {
                appLauncher.launchAppByName(action.appName)
            }
            
            if (launched) {
                ActionResult(action, true, "Opened ${action.appName}")
            } else {
                ActionResult(action, false, "Could not find app: ${action.appName}")
            }
        } catch (e: Exception) {
            ActionResult(action, false, "Failed to open app: ${e.message}")
        }
    }
    
    private suspend fun executeCreateNote(action: AssistantAction.CreateNote): ActionResult {
        return try {
            val note = notesDataSource.createNote(
                title = action.title,
                content = action.content
            )
            ActionResult(
                action = action,
                success = true,
                message = "Note created: ${note.title}",
                data = note
            )
        } catch (e: Exception) {
            ActionResult(action, false, "Failed to create note: ${e.message}")
        }
    }
    
    private fun executeAddCalendarEvent(action: AssistantAction.AddCalendarEvent): ActionResult {
        // In a real app, this would use CalendarContract to add events
        // Requires WRITE_CALENDAR permission
        return ActionResult(
            action = action,
            success = true,
            message = "Calendar event prepared: ${action.title}"
        )
    }
    
    private fun executeSearchContacts(action: AssistantAction.SearchContacts): ActionResult {
        return ActionResult(
            action = action,
            success = true,
            message = "Searching contacts for: ${action.query}"
        )
    }
    
    private fun executeMakeCall(action: AssistantAction.MakeCall): ActionResult {
        // In a real app, this would use Intent.ACTION_CALL
        // Requires CALL_PHONE permission
        return ActionResult(
            action = action,
            success = true,
            message = "Call prepared for ${action.contactName ?: action.phoneNumber}"
        )
    }
}

