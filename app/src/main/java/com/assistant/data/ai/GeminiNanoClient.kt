package com.assistant.data.ai

import android.content.Context
import android.util.Log
import com.assistant.domain.model.AIRequest
import com.assistant.domain.model.AIResponse
import com.assistant.domain.model.FinishReason
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Client for Gemini Nano via Android AICore or GGUF models
 *
 * This client supports both:
 * 1. Gemini Nano via Android AICore (when available)
 * 2. Local GGUF models for broader device compatibility
 *
 * The client automatically chooses the best available option.
 */
@Singleton
class GeminiNanoClient @Inject constructor(
    private val context: Context,
    private val ggufModelManager: GGUFModelManager
) {
    companion object {
        private const val TAG = "GeminiNanoClient"
        private const val MAX_RETRIES = 3
    }

    private var isInitialized = false
    private var modelDownloaded = false

    /**
     * Initialize the Gemini Nano client
     */
    suspend fun initialize(): Result<Unit> {
        return try {
            // TODO: Check AICore availability
            // val aiCoreAvailable = checkAICoreAvailability()

            // For now, simulate initialization
            Log.d(TAG, "Initializing Gemini Nano client...")
            isInitialized = true
            Result.success(Unit)
        } catch (e: Exception) {
            Log.e(TAG, "Failed to initialize Gemini Nano", e)
            Result.failure(e)
        }
    }

    /**
     * Check if Gemini Nano or GGUF models are available on this device
     */
    suspend fun isAvailable(): Boolean {
        // Check GGUF availability first (more compatible)
        if (ggufModelManager.isAvailable()) {
            return true
        }

        // TODO: Implement actual AICore availability check
        // This would use Google's AICore API to check device support
        return true // Mock implementation - assume AICore available
    }

    /**
     * Download the Gemini Nano model if not already present
     */
    suspend fun downloadModel(): Result<Unit> {
        return try {
            if (modelDownloaded) {
                return Result.success(Unit)
            }

            // TODO: Implement actual model download via AICore
            Log.d(TAG, "Downloading Gemini Nano model...")
            modelDownloaded = true
            Result.success(Unit)
        } catch (e: Exception) {
            Log.e(TAG, "Failed to download model", e)
            Result.failure(e)
        }
    }

    /**
     * Generate a response from the AI model
     */
    suspend fun generate(request: AIRequest): Result<AIResponse> {
        if (!isInitialized) {
            val initResult = initialize()
            if (initResult.isFailure) {
                val error = initResult.exceptionOrNull()
                    ?: IllegalStateException("GeminiNano initialization failed")
                return Result.failure(error)
            }
        }

        return try {
            if (ggufModelManager.getCurrentModel() != null) {
                // Use GGUF model
                return ggufModelManager.generate(request)
            }

            // Build the full prompt
            val fullPrompt = buildPrompt(request)

            // TODO: Call actual Gemini Nano inference
            // For now, provide a mock response
            val response = mockGenerate(fullPrompt)

            Result.success(response)
        } catch (e: Exception) {
            Log.e(TAG, "Failed to generate response", e)
            Result.failure(e)
        }
    }

    /**
     * Generate a streaming response from the AI model
     */
    fun generateStream(request: AIRequest): Flow<Result<String>> = flow {
        if (!isInitialized) {
            val initResult = initialize()
            if (initResult.isFailure) {
                val error = initResult.exceptionOrNull()
                    ?: IllegalStateException("GeminiNano initialization failed")
                emit(Result.failure(error))
                return@flow
            }
        }

        try {
            if (ggufModelManager.getCurrentModel() != null) {
                // Use GGUF streaming
                ggufModelManager.generateStream(request).collect { result ->
                    emit(result)
                }
                return@flow
            }

            val fullPrompt = buildPrompt(request)

            // TODO: Implement actual streaming inference with AICore
            // For now, simulate streaming by chunking a response
            val response = mockGenerate(fullPrompt).text
            val chunks = response.chunked(20)

            for (chunk in chunks) {
                emit(Result.success(chunk))
                kotlinx.coroutines.delay(50) // Simulate streaming delay
            }
        } catch (e: Exception) {
            Log.e(TAG, "Failed to generate streaming response", e)
            emit(Result.failure(e))
        }
    }

    /**
     * Build the full prompt from request components
     */
    private fun buildPrompt(request: AIRequest): String {
        val promptBuilder = StringBuilder()

        // Add system prompt if provided
        request.systemPrompt?.let {
            promptBuilder.append("System: $it\n\n")
        }

        // Add retrieved context
        if (request.retrievedContext.isNotEmpty()) {
            promptBuilder.append("Relevant Context:\n")
            request.retrievedContext.forEach { context ->
                promptBuilder.append("- [${context.source}] ${context.content}\n")
            }
            promptBuilder.append("\n")
        }

        // Add conversation history
        if (request.conversationHistory.isNotEmpty()) {
            promptBuilder.append("Conversation History:\n")
            request.conversationHistory.takeLast(5).forEach { message ->
                promptBuilder.append("${message.role}: ${message.content}\n")
            }
            promptBuilder.append("\n")
        }

        // Add current user prompt
        promptBuilder.append("User: ${request.prompt}\n")
        promptBuilder.append("Assistant:")

        return promptBuilder.toString()
    }

    /**
     * Mock response generator for development
     * Replace this with actual AICore inference
     */
    private fun mockGenerate(prompt: String): AIResponse {
        // Extract user message from prompt
        val userMessage = extractUserMessage(prompt)

        // Generate context-aware response
        val responseText = generateContextAwareResponse(userMessage, prompt)

        return AIResponse(
            text = responseText,
            finishReason = FinishReason.COMPLETE,
            tokensUsed = responseText.split(" ").size,
            metadata = mapOf("model" to "gemini-nano-mock")
        )
    }

    /**
     * Extract the actual user message from the full prompt
     */
    private fun extractUserMessage(prompt: String): String {
        val userPattern = "User: (.+?)(?:\\nAssistant:|$)".toRegex(RegexOption.DOT_MATCHES_ALL)
        return userPattern.find(prompt)?.groupValues?.get(1)?.trim() ?: prompt
    }

    /**
     * Generate intelligent, context-aware responses
     */
    private fun generateContextAwareResponse(userMessage: String, fullPrompt: String): String {
        val lowerMessage = userMessage.lowercase()

        // Check for greetings
        if (lowerMessage.matches("^(hi|hello|hey|good morning|good afternoon|good evening).*".toRegex())) {
            return "Hello! I'm Vesper, your personal AI assistant. I can help you manage your calendar, set reminders, find contacts, take notes, and perform various tasks. What can I do for you today?"
        }

        // Check for "who made you" or creator questions
        if (lowerMessage.contains("who made") || lowerMessage.contains("who created") ||
            lowerMessage.contains("who built") || lowerMessage.contains("your creator")
        ) {
            return "I'm Vesper, an AI-powered personal assistant built with cutting-edge Android technology. I use on-device AI processing to help you with tasks while keeping your data private. How can I assist you?"
        }

        // Check for capability questions
        if (lowerMessage.contains("what can you do") || lowerMessage.contains("your capabilities") ||
            lowerMessage.contains("what are you") || lowerMessage.contains("help me") && !lowerMessage.contains(
                "help me with"
            )
        ) {
            return """I'm Vesper, your AI assistant with several capabilities:

📅 Calendar Management - View events, add appointments, check your schedule
⏰ Reminders - Set reminders for important tasks
📝 Notes - Create and manage notes
👥 Contacts - Find and manage your contacts
📱 App Control - Open apps and perform system actions

I use advanced AI to understand natural language, so just tell me what you need!"""
        }

        // Calendar-related queries
        if (lowerMessage.contains("calendar") || lowerMessage.contains("schedule") ||
            lowerMessage.contains("appointment") || lowerMessage.contains("meeting")
        ) {

            // Check if there's calendar context in the prompt
            val hasContext = fullPrompt.contains("[calendar]", ignoreCase = true)

            return when {
                lowerMessage.contains("look at") || lowerMessage.contains("check") ||
                        lowerMessage.contains("show") || lowerMessage.contains("what") -> {
                    if (hasContext) {
                        "Based on your calendar, here are your upcoming events. Would you like me to add a new event or set a reminder for any of these?"
                    } else {
                        "I can help you check your calendar. To see your events, I need calendar access. You can grant this permission in Settings. What would you like to know about your schedule?"
                    }
                }

                lowerMessage.contains("add") || lowerMessage.contains("create") ||
                        lowerMessage.contains("schedule") -> {
                    "I'd be happy to add an event to your calendar. Please tell me the event details like the title, date, and time."
                }

                else -> {
                    "I can help you with your calendar. Would you like to view your schedule, add an event, or set a reminder?"
                }
            }
        }

        // Reminder-related queries
        if (lowerMessage.contains("remind") || lowerMessage.contains("reminder")) {
            return when {
                lowerMessage.contains("set") || lowerMessage.contains("add") || lowerMessage.contains(
                    "create"
                ) -> {
                    "I'll set that reminder for you. Please provide the reminder details including what you'd like to be reminded about and when."
                }

                else -> {
                    "I can help you set reminders. What would you like to be reminded about, and when?"
                }
            }
        }

        // Contact-related queries
        if (lowerMessage.contains("contact") || lowerMessage.contains("call") ||
            lowerMessage.contains("phone") || lowerMessage.contains("message")
        ) {

            return when {
                lowerMessage.contains("find") || lowerMessage.contains("search") || lowerMessage.contains(
                    "look for"
                ) -> {
                    "I can help you find contacts. Who are you looking for?"
                }

                lowerMessage.contains("call") -> {
                    "I can help you make a call. Who would you like to call?"
                }

                else -> {
                    "I can help you with contacts. Would you like to find someone, make a call, or send a message?"
                }
            }
        }

        // Note-related queries
        if (lowerMessage.contains("note") || lowerMessage.contains("write down") ||
            lowerMessage.contains("remember this")
        ) {
            return "I can create a note for you. What would you like me to note down?"
        }

        // App launching
        if (lowerMessage.contains("open") && (lowerMessage.contains("app") ||
                    lowerMessage.matches(".*open\\s+\\w+.*".toRegex()))
        ) {
            return "I can help you open apps. Which app would you like me to open?"
        }

        // Time/date queries
        if (lowerMessage.contains("what time") || lowerMessage.contains("what's the time")) {
            val currentTime = java.text.SimpleDateFormat("h:mm a", java.util.Locale.getDefault())
                .format(java.util.Date())
            return "The current time is $currentTime. Is there anything else you'd like to know?"
        }

        if (lowerMessage.contains("what day") || lowerMessage.contains("what's the date") ||
            lowerMessage.contains("today")
        ) {
            val currentDate =
                java.text.SimpleDateFormat("EEEE, MMMM d, yyyy", java.util.Locale.getDefault())
                    .format(java.util.Date())
            return "Today is $currentDate. How can I help you with your schedule?"
        }

        // Weather (acknowledge but explain limitation)
        if (lowerMessage.contains("weather")) {
            return "I don't have access to weather information at the moment, but I can help you with calendar events, reminders, contacts, and notes. What would you like to do?"
        }

        // Thank you
        if (lowerMessage.matches("^(thanks|thank you|thx|ty).*".toRegex())) {
            return "You're welcome! Let me know if you need anything else."
        }

        // Default intelligent response
        return """I'm here to help! I can assist with:

• Managing your calendar and appointments
• Setting reminders for important tasks
• Finding contacts and making calls
• Creating notes and organizing information
• Opening apps and performing actions

Could you tell me more specifically what you'd like me to do?"""
    }
}

