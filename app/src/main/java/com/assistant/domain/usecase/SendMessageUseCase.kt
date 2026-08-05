package com.assistant.domain.usecase

import android.util.Log
import com.assistant.data.action.ActionExecutor
import com.assistant.data.action.ActionParser
import com.assistant.data.ai.GeminiNanoClient
import com.assistant.data.local.SettingsDataStore
import com.assistant.domain.model.ActionResult
import com.assistant.domain.model.Message
import com.assistant.domain.model.MessageMetadata
import com.assistant.domain.model.MessageRole
import com.assistant.domain.model.Result
import com.assistant.domain.model.RetrievedContext
import com.assistant.domain.repository.ConversationRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flow
import javax.inject.Inject

/**
 * Main orchestrator use case for sending messages and getting AI responses
 *
 * This use case:
 * 1. Retrieves relevant context via RAG
 * 2. Builds prompt with context + history
 * 3. Calls Gemini Nano / local GGUF model
 * 4. Parses and executes actions
 * 5. Saves to database
 */
import com.assistant.data.ai.RemoteAiRouter

class SendMessageUseCase @Inject constructor(
    private val conversationRepository: ConversationRepository,
    private val retrieveContextUseCase: RetrieveContextUseCase,
    private val buildPromptUseCase: BuildPromptUseCase,
    private val remoteAiRouter: RemoteAiRouter,
    private val actionParser: ActionParser,
    private val actionExecutor: ActionExecutor,
    private val settingsDataStore: SettingsDataStore
) {
    companion object {
        private const val TAG = "SendMessageUseCase"
    }

    /**
     * Send a message and get AI response
     * Returns a Flow emitting the streaming response
     */
    operator fun invoke(
        userMessage: String,
        conversationHistory: List<Message> = emptyList()
    ): Flow<Result<SendMessageResult>> = flow {
        try {
            // 1. Save user message
            val userMsg = Message(
                content = userMessage,
                role = MessageRole.USER
            )
            conversationRepository.saveMessage(userMsg)

            emit(Result.Success(SendMessageResult.UserMessageSaved(userMsg)))

            // 2. Retrieve relevant context via RAG
            emit(Result.Loading)
            val contextResult = retrieveContextUseCase(
                query = userMessage,
                topK = 5
            )

            val retrievedContext = when (contextResult) {
                is Result.Success -> contextResult.data
                else -> emptyList()
            }

            Log.d(TAG, "Retrieved ${retrievedContext.size} context items")

            // 3. Build prompt with context and history
            val temperature = settingsDataStore.getTemperature().first()
            val historySize = settingsDataStore.getConversationHistorySize().first()
            val aiRequest = buildPromptUseCase(
                userMessage = userMessage,
                conversationHistory = conversationHistory.takeLast(historySize),
                retrievedContext = retrievedContext,
                temperature = temperature
            )

            // 4. Call AI client for response (streaming via RemoteAiRouter)
            var fullResponse = ""
            val responseId = java.util.UUID.randomUUID().toString()
            var streamFailed = false

            remoteAiRouter.generateStream(aiRequest).collect { streamResult ->
                streamResult.fold(
                    onSuccess = { chunk ->
                        fullResponse += chunk
                        emit(
                            Result.Success(
                                SendMessageResult.StreamingChunk(
                                    messageId = responseId,
                                    chunk = chunk,
                                    fullText = fullResponse
                                )
                            )
                        )
                    },
                    onFailure = { error ->
                        Log.e(TAG, "Streaming error", error)
                        emit(Result.Error(error, "Failed to generate response"))
                        streamFailed = true
                        return@collect
                    }
                )
            }

            if (streamFailed) {
                return@flow
            }

            // 5. Parse actions from response
            val actions = actionParser.parseActions(fullResponse)
            Log.d(TAG, "Parsed ${actions.size} actions")

            // 6. Execute actions
            val actionResults = actions.map { action ->
                actionExecutor.execute(action)
            }

            // 7. Save assistant message
            val assistantMsg = Message(
                id = responseId,
                content = fullResponse,
                role = MessageRole.ASSISTANT,
                metadata = MessageMetadata(
                    hasAction = actions.isNotEmpty(),
                    actionExecuted = actions.isNotEmpty() && actionResults.all { it.success },
                    retrievedContext = retrievedContext.map { it.content }
                )
            )
            conversationRepository.saveMessage(assistantMsg)

            emit(
                Result.Success(
                    SendMessageResult.Complete(
                        assistantMessage = assistantMsg,
                        actionResults = actionResults,
                        retrievedContext = retrievedContext
                    )
                )
            )

        } catch (e: Exception) {
            Log.e(TAG, "Failed to send message", e)
            emit(Result.Error(e, "Failed to process message: ${e.message}"))
        }
    }

    /**
     * Send a message with non-streaming response
     */
    suspend fun sendNonStreaming(
        userMessage: String,
        conversationHistory: List<Message> = emptyList()
    ): Result<Message> {
        return try {
            // Save user message
            val userMsg = Message(
                content = userMessage,
                role = MessageRole.USER
            )
            conversationRepository.saveMessage(userMsg)

            // Retrieve context
            val contextResult = retrieveContextUseCase(
                query = userMessage,
                topK = 5
            )

            val retrievedContext = when (contextResult) {
                is Result.Success -> contextResult.data
                else -> emptyList()
            }

            // Build prompt
            val temperature = settingsDataStore.getTemperature().first()
            val historySize = settingsDataStore.getConversationHistorySize().first()
            val aiRequest = buildPromptUseCase(
                userMessage = userMessage,
                conversationHistory = conversationHistory.takeLast(historySize),
                retrievedContext = retrievedContext,
                temperature = temperature
            )

            // Generate response via RemoteAiRouter
            var fullText = ""
            var lastError: Throwable? = null
            remoteAiRouter.generateStream(aiRequest).collect { res ->
                res.fold(
                    onSuccess = { fullText += it },
                    onFailure = { lastError = it }
                )
            }

            if (fullText.isNotEmpty()) {
                val actions = actionParser.parseActions(fullText)
                val actionResults = actions.map { actionExecutor.execute(it) }

                val assistantMsg = Message(
                    content = fullText,
                    role = MessageRole.ASSISTANT,
                    metadata = MessageMetadata(
                        hasAction = actions.isNotEmpty(),
                        actionExecuted = actions.isNotEmpty() && actionResults.all { it.success },
                        retrievedContext = retrievedContext.map { it.content }
                    )
                )
                conversationRepository.saveMessage(assistantMsg)
                Result.Success(assistantMsg)
            } else {
                Result.Error(lastError ?: Exception("Unknown generation error"), "Failed to generate response")
            }
        } catch (e: Exception) {
            Log.e(TAG, "Failed to send message", e)
            Result.Error(e, "Failed to process message: ${e.message}")
        }
    }
}

/**
 * Results from sending a message
 */
sealed class SendMessageResult {
    data class UserMessageSaved(val message: Message) : SendMessageResult()
    data class StreamingChunk(
        val messageId: String,
        val chunk: String,
        val fullText: String
    ) : SendMessageResult()

    data class Complete(
        val assistantMessage: Message,
        val actionResults: List<ActionResult>,
        val retrievedContext: List<RetrievedContext>
    ) : SendMessageResult()
}
