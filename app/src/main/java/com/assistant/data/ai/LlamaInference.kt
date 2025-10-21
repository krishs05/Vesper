package com.assistant.data.ai

import android.util.Log

/**
 * Native interface to llama.cpp for GGUF model inference
 *
 * This class provides JNI bindings to the native llama.cpp library.
 * The native implementation is located in app/src/main/cpp/
 */
class LlamaInference {

    companion object {
        private const val TAG = "LlamaInference"

        @Volatile
        private var libraryLoaded = false
        private var loadError: Throwable? = null

        init {
            try {
                System.loadLibrary("llama-jni")
                libraryLoaded = true
                Log.d(TAG, "✓ Native llama-jni library loaded successfully")
            } catch (e: UnsatisfiedLinkError) {
                libraryLoaded = false
                loadError = e
                Log.e(TAG, "✗ CRITICAL: Failed to load llama-jni native library!", e)
                Log.e(TAG, "Error details: ${e.message}")
                Log.e(TAG, "This means GGUF models will NOT work!")
                Log.e(TAG, "Make sure native libraries are built. See docs/NATIVE_BUILD.md")
            } catch (e: Exception) {
                libraryLoaded = false
                loadError = e
                Log.e(TAG, "✗ Unexpected error loading llama-jni library", e)
            }
        }

        fun isLibraryLoaded(): Boolean = libraryLoaded
        fun getLoadError(): Throwable? = loadError
    }

    private var nativeHandle: Long = 0

    /**
     * Check if native library is loaded before calling native methods
     */
    private fun ensureLibraryLoaded() {
        if (!libraryLoaded) {
            val error = loadError ?: Exception("Native library not loaded")
            throw IllegalStateException(
                "Cannot use LlamaInference: Native library 'llama-jni' failed to load. " +
                "Make sure to build the native libraries first. " +
                "Error: ${error.message}", error
            )
        }
    }

    /**
     * Get the number of CPU cores available
     */
    external fun getCpuCoreCount(): Int

    /**
     * Load a GGUF model from the specified path
     *
     * @param modelPath Absolute path to the GGUF model file
     * @param nCtx Context length (default: 2048)
     * @param nThreads Number of threads to use (default: 4)
     * @param nGpuLayers Number of layers to offload to GPU (default: 0 for CPU only)
     * @return True if model loaded successfully
     */
    external fun loadModel(
        modelPath: String,
        nCtx: Int = 2048,
        nThreads: Int = 4,
        nGpuLayers: Int = 0
    ): Boolean

    /**
     * Generate text completion from the given prompt
     *
     * @param prompt Input text prompt
     * @param nPredict Maximum number of tokens to generate
     * @param temperature Sampling temperature (0.0 - 2.0)
     * @param topK Top-k sampling parameter
     * @param topP Top-p (nucleus) sampling parameter
     * @param repeatPenalty Repetition penalty (1.0 = no penalty)
     * @return Generated text
     */
    external fun generate(
        prompt: String,
        nPredict: Int = 512,
        temperature: Float = 0.7f,
        topK: Int = 40,
        topP: Float = 0.9f,
        repeatPenalty: Float = 1.1f
    ): String

    /**
     * Generate text with token-by-token callback
     *
     * @param prompt Input text prompt
     * @param nPredict Maximum number of tokens to generate
     * @param temperature Sampling temperature
     * @param topK Top-k sampling parameter
     * @param topP Top-p sampling parameter
     * @param repeatPenalty Repetition penalty
     * @param callback Lambda called for each generated token
     */
    external fun generateStream(
        prompt: String,
        nPredict: Int = 512,
        temperature: Float = 0.7f,
        topK: Int = 40,
        topP: Float = 0.9f,
        repeatPenalty: Float = 1.1f,
        callback: (String) -> Unit
    )

    /**
     * Stop ongoing generation
     */
    external fun stopGeneration()

    /**
     * Get the number of tokens in the given text
     */
    external fun tokenize(text: String): Int

    /**
     * Free the loaded model and release resources
     */
    external fun release()

    /**
     * Check if a model is currently loaded
     */
    fun isModelLoaded(): Boolean = nativeHandle != 0L
}
