package com.assistant.data.ai

import android.content.Context
import android.util.Log
import com.assistant.domain.model.AIRequest
import com.assistant.domain.model.AIResponse
import com.assistant.domain.model.FinishReason
import dagger.hilt.android.qualifiers.ApplicationContext
import de.kherud.llama.InferenceParameters
import de.kherud.llama.LlamaModel
import de.kherud.llama.ModelParameters
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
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
    @ApplicationContext private val context: Context
) {
    companion object {
        private const val TAG = "GGUFModelManager"
        private const val MODELS_DIR = "models"
    }

    private var currentModel: GGUFModel? = null
    private val modelsDir = File(context.filesDir, MODELS_DIR)
    private val httpClient = OkHttpClient.Builder()
        .followRedirects(true)
        .build()

    init {
        modelsDir.mkdirs()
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
     * Load a GGUF model using llama.cpp
     */
    suspend fun loadModel(modelType: ModelType): Result<Unit> = withContext(Dispatchers.IO) {
        try {
            if (!isModelDownloaded(modelType)) {
                return@withContext Result.failure(Exception("Model not downloaded"))
            }

            // Unload current model if any
            currentModel?.llamaModel?.close()

            val modelFile = File(modelsDir, modelType.fileName)
            Log.d(TAG, "Loading model ${modelType.displayName} from ${modelFile.absolutePath}")

            // Configure model parameters
            val modelParams = ModelParameters()
                .setModelFilePath(modelFile.absolutePath)
                .setNGpuLayers(0) // CPU-only for compatibility; set > 0 for GPU if available
                .setNCtx(2048)
                .setSeed(0)

            // Load the model
            val llamaModel = LlamaModel(modelParams)

            currentModel = GGUFModel(modelType, llamaModel)
            Log.d(TAG, "Loaded model ${modelType.displayName}")
            Result.success(Unit)
        } catch (e: Exception) {
            Log.e(TAG, "Failed to load model", e)
            Result.failure(e)
        }
    }

    /**
     * Unload current model
     */
    fun unloadModel() {
        currentModel?.llamaModel?.close()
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
            // Build prompt
            val prompt = buildPrompt(request)

            // Configure inference parameters
            val inferParams = InferenceParameters(prompt)
                .setTemperature(0.7f)
                .setTopP(0.9f)
                .setTopK(40)
                .setRepeatPenalty(1.1f)
                .setNPredict(512) // Max tokens to generate

            // Run inference
            val response = currentModel!!.llamaModel.complete(inferParams)

            Result.success(
                AIResponse(
                    text = response,
                    finishReason = FinishReason.COMPLETE,
                    tokensUsed = response.split(" ").size,
                    metadata = mapOf(
                        "model" to currentModel!!.type.fileName,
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
     * Generate streaming response
     */
    fun generateStream(request: AIRequest): Flow<Result<String>> = flow {
        if (currentModel == null) {
            emit(Result.failure(Exception("No model loaded")))
            return@flow
        }

        withContext(Dispatchers.IO) {
            try {
                val prompt = buildPrompt(request)

                // Configure inference parameters
                val inferParams = InferenceParameters(prompt)
                    .setTemperature(0.7f)
                    .setTopP(0.9f)
                    .setTopK(40)
                    .setRepeatPenalty(1.1f)
                    .setNPredict(512)

                // Stream tokens
                for (output in currentModel!!.llamaModel.generate(inferParams)) {
                    emit(Result.success(output.text))
                }
            } catch (e: Exception) {
                Log.e(TAG, "GGUF streaming failed", e)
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
 */
data class GGUFModel(
    val type: GGUFModelManager.ModelType,
    val llamaModel: LlamaModel,
    val loadedAt: Long = System.currentTimeMillis()
)
