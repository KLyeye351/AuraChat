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
     * 首次启动时预置主流 AI 服务商模板，用户只需填入自己的 API Key 即可开箱使用。
     */
    suspend fun ensureDefaultProviders() {
        if (providerDao.count() > 0) return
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
        imageMaxDimension = settings.imageMaxDimension
    )

    suspend fun setThemeMode(mode: ThemeMode) = preferences.setThemeMode(mode)
    suspend fun setSystemPrompt(prompt: String) = preferences.setSystemPrompt(prompt)
    suspend fun setTemperature(value: Float) = preferences.setTemperature(value)
    suspend fun setImageMaxDimension(maxDim: Int) = preferences.setImageMaxDimension(maxDim)
}
