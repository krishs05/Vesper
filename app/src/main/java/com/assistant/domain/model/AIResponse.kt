package com.assistant.domain.model

/**
 * Response model from AI inference
 */
data class AIResponse(
    val text: String,
    val finishReason: FinishReason = FinishReason.COMPLETE,
    val tokensUsed: Int = 0,
    val metadata: Map<String, Any> = emptyMap()
)

/**
 * Reason why the AI stopped generating
 */
enum class FinishReason {
    COMPLETE,
    MAX_TOKENS,
    STOP_SEQUENCE,
    ERROR
}

