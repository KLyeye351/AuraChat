package com.aurachat.app.data.model

import androidx.compose.ui.graphics.Color

/**
 * 热门 AI 模型与服务商品牌定义（已同步 2026 年底最新官方 API 模型 ID），
 * 内置默认接口地址、协议类型、常用模型与品牌色。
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
        defaultModels = listOf(
            "gpt-6.3-astra",
            "gpt-6.2-sol",
            "gpt-6.1-terra",
            "gpt-6-luna"
        ),
        keyHint = "sk-..."
    ),
    CLAUDE(
        displayName = "Claude",
        accentLight = Color(0xFFD97757),
        accentDark = Color(0xFFE89578),
        defaultProtocol = ApiProtocol.ANTHROPIC,
        defaultBaseUrl = "https://api.anthropic.com",
        defaultModels = listOf(
            "claude-sonnet-5-5",
            "claude-opus-5-5",
            "claude-haiku-5-5",
            "claude-fable-5-2"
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
            "gemini-4-neon",
            "gemini-4-carbon",
            "gemini-4-hydrogen",
            "gemini-3.8-flash",
            "gemini-3.5-flash-lite"
        ),
        keyHint = "AIza..."
    ),
    DEEPSEEK(
        displayName = "DeepSeek",
        accentLight = Color(0xFF4D6BFE),
        accentDark = Color(0xFF7B93FF),
        defaultProtocol = ApiProtocol.OPENAI_COMPATIBLE,
        defaultBaseUrl = "https://api.deepseek.com/v1",
        defaultModels = listOf(
            "deepseek-flash",
            "deepseek-v4-pro"
        ),
        keyHint = "sk-..."
    ),
    QWEN(
        displayName = "通义千问",
        accentLight = Color(0xFF635BFF),
        accentDark = Color(0xFF8B85FF),
        defaultProtocol = ApiProtocol.OPENAI_COMPATIBLE,
        defaultBaseUrl = "https://dashscope.aliyuncs.com/compatible-mode/v1",
        defaultModels = listOf(
            "qwen4-max",
            "qwen3.8-max",
            "qwen3.7-plus",
            "qwen3.8-flash",
            "qwen3-vl-plus"
        ),
        keyHint = "sk-..."
    ),
    GROK(
        displayName = "Grok",
        accentLight = Color(0xFF18181B),
        accentDark = Color(0xFFF4F4F5),
        defaultProtocol = ApiProtocol.OPENAI_COMPATIBLE,
        defaultBaseUrl = "https://api.x.ai/v1",
        defaultModels = listOf(
            "grok-4.7",
            "grok-4.6",
            "grok-420-reasoning"
        ),
        keyHint = "xai-..."
    ),
    KIMI(
        displayName = "Kimi",
        accentLight = Color(0xFF2563EB),
        accentDark = Color(0xFF60A5FA),
        defaultProtocol = ApiProtocol.OPENAI_COMPATIBLE,
        defaultBaseUrl = "https://api.moonshot.cn/v1",
        defaultModels = listOf(
            "kimi-k3.1-pro",
            "kimi-k3",
            "kimi-k2.7-code",
            "kimi-k2.6"
        ),
        keyHint = "sk-..."
    ),
    GLM(
        displayName = "智谱 GLM",
        accentLight = Color(0xFF2F54EB),
        accentDark = Color(0xFF6985FF),
        defaultProtocol = ApiProtocol.OPENAI_COMPATIBLE,
        defaultBaseUrl = "https://open.bigmodel.cn/api/paas/v4",
        defaultModels = listOf(
            "glm-5.4",
            "glm-5.3",
            "glm-5.3-Flash",
            "glm-5v-turbo",
            "glm-4.7"
        ),
        keyHint = "id.secret"
    ),
    LLAMA(
        displayName = "Meta / Llama",
        accentLight = Color(0xFF0668E1),
        accentDark = Color(0xFF4C9AFF),
        defaultProtocol = ApiProtocol.OPENAI_COMPATIBLE,
        defaultBaseUrl = "https://openrouter.ai/api/v1",
        defaultModels = listOf(
            "meta/muse-wonder",
            "meta/muse-ember",
            "meta/llama-4-maverick",
            "meta/llama-4-scout"
        ),
        keyHint = "sk-or-..."
    ),
    MISTRAL(
        displayName = "Mistral",
        accentLight = Color(0xFFFA520F),
        accentDark = Color(0xFFFF7A45),
        defaultProtocol = ApiProtocol.OPENAI_COMPATIBLE,
        defaultBaseUrl = "https://api.mistral.ai/v1",
        defaultModels = listOf(
            "mistral-large-4",
            "mistral-small-2603",
            "ministral-14b-latest",
            "codestral-2508"
        ),
        keyHint = "API Key"
    ),
    DOUBAO(
        displayName = "豆包",
        accentLight = Color(0xFF1664FF),
        accentDark = Color(0xFF5C93FF),
        defaultProtocol = ApiProtocol.OPENAI_COMPATIBLE,
        defaultBaseUrl = "https://ark.cn-beijing.volces.com/api/v3",
        defaultModels = listOf(
            "doubao-seed-2-1-pro-260915",
            "doubao-seed-evolving",
            "doubao-seed-2-1-lite-260915",
            "doubao-seed-code"
        ),
        keyHint = "ARK API Key"
    ),
    CUSTOM(
        displayName = "自定义 API",
        accentLight = Color(0xFF52525B),
        accentDark = Color(0xFFA1A1AA),
        defaultProtocol = ApiProtocol.OPENAI_COMPATIBLE,
        defaultBaseUrl = "https://openrouter.ai/api/v1",
        defaultModels = listOf(
            "openai/gpt-6.3-astra",
            "anthropic/claude-sonnet-5-5",
            "google/gemini-4-neon",
            "deepseek/deepseek-v4-pro"
        ),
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
                    m.contains("claude") || m.contains("anthropic") || m.contains("fable") -> return CLAUDE
                    m.contains("gemini") || m.contains("gemma") -> return GEMINI
                    m.contains("deepseek") -> return DEEPSEEK
                    m.contains("qwen") || m.contains("qwq") || m.contains("tongyi") -> return QWEN
                    m.contains("grok") -> return GROK
                    m.contains("kimi") || m.contains("moonshot") -> return KIMI
                    m.contains("glm") || m.contains("chatglm") || m.contains("zhipu") -> return GLM
                    m.contains("llama") || m.contains("muse-") || m.startsWith("meta/") -> return LLAMA
                    m.contains("mistral") || m.contains("ministral") || m.contains("pixtral") ||
                        m.contains("mixtral") || m.contains("codestral") || m.contains("magistral") -> return MISTRAL
                    m.contains("doubao") || m.contains("dola-seed") || m.startsWith("seed-") || m.contains("ep-") -> return DOUBAO
                    m.contains("gpt") || m.contains("astra") || m.contains("chatgpt") ||
                        m.contains("openai") || m.startsWith("o1") || m.startsWith("o3") ||
                        m.startsWith("o4") || m.contains("/o1") || m.contains("/o3") ||
                        m.contains("/o4") -> return OPENAI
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
