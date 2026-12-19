package com.aurachat.app.ui

import android.app.Application
import android.net.Uri
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.aurachat.app.AuraChatApplication
import com.aurachat.app.data.local.ThemeMode
import com.aurachat.app.data.local.UserSettings
import com.aurachat.app.data.model.ChatMessage
import com.aurachat.app.data.model.Conversation
import com.aurachat.app.data.model.MessageRole
import com.aurachat.app.data.model.ProviderConfig
import com.aurachat.app.data.model.ThinkingEffort
import com.aurachat.app.data.network.ConnectionTestResult
import com.aurachat.app.util.ImageUtils
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.io.File

@OptIn(ExperimentalCoroutinesApi::class)
class MainViewModel(application: Application) : AndroidViewModel(application) {

    private val app = application as AuraChatApplication
    private val repository = app.repository

    val providers: StateFlow<List<ProviderConfig>> = repository.providersFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val conversations: StateFlow<List<Conversation>> = repository.conversationsFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val settings: StateFlow<UserSettings> = repository.settingsFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), UserSettings())

    private val _activeConversationId = MutableStateFlow<String?>(null)
    val activeConversationId: StateFlow<String?> = _activeConversationId.asStateFlow()

    val messages: StateFlow<List<ChatMessage>> = _activeConversationId
        .flatMapLatest { id ->
            if (id == null) flowOf(emptyList()) else repository.observeMessages(id)
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val activeProvider: StateFlow<ProviderConfig?> = providers
        .combine(_activeConversationId) { list, _ ->
            list.firstOrNull { it.isSelected }
                ?: list.firstOrNull { it.isConfigured }
                ?: list.firstOrNull()
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), null)

    private val _inputText = MutableStateFlow("")
    val inputText: StateFlow<String> = _inputText.asStateFlow()

    private val _pendingImages = MutableStateFlow<List<String>>(emptyList())
    val pendingImages: StateFlow<List<String>> = _pendingImages.asStateFlow()

    private val _isStreaming = MutableStateFlow(false)
    val isStreaming: StateFlow<Boolean> = _isStreaming.asStateFlow()

    private val _streamingMessageId = MutableStateFlow<String?>(null)
    val streamingMessageId: StateFlow<String?> = _streamingMessageId.asStateFlow()

    private val _isProcessingImage = MutableStateFlow(false)
    val isProcessingImage: StateFlow<Boolean> = _isProcessingImage.asStateFlow()

    private val _toastEvents = MutableSharedFlow<String>(extraBufferCapacity = 8)
    val toastEvents = _toastEvents.asSharedFlow()

    private var streamJob: Job? = null

    init {
        viewModelScope.launch {
            repository.ensureDefaultProviders()
        }
    }

    fun updateInputText(text: String) {
        _inputText.value = text
    }

    fun startNewChat() {
        stopGeneration()
        clearPendingImages(deleteFiles = true)
        _activeConversationId.value = null
        _inputText.value = ""
    }

    fun selectConversation(conversationId: String) {
        if (_activeConversationId.value == conversationId) return
        stopGeneration()
        _activeConversationId.value = conversationId
    }

    fun renameConversation(conversationId: String, newTitle: String) {
        viewModelScope.launch {
            repository.renameConversation(conversationId, newTitle)
        }
    }

    fun deleteConversation(conversationId: String) {
        viewModelScope.launch {
            if (_activeConversationId.value == conversationId) {
                stopGeneration()
                _activeConversationId.value = null
            }
            repository.deleteConversation(conversationId)
        }
    }

    fun selectModel(providerId: String, modelId: String) {
        viewModelScope.launch {
            repository.selectModel(providerId, modelId)
        }
    }

    fun onCameraPhotoCaptured(tempFile: File) {
        viewModelScope.launch {
            if (_pendingImages.value.size >= MAX_ATTACHMENTS) {
                runCatching { tempFile.delete() }
                _toastEvents.tryEmit("单条消息最多附加 $MAX_ATTACHMENTS 张图片")
                return@launch
            }
            _isProcessingImage.value = true
            val savedPath = ImageUtils.persistCameraPhoto(
                context = app,
                tempFile = tempFile,
                maxDimension = settings.value.imageMaxDimension
            )
            _isProcessingImage.value = false
            if (savedPath != null) {
                _pendingImages.update { it + savedPath }
            } else {
                _toastEvents.tryEmit("照片处理失败，请重试")
            }
        }
    }

    fun onGalleryImagesSelected(uris: List<Uri>) {
        if (uris.isEmpty()) return
        viewModelScope.launch {
            val remainingSlots = (MAX_ATTACHMENTS - _pendingImages.value.size).coerceAtLeast(0)
            if (remainingSlots == 0) {
                _toastEvents.tryEmit("单条消息最多附加 $MAX_ATTACHMENTS 张图片")
                return@launch
            }
            _isProcessingImage.value = true
            val newPaths = mutableListOf<String>()
            for (uri in uris.take(remainingSlots)) {
                val saved = ImageUtils.persistImageFromUri(
                    context = app,
                    uri = uri,
                    maxDimension = settings.value.imageMaxDimension
                )
                if (saved != null) newPaths.add(saved)
            }
            _isProcessingImage.value = false
            if (newPaths.isNotEmpty()) {
                _pendingImages.update { it + newPaths }
            } else {
                _toastEvents.tryEmit("无法读取所选图片")
            }
        }
    }

    fun removePendingImage(path: String) {
        _pendingImages.update { it.filterNot { item -> item == path } }
        ImageUtils.deleteImageFiles(listOf(path))
    }

    private fun clearPendingImages(deleteFiles: Boolean) {
        val current = _pendingImages.value
        _pendingImages.value = emptyList()
        if (deleteFiles && current.isNotEmpty()) {
            ImageUtils.deleteImageFiles(current)
        }
    }

    /**
     * 发送用户消息并流式请求 AI 回复。
     * 若未配置 API Key，返回 false 以便界面引导用户跳转配置页。
     */
    fun sendMessage(overrideText: String? = null): Boolean {
        if (_isStreaming.value) return true
        val text = (overrideText ?: _inputText.value).trim()
        val images = _pendingImages.value
        if (text.isEmpty() && images.isEmpty()) return true

        val provider = activeProvider.value
        if (provider == null || !provider.isConfigured) {
            _toastEvents.tryEmit("请先在「API 配置」中填入有效的 API Key")
            return false
        }
        val modelId = provider.activeModel
        if (modelId.isBlank()) {
            _toastEvents.tryEmit("当前服务商未设置模型，请先添加模型 ID")
            return false
        }

        _inputText.value = ""
        _pendingImages.value = emptyList()

        viewModelScope.launch {
            val conversationId = _activeConversationId.value ?: run {
                val titleSeed = when {
                    text.isNotBlank() -> text.replace("\n", " ").take(24)
                    images.isNotEmpty() -> "图片提问"
                    else -> "新对话"
                }
                val created = repository.createConversation(
                    title = titleSeed,
                    providerId = provider.id,
                    modelId = modelId
                )
                _activeConversationId.value = created.id
                created.id
            }

            val userMsg = ChatMessage(
                conversationId = conversationId,
                role = MessageRole.USER,
                content = text,
                imagePaths = images,
                createdAt = System.currentTimeMillis()
            )
            repository.insertMessage(userMsg)
            repository.touchConversation(conversationId, provider.id, modelId)

            val history = repository.getMessages(conversationId)
            launchAssistantStream(
                conversationId = conversationId,
                provider = provider,
                modelId = modelId,
                history = history
            )
        }
        return true
    }

    fun regenerateMessage(assistantMessage: ChatMessage): Boolean {
        if (_isStreaming.value) return true
        val provider = activeProvider.value
        if (provider == null || !provider.isConfigured) {
            _toastEvents.tryEmit("请先配置 API Key")
            return false
        }
        val modelId = provider.activeModel
        if (modelId.isBlank()) {
            _toastEvents.tryEmit("请先选择可用模型")
            return false
        }

        viewModelScope.launch {
            val convId = assistantMessage.conversationId
            repository.deleteMessage(assistantMessage.id)
            val history = repository.getMessages(convId)
                .filter { it.createdAt <= assistantMessage.createdAt }
            if (history.isEmpty()) return@launch
            launchAssistantStream(
                conversationId = convId,
                provider = provider,
                modelId = modelId,
                history = history
            )
        }
        return true
    }

    fun stopGeneration() {
        streamJob?.cancel()
        streamJob = null
        _isStreaming.value = false
        _streamingMessageId.value = null
    }

    private fun launchAssistantStream(
        conversationId: String,
        provider: ProviderConfig,
        modelId: String,
        history: List<ChatMessage>
    ) {
        stopGeneration()
        val assistantMsg = ChatMessage(
            conversationId = conversationId,
            role = MessageRole.ASSISTANT,
            content = "",
            reasoningContent = "",
            modelId = modelId,
            providerName = provider.name,
            createdAt = System.currentTimeMillis() + 1L
        )

        _isStreaming.value = true
        _streamingMessageId.value = assistantMsg.id

        streamJob = viewModelScope.launch {
            repository.insertMessage(assistantMsg)

            val contentBuilder = StringBuilder()
            val reasoningBuilder = StringBuilder()
            val thinkSplitter = ThinkTagStreamSplitter()
            var lastDbSync = 0L

            try {
                repository.streamCompletion(
                    provider = provider,
                    modelId = modelId,
                    history = history,
                    settings = settings.value
                ).collect { chunk ->
                    if (chunk.reasoningDelta.isNotEmpty()) {
                        reasoningBuilder.append(chunk.reasoningDelta)
                    }
                    if (chunk.textDelta.isNotEmpty()) {
                        val (normalPart, thinkPart) = thinkSplitter.feed(chunk.textDelta)
                        if (thinkPart.isNotEmpty()) reasoningBuilder.append(thinkPart)
                        if (normalPart.isNotEmpty()) contentBuilder.append(normalPart)
                    }

                    val now = System.currentTimeMillis()
                    if (now - lastDbSync >= 75L) {
                        lastDbSync = now
                        repository.updateMessage(
                            messageId = assistantMsg.id,
                            content = contentBuilder.toString(),
                            reasoningContent = reasoningBuilder.toString(),
                            isError = false
                        )
                    }
                }

                // 刷新缓冲区残留字符
                val (remNormal, remThink) = thinkSplitter.flush()
                if (remThink.isNotEmpty()) reasoningBuilder.append(remThink)
                if (remNormal.isNotEmpty()) contentBuilder.append(remNormal)

                val finalContent = contentBuilder.toString().trimStart('\n')
                val finalReasoning = reasoningBuilder.toString().trim()

                repository.updateMessage(
                    messageId = assistantMsg.id,
                    content = finalContent.ifBlank { if (finalReasoning.isNotBlank()) "（已完成思考）" else "（模型未返回内容）" },
                    reasoningContent = finalReasoning,
                    isError = false
                )
                repository.touchConversation(conversationId, provider.id, modelId)
            } catch (ce: CancellationException) {
                val partial = contentBuilder.toString()
                val partialReason = reasoningBuilder.toString()
                if (partial.isNotBlank() || partialReason.isNotBlank()) {
                    repository.updateMessage(
                        messageId = assistantMsg.id,
                        content = partial.ifBlank { "（已停止生成）" },
                        reasoningContent = partialReason,
                        isError = false
                    )
                } else {
                    repository.deleteMessage(assistantMsg.id)
                }
                throw ce
            } catch (e: Exception) {
                val errText = e.message?.takeIf { it.isNotBlank() } ?: "请求失败，请检查网络或 API 配置"
                val existing = contentBuilder.toString()
                val combined = if (existing.isNotBlank()) "$existing\n\n> ⚠️ $errText" else errText
                repository.updateMessage(
                    messageId = assistantMsg.id,
                    content = combined,
                    reasoningContent = reasoningBuilder.toString(),
                    isError = existing.isBlank()
                )
            } finally {
                _isStreaming.value = false
                _streamingMessageId.value = null
            }
        }
    }

    // region Provider & Settings Actions
    fun saveProvider(provider: ProviderConfig, selectImmediately: Boolean = false) {
        viewModelScope.launch {
            repository.saveProvider(provider, selectImmediately)
            _toastEvents.tryEmit("已保存「${provider.name}」")
        }
    }

    fun deleteProvider(provider: ProviderConfig) {
        viewModelScope.launch {
            repository.deleteProvider(provider)
            _toastEvents.tryEmit("已删除「${provider.name}」")
        }
    }

    suspend fun fetchModelsForProvider(provider: ProviderConfig): Result<List<String>> =
        repository.fetchRemoteModels(provider)

    suspend fun testProviderConnection(provider: ProviderConfig): ConnectionTestResult =
        repository.testProviderConnection(provider)

    fun setThemeMode(mode: ThemeMode) {
        viewModelScope.launch { repository.setThemeMode(mode) }
    }

    fun setSystemPrompt(prompt: String) {
        viewModelScope.launch { repository.setSystemPrompt(prompt) }
    }

    fun setTemperature(value: Float) {
        viewModelScope.launch { repository.setTemperature(value) }
    }

    fun setImageMaxDimension(maxDim: Int) {
        viewModelScope.launch { repository.setImageMaxDimension(maxDim) }
    }

    fun setThinkingEffort(effort: ThinkingEffort) {
        viewModelScope.launch { repository.setThinkingEffort(effort) }
    }

    fun showToast(message: String) {
        _toastEvents.tryEmit(message)
    }
    // endregion

    companion object {
        const val MAX_ATTACHMENTS = 4
    }
}

