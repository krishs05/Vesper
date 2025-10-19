package com.assistant.data.ai

import android.content.Context
import android.util.Log
import com.assistant.data.preferences.ModelPreferences
import com.assistant.domain.model.AIRequest
import com.assistant.domain.model.AIResponse
import com.assistant.domain.model.FinishReason
import dagger.hilt.android.qualifiers.ApplicationContext
// Native llama.cpp implementation
// import com.google.mediapipe.tasks.genai.llminference.LlmInference  // Fallback only
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import java.io.File
import java.io.FileOutputStream
import java.io.IOException
import javax.inject.Inject
import javax.inject.Singleton

/**
 * GGUF Model Manager for handling local GGUF model inference
 *
 * This provides a bridge between the existing GeminiNanoClient interface
 * and GGUF model inference capabilities.
 */
@Singleton
class GGUFModelManager @Inject constructor(
    @ApplicationContext private val context: Context,
    private val modelPreferences: ModelPreferences
) {
    companion object {
        private const val TAG = "GGUFModelManager"
        private const val MODELS_DIR = "models"
        private const val CUSTOM_MODELS_FILE = "custom_models.txt"
        private const val TEMP_FILE_SUFFIX = ".tmp"
    }

    /**
     * Download state for pause/resume functionality
     */
    enum class DownloadState {
        IDLE, DOWNLOADING, PAUSED, COMPLETED, FAILED
    }

    data class DownloadProgress(
        val bytesDownloaded: Long = 0L,
        val totalBytes: Long = 0L,
        val state: DownloadState = DownloadState.IDLE
    ) {
        val progress: Float
            get() = if (totalBytes > 0) bytesDownloaded.toFloat() / totalBytes.toFloat() else 0f
    }

    private var currentModel: GGUFModel? = null
    private val modelsDir = File(context.filesDir, MODELS_DIR)
    private val httpClient = OkHttpClient.Builder()
        .followRedirects(true)
        .build()

    // Native llama.cpp inference
    private var llamaInference: LlamaInference? = null

    // Download state management
    private val downloadStates = mutableMapOf<String, DownloadProgress>()
    private val downloadCancellations = mutableMapOf<String, Boolean>()

    // Model loading mutex to prevent concurrent model loads
    private val modelLoadMutex = Mutex()

    init {
        modelsDir.mkdirs()
    }

    /**
     * Custom model configuration
     */
    data class CustomModel(
        val id: String,
        val displayName: String,
        val fileName: String,
        val url: String,
        val size: String = "Unknown"
    ) {
        val quantization: Quantization?
            get() = Quantization.fromFileName(fileName)

        val quantizationDisplay: String
            get() = quantization?.displayName ?: "Unknown"
    }

    private val customModelsFile = File(modelsDir, CUSTOM_MODELS_FILE)
    private val _customModels = mutableListOf<CustomModel>()

    /**
     * Get all custom models
     */
    fun getCustomModels(): List<CustomModel> {
        if (_customModels.isEmpty()) {
            loadCustomModels()
        }
        return _customModels.toList()
    }

    /**
     * Add a custom model from HuggingFace URL
     */
    fun addCustomModel(displayName: String, huggingFaceUrl: String): Result<CustomModel> {
        return try {
            // Parse HuggingFace URL to extract filename
            // Format: https://huggingface.co/{user}/{repo}/resolve/main/{filename}
            val fileName = huggingFaceUrl.substringAfterLast("/")
            if (fileName.isBlank() || !fileName.endsWith(".gguf", ignoreCase = true)) {
                return Result.failure(IllegalArgumentException("Invalid GGUF URL. Must end with .gguf"))
            }

            val id = fileName.replace(".gguf", "", ignoreCase = true)
            val customModel = CustomModel(
                id = id,
                displayName = displayName,
                fileName = fileName,
                url = huggingFaceUrl
            )

            _customModels.add(customModel)
            saveCustomModels()
            Result.success(customModel)
        } catch (e: Exception) {
            Log.e(TAG, "Failed to add custom model", e)
            Result.failure(e)
        }
    }

    /**
     * Remove a custom model
     */
    fun removeCustomModel(customModel: CustomModel): Result<Unit> {
        return try {
            _customModels.remove(customModel)
            saveCustomModels()
            // Also delete the file if it exists
            val modelFile = File(modelsDir, customModel.fileName)
            if (modelFile.exists()) {
                modelFile.delete()
            }
            Result.success(Unit)
        } catch (e: Exception) {
            Log.e(TAG, "Failed to remove custom model", e)
            Result.failure(e)
        }
    }

    /**
     * Download a custom model
     */
    suspend fun downloadCustomModel(customModel: CustomModel, onProgress: (Float) -> Unit = {}): Flow<Result<Float>> = flow {
        try {
            val modelFile = File(modelsDir, customModel.fileName)

            if (modelFile.exists()) {
                Log.d(TAG, "${customModel.displayName} already downloaded")
                emit(Result.success(1.0f))
                return@flow
            }

            Log.d(TAG, "Starting download of ${customModel.displayName} from ${customModel.url}")

            val request = Request.Builder()
                .url(customModel.url)
                .build()

            val response = httpClient.newCall(request).execute()

            if (!response.isSuccessful) {
                throw IOException("Failed to download: ${response.code}")
            }

            val body = response.body ?: throw IOException("Empty response body")
            val contentLength = body.contentLength()

            val outputStream = FileOutputStream(modelFile)
            val inputStream = body.byteStream()

            val buffer = ByteArray(8192)
            var bytesRead: Int
            var totalBytesRead = 0L

            while (inputStream.read(buffer).also { bytesRead = it } != -1) {
                outputStream.write(buffer, 0, bytesRead)
                totalBytesRead += bytesRead

                if (contentLength > 0) {
                    val progress = totalBytesRead.toFloat() / contentLength.toFloat()
                    onProgress(progress)
                    emit(Result.success(progress))
                }
            }

            outputStream.flush()
            outputStream.close()
            inputStream.close()

            Log.d(TAG, "Downloaded ${customModel.displayName}")
            emit(Result.success(1.0f))
        } catch (e: Exception) {
            Log.e(TAG, "Failed to download custom model", e)
            emit(Result.failure(e))
        }
    }.flowOn(Dispatchers.IO)

    /**
     * Load a custom model
     */
    suspend fun loadCustomModel(customModel: CustomModel): Result<Unit> = withContext(Dispatchers.IO) {
        try {
            val modelFile = File(modelsDir, customModel.fileName)
            if (!modelFile.exists()) {
                return@withContext Result.failure(Exception("Model not downloaded"))
            }

            // Unload current model if any
            unloadModel()

            Log.d(TAG, "Loading custom GGUF model ${customModel.displayName} from ${modelFile.absolutePath}")

            // Create native llama.cpp inference instance
            llamaInference = LlamaInference()

            // Get CPU core count
            val cpuCores = try {
                llamaInference!!.getCpuCoreCount()
            } catch (e: Exception) {
                Log.w(TAG, "Failed to get CPU core count, defaulting to 1", e)
                1
            }

            // Get user preferences
            val preferredThreadCount = modelPreferences.threadCount.first()
            val contextLength = modelPreferences.contextLength.first()
            val threadCount = preferredThreadCount.coerceIn(1, cpuCores)

            Log.d(TAG, "CPU cores: $cpuCores, using $threadCount threads")

            // Load the model
            val loaded = llamaInference!!.loadModel(
                modelPath = modelFile.absolutePath,
                nCtx = contextLength,
                nThreads = threadCount,
                nGpuLayers = 0
            )

            if (!loaded) {
                llamaInference = null
                return@withContext Result.failure(
                    Exception("Failed to load custom GGUF model. Check if native libraries are built correctly.")
                )
            }

            currentModel = GGUFModel(null, llamaInference!!, customModel)
            Log.d(TAG, "Successfully loaded custom GGUF model ${customModel.displayName}")
            Result.success(Unit)
        } catch (e: Exception) {
            Log.e(TAG, "Failed to load custom GGUF model: ${e.message}", e)
            Result.failure(e)
        }
    }

    /**
     * Check if a custom model is downloaded
     */
    fun isCustomModelDownloaded(customModel: CustomModel): Boolean {
        return File(modelsDir, customModel.fileName).exists()
    }

    private fun loadCustomModels() {
        if (!customModelsFile.exists()) return

        try {
            customModelsFile.readLines().forEach { line ->
                val parts = line.split("|")
                if (parts.size >= 4) {
                    _customModels.add(
                        CustomModel(
                            id = parts[0],
                            displayName = parts[1],
                            fileName = parts[2],
                            url = parts[3],
                            size = if (parts.size > 4) parts[4] else "Unknown"
                        )
                    )
                }
            }
        } catch (e: Exception) {
            Log.e(TAG, "Failed to load custom models", e)
        }
    }

    private fun saveCustomModels() {
        try {
            customModelsFile.writeText(
                _customModels.joinToString("\n") { model ->
                    "${model.id}|${model.displayName}|${model.fileName}|${model.url}|${model.size}"
                }
            )
        } catch (e: Exception) {
            Log.e(TAG, "Failed to save custom models", e)
        }
    }

    /**
     * Model quantization types
     */
    enum class Quantization(val displayName: String, val description: String) {
        Q2_K("Q2_K", "Smallest size, lower quality"),
        Q3_K_S("Q3_K_S", "Very small, low quality"),
        Q3_K_M("Q3_K_M", "Small, acceptable quality"),
        Q3_K_L("Q3_K_L", "Small, good quality"),
        Q4_0("Q4_0", "Legacy, medium quality"),
        Q4_K_S("Q4_K_S", "Medium size, good quality"),
        Q4_K_M("Q4_K_M", "Recommended - balanced quality/size"),
        Q5_0("Q5_0", "Legacy, high quality"),
        Q5_K_S("Q5_K_S", "Large, very good quality"),
        Q5_K_M("Q5_K_M", "Large, excellent quality"),
        Q6_K("Q6_K", "Very large, near-perfect quality"),
        Q8_0("Q8_0", "Huge, highest quality"),
        F16("F16", "Full precision, largest size"),
        F32("F32", "Maximum precision");

        companion object {
            fun fromFileName(fileName: String): Quantization? {
                return values().find { fileName.contains(it.name, ignoreCase = true) }
            }
        }
    }

    /**
     * Available GGUF models with HuggingFace download URLs
     */
    enum class ModelType(
        val fileName: String,
        val displayName: String,
        val size: String,
        val downloadUrl: String,
        val quantization: Quantization
    ) {
        TINY_LLAMA(
            "tinyllama-1.1b-chat-v1.0.Q4_K_M.gguf",
            "TinyLlama 1.1B",
            "669MB",
            "https://huggingface.co/TheBloke/TinyLlama-1.1B-Chat-v1.0-GGUF/resolve/main/tinyllama-1.1b-chat-v1.0.Q4_K_M.gguf",
            Quantization.Q4_K_M
        ),
        PHI_2(
            "phi-2.Q4_K_M.gguf",
            "Phi-2",
            "1.6GB",
            "https://huggingface.co/TheBloke/phi-2-GGUF/resolve/main/phi-2.Q4_K_M.gguf",
            Quantization.Q4_K_M
        ),
        MISTRAL_7B(
            "mistral-7b-instruct-v0.2.Q4_K_M.gguf",
            "Mistral 7B",
            "4.4GB",
            "https://huggingface.co/TheBloke/Mistral-7B-Instruct-v0.2-GGUF/resolve/main/mistral-7b-instruct-v0.2.Q4_K_M.gguf",
            Quantization.Q4_K_M
        ),
        LLAMA_2_7B(
            "llama-2-7b-chat.Q4_K_M.gguf",
            "Llama 2 7B",
            "4.1GB",
            "https://huggingface.co/TheBloke/Llama-2-7B-Chat-GGUF/resolve/main/llama-2-7b-chat.Q4_K_M.gguf",
            Quantization.Q4_K_M
        )
    }

    /**
     * Check if a model is downloaded
     */
    fun isModelDownloaded(modelType: ModelType): Boolean {
        return File(modelsDir, modelType.fileName).exists()
    }

    /**
     * Get download progress for a model
     */
    fun getDownloadProgress(modelType: ModelType): DownloadProgress {
        return downloadStates[modelType.fileName] ?: DownloadProgress()
    }

    /**
     * Pause an ongoing download
     */
    fun pauseDownload(modelType: ModelType) {
        downloadCancellations[modelType.fileName] = true
        downloadStates[modelType.fileName] = downloadStates[modelType.fileName]?.copy(
            state = DownloadState.PAUSED
        ) ?: DownloadProgress(state = DownloadState.PAUSED)
        Log.d(TAG, "Pausing download of ${modelType.displayName}")
    }

    /**
     * Resume a paused download
     */
    suspend fun resumeDownload(modelType: ModelType, onProgress: (Float) -> Unit = {}): Flow<Result<Float>> {
        return downloadModelWithResume(modelType, onProgress)
    }

    /**
     * Cancel a download and delete partial files
     */
    fun cancelDownload(modelType: ModelType) {
        downloadCancellations[modelType.fileName] = true
        downloadStates.remove(modelType.fileName)

        // Delete temp file
        val tempFile = File(modelsDir, modelType.fileName + TEMP_FILE_SUFFIX)
        if (tempFile.exists()) {
            tempFile.delete()
            Log.d(TAG, "Deleted temp file for ${modelType.displayName}")
        }
    }

    /**
     * Download a model from HuggingFace (legacy method - calls resumable version)
     */
    suspend fun downloadModel(modelType: ModelType, onProgress: (Float) -> Unit = {}): Flow<Result<Float>> {
        return downloadModelWithResume(modelType, onProgress)
    }

    /**
     * Download a model with pause/resume support
     */
    private suspend fun downloadModelWithResume(
        modelType: ModelType,
        onProgress: (Float) -> Unit = {}
    ): Flow<Result<Float>> = flow {
        try {
            val modelFile = File(modelsDir, modelType.fileName)
            val tempFile = File(modelsDir, modelType.fileName + TEMP_FILE_SUFFIX)

            // Skip if already downloaded
            if (modelFile.exists()) {
                Log.d(TAG, "${modelType.displayName} already downloaded")
                downloadStates[modelType.fileName] = DownloadProgress(
                    state = DownloadState.COMPLETED
                )
                emit(Result.success(1.0f))
                return@flow
            }

            // Reset cancellation flag
            downloadCancellations[modelType.fileName] = false

            // Determine resume point
            val existingBytes = if (tempFile.exists()) tempFile.length() else 0L
            Log.d(TAG, "Starting download of ${modelType.displayName} from byte $existingBytes")

            // Build request with Range header for resume
            val requestBuilder = Request.Builder()
                .url(modelType.downloadUrl)

            if (existingBytes > 0) {
                requestBuilder.addHeader("Range", "bytes=$existingBytes-")
                Log.d(TAG, "Resuming download from byte $existingBytes")
            }

            val response = httpClient.newCall(requestBuilder.build()).execute()

            if (!response.isSuccessful && response.code != 206) {
                throw IOException("Failed to download: ${response.code}")
            }

            val body = response.body ?: throw IOException("Empty response body")
            val contentLength = if (response.code == 206) {
                // Partial content - get full size from Content-Range header
                response.header("Content-Range")?.let { range ->
                    // Format: "bytes start-end/total"
                    range.substringAfterLast("/").toLongOrNull()
                } ?: (body.contentLength() + existingBytes)
            } else {
                body.contentLength()
            }

            // Update download state
            downloadStates[modelType.fileName] = DownloadProgress(
                bytesDownloaded = existingBytes,
                totalBytes = contentLength,
                state = DownloadState.DOWNLOADING
            )

            // Open output stream in append mode if resuming
            val outputStream = FileOutputStream(tempFile, existingBytes > 0)
            val inputStream = body.byteStream()

            val buffer = ByteArray(8192)
            var bytesRead: Int
            var totalBytesRead = existingBytes

            while (inputStream.read(buffer).also { bytesRead = it } != -1) {
                // Check for cancellation
                if (downloadCancellations[modelType.fileName] == true) {
                    Log.d(TAG, "Download paused by user")
                    outputStream.flush()
                    outputStream.close()
                    inputStream.close()

                    downloadStates[modelType.fileName] = DownloadProgress(
                        bytesDownloaded = totalBytesRead,
                        totalBytes = contentLength,
                        state = DownloadState.PAUSED
                    )
                    emit(Result.failure(Exception("Download paused")))
                    return@flow
                }

                outputStream.write(buffer, 0, bytesRead)
                totalBytesRead += bytesRead

                if (contentLength > 0) {
                    val progress = totalBytesRead.toFloat() / contentLength.toFloat()

                    // Update state
                    downloadStates[modelType.fileName] = DownloadProgress(
                        bytesDownloaded = totalBytesRead,
                        totalBytes = contentLength,
                        state = DownloadState.DOWNLOADING
                    )

                    onProgress(progress)
                    emit(Result.success(progress))
                }
            }

            outputStream.flush()
            outputStream.close()
            inputStream.close()

            // Rename temp file to final file
            if (tempFile.renameTo(modelFile)) {
                Log.d(TAG, "Downloaded ${modelType.displayName}")
                downloadStates[modelType.fileName] = DownloadProgress(
                    bytesDownloaded = contentLength,
                    totalBytes = contentLength,
                    state = DownloadState.COMPLETED
                )
                emit(Result.success(1.0f))
            } else {
                throw IOException("Failed to rename temp file")
            }
        } catch (e: Exception) {
            Log.e(TAG, "Failed to download model", e)
            downloadStates[modelType.fileName] = downloadStates[modelType.fileName]?.copy(
                state = DownloadState.FAILED
            ) ?: DownloadProgress(state = DownloadState.FAILED)
            emit(Result.failure(e))
        }
    }.flowOn(Dispatchers.IO)

    /**
     * Load a GGUF model using native llama.cpp
     *
     * This uses JNI bindings to llama.cpp for full GGUF support.
     * Make sure native libraries are built before using this.
     */
    suspend fun loadModel(modelType: ModelType): Result<Unit> = withContext(Dispatchers.IO) {
        // Use mutex to prevent concurrent model loading
        modelLoadMutex.withLock {
            try {
                if (!isModelDownloaded(modelType)) {
                    return@withContext Result.failure(Exception("Model not downloaded"))
                }

                // Unload current model if any
                unloadModel()

            val modelFile = File(modelsDir, modelType.fileName)
            Log.d(TAG, "Loading GGUF model ${modelType.displayName} from ${modelFile.absolutePath}")

            // Create native llama.cpp inference instance
            llamaInference = LlamaInference()

            // Get CPU core count
            val cpuCores = try {
                llamaInference!!.getCpuCoreCount()
            } catch (e: Exception) {
                Log.w(TAG, "Failed to get CPU core count, defaulting to 1", e)
                1
            }

            // Get user preferences for context length
            val contextLength = modelPreferences.contextLength.first()

            // IMPORTANT: Force thread count to 1 to prevent OpenMP crashes
            // Multi-threading with llama.cpp on Android causes crashes during inference
            // This is a known issue with OpenMP on Android when using parallel batch processing
            val threadCount = 1
            Log.d(TAG, "CPU cores: $cpuCores, using $threadCount threads (forced to 1 for stability)")

            // Load the model
            val loaded = llamaInference!!.loadModel(
                modelPath = modelFile.absolutePath,
                nCtx = contextLength,
                nThreads = threadCount,
                nGpuLayers = 0 // CPU only for compatibility, set > 0 for GPU
            )

            if (!loaded) {
                llamaInference = null
                return@withContext Result.failure(
                    Exception("Failed to load GGUF model. Check if native libraries are built correctly.")
                )
            }

                currentModel = GGUFModel(modelType, llamaInference!!)
                Log.d(TAG, "Successfully loaded GGUF model ${modelType.displayName}")
                Result.success(Unit)
            } catch (e: Exception) {
                Log.e(TAG, "Failed to load GGUF model: ${e.message}", e)
                Result.failure(e)
            }
        }
    }

    /**
     * Unload current model
     */
    fun unloadModel() {
        llamaInference?.release()
        llamaInference = null
        currentModel = null
        Log.d(TAG, "Unloaded current model")
    }

    /**
     * Delete a downloaded model file
     */
    fun deleteModel(modelType: ModelType): Result<Unit> {
        return try {
            val modelFile = File(modelsDir, modelType.fileName)
            if (modelFile.exists() && !modelFile.delete()) {
                return Result.failure(IOException("Failed to delete ${modelType.fileName}"))
            }

            if (currentModel?.type == modelType) {
                currentModel = null
            }

            Result.success(Unit)
        } catch (e: Exception) {
            Log.e(TAG, "Failed to delete model", e)
            Result.failure(e)
        }
    }

    /**
     * Generate response using loaded GGUF model
     */
    suspend fun generate(request: AIRequest): Result<AIResponse> = withContext(Dispatchers.IO) {
        if (currentModel == null) {
            return@withContext Result.failure(Exception("No model loaded"))
        }

        try {
            val fullResponse = StringBuilder()

            // Collect all chunks from streaming
            generateStream(request).collect { result ->
                result.onSuccess { chunk ->
                    fullResponse.append(chunk)
                }.onFailure { e ->
                    throw e
                }
            }

            Result.success(
                AIResponse(
                    text = fullResponse.toString(),
                    finishReason = FinishReason.COMPLETE,
                    tokensUsed = fullResponse.toString().split(" ").size,
                    metadata = mapOf(
                        "model" to (currentModel!!.type?.fileName ?: currentModel!!.customModel?.fileName ?: "unknown"),
                        "inference_type" to "gguf"
                    )
                )
            )
        } catch (e: Exception) {
            Log.e(TAG, "GGUF inference failed", e)
            Result.failure(e)
        }
    }

    /**
     * Generate streaming response using native llama.cpp
     */
    fun generateStream(request: AIRequest): Flow<Result<String>> = flow {
        if (currentModel == null || llamaInference == null) {
            emit(Result.failure(Exception("No model loaded")))
            return@flow
        }

        coroutineScope {
            try {
                val prompt = buildPrompt(request)
                Log.d(TAG, "Started GGUF streaming inference with llama.cpp")

                // Create a channel to receive tokens from the callback
                val tokenChannel = Channel<String>(Channel.UNLIMITED)

                // Launch streaming in IO context
                val job = launch(Dispatchers.IO) {
                    try {
                        // Use streaming API with callback for each token
                        llamaInference!!.generateStream(
                            prompt = prompt,
                            nPredict = 512,
                            temperature = 0.7f,
                            topK = 40,
                            topP = 0.9f,
                            repeatPenalty = 1.1f
                        ) { token ->
                            // Send token to channel (non-suspending)
                            tokenChannel.trySend(token)
                        }
                        // Close channel when generation completes
                        tokenChannel.close()
                        Log.d(TAG, "GGUF streaming inference completed successfully")
                    } catch (e: Exception) {
                        Log.e(TAG, "GGUF streaming inference failed", e)
                        tokenChannel.close(e)
                    }
                }

                // Emit tokens as they arrive
                for (token in tokenChannel) {
                    emit(Result.success(token))
                }

                // Wait for job completion
                job.join()
            } catch (e: Exception) {
                Log.e(TAG, "GGUF streaming failed", e)
                emit(Result.failure<String>(e))
            }
        }
    }.flowOn(Dispatchers.IO)

    /**
     * Build prompt for GGUF model
     */
    private fun buildPrompt(request: AIRequest): String {
        val builder = StringBuilder()

        // System prompt
        request.systemPrompt?.let {
            builder.append("System: $it\n\n")
        }

        // Context
        if (request.retrievedContext.isNotEmpty()) {
            builder.append("Context:\n")
            request.retrievedContext.forEach { context ->
                builder.append("- ${context.content}\n")
            }
            builder.append("\n")
        }

        // Conversation history
        if (request.conversationHistory.isNotEmpty()) {
            request.conversationHistory.takeLast(5).forEach { message ->
                builder.append("${message.role}: ${message.content}\n")
            }
            builder.append("\n")
        }

        // Current prompt
        builder.append("User: ${request.prompt}\n")
        builder.append("Assistant:")

        return builder.toString()
    }

    /**
     * Get current loaded model info
     */
    fun getCurrentModel(): GGUFModel? = currentModel

    /**
     * Check if GGUF is available (has downloaded models)
     */
    fun isAvailable(): Boolean {
        return ModelType.values().any { isModelDownloaded(it) }
    }
}

/**
 * GGUF Model data class
 * Supports both built-in ModelType and custom models
 */
data class GGUFModel(
    val type: GGUFModelManager.ModelType? = null,
    val llamaInference: LlamaInference,
    val customModel: GGUFModelManager.CustomModel? = null,
    val loadedAt: Long = System.currentTimeMillis()
) {
    val displayName: String
        get() = type?.displayName ?: customModel?.displayName ?: "Unknown Model"
}
