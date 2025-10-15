package com.assistant.domain.model

/**
 * Request model for AI inference
 */
data class AIRequest(
    val prompt: String,
    val systemPrompt: String? = null,
    val conversationHistory: List<Message> = emptyList(),
    val retrievedContext: List<RetrievedContext> = emptyList(),
    val temperature: Float = 0.7f,
    val maxTokens: Int = 512
)

