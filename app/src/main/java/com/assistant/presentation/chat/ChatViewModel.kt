package com.assistant.presentation.chat

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.assistant.data.ai.GGUFModelManager
import com.assistant.data.voice.SpeechRecognitionResult
import com.assistant.domain.model.Message
import com.assistant.domain.model.Result
import com.assistant.domain.repository.ConversationRepository
import com.assistant.domain.usecase.SendMessageResult
import com.assistant.domain.usecase.SendMessageUseCase
import com.assistant.domain.usecase.SpeakTextUseCase
import com.assistant.domain.usecase.TranscribeAudioUseCase
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.launch
import javax.inject.Inject

/**
 * ViewModel for chat screen using MVI pattern
 */
@HiltViewModel
class ChatViewModel @Inject constructor(
    private val sendMessageUseCase: SendMessageUseCase,
    private val transcribeAudioUseCase: TranscribeAudioUseCase,
    private val speakTextUseCase: SpeakTextUseCase,
    private val conversationRepository: ConversationRepository,
    private val ggufModelManager: GGUFModelManager,
    private val modelPreferences: com.assistant.data.preferences.ModelPreferences,
    private val settingsDataStore: com.assistant.data.local.SettingsDataStore,
    private val imageGenerationClient: com.assistant.data.ai.ImageGenerationClient
) : ViewModel() {

    companion object {
        private const val TAG = "ChatViewModel"
    }

    private val _state = MutableStateFlow(ChatState())
    val state: StateFlow<ChatState> = _state.asStateFlow()

    private val _effects = Channel<ChatEffect>(Channel.BUFFERED)
    val effects = _effects.receiveAsFlow()

    init {
        loadMessages()
        observeModelChanges()
        observePersonaChanges()
        autoLoadModel()
    }

    private fun autoLoadModel() {
        viewModelScope.launch {
            ggufModelManager.autoLoadLastModel()
        }
    }

    private fun observeModelChanges() {
        viewModelScope.launch {
            kotlinx.coroutines.flow.combine(
                ggufModelManager.currentModelFlow,
                modelPreferences.activePersonaId,
                settingsDataStore.getSelectedCloudModelId()
            ) { localModel, personaId, cloudModelId ->
                val modelName = when {
                    localModel != null -> "${localModel.displayName} (Local)"
                    !cloudModelId.isNullOrBlank() -> {
                        val preset = com.assistant.domain.model.RemoteModelInfo.PRESETS.find { it.modelId == cloudModelId }
                        "${preset?.displayName ?: cloudModelId} (Cloud)"
                    }
                    else -> null
                }
                _state.value.copy(
                    currentModelName = modelName,
                    activePersonaId = personaId
                )
            }.collect { newState ->
                _state.value = newState
            }
        }
    }

    private fun observePersonaChanges() {
        viewModelScope.launch {
            modelPreferences.activePersonaId.collect { personaId ->
                _state.value = _state.value.copy(activePersonaId = personaId)
            }
        }
    }

    fun handleIntent(intent: ChatIntent) {
        when (intent) {
            is ChatIntent.UpdateInputText -> updateInputText(intent.text)
            is ChatIntent.SendMessage -> sendMessage(intent.message)
            is ChatIntent.StartVoiceInput -> startVoiceInput()
            is ChatIntent.StopVoiceInput -> stopVoiceInput()
            is ChatIntent.CancelVoiceInput -> cancelVoiceInput()
            is ChatIntent.ClearError -> clearError()
            is ChatIntent.LoadMessages -> loadMessages()
            is ChatIntent.NewChat -> startNewChat()
            is ChatIntent.SwitchModel -> switchModel(intent.modelType)
            is ChatIntent.SelectPersona -> selectPersona(intent.personaId)
            is ChatIntent.SelectMode -> selectMode(intent.mode)
            is ChatIntent.ToggleSpeech -> toggleSpeech(intent.message)
        }
    }

    private fun selectMode(mode: com.assistant.domain.model.AssistantMode) {
        _state.value = _state.value.copy(activeMode = mode)
        viewModelScope.launch {
            _effects.send(ChatEffect.ShowToast("Mode: ${mode.displayName}"))
        }
    }

    private fun startNewChat() {
        viewModelScope.launch {
            conversationRepository.clearAllMessages()
            _state.value = _state.value.copy(messages = emptyList(), error = null)
            _effects.send(ChatEffect.ShowToast("Started new chat"))
        }
    }

    private fun switchModel(modelType: com.assistant.data.ai.GGUFModelManager.ModelType) {
        viewModelScope.launch {
            _effects.send(ChatEffect.ShowToast("Loading ${modelType.displayName}..."))
            val result = ggufModelManager.loadModel(modelType)
            result.fold(
                onSuccess = {
                    _effects.send(ChatEffect.ShowToast("Switched to ${modelType.displayName}"))
                },
                onFailure = { error ->
                    _effects.send(ChatEffect.ShowToast("Failed to load model: ${error.message}"))
                }
            )
        }
    }

    private fun selectPersona(personaId: String) {
        viewModelScope.launch {
            modelPreferences.setPersonaId(personaId)
            _effects.send(ChatEffect.ShowToast("AI Persona updated"))
        }
    }

    private fun updateInputText(text: String) {
        _state.value = _state.value.copy(inputText = text)
    }

    private fun generateImage(prompt: String) {
        viewModelScope.launch {
            _effects.send(ChatEffect.ShowToast("Generating image with AI..."))

            // Save user prompt message
            val userMsg = com.assistant.domain.model.Message(
                content = "🎨 Imagine: $prompt",
                role = com.assistant.domain.model.MessageRole.USER
            )
            conversationRepository.saveMessage(userMsg)
            loadMessages()

            val providerId = settingsDataStore.getSelectedCloudProviderId().first()
            val providerType = if (providerId != null) com.assistant.domain.model.ProviderType.fromId(providerId) else com.assistant.domain.model.ProviderType.OPENROUTER

            val result = imageGenerationClient.generateImage(prompt, providerType)

            result.fold(
                onSuccess = { res ->
                    val imgContent = when {
                        res.imageUrl != null -> "![Generated Image](${res.imageUrl})\n\nPrompt: *$prompt*"
                        res.base64Data != null -> "![Generated Image](data:image/png;base64,${res.base64Data})\n\nPrompt: *$prompt*"
                        else -> "Image generated successfully."
                    }
                    val assistantMsg = com.assistant.domain.model.Message(
                        content = imgContent,
                        role = com.assistant.domain.model.MessageRole.ASSISTANT
                    )
                    conversationRepository.saveMessage(assistantMsg)
                    loadMessages()
                    _state.value = _state.value.copy(isLoading = false)
                },
                onFailure = { err ->
                    _state.value = _state.value.copy(
                        isLoading = false,
                        error = err.message ?: "Failed to generate image"
                    )
                }
            )
        }
    }

    private fun sendMessage(message: String) {
        if (message.isBlank()) return

        viewModelScope.launch {
            _state.value = _state.value.copy(
                inputText = "",
                isLoading = true,
                error = null
            )

            if (_state.value.activeMode == com.assistant.domain.model.AssistantMode.IMAGINE) {
                generateImage(message)
                return@launch
            }

            sendMessageUseCase(
                userMessage = message,
                conversationHistory = _state.value.messages
            ).collect { result ->
                when (result) {
                    is Result.Loading -> {
                        _state.value = _state.value.copy(isLoading = true)
                    }

                    is Result.Success -> {
                        handleSendMessageResult(result.data)
                    }

                    is Result.Error -> {
                        _state.value = _state.value.copy(
                            isLoading = false,
                            error = result.message ?: "Failed to send message"
                        )
                        _effects.send(ChatEffect.ShowToast(result.message ?: "Error occurred"))
                    }
                }
            }
        }
    }

    private suspend fun handleSendMessageResult(result: SendMessageResult) {
        when (result) {
            is SendMessageResult.UserMessageSaved -> {
                loadMessages()
                _effects.send(ChatEffect.ScrollToBottom)
            }

            is SendMessageResult.StreamingChunk -> {
                _state.value = _state.value.copy(
                    streamingMessageId = result.messageId
                )
                updateStreamingMessage(result.messageId, result.fullText)
            }

            is SendMessageResult.Complete -> {
                _state.value = _state.value.copy(
                    isLoading = false,
                    streamingMessageId = null
                )
                loadMessages()
                _effects.send(ChatEffect.ScrollToBottom)

                // Speak the response
                speakTextUseCase(result.assistantMessage.content)
            }
        }
    }

    private fun updateStreamingMessage(messageId: String, text: String) {
        val currentMessages = _state.value.messages.toMutableList()
        val existingIndex = currentMessages.indexOfFirst { it.id == messageId }

        val streamingMessage = Message(
            id = messageId,
            content = text,
            role = com.assistant.domain.model.MessageRole.ASSISTANT,
            isStreaming = true
        )

        if (existingIndex >= 0) {
            currentMessages[existingIndex] = streamingMessage
        } else {
            currentMessages.add(streamingMessage)
        }

        _state.value = _state.value.copy(messages = currentMessages)
    }

    private fun startVoiceInput() {
        if (!transcribeAudioUseCase.isAvailable()) {
            viewModelScope.launch {
                _effects.send(ChatEffect.ShowToast("Speech recognition not available"))
            }
            return
        }

        viewModelScope.launch {
            _state.value = _state.value.copy(
                isListening = true,
                partialTranscript = null
            )

            transcribeAudioUseCase().collect { result ->
                when (result) {
                    is SpeechRecognitionResult.ReadyForSpeech -> {
                        Log.d(TAG, "Ready for speech")
                    }

                    is SpeechRecognitionResult.BeginningOfSpeech -> {
                        Log.d(TAG, "Speech started")
                    }

                    is SpeechRecognitionResult.RmsChanged -> {
                        _state.value = _state.value.copy(voiceAmplitude = result.rmsdB)
                    }

                    is SpeechRecognitionResult.PartialResults -> {
                        _state.value = _state.value.copy(partialTranscript = result.text)
                    }

                    is SpeechRecognitionResult.Results -> {
                        _state.value = _state.value.copy(
                            isListening = false,
                            inputText = result.text,
                            partialTranscript = null
                        )
                        // Auto-send the transcribed text
                        sendMessage(result.text)
                    }

                    is SpeechRecognitionResult.EndOfSpeech -> {
                        _state.value = _state.value.copy(isListening = false)
                    }

                    is SpeechRecognitionResult.Error -> {
                        _state.value = _state.value.copy(
                            isListening = false,
                            partialTranscript = null,
                            error = result.message
                        )
                        _effects.send(ChatEffect.ShowToast(result.message))
                    }
                }
            }
        }
    }

    private fun stopVoiceInput() {
        transcribeAudioUseCase.stop()
        _state.value = _state.value.copy(
            isListening = false,
            partialTranscript = null
        )
    }

    private fun cancelVoiceInput() {
        transcribeAudioUseCase.cancel()
        _state.value = _state.value.copy(
            isListening = false,
            inputText = "",
            partialTranscript = null
        )
    }

    private fun toggleSpeech(message: Message) {
        viewModelScope.launch {
            if (speakTextUseCase.isSpeaking()) {
                speakTextUseCase.stop()
                _state.value = _state.value.copy(isSpeaking = false)
            } else {
                _state.value = _state.value.copy(isSpeaking = true)
                speakTextUseCase(message.content)
                _state.value = _state.value.copy(isSpeaking = false)
            }
        }
    }

    private fun clearError() {
        _state.value = _state.value.copy(error = null)
    }

    private fun loadMessages() {
        viewModelScope.launch {
            conversationRepository.getRecentMessages(50).collect { messages ->
                _state.value = _state.value.copy(
                    messages = messages.reversed() // Show oldest first
                )
            }
        }
    }
}

