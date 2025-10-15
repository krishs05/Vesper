package com.assistant.domain.model

/**
 * Sealed class representing actions the assistant can execute
 */
sealed class AssistantAction {
    data class SetReminder(
        val title: String,
        val timeMillis: Long,
        val description: String? = null
    ) : AssistantAction()
    
    data class SendMessage(
        val recipient: String,
        val message: String,
        val phoneNumber: String? = null
    ) : AssistantAction()
    
    data class OpenApp(
        val packageName: String,
        val appName: String
    ) : AssistantAction()
    
    data class CreateNote(
        val title: String,
        val content: String
    ) : AssistantAction()
    
    data class AddCalendarEvent(
        val title: String,
        val startTime: Long,
        val endTime: Long,
        val description: String? = null,
        val location: String? = null
    ) : AssistantAction()
    
    data class SearchContacts(
        val query: String
    ) : AssistantAction()
    
    data class MakeCall(
        val phoneNumber: String,
        val contactName: String? = null
    ) : AssistantAction()
    
    data object NoAction : AssistantAction()
}

/**
 * Result of action execution
 */
data class ActionResult(
    val action: AssistantAction,
    val success: Boolean,
    val message: String? = null,
    val data: Any? = null
)

