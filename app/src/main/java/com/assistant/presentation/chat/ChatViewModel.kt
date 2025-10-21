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
    private val ggufModelManager: GGUFModelManager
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
    }

    private fun observeModelChanges() {
        viewModelScope.launch {
            ggufModelManager.currentModelFlow.collect { model ->
                _state.value = _state.value.copy(
                    currentModelName = model?.displayName
                )
                Log.d(TAG, "Model state updated: ${model?.displayName ?: "No model loaded"}")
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
            is ChatIntent.ToggleSpeech -> toggleSpeech(intent.message)
        }
    }

    private fun updateInputText(text: String) {
        _state.value = _state.value.copy(inputText = text)
    }

    private fun sendMessage(message: String) {
        if (message.isBlank()) return

        viewModelScope.launch {
            _state.value = _state.value.copy(
                inputText = "",
                isLoading = true,
                error = null
            )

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

