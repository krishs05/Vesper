package com.assistant.data.ai

import android.util.Log

/**
 * Native interface to llama.cpp for GGUF model inference
 *
 * This class provides JNI bindings to the native llama.cpp library.
 * The native implementation is located in app/src/main/cpp/
 */
class LlamaInference : AutoCloseable {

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

    private external fun nativeGetCpuCoreCount(): Int
    private external fun nativeLoadModel(modelPath: String, nCtx: Int, nThreads: Int, nGpuLayers: Int): Boolean
    private external fun nativeGenerate(prompt: String, nPredict: Int, temperature: Float, topK: Int, topP: Float, repeatPenalty: Float): String
    private external fun nativeGenerateStream(prompt: String, nPredict: Int, temperature: Float, topK: Int, topP: Float, repeatPenalty: Float, callback: (String) -> Unit)
    private external fun nativeStopGeneration()
    private external fun nativeTokenize(text: String): Int
    private external fun nativeRelease()

    fun getCpuCoreCount(): Int {
        ensureLibraryLoaded()
        return nativeGetCpuCoreCount()
    }

    fun loadModel(
        modelPath: String,
        nCtx: Int = 2048,
        nThreads: Int = 4,
        nGpuLayers: Int = 0
    ): Boolean {
        ensureLibraryLoaded()
        return nativeLoadModel(modelPath, nCtx, nThreads, nGpuLayers)
    }

    fun generate(
        prompt: String,
        nPredict: Int = 512,
        temperature: Float = 0.7f,
        topK: Int = 40,
        topP: Float = 0.9f,
        repeatPenalty: Float = 1.1f
    ): String {
        ensureLibraryLoaded()
        return nativeGenerate(prompt, nPredict, temperature, topK, topP, repeatPenalty)
    }

    fun generateStream(
        prompt: String,
        nPredict: Int = 512,
        temperature: Float = 0.7f,
        topK: Int = 40,
        topP: Float = 0.9f,
        repeatPenalty: Float = 1.1f,
        callback: (String) -> Unit
    ) {
        ensureLibraryLoaded()
        nativeGenerateStream(prompt, nPredict, temperature, topK, topP, repeatPenalty, callback)
    }

    fun stopGeneration() {
        if (libraryLoaded) {
            nativeStopGeneration()
        }
    }

    fun tokenize(text: String): Int {
        ensureLibraryLoaded()
        return nativeTokenize(text)
    }

    fun release() {
        if (libraryLoaded && nativeHandle != 0L) {
            nativeRelease()
        }
    }

    override fun close() {
        release()
    }

    fun isModelLoaded(): Boolean = nativeHandle != 0L
}
