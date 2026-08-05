package com.assistant.data.voice

import android.content.Context
import android.speech.tts.TextToSpeech
import android.speech.tts.UtteranceProgressListener
import android.util.Log
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.receiveAsFlow
import java.util.Locale
import java.util.UUID
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Manager for text-to-speech functionality
 */
@Singleton
class TextToSpeechManager @Inject constructor(
    @ApplicationContext private val context: Context
) {
    companion object {
        private const val TAG = "TextToSpeechManager"
    }

    private var tts: TextToSpeech? = null
    private var isInitialized = false
    private val statusChannel = Channel<TTSStatus>(Channel.BUFFERED)

    /**
     * Initialize TTS engine
     */
    suspend fun initialize(): Result<Unit> {
        return try {
            if (isInitialized) {
                return Result.success(Unit)
            }

            val initResult = Channel<Int>(1)

            tts = TextToSpeech(context) { status ->
                initResult.trySend(status)
            }

            val status = initResult.receive()

            if (status == TextToSpeech.SUCCESS) {
                tts?.language = Locale.getDefault()
                setupUtteranceListener()
                isInitialized = true
                Log.d(TAG, "TTS initialized successfully")
                Result.success(Unit)
            } else {
                Log.e(TAG, "TTS initialization failed")
                Result.failure(Exception("TTS initialization failed"))
            }
        } catch (e: Exception) {
            Log.e(TAG, "Error initializing TTS", e)
            Result.failure(e)
        }
    }

    /**
     * Speak the given text
     */
    suspend fun speak(
        text: String,
        queueMode: Int = TextToSpeech.QUEUE_FLUSH
    ): Result<Unit> {
        if (!isInitialized) {
            initialize()
        }

        return try {
            val utteranceId = UUID.randomUUID().toString()

            val result = tts?.speak(text, queueMode, null, utteranceId)

            if (result == TextToSpeech.SUCCESS) {
                Log.d(TAG, "Speaking: $text")
                Result.success(Unit)
            } else {
                Log.e(TAG, "Failed to speak text")
                Result.failure(Exception("Failed to speak text"))
            }
        } catch (e: Exception) {
            Log.e(TAG, "Error speaking text", e)
            Result.failure(e)
        }
    }

    /**
     * Stop speaking
     */
    fun stop() {
        tts?.stop()
    }

    /**
     * Check if TTS is speaking
     */
    fun isSpeaking(): Boolean {
        return tts?.isSpeaking ?: false
    }

    /**
     * Set speech rate (0.5 to 2.0, 1.0 is normal)
     */
    fun setSpeechRate(rate: Float) {
        tts?.setSpeechRate(rate)
    }

    /**
     * Set pitch (0.5 to 2.0, 1.0 is normal)
     */
    fun setPitch(pitch: Float) {
        tts?.setPitch(pitch)
    }

    /**
     * Get available voices for current language
     */
    fun getAvailableVoiceNames(): List<String> {
        return tts?.voices
            ?.filter { !it.isNetworkConnectionRequired }
            ?.map { it.name }
            ?.distinct()
            ?: emptyList()
    }

    /**
     * Set active TTS voice by voice name
     */
    fun setVoice(voiceName: String): Boolean {
        val targetVoice = tts?.voices?.find { it.name == voiceName } ?: return false
        tts?.voice = targetVoice
        Log.d(TAG, "Voice set to: $voiceName")
        return true
    }

    /**
     * Set language
     */
    fun setLanguage(locale: Locale): Int {
        return tts?.setLanguage(locale) ?: TextToSpeech.LANG_NOT_SUPPORTED
    }

    /**
     * Get TTS status updates as Flow
     */
    fun getStatusFlow(): Flow<TTSStatus> {
        return statusChannel.receiveAsFlow()
    }

    /**
     * Release TTS resources
     */
    fun shutdown() {
        tts?.stop()
        tts?.shutdown()
        tts = null
        isInitialized = false
        statusChannel.close()
    }

    private fun setupUtteranceListener() {
        tts?.setOnUtteranceProgressListener(object : UtteranceProgressListener() {
            override fun onStart(utteranceId: String?) {
                Log.d(TAG, "Utterance started: $utteranceId")
                statusChannel.trySend(TTSStatus.Started(utteranceId ?: ""))
            }

            override fun onDone(utteranceId: String?) {
                Log.d(TAG, "Utterance done: $utteranceId")
                statusChannel.trySend(TTSStatus.Done(utteranceId ?: ""))
            }

            @Deprecated("Deprecated in Java")
            override fun onError(utteranceId: String?) {
                Log.e(TAG, "Utterance error: $utteranceId")
                statusChannel.trySend(TTSStatus.Error(utteranceId ?: "", "Unknown error"))
            }

            override fun onError(utteranceId: String?, errorCode: Int) {
                Log.e(TAG, "Utterance error: $utteranceId, code: $errorCode")
                statusChannel.trySend(TTSStatus.Error(utteranceId ?: "", "Error code: $errorCode"))
            }
        })
    }
}

/**
 * TTS status updates
 */
sealed class TTSStatus {
    data class Started(val utteranceId: String) : TTSStatus()
    data class Done(val utteranceId: String) : TTSStatus()
    data class Error(val utteranceId: String, val message: String) : TTSStatus()
}

