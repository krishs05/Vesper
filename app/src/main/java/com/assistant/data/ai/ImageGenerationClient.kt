package com.assistant.data.ai

import android.util.Log
import com.assistant.data.local.EncryptedKeyStorage
import com.assistant.domain.model.ProviderType
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONObject
import javax.inject.Inject
import javax.inject.Singleton

data class ImageGenerationResult(
    val imageUrl: String? = null,
    val base64Data: String? = null,
    val prompt: String
)

@Singleton
class ImageGenerationClient @Inject constructor(
    private val encryptedKeyStorage: EncryptedKeyStorage,
    private val okHttpClient: OkHttpClient
) {
    companion object {
        private const val TAG = "ImageGenerationClient"
        private val JSON_MEDIA_TYPE = "application/json; charset=utf-8".toMediaType()
    }

    suspend fun generateImage(
        prompt: String,
        providerType: ProviderType = ProviderType.OPENROUTER,
        aspectRatio: String = "1:1"
    ): Result<ImageGenerationResult> = withContext(Dispatchers.IO) {
        try {
            val apiKey = encryptedKeyStorage.getApiKey(providerType.id) ?: ""
            if (providerType.requiresApiKey && apiKey.isBlank()) {
                return@withContext Result.failure(IllegalStateException("API key missing for ${providerType.displayName}. Please configure it in Cloud AI Settings."))
            }

            when (providerType) {
                ProviderType.OPENROUTER -> generateOpenRouterImage(prompt, apiKey, aspectRatio)
                ProviderType.OPENAI -> generateOpenAiImage(prompt, apiKey, aspectRatio)
                ProviderType.GEMINI -> generateGeminiImage(prompt, apiKey)
                else -> generateOpenRouterImage(prompt, apiKey, aspectRatio)
            }
        } catch (e: Exception) {
            Log.e(TAG, "Image generation error", e)
            Result.failure(e)
        }
    }

    private fun generateOpenRouterImage(
        prompt: String,
        apiKey: String,
        aspectRatio: String
    ): Result<ImageGenerationResult> {
        val payload = JSONObject().apply {
            put("model", "black-forest-labs/flux.2-pro")
            put("prompt", prompt)
            put("aspect_ratio", aspectRatio)
        }

        val request = Request.Builder()
            .url("https://openrouter.ai/api/v1/images")
            .addHeader("Authorization", "Bearer $apiKey")
            .addHeader("HTTP-Referer", "https://github.com/vesper-assistant")
            .addHeader("X-Title", "Vesper Assistant")
            .post(payload.toString().toRequestBody(JSON_MEDIA_TYPE))
            .build()

        val response = okHttpClient.newCall(request).execute()
        if (!response.isSuccessful) {
            val err = response.body?.string() ?: "HTTP ${response.code}"
            return Result.failure(Exception("OpenRouter Image error: $err"))
        }

        val json = JSONObject(response.body?.string() ?: "{}")
        val dataArr = json.optJSONArray("data")
        if (dataArr != null && dataArr.length() > 0) {
            val firstObj = dataArr.getJSONObject(0)
            val url = if (firstObj.has("url")) firstObj.getString("url") else null
            val b64 = if (firstObj.has("b64_json")) firstObj.getString("b64_json") else null
            return Result.success(ImageGenerationResult(imageUrl = url, base64Data = b64, prompt = prompt))
        }

        return Result.failure(Exception("No image returned from OpenRouter"))
    }

    private fun generateOpenAiImage(
        prompt: String,
        apiKey: String,
        aspectRatio: String
    ): Result<ImageGenerationResult> {
        val sizeStr = when (aspectRatio) {
            "16:9" -> "1792x1024"
            "9:16" -> "1024x1792"
            else -> "1024x1024"
        }

        val payload = JSONObject().apply {
            put("model", "gpt-image-2")
            put("prompt", prompt)
            put("size", sizeStr)
            put("response_format", "url")
        }

        val request = Request.Builder()
            .url("https://api.openai.com/v1/images/generations")
            .addHeader("Authorization", "Bearer $apiKey")
            .post(payload.toString().toRequestBody(JSON_MEDIA_TYPE))
            .build()

        val response = okHttpClient.newCall(request).execute()
        if (!response.isSuccessful) {
            val err = response.body?.string() ?: "HTTP ${response.code}"
            return Result.failure(Exception("OpenAI Image error: $err"))
        }

        val json = JSONObject(response.body?.string() ?: "{}")
        val dataArr = json.optJSONArray("data")
        if (dataArr != null && dataArr.length() > 0) {
            val obj0 = dataArr.getJSONObject(0)
            val url = if (obj0.has("url")) obj0.getString("url") else null
            return Result.success(ImageGenerationResult(imageUrl = url, prompt = prompt))
        }

        return Result.failure(Exception("No image returned from OpenAI"))
    }

    private fun generateGeminiImage(
        prompt: String,
        apiKey: String
    ): Result<ImageGenerationResult> {
        val payload = JSONObject().apply {
            put("instances", org.json.JSONArray().put(JSONObject().put("prompt", prompt)))
            put("parameters", JSONObject().put("sampleCount", 1))
        }

        val url = "https://generativelanguage.googleapis.com/v1beta/models/gemini-2.5-flash-image:generateImages?key=$apiKey"

        val request = Request.Builder()
            .url(url)
            .post(payload.toString().toRequestBody(JSON_MEDIA_TYPE))
            .build()

        val response = okHttpClient.newCall(request).execute()
        if (!response.isSuccessful) {
            val err = response.body?.string() ?: "HTTP ${response.code}"
            return Result.failure(Exception("Gemini Image error: $err"))
        }

        val json = JSONObject(response.body?.string() ?: "{}")
        val predictions = json.optJSONArray("predictions")
        if (predictions != null && predictions.length() > 0) {
            val pred0 = predictions.getJSONObject(0)
            val b64 = if (pred0.has("bytesBase64Encoded")) pred0.getString("bytesBase64Encoded") else null
            return Result.success(ImageGenerationResult(base64Data = b64, prompt = prompt))
        }

        return Result.failure(Exception("No image returned from Gemini"))
    }
}
