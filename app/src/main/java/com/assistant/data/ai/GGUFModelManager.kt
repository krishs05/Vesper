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
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOn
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
    }

    private var currentModel: GGUFModel? = null
    private val modelsDir = File(context.filesDir, MODELS_DIR)
    private val httpClient = OkHttpClient.Builder()
        .followRedirects(true)
        .build()

    // Native llama.cpp inference
    private var llamaInference: LlamaInference? = null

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
    )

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
     * Available GGUF models with HuggingFace download URLs
     */
    enum class ModelType(
        val fileName: String,
        val displayName: String,
        val size: String,
        val downloadUrl: String
    ) {
        TINY_LLAMA(
            "tinyllama-1.1b-chat-v1.0.Q4_K_M.gguf",
            "TinyLlama 1.1B",
            "669MB",
            "https://huggingface.co/TheBloke/TinyLlama-1.1B-Chat-v1.0-GGUF/resolve/main/tinyllama-1.1b-chat-v1.0.Q4_K_M.gguf"
        ),
        PHI_2(
            "phi-2.Q4_K_M.gguf",
            "Phi-2",
            "1.6GB",
            "https://huggingface.co/TheBloke/phi-2-GGUF/resolve/main/phi-2.Q4_K_M.gguf"
        ),
        MISTRAL_7B(
            "mistral-7b-instruct-v0.2.Q4_K_M.gguf",
            "Mistral 7B",
            "4.4GB",
            "https://huggingface.co/TheBloke/Mistral-7B-Instruct-v0.2-GGUF/resolve/main/mistral-7b-instruct-v0.2.Q4_K_M.gguf"
        ),
        LLAMA_2_7B(
            "llama-2-7b-chat.Q4_K_M.gguf",
            "Llama 2 7B",
            "4.1GB",
            "https://huggingface.co/TheBloke/Llama-2-7B-Chat-GGUF/resolve/main/llama-2-7b-chat.Q4_K_M.gguf"
        )
    }

    /**
     * Check if a model is downloaded
     */
    fun isModelDownloaded(modelType: ModelType): Boolean {
        return File(modelsDir, modelType.fileName).exists()
    }

    /**
     * Get download progress for a model (mock implementation)
     */
    fun getDownloadProgress(modelType: ModelType): Float {
        // In a real implementation, this would track actual download progress
        return if (isModelDownloaded(modelType)) 1.0f else 0.0f
    }

    /**
     * Download a model from HuggingFace
     */
    suspend fun downloadModel(modelType: ModelType, onProgress: (Float) -> Unit = {}): Flow<Result<Float>> = flow {
        try {
            val modelFile = File(modelsDir, modelType.fileName)

            // Skip if already downloaded
            if (modelFile.exists()) {
                Log.d(TAG, "${modelType.displayName} already downloaded")
                emit(Result.success(1.0f))
                return@flow
            }

            Log.d(TAG, "Starting download of ${modelType.displayName} from ${modelType.downloadUrl}")

            val request = Request.Builder()
                .url(modelType.downloadUrl)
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

            Log.d(TAG, "Downloaded ${modelType.displayName}")
            emit(Result.success(1.0f))
        } catch (e: Exception) {
            Log.e(TAG, "Failed to download model", e)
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

            // Get user preferences for thread count and context length
            val preferredThreadCount = modelPreferences.threadCount.first()
            val contextLength = modelPreferences.contextLength.first()

            // Ensure thread count doesn't exceed available cores
            val threadCount = preferredThreadCount.coerceIn(1, cpuCores)
            Log.d(TAG, "CPU cores: $cpuCores, using $threadCount threads (preferred: $preferredThreadCount)")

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

        withContext(Dispatchers.IO) {
            try {
                val prompt = buildPrompt(request)
                Log.d(TAG, "Started GGUF inference with llama.cpp")

                // Generate response using native implementation
                val response = llamaInference!!.generate(
                    prompt = prompt,
                    nPredict = 512,
                    temperature = 0.7f,
                    topK = 40,
                    topP = 0.9f,
                    repeatPenalty = 1.1f
                )

                // Emit the generated text
                emit(Result.success(response))

                Log.d(TAG, "GGUF inference completed successfully")
            } catch (e: Exception) {
                Log.e(TAG, "GGUF inference failed", e)
                emit(Result.failure(e))
            }
        }
    }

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
