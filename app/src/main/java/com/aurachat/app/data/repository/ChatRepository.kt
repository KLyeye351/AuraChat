package com.aurachat.app.data.repository

import com.aurachat.app.data.local.AppPreferences
import com.aurachat.app.data.local.ChatDao
import com.aurachat.app.data.local.ProviderDao
import com.aurachat.app.data.local.ThemeMode
import com.aurachat.app.data.local.UserSettings
import com.aurachat.app.data.model.ChatMessage
import com.aurachat.app.data.model.Conversation
import com.aurachat.app.data.model.ModelBrand
import com.aurachat.app.data.model.ProviderConfig
import com.aurachat.app.data.model.ThinkingEffort
import com.aurachat.app.data.network.AiApiClient
import com.aurachat.app.data.network.ConnectionTestResult
import com.aurachat.app.data.network.StreamChunk
import com.aurachat.app.util.ImageUtils
import kotlinx.coroutines.flow.Flow

class ChatRepository(
    private val providerDao: ProviderDao,
    private val chatDao: ChatDao,
    private val preferences: AppPreferences,
    private val apiClient: AiApiClient
) {
    val providersFlow: Flow<List<ProviderConfig>> = providerDao.observeAll()
    val conversationsFlow: Flow<List<Conversation>> = chatDao.observeConversations()
    val settingsFlow: Flow<UserSettings> = preferences.settingsFlow

    fun observeMessages(conversationId: String): Flow<List<ChatMessage>> =
        chatDao.observeMessages(conversationId)

    /**
     * 首次启动时预置主流 AI 服务商模板；
     * 从旧版本升级时自动将已退役的旧默认模型列表更新为最新官方模型，同时保留用户已填的 API Key 与地址。
     */
    suspend fun ensureDefaultProviders() {
        val existing = providerDao.getAll()
        if (existing.isEmpty()) {
            val now = System.currentTimeMillis()
            val presets = listOf(
                ModelBrand.OPENAI,
                ModelBrand.CLAUDE,
                ModelBrand.GEMINI,
                ModelBrand.DEEPSEEK,
                ModelBrand.QWEN
            ).mapIndexed { idx, brand ->
                ProviderConfig(
                    name = brand.displayName,
                    brand = brand,
                    protocol = brand.defaultProtocol,
                    baseUrl = brand.defaultBaseUrl,
                    apiKey = "",
                    models = brand.defaultModels,
                    selectedModel = brand.defaultModels.firstOrNull().orEmpty(),
                    isSelected = idx == 0,
                    createdAt = now + idx
                )
            }
            providerDao.upsertAll(presets)
            return
        }

        // 兼容 v1.0.0 升级：自动迁移已下线/过时的旧预置模型列表（保留用户的 API Key）
        for (provider in existing) {
            val legacySet = LEGACY_V1_DEFAULT_MODELS[provider.brand] ?: continue
            val isLegacyDefault = provider.models.isNotEmpty() && provider.models.all { it in legacySet }
            if (isLegacyDefault) {
                val updatedModels = provider.brand.defaultModels
                val updatedSelected = if (provider.selectedModel in updatedModels) {
                    provider.selectedModel
                } else {
                    updatedModels.firstOrNull().orEmpty()
                }
                providerDao.update(
                    provider.copy(
                        models = updatedModels,
                        selectedModel = updatedSelected
                    )
                )
            }
        }
    }

    companion object {
        private val LEGACY_V1_DEFAULT_MODELS: Map<ModelBrand, Set<String>> = mapOf(
            ModelBrand.OPENAI to setOf("gpt-4o", "gpt-4.1", "gpt-4o-mini", "o3-mini", "gpt-5"),
            ModelBrand.CLAUDE to setOf(
                "claude-sonnet-4-20250514",
                "claude-opus-4-20250514",
                "claude-3-7-sonnet-20250219",
                "claude-3-5-haiku-20241022"
            ),
            ModelBrand.GEMINI to setOf("gemini-2.5-pro", "gemini-2.5-flash", "gemini-2.0-flash"),
            ModelBrand.DEEPSEEK to setOf("deepseek-chat", "deepseek-reasoner"),
            ModelBrand.QWEN to setOf("qwen-max", "qwen-plus", "qwen-vl-max", "qwq-plus"),
            ModelBrand.GROK to setOf("grok-3", "grok-3-mini", "grok-2-vision-1212"),
            ModelBrand.KIMI to setOf("kimi-k2-0711-preview", "moonshot-v1-auto", "moonshot-v1-8k-vision-preview"),
            ModelBrand.GLM to setOf("glm-4-plus", "glm-4v-plus", "glm-z1-air"),
            ModelBrand.LLAMA to setOf("meta-llama/llama-4-scout-17b-16e-instruct", "llama-3.3-70b-versatile"),
            ModelBrand.MISTRAL to setOf("mistral-large-latest", "pixtral-large-latest", "mistral-small-latest"),
            ModelBrand.DOUBAO to setOf("doubao-1-5-pro-32k-250115", "doubao-1-5-vision-pro-32k-250115")
        )
    }

    suspend fun saveProvider(provider: ProviderConfig, selectImmediately: Boolean = false) {
        if (selectImmediately) {
            providerDao.clearSelection()
            providerDao.upsert(provider.copy(isSelected = true))
        } else {
            providerDao.upsert(provider)
        }
    }

    suspend fun deleteProvider(provider: ProviderConfig) {
        providerDao.delete(provider)
        if (provider.isSelected) {
            val remaining = providerDao.getAll()
            val next = remaining.firstOrNull { it.isConfigured } ?: remaining.firstOrNull()
            if (next != null) {
                providerDao.selectProviderAndModel(next.id, next.activeModel)
            }
        }
    }

    suspend fun selectModel(providerId: String, modelId: String) {
        providerDao.selectProviderAndModel(providerId, modelId)
    }

    suspend fun fetchRemoteModels(provider: ProviderConfig): Result<List<String>> =
        apiClient.fetchModels(provider)

    suspend fun testProviderConnection(provider: ProviderConfig): ConnectionTestResult =
        apiClient.testConnection(provider)

    suspend fun createConversation(
        title: String,
        providerId: String?,
        modelId: String?
    ): Conversation {
        val conversation = Conversation(
            title = title,
            providerId = providerId,
            modelId = modelId
        )
        chatDao.upsertConversation(conversation)
        return conversation
    }

    suspend fun renameConversation(conversationId: String, newTitle: String) {
        if (newTitle.isNotBlank()) {
            chatDao.updateConversationTitle(conversationId, newTitle.trim())
        }
    }

    suspend fun deleteConversation(conversationId: String) {
        val messages = chatDao.getMessages(conversationId)
        val allImages = messages.flatMap { it.imagePaths }
        ImageUtils.deleteImageFiles(allImages)
        chatDao.deleteConversation(conversationId)
    }

    suspend fun getMessages(conversationId: String): List<ChatMessage> =
        chatDao.getMessages(conversationId)

    suspend fun insertMessage(message: ChatMessage) {
        chatDao.upsertMessage(message)
    }

    suspend fun updateMessage(
        messageId: String,
        content: String,
        reasoningContent: String,
        isError: Boolean = false
    ) {
        chatDao.updateMessageContent(messageId, content, reasoningContent, isError)
    }

    suspend fun deleteMessage(messageId: String) {
        chatDao.deleteMessage(messageId)
    }

    suspend fun touchConversation(conversationId: String, providerId: String?, modelId: String?) {
        chatDao.touchConversation(conversationId, providerId, modelId)
    }

    fun streamCompletion(
        provider: ProviderConfig,
        modelId: String,
        history: List<ChatMessage>,
        settings: UserSettings
    ): Flow<StreamChunk> = apiClient.streamChat(
        provider = provider,
        modelId = modelId,
        history = history,
        systemPrompt = settings.systemPrompt,
        temperature = settings.temperature,
        imageMaxDimension = settings.imageMaxDimension,
        thinkingEffort = settings.thinkingEffort
    )

    suspend fun setThemeMode(mode: ThemeMode) = preferences.setThemeMode(mode)
    suspend fun setSystemPrompt(prompt: String) = preferences.setSystemPrompt(prompt)
    suspend fun setTemperature(value: Float) = preferences.setTemperature(value)
    suspend fun setImageMaxDimension(maxDim: Int) = preferences.setImageMaxDimension(maxDim)
    suspend fun setThinkingEffort(effort: ThinkingEffort) = preferences.setThinkingEffort(effort)
}
