package com.assistant.presentation.chat

import com.assistant.domain.model.Message

/**
 * State for the chat screen
 */
data class ChatState(
    val messages: List<Message> = emptyList(),
    val inputText: String = "",
    val isLoading: Boolean = false,
    val isListening: Boolean = false,
    val isSpeaking: Boolean = false,
    val error: String? = null,
    val streamingMessageId: String? = null,
    val partialTranscript: String? = null,
    val voiceAmplitude: Float = 0f,
    val currentModelName: String? = null,
    val activePersonaId: String = "default",
    val activeMode: com.assistant.domain.model.AssistantMode = com.assistant.domain.model.AssistantMode.CHAT
)

/**
 * User intents/actions
 */
sealed class ChatIntent {
    data class UpdateInputText(val text: String) : ChatIntent()
    data class SendMessage(val message: String) : ChatIntent()
    data object StartVoiceInput : ChatIntent()
    data object StopVoiceInput : ChatIntent()
    data object CancelVoiceInput : ChatIntent()
    data object ClearError : ChatIntent()
    data object LoadMessages : ChatIntent()
    data object NewChat : ChatIntent()
    data class SwitchModel(val modelType: com.assistant.data.ai.GGUFModelManager.ModelType) : ChatIntent()
    data class SelectPersona(val personaId: String) : ChatIntent()
    data class SelectMode(val mode: com.assistant.domain.model.AssistantMode) : ChatIntent()
    data class ToggleSpeech(val message: Message) : ChatIntent()
}

/**
 * Side effects
 */
sealed class ChatEffect {
    data class ShowToast(val message: String) : ChatEffect()
    object ScrollToBottom : ChatEffect()
    object NavigateToSettings : ChatEffect()
    object NavigateToModelManagement : ChatEffect()
}
