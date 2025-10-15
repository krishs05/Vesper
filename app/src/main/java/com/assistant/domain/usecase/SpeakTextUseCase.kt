package com.assistant.domain.usecase

import com.assistant.data.voice.TextToSpeechManager
import javax.inject.Inject

/**
 * Use case for text-to-speech
 */
class SpeakTextUseCase @Inject constructor(
    private val ttsManager: TextToSpeechManager
) {
    /**
     * Speak the given text
     */
    suspend operator fun invoke(text: String): Result<Unit> {
        return ttsManager.speak(text)
    }
    
    /**
     * Stop speaking
     */
    fun stop() {
        ttsManager.stop()
    }
    
    /**
     * Check if TTS is currently speaking
     */
    fun isSpeaking(): Boolean {
        return ttsManager.isSpeaking()
    }
    
    /**
     * Set speech rate
     */
    fun setSpeechRate(rate: Float) {
        ttsManager.setSpeechRate(rate)
    }
}

