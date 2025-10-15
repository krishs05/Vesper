package com.assistant.domain.usecase

import com.assistant.data.voice.SpeechRecognitionResult
import com.assistant.data.voice.SpeechRecognizerManager
import kotlinx.coroutines.flow.Flow
import javax.inject.Inject

/**
 * Use case for transcribing audio to text
 */
class TranscribeAudioUseCase @Inject constructor(
    private val speechRecognizerManager: SpeechRecognizerManager
) {
    /**
     * Start listening and transcribing audio
     */
    operator fun invoke(): Flow<SpeechRecognitionResult> {
        return speechRecognizerManager.startListening()
    }
    
    /**
     * Stop listening
     */
    fun stop() {
        speechRecognizerManager.stopListening()
    }
    
    /**
     * Cancel recognition
     */
    fun cancel() {
        speechRecognizerManager.cancel()
    }
    
    /**
     * Check if speech recognition is available
     */
    fun isAvailable(): Boolean {
        return speechRecognizerManager.isAvailable()
    }
}

