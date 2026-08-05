package com.assistant.domain.model

enum class AssistantMode(
    val id: String,
    val displayName: String,
    val description: String
) {
    CHAT(
        id = "chat",
        displayName = "Chat",
        description = "Standard conversational AI & RAG assistant"
    ),
    IMAGINE(
        id = "imagine",
        displayName = "Imagine",
        description = "AI image generation using FLUX, DALL-E & Imagen"
    ),
    THINKING(
        id = "thinking",
        displayName = "Thinking",
        description = "Deep reasoning & extended chain-of-thought analysis"
    ),
    VOICE(
        id = "voice",
        displayName = "Voice",
        description = "Interactive hands-free speech assistant"
    );

    companion object {
        fun fromId(id: String): AssistantMode = values().find { it.id == id } ?: CHAT
    }
}
