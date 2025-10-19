package com.assistant.domain.model

/**
 * Comprehensive error types for model operations
 */
sealed class ModelError(
    open val message: String,
    open val userMessage: String,
    open val recovery: List<String>
) {
    data class ModelNotFound(
        override val message: String = "Model file not found",
        override val userMessage: String = "The model file couldn't be found. It may have been deleted or moved.",
        override val recovery: List<String> = listOf(
            "Re-download the model",
            "Check storage permissions",
            "Restart the app"
        )
    ) : ModelError(message, userMessage, recovery)

    data class InsufficientMemory(
        val requiredMB: Int,
        val availableMB: Int,
        override val message: String = "Insufficient memory: need ${requiredMB}MB, have ${availableMB}MB",
        override val userMessage: String = "Not enough memory to load this model. You need at least ${requiredMB}MB of free RAM.",
        override val recovery: List<String> = listOf(
            "Close other apps to free up memory",
            "Use a smaller model (TinyLlama or Phi-2)",
            "Reduce context length in Performance Settings",
            "Restart your device"
        )
    ) : ModelError(message, userMessage, recovery)

    data class ModelCorrupted(
        override val message: String = "Model file is corrupted",
        override val userMessage: String = "The model file appears to be corrupted or incomplete.",
        override val recovery: List<String> = listOf(
            "Delete and re-download the model",
            "Check your internet connection was stable during download",
            "Try a different model"
        )
    ) : ModelError(message, userMessage, recovery)

    data class InferenceError(
        val errorCode: Int,
        override val message: String = "Inference failed with code $errorCode",
        override val userMessage: String = "The model encountered an error while generating a response.",
        override val recovery: List<String> = listOf(
            "Reload the model",
            "Reduce thread count to 1 in Performance Settings",
            "Try a shorter prompt",
            "Restart the app"
        )
    ) : ModelError(message, userMessage, recovery)

    data class TokenizationError(
        override val message: String = "Failed to tokenize input",
        override val userMessage: String = "Couldn't process your message. It may contain unsupported characters.",
        override val recovery: List<String> = listOf(
            "Try rephrasing your message",
            "Remove special characters or emojis",
            "Reload the model"
        )
    ) : ModelError(message, userMessage, recovery)

    data class ContextLengthExceeded(
        val tokensUsed: Int,
        val maxTokens: Int,
        override val message: String = "Context length exceeded: $tokensUsed/$maxTokens tokens",
        override val userMessage: String = "Your conversation is too long. The model can only remember $maxTokens tokens.",
        override val recovery: List<String> = listOf(
            "Start a new conversation",
            "Increase context length in Performance Settings (uses more memory)",
            "Summarize previous messages"
        )
    ) : ModelError(message, userMessage, recovery)

    data class DownloadError(
        val httpCode: Int?,
        override val message: String = "Download failed" + (httpCode?.let { " (HTTP $it)" } ?: ""),
        override val userMessage: String = "Failed to download the model. " + when (httpCode) {
            404 -> "Model not found on server."
            403 -> "Access denied."
            in 500..599 -> "Server error. Try again later."
            else -> "Check your internet connection."
        },
        override val recovery: List<String> = listOf(
            "Check your internet connection",
            "Try again in a few minutes",
            "Use a different model",
            if (httpCode in 500..599) "Server may be down, try later" else "Check VPN/proxy settings"
        )
    ) : ModelError(message, userMessage, recovery)

    data class UnsupportedModel(
        val reason: String,
        override val message: String = "Model not supported: $reason",
        override val userMessage: String = "This model isn't supported. $reason",
        override val recovery: List<String> = listOf(
            "Use a GGUF model instead",
            "Check the model file format",
            "Download a supported model from HuggingFace"
        )
    ) : ModelError(message, userMessage, recovery)

    data class PermissionError(
        val permission: String,
        override val message: String = "Missing permission: $permission",
        override val userMessage: String = "The app needs storage permission to access model files.",
        override val recovery: List<String> = listOf(
            "Grant storage permission in app settings",
            "Restart the app after granting permission"
        )
    ) : ModelError(message, userMessage, recovery)

    data class NetworkError(
        override val message: String = "Network unavailable",
        override val userMessage: String = "No internet connection. Models can't be downloaded.",
        override val recovery: List<String> = listOf(
            "Connect to WiFi or mobile data",
            "Check airplane mode is off",
            "Already downloaded models will still work offline"
        )
    ) : ModelError(message, userMessage, recovery)

    data class UnknownError(
        override val message: String,
        override val userMessage: String = "An unexpected error occurred: $message",
        override val recovery: List<String> = listOf(
            "Restart the app",
            "Clear app cache in system settings",
            "Reinstall the app if problem persists"
        )
    ) : ModelError(message, userMessage, recovery)
}

/**
 * Extension to convert exceptions to ModelError
 */
fun Throwable.toModelError(): ModelError {
    return when {
        message?.contains("memory", ignoreCase = true) == true ||
        message?.contains("OOM", ignoreCase = true) == true ->
            ModelError.InsufficientMemory(
                requiredMB = 2048, // Estimate
                availableMB = 0 // Unknown
            )

        message?.contains("not found", ignoreCase = true) == true ||
        message?.contains("no such file", ignoreCase = true) == true ->
            ModelError.ModelNotFound()

        message?.contains("corrupt", ignoreCase = true) == true ||
        message?.contains("invalid", ignoreCase = true) == true ->
            ModelError.ModelCorrupted()

        message?.contains("network", ignoreCase = true) == true ||
        message?.contains("connection", ignoreCase = true) == true ->
            ModelError.NetworkError()

        else -> ModelError.UnknownError(message ?: "Unknown error")
    }
}
