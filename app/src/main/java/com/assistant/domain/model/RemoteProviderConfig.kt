package com.assistant.domain.model

enum class ProviderType(
    val id: String,
    val displayName: String,
    val defaultBaseUrl: String,
    val requiresApiKey: Boolean
) {
    OPENAI(
        id = "openai",
        displayName = "OpenAI",
        defaultBaseUrl = "https://api.openai.com/v1",
        requiresApiKey = true
    ),
    ANTHROPIC(
        id = "anthropic",
        displayName = "Anthropic",
        defaultBaseUrl = "https://api.anthropic.com/v1",
        requiresApiKey = true
    ),
    GEMINI(
        id = "gemini",
        displayName = "Google Gemini",
        defaultBaseUrl = "https://generativelanguage.googleapis.com/v1beta",
        requiresApiKey = true
    ),
    MOONSHOT(
        id = "moonshot",
        displayName = "Moonshot (Kimi)",
        defaultBaseUrl = "https://api.moonshot.cn/v1",
        requiresApiKey = true
    ),
    OPENROUTER(
        id = "openrouter",
        displayName = "OpenRouter",
        defaultBaseUrl = "https://openrouter.ai/api/v1",
        requiresApiKey = true
    ),
    AWS_BEDROCK(
        id = "aws_bedrock",
        displayName = "AWS Bedrock",
        defaultBaseUrl = "https://bedrock-runtime.us-east-1.amazonaws.com",
        requiresApiKey = true
    ),
    CUSTOM_OPENAI(
        id = "custom_openai",
        displayName = "Custom OpenAI Endpoint",
        defaultBaseUrl = "http://localhost:11434/v1",
        requiresApiKey = false
    );

    companion object {
        fun fromId(id: String): ProviderType = values().find { it.id == id } ?: OPENAI
    }
}

data class RemoteModelInfo(
    val modelId: String,
    val displayName: String,
    val providerType: ProviderType,
    val isPreset: Boolean = true
) {
    companion object {
        val PRESETS = listOf(
            // Anthropic
            RemoteModelInfo("claude-fable-5", "Claude Fable 5", ProviderType.ANTHROPIC),
            RemoteModelInfo("claude-opus-5", "Claude Opus 5", ProviderType.ANTHROPIC),
            RemoteModelInfo("claude-opus-5-fast", "Claude Opus 5 Fast", ProviderType.ANTHROPIC),
            RemoteModelInfo("claude-sonnet-5", "Claude Sonnet 5", ProviderType.ANTHROPIC),
            RemoteModelInfo("claude-haiku-4-5-20251001", "Claude Haiku 4.5", ProviderType.ANTHROPIC),

            // OpenAI
            RemoteModelInfo("gpt-5.6-sol", "GPT-5.6 Sol (Flagship)", ProviderType.OPENAI),
            RemoteModelInfo("gpt-5.6-terra", "GPT-5.6 Terra (Balanced)", ProviderType.OPENAI),
            RemoteModelInfo("gpt-5.6-luna", "GPT-5.6 Luna (Fast)", ProviderType.OPENAI),
            RemoteModelInfo("gpt-5.4", "GPT-5.4 Workhorse", ProviderType.OPENAI),
            RemoteModelInfo("o4-mini", "o4-mini Reasoning", ProviderType.OPENAI),
            RemoteModelInfo("o3-pro", "o3-pro Reasoning", ProviderType.OPENAI),

            // Moonshot AI / Kimi
            RemoteModelInfo("kimi-k3", "Kimi K3 Max", ProviderType.MOONSHOT),
            RemoteModelInfo("kimi-k3-swarm", "Kimi K3 Swarm Max", ProviderType.MOONSHOT),

            // Google Gemini
            RemoteModelInfo("gemini-3.6-flash", "Gemini 3.6 Flash", ProviderType.GEMINI),
            RemoteModelInfo("gemini-3.5-pro", "Gemini 3.5 Pro", ProviderType.GEMINI),
            RemoteModelInfo("gemini-3.5-flash-lite", "Gemini 3.5 Flash-Lite", ProviderType.GEMINI),

            // OpenRouter
            RemoteModelInfo("moonshotai/kimi-k3", "Kimi K3 Max (OpenRouter)", ProviderType.OPENROUTER),
            RemoteModelInfo("anthropic/claude-fable-5", "Claude Fable 5 (OpenRouter)", ProviderType.OPENROUTER),
            RemoteModelInfo("anthropic/claude-opus-5", "Claude Opus 5 (OpenRouter)", ProviderType.OPENROUTER),
            RemoteModelInfo("openai/gpt-5.6-sol", "GPT-5.6 Sol (OpenRouter)", ProviderType.OPENROUTER),
            RemoteModelInfo("deepseek/deepseek-v4", "DeepSeek V4 (OpenRouter)", ProviderType.OPENROUTER),
            RemoteModelInfo("deepseek/deepseek-r1", "DeepSeek R1 (OpenRouter)", ProviderType.OPENROUTER),
            RemoteModelInfo("meta-llama/llama-3.3-70b-instruct", "Llama 3.3 70B (OpenRouter)", ProviderType.OPENROUTER),

            // AWS Bedrock
            RemoteModelInfo("us.anthropic.claude-fable-5-v1:0", "Claude Fable 5 (Bedrock)", ProviderType.AWS_BEDROCK),
            RemoteModelInfo("us.amazon.nova-pro-v1:0", "Amazon Nova Pro (Bedrock)", ProviderType.AWS_BEDROCK),
            RemoteModelInfo("us.meta.llama3-3-70b-instruct-v1:0", "Llama 3.3 70B (Bedrock)", ProviderType.AWS_BEDROCK),

            // Custom / LocalAI / Ollama / LM Studio
            RemoteModelInfo("kimi-k3", "Ollama Kimi K3 (Custom)", ProviderType.CUSTOM_OPENAI),
            RemoteModelInfo("deepseek-v4:14b", "Ollama DeepSeek V4 14B (Custom)", ProviderType.CUSTOM_OPENAI),
            RemoteModelInfo("llama3.3", "Ollama Llama 3.3 (Custom)", ProviderType.CUSTOM_OPENAI)
        )
    }
}

data class ProviderSetting(
    val providerType: ProviderType,
    val customBaseUrl: String? = null,
    val isEnabled: Boolean = false,
    val activeModelId: String = RemoteModelInfo.PRESETS.first { it.providerType == providerType }.modelId
) {
    val baseUrl: String
        get() = customBaseUrl.takeIf { !it.isNullOrBlank() } ?: providerType.defaultBaseUrl
}
