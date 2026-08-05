package com.assistant.data.action

import android.util.Log
import com.assistant.domain.model.AssistantAction
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Parses AI responses to extract executable actions
 */
@Singleton
class ActionParser @Inject constructor() {
    companion object {
        private const val TAG = "ActionParser"
    }

    /**
     * Parse text to extract actions
     * Looks for action patterns in the AI response
     */
    fun parseActions(text: String): List<AssistantAction> {
        val actions = mutableListOf<AssistantAction>()
        val lowercaseText = text.lowercase()

        // Reminder patterns
        if (lowercaseText.contains("remind") || lowercaseText.contains("reminder")) {
            extractReminderAction(text)?.let { actions.add(it) }
        }

        // Note patterns
        if (lowercaseText.contains("note") || lowercaseText.contains("write down")) {
            extractNoteAction(text)?.let { actions.add(it) }
        }

        // Calendar patterns
        if (lowercaseText.contains("calendar") || lowercaseText.contains("event") || lowercaseText.contains(
                "meeting"
            )
        ) {
            extractCalendarAction(text)?.let { actions.add(it) }
        }

        // Message patterns
        if (lowercaseText.contains("send") || lowercaseText.contains("message") || lowercaseText.contains(
                "text"
            )
        ) {
            extractMessageAction(text)?.let { actions.add(it) }
        }

        // Call patterns
        if (lowercaseText.contains("call") || lowercaseText.contains("phone")) {
            extractCallAction(text)?.let { actions.add(it) }
        }

        // App launching patterns
        if (lowercaseText.contains("open") || lowercaseText.contains("launch")) {
            extractOpenAppAction(text)?.let { actions.add(it) }
        }

        Log.d(TAG, "Parsed ${actions.size} actions from text")
        return actions
    }

    private fun extractReminderAction(text: String): AssistantAction.SetReminder? {
        // Simple pattern matching - in production, use more sophisticated NLP
        val reminderPattern = Regex("remind.*?(?:about|to)\\s+([^.]+)")
        val match = reminderPattern.find(text.lowercase())

        return match?.let {
            val title = it.groupValues[1].trim()
            AssistantAction.SetReminder(
                title = title,
                timeMillis = System.currentTimeMillis() + (60 * 60 * 1000), // 1 hour from now
                description = null
            )
        }
    }

    private fun extractNoteAction(text: String): AssistantAction.CreateNote? {
        val notePattern = Regex("(?:note|write down|take a note)(?:\\s+to|\\s+for|:)?\\s+([^.]+)")
        val match = notePattern.find(text.lowercase())

        return match?.let {
            val content = it.groupValues[1].trim()
            if (content.isNotBlank()) {
                AssistantAction.CreateNote(
                    title = "Quick Note",
                    content = content
                )
            } else null
        }
    }

    private fun extractCalendarAction(text: String): AssistantAction.AddCalendarEvent? {
        val eventPattern = Regex("(?:event|meeting).*?(?:called|named|titled)\\s+([^.]+)")
        val match = eventPattern.find(text.lowercase())

        return match?.let {
            val title = it.groupValues[1].trim()
            AssistantAction.AddCalendarEvent(
                title = title,
                startTime = System.currentTimeMillis() + (24 * 60 * 60 * 1000), // Tomorrow
                endTime = System.currentTimeMillis() + (24 * 60 * 60 * 1000) + (60 * 60 * 1000), // +1 hour
                description = null,
                location = null
            )
        }
    }

    private fun extractMessageAction(text: String): AssistantAction.SendMessage? {
        val messagePattern = Regex("(?:send|message|text).*?(?:to)\\s+([\\w\\s]+)")
        val match = messagePattern.find(text.lowercase())

        return match?.let {
            val recipient = it.groupValues[1].trim()
            AssistantAction.SendMessage(
                recipient = recipient,
                message = "",
                phoneNumber = null
            )
        }
    }

    private fun extractCallAction(text: String): AssistantAction.MakeCall? {
        val callPattern = Regex("call\\s+([\\w\\s]+)")
        val match = callPattern.find(text.lowercase())

        return match?.let {
            val contactName = it.groupValues[1].trim()
            AssistantAction.MakeCall(
                phoneNumber = "",
                contactName = contactName
            )
        }
    }

    private fun extractOpenAppAction(text: String): AssistantAction.OpenApp? {
        val appPattern = Regex("(?:open|launch)\\s+([\\w\\s]+?)(?:\\s+app)?")
        val match = appPattern.find(text.lowercase())

        return match?.let {
            val appName = it.groupValues[1].trim()
            AssistantAction.OpenApp(
                packageName = "", // Will be resolved in executor
                appName = appName
            )
        }
    }
}

