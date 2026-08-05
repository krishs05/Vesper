package com.assistant.domain.model

/**
 * Represents context retrieved from RAG system
 */
data class RetrievedContext(
    val source: ContextSource,
    val content: String,
    val relevanceScore: Float,
    val metadata: Map<String, String> = emptyMap()
)

/**
 * Source of retrieved context
 */
enum class ContextSource {
    CALENDAR,
    CONTACTS,
    NOTES,
    DOCUMENT,
    APP_USAGE,
    CONVERSATION_HISTORY
}

