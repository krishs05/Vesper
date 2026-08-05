package com.assistant.domain.usecase

import com.assistant.data.preferences.ModelPreferences
import com.assistant.domain.model.AIRequest
import com.assistant.domain.model.Message
import com.assistant.domain.model.Persona
import com.assistant.domain.model.RetrievedContext
import kotlinx.coroutines.flow.first
import javax.inject.Inject

/**
 * Use case for building prompts with context and history
 */
class BuildPromptUseCase @Inject constructor(
    private val modelPreferences: ModelPreferences
) {

    /**
     * Build an AI request with full context
     */
    suspend operator fun invoke(
        userMessage: String,
        conversationHistory: List<Message> = emptyList(),
        retrievedContext: List<RetrievedContext> = emptyList(),
        systemPrompt: String? = null,
        temperature: Float = 0.7f,
        maxTokens: Int = 512
    ): AIRequest {
        val effectiveSystemPrompt = systemPrompt ?: run {
            val personaId = modelPreferences.activePersonaId.first()
            Persona.getById(personaId).systemPrompt
        }

        return AIRequest(
            prompt = userMessage,
            systemPrompt = effectiveSystemPrompt,
            conversationHistory = conversationHistory.takeLast(10), // Keep last 10 messages
            retrievedContext = retrievedContext,
            temperature = temperature,
            maxTokens = maxTokens
        )
    }

    /**
     * Build a simplified prompt without history
     */
    suspend fun buildSimplePrompt(
        userMessage: String,
        systemPrompt: String? = null
    ): AIRequest {
        val effectiveSystemPrompt = systemPrompt ?: run {
            val personaId = modelPreferences.activePersonaId.first()
            Persona.getById(personaId).systemPrompt
        }

        return AIRequest(
            prompt = userMessage,
            systemPrompt = effectiveSystemPrompt,
            conversationHistory = emptyList(),
            retrievedContext = emptyList()
        )
    }
}


