package com.aurachat.app.data.model

/**
 * 思考深度 / 推理强度档位，跨协议自动映射至各厂商官方思考参数：
 * - DeepSeek V4: reasoning_effort (none / low / medium / high / max) + thinking
 * - OpenAI GPT-6 / o-series / Grok: reasoning_effort
 * - Anthropic Claude 5.5+: adaptive thinking + output_config.effort
 * - Google Gemini 3+/4+: thinkingConfig.thinkingLevel (MINIMAL / LOW / MEDIUM / HIGH / XHIGH)
 * - 通义千问 Qwen: enable_thinking + thinking_budget
 * - 智谱 GLM / 豆包: thinking + reasoning_effort
 */
enum class ThinkingEffort(
    val label: String,
    val badgeLabel: String,
    val description: String,
    val levelBars: Int
) {
    AUTO(
        label = "默认",
        badgeLabel = "思考 · 默认",
        description = "交由模型按官方默认策略决定是否思考及深度",
        levelBars = -1
    ),
    OFF(
        label = "关闭",
        badgeLabel = "关闭思考",
        description = "关闭深度思考（若模型支持），响应速度最快",
        levelBars = 0
    ),
    LOW(
        label = "浅度",
        badgeLabel = "思考 · 浅度",
        description = "轻量推理，兼顾响应速度与基础逻辑准确性",
        levelBars = 1
    ),
    MEDIUM(
        label = "中度",
        badgeLabel = "思考 · 中度",
        description = "均衡思考深度与耗时，适合大多数日常复杂问题",
        levelBars = 2
    ),
    HIGH(
        label = "深度",
        badgeLabel = "思考 · 深度",
        description = "更充分的多步推理，适合编程、数学与严谨分析",
        levelBars = 3
    ),
    MAX(
        label = "极致",
        badgeLabel = "思考 · 极致",
        description = "启用最大思考预算，全力攻克高难度问题",
        levelBars = 4
    );

    companion object {
        fun fromNameSafe(name: String?): ThinkingEffort =
            entries.firstOrNull { it.name == name } ?: AUTO
    }
}
