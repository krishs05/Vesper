package com.assistant.data.ai

import android.util.Log
import com.assistant.data.local.EncryptedKeyStorage
import com.assistant.domain.model.AIRequest
import com.assistant.domain.model.ProviderType
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import okhttp3.Response
import org.json.JSONArray
import org.json.JSONObject
import java.io.BufferedReader
import java.io.InputStreamReader
import java.util.concurrent.TimeUnit
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class RemoteApiClient @Inject constructor(
    private val encryptedKeyStorage: EncryptedKeyStorage,
    private val okHttpClient: OkHttpClient
) {
    companion object {
        private const val TAG = "RemoteApiClient"
        private val JSON_MEDIA_TYPE = "application/json; charset=utf-8".toMediaType()
    }

    private val streamingClient = okHttpClient.newBuilder()
        .connectTimeout(30, TimeUnit.SECONDS)
        .readTimeout(120, TimeUnit.SECONDS)
        .writeTimeout(30, TimeUnit.SECONDS)
        .build()

    fun streamCompletion(
        providerType: ProviderType,
        modelId: String,
        baseUrl: String,
        request: AIRequest
    ): Flow<Result<String>> = callbackFlow {
        val apiKey = encryptedKeyStorage.getApiKey(providerType.id) ?: ""
        if (providerType.requiresApiKey && apiKey.isBlank()) {
            trySend(Result.failure(IllegalStateException("API key missing for ${providerType.displayName}")))
            close()
            return@callbackFlow
        }

        val httpRequest = when (providerType) {
            ProviderType.OPENAI, ProviderType.OPENROUTER, ProviderType.MOONSHOT, ProviderType.CUSTOM_OPENAI, ProviderType.AWS_BEDROCK -> {
                buildOpenAiRequest(providerType, modelId, baseUrl, apiKey, request)
            }
            ProviderType.ANTHROPIC -> {
                buildAnthropicRequest(modelId, baseUrl, apiKey, request)
            }
            ProviderType.GEMINI -> {
                buildGeminiRequest(modelId, baseUrl, apiKey, request)
            }
        }

        var call: okhttp3.Call? = null
        try {
            call = streamingClient.newCall(httpRequest)
            val response = call.execute()

            if (!response.isSuccessful) {
                val errorBody = response.body?.string() ?: "HTTP ${response.code}"
                Log.e(TAG, "API call failed for ${providerType.displayName}: $errorBody")
                trySend(Result.failure(Exception("${providerType.displayName} error (${response.code}): $errorBody")))
                close()
                return@callbackFlow
            }

            val body = response.body
            if (body == null) {
                trySend(Result.failure(Exception("Empty response body from ${providerType.displayName}")))
                close()
                return@callbackFlow
            }

            val reader = BufferedReader(InputStreamReader(body.byteStream()))
            var line: String?

            while (reader.readLine().also { line = it } != null) {
                val currentLine = line?.trim() ?: continue
                if (currentLine.isEmpty() || currentLine.startsWith(":")) continue // Comment or keepalive

                val chunkText = when (providerType) {
                    ProviderType.OPENAI, ProviderType.OPENROUTER, ProviderType.MOONSHOT, ProviderType.CUSTOM_OPENAI, ProviderType.AWS_BEDROCK -> {
                        parseOpenAiSseLine(currentLine)
                    }
                    ProviderType.ANTHROPIC -> {
                        parseAnthropicSseLine(currentLine)
                    }
                    ProviderType.GEMINI -> {
                        parseGeminiSseLine(currentLine)
                    }
                }

                if (chunkText == "[DONE]") {
                    break
                } else if (!chunkText.isNullOrEmpty()) {
                    trySend(Result.success(chunkText))
                }
            }

            close()
        } catch (e: Exception) {
            Log.e(TAG, "Stream failed for ${providerType.displayName}", e)
            trySend(Result.failure(e))
            close()
        }

        awaitClose {
            call?.cancel()
            Log.d(TAG, "Remote API stream closed for ${providerType.displayName}")
        }
    }.flowOn(Dispatchers.IO)

    // --- OpenAI / OpenRouter / Custom Request & Parser ---
    private fun buildOpenAiRequest(
        providerType: ProviderType,
        modelId: String,
        baseUrl: String,
        apiKey: String,
        aiRequest: AIRequest
    ): Request {
        val messagesJson = JSONArray()

        aiRequest.systemPrompt?.let {
            messagesJson.put(JSONObject().apply {
                put("role", "system")
                put("content", it)
            })
        }

        aiRequest.retrievedContext.forEach { context ->
            messagesJson.put(JSONObject().apply {
                put("role", "system")
                put("content", "Context: ${context.content}")
            })
        }

        aiRequest.conversationHistory.takeLast(10).forEach { msg ->
            messagesJson.put(JSONObject().apply {
                put("role", msg.role.toString().lowercase())
                put("content", msg.content)
            })
        }

        messagesJson.put(JSONObject().apply {
            put("role", "user")
            put("content", aiRequest.prompt)
        })

        val payload = JSONObject().apply {
            put("model", modelId)
            put("messages", messagesJson)
            put("stream", true)
            put("temperature", aiRequest.temperature)
        }

        val cleanUrl = baseUrl.trimEnd('/')
        val endpointUrl = if (cleanUrl.endsWith("/chat/completions")) cleanUrl else "$cleanUrl/chat/completions"

        val builder = Request.Builder()
            .url(endpointUrl)
            .post(payload.toString().toRequestBody(JSON_MEDIA_TYPE))

        if (apiKey.isNotBlank()) {
            builder.addHeader("Authorization", "Bearer $apiKey")
        }

        if (providerType == ProviderType.OPENROUTER) {
            builder.addHeader("HTTP-Referer", "https://github.com/vesper-assistant")
            builder.addHeader("X-Title", "Vesper Assistant")
        }

        return builder.build()
    }

    private fun parseOpenAiSseLine(line: String): String? {
        if (!line.startsWith("data:")) return null
        val dataStr = line.removePrefix("data:").trim()
        if (dataStr == "[DONE]") return "[DONE]"

        return try {
            val json = JSONObject(dataStr)
            val choices = json.optJSONArray("choices") ?: return null
            if (choices.length() == 0) return null
            val delta = choices.getJSONObject(0).optJSONObject("delta") ?: return null
            if (delta.has("content")) delta.getString("content") else null
        } catch (e: Exception) {
            null
        }
    }

    // --- Anthropic Request & Parser ---
    private fun buildAnthropicRequest(
        modelId: String,
        baseUrl: String,
        apiKey: String,
        aiRequest: AIRequest
    ): Request {
        val messagesJson = JSONArray()

        aiRequest.conversationHistory.takeLast(10).forEach { msg ->
            val roleStr = if (msg.role.toString().lowercase() == "assistant") "assistant" else "user"
            messagesJson.put(JSONObject().apply {
                put("role", roleStr)
                put("content", msg.content)
            })
        }

        messagesJson.put(JSONObject().apply {
            put("role", "user")
            put("content", aiRequest.prompt)
        })

        val payload = JSONObject().apply {
            put("model", modelId)
            put("messages", messagesJson)
            put("max_tokens", 1024)
            put("stream", true)
            put("temperature", aiRequest.temperature)
            aiRequest.systemPrompt?.let { put("system", it) }
        }

        val cleanUrl = baseUrl.trimEnd('/')
        val endpointUrl = if (cleanUrl.endsWith("/messages")) cleanUrl else "$cleanUrl/messages"

        return Request.Builder()
            .url(endpointUrl)
            .addHeader("x-api-key", apiKey)
            .addHeader("anthropic-version", "2023-06-01")
            .post(payload.toString().toRequestBody(JSON_MEDIA_TYPE))
            .build()
    }

    private fun parseAnthropicSseLine(line: String): String? {
        if (!line.startsWith("data:")) return null
        val dataStr = line.removePrefix("data:").trim()

        return try {
            val json = JSONObject(dataStr)
            val type = json.optString("type")
            if (type == "content_block_delta") {
                val delta = json.optJSONObject("delta") ?: return null
                if (delta.optString("type") == "text_delta") {
                    if (delta.has("text")) delta.getString("text") else null
                } else null
            } else if (type == "message_stop") {
                "[DONE]"
            } else null
        } catch (e: Exception) {
            null
        }
    }

    // --- Google Gemini Request & Parser ---
    private fun buildGeminiRequest(
        modelId: String,
        baseUrl: String,
        apiKey: String,
        aiRequest: AIRequest
    ): Request {
        val contentsJson = JSONArray()

        aiRequest.conversationHistory.takeLast(10).forEach { msg ->
            val role = if (msg.role.toString().lowercase() == "assistant") "model" else "user"
            contentsJson.put(JSONObject().apply {
                put("role", role)
                put("parts", JSONArray().put(JSONObject().put("text", msg.content)))
            })
        }

        contentsJson.put(JSONObject().apply {
            put("role", "user")
            put("parts", JSONArray().put(JSONObject().put("text", aiRequest.prompt)))
        })

        val payload = JSONObject().apply {
            put("contents", contentsJson)
            aiRequest.systemPrompt?.let {
                put("systemInstruction", JSONObject().apply {
                    put("parts", JSONArray().put(JSONObject().put("text", it)))
                })
            }
        }

        val cleanUrl = baseUrl.trimEnd('/')
        val endpointUrl = "$cleanUrl/models/$modelId:streamGenerateContent?key=$apiKey&alt=sse"

        return Request.Builder()
            .url(endpointUrl)
            .post(payload.toString().toRequestBody(JSON_MEDIA_TYPE))
            .build()
    }

    private fun parseGeminiSseLine(line: String): String? {
        if (!line.startsWith("data:")) return null
        val dataStr = line.removePrefix("data:").trim()

        return try {
            val json = JSONObject(dataStr)
            val candidates = json.optJSONArray("candidates") ?: return null
            if (candidates.length() == 0) return null
            val content = candidates.getJSONObject(0).optJSONObject("content") ?: return null
            val parts = content.optJSONArray("parts") ?: return null
            if (parts.length() == 0) return null
            val p0 = parts.getJSONObject(0)
            if (p0.has("text")) p0.getString("text") else null
        } catch (e: Exception) {
            null
        }
    }
}
