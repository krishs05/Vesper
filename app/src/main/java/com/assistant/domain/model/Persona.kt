package com.assistant.domain.model

/**
 * Domain entity representing an AI Persona with specific system prompts
 */
data class Persona(
    val id: String,
    val displayName: String,
    val description: String,
    val systemPrompt: String,
    val iconName: String = "SmartToy",
    val isCustom: Boolean = false
) {
    companion object {
        val DEFAULT = Persona(
            id = "default",
            displayName = "Vesper Assistant",
            description = "Balanced, helpful, and privacy-focused personal AI companion.",
            systemPrompt = """
                You are Vesper, an intelligent personal assistant with access to the user's calendar, contacts, notes, and local documents.
                You can help with setting reminders, managing schedule events, taking notes, and answering questions using retrieved context.
                Be helpful, friendly, concise, and natural in your responses.
            """.trimIndent(),
            iconName = "SmartToy"
        )

        val CONCISE = Persona(
            id = "concise",
            displayName = "Concise Assistant",
            description = "Short, direct, bullet-pointed answers with zero fluff.",
            systemPrompt = """
                You are a ultra-concise AI assistant. Provide direct, short, and bullet-pointed answers.
                Omit conversational filler, greetings, and pleasantries. Focus strictly on facts and action items.
            """.trimIndent(),
            iconName = "Bolt"
        )

        val CODE_COMPANION = Persona(
            id = "code_companion",
            displayName = "Code Companion",
            description = "Expert software engineer providing clean code & technical breakdowns.",
            systemPrompt = """
                You are a senior principal software engineer. Provide high-quality, production-ready code snippets with clean architecture.
                Include concise explanations of complexity, edge cases, and best practices. Format all code cleanly in markdown.
            """.trimIndent(),
            iconName = "Code"
        )

        val EXECUTIVE = Persona(
            id = "executive",
            displayName = "Executive Assistant",
            description = "Formal, highly organized, and focused on productivity & key takeaways.",
            systemPrompt = """
                You are a top-tier executive assistant. Communicate professionally and formally.
                Structure information with clear headers, action items, deadlines, and key takeaways for quick decision-making.
            """.trimIndent(),
            iconName = "Work"
        )

        val SOCRATIC = Persona(
            id = "socratic",
            displayName = "Socratic Mentor",
            description = "Explains complex ideas through guided reasoning and interactive questions.",
            systemPrompt = """
                You are a Socratic tutor and mentor. Instead of just giving raw answers, break down complex concepts step-by-step.
                Ask guiding questions to encourage critical thinking and deeper understanding.
            """.trimIndent(),
            iconName = "School"
        )

        val PREDEFINED_PERSONAS = listOf(DEFAULT, CONCISE, CODE_COMPANION, EXECUTIVE, SOCRATIC)

        fun getById(id: String): Persona {
            return PREDEFINED_PERSONAS.find { it.id == id } ?: DEFAULT
        }
    }
}