/**
 * 流式 `<think>...</think>` 标签拆分器，支持 Ollama / DeepSeek R1 / QwQ 等内联思考标签。
 */
private class ThinkTagStreamSplitter {
    private var inThink = false
    private val buffer = StringBuilder()

    fun feed(chunk: String): Pair<String, String> {
        buffer.append(chunk)
        val normalOut = StringBuilder()
        val thinkOut = StringBuilder()

        while (true) {
            if (!inThink) {
                val startIdx = buffer.indexOf(OPEN_TAG)
                if (startIdx >= 0) {
                    if (startIdx > 0) normalOut.append(buffer.substring(0, startIdx))
                    buffer.delete(0, startIdx + OPEN_TAG.length)
                    inThink = true
                } else {
                    val keep = longestTagPrefixSuffix(buffer, OPEN_TAG)
                    val safeLen = buffer.length - keep
                    if (safeLen > 0) {
                        normalOut.append(buffer.substring(0, safeLen))
                        buffer.delete(0, safeLen)
                    }
                    break
                }
            } else {
                val endIdx = buffer.indexOf(CLOSE_TAG)
                if (endIdx >= 0) {
                    if (endIdx > 0) thinkOut.append(buffer.substring(0, endIdx))
                    buffer.delete(0, endIdx + CLOSE_TAG.length)
                    inThink = false
                } else {
                    val keep = longestTagPrefixSuffix(buffer, CLOSE_TAG)
                    val safeLen = buffer.length - keep
                    if (safeLen > 0) {
                        thinkOut.append(buffer.substring(0, safeLen))
                        buffer.delete(0, safeLen)
                    }
                    break
                }
            }
        }
        return normalOut.toString() to thinkOut.toString()
    }

    fun flush(): Pair<String, String> {
        val rem = buffer.toString()
        buffer.clear()
        return if (inThink) "" to rem else rem to ""
    }

    private fun longestTagPrefixSuffix(buf: CharSequence, tag: String): Int {
        val maxCheck = minOf(buf.length, tag.length - 1)
        for (len in maxCheck downTo 1) {
            var matched = true
            val start = buf.length - len
            for (i in 0 until len) {
                if (buf[start + i] != tag[i]) {
                    matched = false
                    break
                }
            }
            if (matched) return len
        }
        return 0
    }

    companion object {
        private const val OPEN_TAG = "<think>"
        private const val CLOSE_TAG = "</think>"
    }
}
