package com.assistant.domain.usecase

import com.assistant.domain.model.AIRequest
import com.assistant.domain.model.Message
import com.assistant.domain.model.RetrievedContext
import javax.inject.Inject

/**
 * Use case for building prompts with context and history
 */
class BuildPromptUseCase @Inject constructor() {
    
    companion object {
        private val DEFAULT_SYSTEM_PROMPT = """
            You are an intelligent personal assistant with access to the user's calendar, contacts, and notes.
            You can help with:
            - Setting reminders and calendar events
            - Finding and contacting people
            - Taking and retrieving notes
            - Opening apps
            - Answering questions using the provided context
            
            When you want to perform an action, clearly state it in your response.
            Be helpful, concise, and natural in your responses.
            Use the retrieved context when relevant to provide accurate information.
        """.trimIndent()
    }
    
    /**
     * Build an AI request with full context
     */
    operator fun invoke(
        userMessage: String,
        conversationHistory: List<Message> = emptyList(),
        retrievedContext: List<RetrievedContext> = emptyList(),
        systemPrompt: String = DEFAULT_SYSTEM_PROMPT,
        temperature: Float = 0.7f,
        maxTokens: Int = 512
    ): AIRequest {
        return AIRequest(
            prompt = userMessage,
            systemPrompt = systemPrompt,
            conversationHistory = conversationHistory.takeLast(10), // Keep last 10 messages
            retrievedContext = retrievedContext,
            temperature = temperature,
            maxTokens = maxTokens
        )
    }
    
    /**
     * Build a simplified prompt without history
     */
    fun buildSimplePrompt(
        userMessage: String,
        systemPrompt: String = DEFAULT_SYSTEM_PROMPT
    ): AIRequest {
        return AIRequest(
            prompt = userMessage,
            systemPrompt = systemPrompt,
            conversationHistory = emptyList(),
            retrievedContext = emptyList()
        )
    }
}

