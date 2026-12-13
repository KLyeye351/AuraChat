package com.aurachat.app.data.model

import androidx.compose.ui.graphics.Color

/**
 * 热门 AI 模型与服务商品牌定义，内置默认接口地址、协议类型、常用模型与品牌色。
 */
enum class ModelBrand(
    val displayName: String,
    val accentLight: Color,
    val accentDark: Color,
    val defaultProtocol: ApiProtocol,
    val defaultBaseUrl: String,
    val defaultModels: List<String>,
    val keyHint: String
) {
    OPENAI(
        displayName = "OpenAI",
        accentLight = Color(0xFF10A37F),
        accentDark = Color(0xFF34D399),
        defaultProtocol = ApiProtocol.OPENAI_COMPATIBLE,
        defaultBaseUrl = "https://api.openai.com/v1",
        defaultModels = listOf("gpt-4o", "gpt-4.1", "gpt-4o-mini", "o3-mini", "gpt-5"),
        keyHint = "sk-..."
    ),
    CLAUDE(
        displayName = "Claude",
        accentLight = Color(0xFFD97757),
        accentDark = Color(0xFFE89578),
        defaultProtocol = ApiProtocol.ANTHROPIC,
        defaultBaseUrl = "https://api.anthropic.com",
        defaultModels = listOf(
            "claude-sonnet-4-20250514",
            "claude-opus-4-20250514",
            "claude-3-7-sonnet-20250219",
            "claude-3-5-haiku-20241022"
        ),
        keyHint = "sk-ant-..."
    ),
    GEMINI(
        displayName = "Gemini",
        accentLight = Color(0xFF3B82F6),
        accentDark = Color(0xFF60A5FA),
        defaultProtocol = ApiProtocol.GEMINI,
        defaultBaseUrl = "https://generativelanguage.googleapis.com",
        defaultModels = listOf(
            "gemini-2.5-pro",
            "gemini-2.5-flash",
            "gemini-2.0-flash"
        ),
        keyHint = "AIza..."
    ),
    DEEPSEEK(
        displayName = "DeepSeek",
        accentLight = Color(0xFF4D6BFE),
        accentDark = Color(0xFF7B93FF),
        defaultProtocol = ApiProtocol.OPENAI_COMPATIBLE,
        defaultBaseUrl = "https://api.deepseek.com/v1",
        defaultModels = listOf("deepseek-chat", "deepseek-reasoner"),
        keyHint = "sk-..."
    ),
    QWEN(
        displayName = "通义千问",
        accentLight = Color(0xFF635BFF),
        accentDark = Color(0xFF8B85FF),
        defaultProtocol = ApiProtocol.OPENAI_COMPATIBLE,
        defaultBaseUrl = "https://dashscope.aliyuncs.com/compatible-mode/v1",
        defaultModels = listOf("qwen-max", "qwen-plus", "qwen-vl-max", "qwq-plus"),
        keyHint = "sk-..."
    ),
    GROK(
        displayName = "Grok",
        accentLight = Color(0xFF18181B),
        accentDark = Color(0xFFF4F4F5),
        defaultProtocol = ApiProtocol.OPENAI_COMPATIBLE,
        defaultBaseUrl = "https://api.x.ai/v1",
        defaultModels = listOf("grok-3", "grok-3-mini", "grok-2-vision-1212"),
        keyHint = "xai-..."
    ),
    KIMI(
        displayName = "Kimi",
        accentLight = Color(0xFF2563EB),
        accentDark = Color(0xFF60A5FA),
        defaultProtocol = ApiProtocol.OPENAI_COMPATIBLE,
        defaultBaseUrl = "https://api.moonshot.cn/v1",
        defaultModels = listOf("kimi-k2-0711-preview", "moonshot-v1-auto", "moonshot-v1-8k-vision-preview"),
        keyHint = "sk-..."
    ),
    GLM(
        displayName = "智谱 GLM",
        accentLight = Color(0xFF2F54EB),
        accentDark = Color(0xFF6985FF),
        defaultProtocol = ApiProtocol.OPENAI_COMPATIBLE,
        defaultBaseUrl = "https://open.bigmodel.cn/api/paas/v4",
        defaultModels = listOf("glm-4-plus", "glm-4v-plus", "glm-z1-air"),
        keyHint = "id.secret"
    ),
    LLAMA(
        displayName = "Llama",
        accentLight = Color(0xFF0668E1),
        accentDark = Color(0xFF4C9AFF),
        defaultProtocol = ApiProtocol.OPENAI_COMPATIBLE,
        defaultBaseUrl = "https://api.groq.com/openai/v1",
        defaultModels = listOf(
            "meta-llama/llama-4-scout-17b-16e-instruct",
            "llama-3.3-70b-versatile"
        ),
        keyHint = "gsk_..."
    ),
    MISTRAL(
        displayName = "Mistral",
        accentLight = Color(0xFFFA520F),
        accentDark = Color(0xFFFF7A45),
        defaultProtocol = ApiProtocol.OPENAI_COMPATIBLE,
        defaultBaseUrl = "https://api.mistral.ai/v1",
        defaultModels = listOf("mistral-large-latest", "pixtral-large-latest", "mistral-small-latest"),
        keyHint = "API Key"
    ),
    DOUBAO(
        displayName = "豆包",
        accentLight = Color(0xFF1664FF),
        accentDark = Color(0xFF5C93FF),
        defaultProtocol = ApiProtocol.OPENAI_COMPATIBLE,
        defaultBaseUrl = "https://ark.cn-beijing.volces.com/api/v3",
        defaultModels = listOf("doubao-1-5-pro-32k-250115", "doubao-1-5-vision-pro-32k-250115"),
        keyHint = "ARK API Key"
    ),
    CUSTOM(
        displayName = "自定义 API",
        accentLight = Color(0xFF52525B),
        accentDark = Color(0xFFA1A1AA),
        defaultProtocol = ApiProtocol.OPENAI_COMPATIBLE,
        defaultBaseUrl = "https://openrouter.ai/api/v1",
        defaultModels = listOf("openai/gpt-4o", "anthropic/claude-sonnet-4", "deepseek/deepseek-r1"),
        keyHint = "sk-..."
    );

    fun accent(isDark: Boolean): Color = if (isDark) accentDark else accentLight

    companion object {
        fun fromNameSafe(name: String?): ModelBrand =
            entries.firstOrNull { it.name == name } ?: CUSTOM

        /**
         * 根据模型 ID 智能匹配最贴合的热门模型图标（适用于 OpenRouter / OneAPI 等聚合中转站）。
         */
        fun detect(
            modelId: String?,
            fallback: ModelBrand = CUSTOM,
            baseUrl: String? = null
        ): ModelBrand {
            val m = modelId?.lowercase().orEmpty()
            if (m.isNotBlank()) {
                when {
                    m.contains("claude") || m.contains("anthropic") -> return CLAUDE
                    m.contains("gemini") || m.contains("gemma") -> return GEMINI
                    m.contains("deepseek") -> return DEEPSEEK
                    m.contains("qwen") || m.contains("qwq") || m.contains("tongyi") -> return QWEN
                    m.contains("grok") -> return GROK
                    m.contains("kimi") || m.contains("moonshot") -> return KIMI
                    m.contains("glm") || m.contains("chatglm") || m.contains("zhipu") -> return GLM
                    m.contains("llama") -> return LLAMA
                    m.contains("mistral") || m.contains("pixtral") || m.contains("mixtral") -> return MISTRAL
                    m.contains("doubao") || m.contains("ep-") -> return DOUBAO
                    m.contains("gpt") || m.startsWith("o1") || m.startsWith("o3") ||
                        m.startsWith("o4") || m.contains("/o1") || m.contains("/o3") ||
                        m.contains("/o4") || m.contains("chatgpt") || m.contains("openai") -> return OPENAI
                }
            }
            if (fallback != CUSTOM) return fallback
            val url = baseUrl?.lowercase().orEmpty()
            return when {
                url.contains("openai.com") -> OPENAI
                url.contains("anthropic.com") -> CLAUDE
                url.contains("googleapis.com") -> GEMINI
                url.contains("deepseek.com") -> DEEPSEEK
                url.contains("dashscope") -> QWEN
                url.contains("x.ai") -> GROK
                url.contains("moonshot") -> KIMI
                url.contains("bigmodel") -> GLM
                url.contains("mistral.ai") -> MISTRAL
                url.contains("volces.com") -> DOUBAO
                else -> CUSTOM
            }
        }
    }
}
