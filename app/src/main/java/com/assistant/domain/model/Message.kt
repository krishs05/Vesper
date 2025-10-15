package com.assistant.domain.model

import java.util.UUID

/**
 * Domain model for chat messages
 */
data class Message(
    val id: String = UUID.randomUUID().toString(),
    val content: String,
    val role: MessageRole,
    val timestamp: Long = System.currentTimeMillis(),
    val isStreaming: Boolean = false,
    val metadata: MessageMetadata? = null
)

/**
 * Role of the message sender
 */
enum class MessageRole {
    USER,
    ASSISTANT,
    SYSTEM
}

/**
 * Additional metadata for messages
 */
data class MessageMetadata(
    val hasAction: Boolean = false,
    val actionExecuted: Boolean = false,
    val retrievedContext: List<String> = emptyList(),
    val tokensUsed: Int = 0
)

