package com.assistant.data.voice

import android.content.Context
import android.content.Intent
import android.os.Bundle
import android.speech.RecognitionListener
import android.speech.RecognizerIntent
import android.speech.SpeechRecognizer
import android.util.Log
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Manager for speech-to-text functionality using Android SpeechRecognizer
 */
@Singleton
class SpeechRecognizerManager @Inject constructor(
    @ApplicationContext private val context: Context
) {
    companion object {
        private const val TAG = "SpeechRecognizerManager"
    }
    
    private var speechRecognizer: SpeechRecognizer? = null
    private var isListening = false
    
    /**
     * Check if speech recognition is available
     */
    fun isAvailable(): Boolean {
        return SpeechRecognizer.isRecognitionAvailable(context)
    }
    
    /**
     * Start listening for speech
     * Returns a Flow emitting recognition results
     */
    fun startListening(): Flow<SpeechRecognitionResult> = callbackFlow {
        if (!isAvailable()) {
            trySend(SpeechRecognitionResult.Error("Speech recognition not available"))
            close()
            return@callbackFlow
        }
        
        speechRecognizer = SpeechRecognizer.createSpeechRecognizer(context)
        
        val recognitionListener = object : RecognitionListener {
            override fun onReadyForSpeech(params: Bundle?) {
                Log.d(TAG, "Ready for speech")
                trySend(SpeechRecognitionResult.ReadyForSpeech)
            }
            
            override fun onBeginningOfSpeech() {
                Log.d(TAG, "Beginning of speech")
                trySend(SpeechRecognitionResult.BeginningOfSpeech)
            }
            
            override fun onRmsChanged(rmsdB: Float) {
                // Voice activity detection - emit volume level
                trySend(SpeechRecognitionResult.RmsChanged(rmsdB))
            }
            
            override fun onBufferReceived(buffer: ByteArray?) {
                // Not used
            }
            
            override fun onEndOfSpeech() {
                Log.d(TAG, "End of speech")
                trySend(SpeechRecognitionResult.EndOfSpeech)
            }
            
            override fun onError(error: Int) {
                val errorMessage = getErrorMessage(error)
                Log.e(TAG, "Recognition error: $errorMessage")
                trySend(SpeechRecognitionResult.Error(errorMessage))
                close()
            }
            
            override fun onResults(results: Bundle?) {
                val matches = results?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)
                val confidence = results?.getFloatArray(SpeechRecognizer.CONFIDENCE_SCORES)
                
                if (!matches.isNullOrEmpty()) {
                    Log.d(TAG, "Recognition result: ${matches[0]}")
                    trySend(
                        SpeechRecognitionResult.Results(
                            text = matches[0],
                            confidence = confidence?.getOrNull(0) ?: 0f,
                            alternatives = matches
                        )
                    )
                }
                close()
            }
            
            override fun onPartialResults(partialResults: Bundle?) {
                val matches = partialResults?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)
                if (!matches.isNullOrEmpty()) {
                    Log.d(TAG, "Partial result: ${matches[0]}")
                    trySend(SpeechRecognitionResult.PartialResults(matches[0]))
                }
            }
            
            override fun onEvent(eventType: Int, params: Bundle?) {
                // Not used
            }
        }
        
        speechRecognizer?.setRecognitionListener(recognitionListener)
        
        val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
            putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
            putExtra(RecognizerIntent.EXTRA_PARTIAL_RESULTS, true)
            putExtra(RecognizerIntent.EXTRA_MAX_RESULTS, 5)
        }
        
        isListening = true
        speechRecognizer?.startListening(intent)
        
        awaitClose {
            stopListening()
        }
    }
    
    /**
     * Stop listening
     */
    fun stopListening() {
        if (isListening) {
            speechRecognizer?.stopListening()
            isListening = false
        }
    }
    
    /**
     * Cancel recognition
     */
    fun cancel() {
        if (isListening) {
            speechRecognizer?.cancel()
            isListening = false
        }
    }
    
    /**
     * Release resources
     */
    fun destroy() {
        speechRecognizer?.destroy()
        speechRecognizer = null
        isListening = false
    }
    
    private fun getErrorMessage(error: Int): String {
        return when (error) {
            SpeechRecognizer.ERROR_AUDIO -> "Audio recording error"
            SpeechRecognizer.ERROR_CLIENT -> "Client side error"
            SpeechRecognizer.ERROR_INSUFFICIENT_PERMISSIONS -> "Insufficient permissions"
            SpeechRecognizer.ERROR_NETWORK -> "Network error"
            SpeechRecognizer.ERROR_NETWORK_TIMEOUT -> "Network timeout"
            SpeechRecognizer.ERROR_NO_MATCH -> "No speech match"
            SpeechRecognizer.ERROR_RECOGNIZER_BUSY -> "Recognition service busy"
            SpeechRecognizer.ERROR_SERVER -> "Server error"
            SpeechRecognizer.ERROR_SPEECH_TIMEOUT -> "No speech input"
            else -> "Unknown error"
        }
    }
}

/**
 * Sealed class representing speech recognition results
 */
sealed class SpeechRecognitionResult {
    data object ReadyForSpeech : SpeechRecognitionResult()
    data object BeginningOfSpeech : SpeechRecognitionResult()
    data object EndOfSpeech : SpeechRecognitionResult()
    data class RmsChanged(val rmsdB: Float) : SpeechRecognitionResult()
    data class PartialResults(val text: String) : SpeechRecognitionResult()
    data class Results(
        val text: String,
        val confidence: Float,
        val alternatives: List<String>
    ) : SpeechRecognitionResult()
    data class Error(val message: String) : SpeechRecognitionResult()
}

