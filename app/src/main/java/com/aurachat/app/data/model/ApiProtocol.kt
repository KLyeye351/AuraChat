package com.aurachat.app.data.model

enum class ApiProtocol(
    val displayName: String,
    val shortLabel: String,
    val description: String
) {
    OPENAI_COMPATIBLE(
        displayName = "OpenAI 兼容协议",
        shortLabel = "OpenAI",
        description = "适用于 OpenAI、DeepSeek、通义千问、Kimi、智谱、Grok、Ollama 及各类中转站"
    ),
    ANTHROPIC(
        displayName = "Anthropic Claude 原生",
        shortLabel = "Claude",
        description = "使用 Anthropic /v1/messages 原生流式协议与 x-api-key 认证"
    ),
    GEMINI(
        displayName = "Google Gemini 原生",
        shortLabel = "Gemini",
        description = "使用 Google Generative Language API 原生流式多模态协议"
    );

    companion object {
        fun fromNameSafe(name: String?): ApiProtocol =
            entries.firstOrNull { it.name == name } ?: OPENAI_COMPATIBLE
    }
}
