package com.assistant.domain.model

/**
 * Maintains conversation context and working memory
 */
data class ConversationContext(
    val messages: List<Message> = emptyList(),
    val contextWindow: Int = 10,
    val totalTokens: Int = 0,
    val maxTokens: Int = 2048,
    val metadata: MutableMap<String, Any> = mutableMapOf()
) {
    /**
     * Get recent messages within context window
     */
    fun getRecentMessages(): List<Message> {
        return messages.takeLast(contextWindow)
    }
    
    /**
     * Check if token limit is approaching
     */
    fun isApproachingTokenLimit(): Boolean {
        return totalTokens > (maxTokens * 0.8)
    }
    
    /**
     * Add a new message to context
     */
    fun addMessage(message: Message): ConversationContext {
        return copy(
            messages = messages + message,
            totalTokens = totalTokens + estimateTokens(message.content)
        )
    }
    
    private fun estimateTokens(text: String): Int {
        // Rough estimation: ~4 characters per token
        return text.length / 4
    }
}

