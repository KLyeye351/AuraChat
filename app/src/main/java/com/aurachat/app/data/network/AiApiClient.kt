package com.aurachat.app.data.network

import com.aurachat.app.data.model.ApiProtocol
import com.aurachat.app.data.model.ChatMessage
import com.aurachat.app.data.model.MessageRole
import com.aurachat.app.data.model.ModelBrand
import com.aurachat.app.data.model.ProviderConfig
import com.aurachat.app.data.model.ThinkingEffort
import com.aurachat.app.util.ImageUtils
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.booleanOrNull
import kotlinx.serialization.json.buildJsonArray
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import kotlinx.serialization.json.put
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import java.io.IOException
import java.util.concurrent.TimeUnit

data class StreamChunk(
    val textDelta: String = "",
    val reasoningDelta: String = ""
)

data class ConnectionTestResult(
    val success: Boolean,
    val message: String,
    val latencyMs: Long = 0L
)

/**
 * 多协议流式 AI API 客户端：
 * - OpenAI 兼容协议（OpenAI / DeepSeek / 通义千问 / Kimi / 智谱 / Grok / 豆包 / OpenRouter / Ollama 等）
 * - Anthropic Claude 原生协议
 * - Google Gemini 原生协议
 */
class AiApiClient {

    private val json = Json {
        ignoreUnknownKeys = true
        isLenient = true
    }

    private val jsonMediaType = "application/json; charset=utf-8".toMediaType()

    private val client: OkHttpClient = OkHttpClient.Builder()
        .connectTimeout(25, TimeUnit.SECONDS)
        .readTimeout(120, TimeUnit.SECONDS)
        .writeTimeout(60, TimeUnit.SECONDS)
        .retryOnConnectionFailure(true)
        .build()

    fun streamChat(
        provider: ProviderConfig,
        modelId: String,
        history: List<ChatMessage>,
        systemPrompt: String,
        temperature: Float,
        imageMaxDimension: Int,
        thinkingEffort: ThinkingEffort = ThinkingEffort.AUTO
    ): Flow<StreamChunk> = flow {
        when (provider.protocol) {
            ApiProtocol.OPENAI_COMPATIBLE -> streamOpenAiCompatible(
                provider = provider,
                modelId = modelId,
                history = history,
                systemPrompt = systemPrompt,
                temperature = temperature,
                imageMaxDimension = imageMaxDimension,
                thinkingEffort = thinkingEffort
            ) { emit(it) }

            ApiProtocol.ANTHROPIC -> streamAnthropic(
                provider = provider,
                modelId = modelId,
                history = history,
                systemPrompt = systemPrompt,
                temperature = temperature,
                imageMaxDimension = imageMaxDimension,
                thinkingEffort = thinkingEffort
            ) { emit(it) }

            ApiProtocol.GEMINI -> streamGemini(
                provider = provider,
                modelId = modelId,
                history = history,
                systemPrompt = systemPrompt,
                temperature = temperature,
                imageMaxDimension = imageMaxDimension,
                thinkingEffort = thinkingEffort
            ) { emit(it) }
        }
    }.flowOn(Dispatchers.IO)

    private suspend fun streamOpenAiCompatible(
        provider: ProviderConfig,
        modelId: String,
        history: List<ChatMessage>,
        systemPrompt: String,
        temperature: Float,
        imageMaxDimension: Int,
        thinkingEffort: ThinkingEffort,
        emitChunk: suspend (StreamChunk) -> Unit
    ) {
        val url = resolveOpenAiChatUrl(provider.baseUrl)
        val messagesArray = buildJsonArray {
            if (systemPrompt.isNotBlank()) {
                add(buildJsonObject {
                    put("role", "system")
                    put("content", systemPrompt.trim())
                })
            }
            for (msg in history) {
                if (msg.isError) continue
                val roleStr = when (msg.role) {
                    MessageRole.USER -> "user"
                    MessageRole.ASSISTANT -> "assistant"
                    MessageRole.SYSTEM -> "system"
                }
                if (msg.role == MessageRole.USER && msg.imagePaths.isNotEmpty()) {
                    val parts = buildJsonArray {
                        if (msg.content.isNotBlank()) {
                            add(buildJsonObject {
                                put("type", "text")
                                put("text", msg.content)
                            })
                        } else {
                            add(buildJsonObject {
                                put("type", "text")
                                put("text", "请描述并分析这张图片。")
                            })
                        }
                        for (path in msg.imagePaths) {
                            val b64 = ImageUtils.encodeImageToBase64(path, imageMaxDimension)
                            if (!b64.isNullOrBlank()) {
                                add(buildJsonObject {
                                    put("type", "image_url")
                                    put("image_url", buildJsonObject {
                                        put("url", "data:image/jpeg;base64,$b64")
                                    })
                                })
                            }
                        }
                    }
                    add(buildJsonObject {
                        put("role", roleStr)
                        put("content", parts)
                    })
                } else if (msg.content.isNotBlank()) {
                    add(buildJsonObject {
                        put("role", roleStr)
                        put("content", msg.content)
                    })
                }
            }
        }

        val detectedBrand = ModelBrand.detect(modelId, fallback = provider.brand, baseUrl = provider.baseUrl)
        val lowerShort = modelId.lowercase().substringAfterLast('/')
        val omitTemperature = lowerShort.startsWith("o1") ||
            lowerShort.startsWith("o3") ||
            lowerShort.startsWith("o4") ||
            lowerShort.startsWith("gpt-5") ||
            lowerShort.startsWith("gpt-6") ||
            lowerShort.contains("reasoning")

        val bodyJson = buildJsonObject {
            put("model", modelId)
            put("messages", messagesArray)
            put("stream", true)
            if (!omitTemperature) {
                put("temperature", temperature.toDouble())
            }
            if (thinkingEffort != ThinkingEffort.AUTO) {
                when (detectedBrand) {
                    ModelBrand.DEEPSEEK -> {
                        if (thinkingEffort == ThinkingEffort.OFF) {
                            put("thinking", buildJsonObject { put("type", "disabled") })
                            put("reasoning_effort", "none")
                        } else {
                            val effort = when (thinkingEffort) {
                                ThinkingEffort.LOW -> "low"
                                ThinkingEffort.MEDIUM -> "medium"
                                ThinkingEffort.HIGH -> "high"
                                ThinkingEffort.MAX -> "max"
                                else -> "high"
                            }
                            put("thinking", buildJsonObject { put("type", "enabled") })
                            put("reasoning_effort", effort)
                        }
                    }

                    ModelBrand.QWEN -> {
                        if (thinkingEffort == ThinkingEffort.OFF) {
                            put("enable_thinking", false)
                        } else {
                            val budget = when (thinkingEffort) {
                                ThinkingEffort.LOW -> 1024
                                ThinkingEffort.MEDIUM -> 4096
                                ThinkingEffort.HIGH -> 16384
                                ThinkingEffort.MAX -> 32768
                                else -> 4096
                            }
                            put("enable_thinking", true)
                            put("thinking_budget", budget)
                        }
                    }

                    ModelBrand.GLM, ModelBrand.DOUBAO -> {
                        if (thinkingEffort == ThinkingEffort.OFF) {
                            put("thinking", buildJsonObject { put("type", "disabled") })
                        } else {
                            put("thinking", buildJsonObject { put("type", "enabled") })
                            val effort = when (thinkingEffort) {
                                ThinkingEffort.LOW -> "low"
                                ThinkingEffort.MEDIUM -> "medium"
                                ThinkingEffort.HIGH, ThinkingEffort.MAX -> "high"
                                else -> "medium"
                            }
                            put("reasoning_effort", effort)
                        }
                    }

                    ModelBrand.GROK -> {
                        val effort = when (thinkingEffort) {
                            ThinkingEffort.OFF -> if (lowerShort.contains("reasoning")) "low" else null
                            ThinkingEffort.LOW -> "low"
                            ThinkingEffort.MEDIUM -> "medium"
                            ThinkingEffort.HIGH -> "high"
                            ThinkingEffort.MAX -> "xhigh"
                            else -> null
                        }
                        if (effort != null) put("reasoning_effort", effort)
                    }

                    else -> {
                        // OpenAI GPT-6 / o-series / OpenRouter / Kimi / Mistral 等通用 OpenAI 兼容协议
                        val effort = when (thinkingEffort) {
                            ThinkingEffort.OFF -> if (lowerShort.contains("astra")) "low" else "none"
                            ThinkingEffort.LOW -> "low"
                            ThinkingEffort.MEDIUM -> "medium"
                            ThinkingEffort.HIGH -> "high"
                            ThinkingEffort.MAX -> if (lowerShort.startsWith("gpt-6")) "xhigh" else "high"
                            else -> null
                        }
                        if (effort != null) put("reasoning_effort", effort)
                    }
                }
            }
        }.toString()

        val requestBuilder = Request.Builder()
            .url(url)
            .post(bodyJson.toRequestBody(jsonMediaType))
            .header("Accept", "text/event-stream")
            .header("Content-Type", "application/json")

        if (provider.apiKey.isNotBlank()) {
            requestBuilder.header("Authorization", "Bearer ${provider.apiKey.trim()}")
        }

        val call = client.newCall(requestBuilder.build())
        try {
            call.execute().use { response ->
                if (!response.isSuccessful) {
                    val errText = response.body?.string().orEmpty()
                    throw IOException(extractReadableError(response.code, errText))
                }
                val contentType = response.header("Content-Type").orEmpty()
                val source = response.body?.source()
                    ?: throw IOException("服务器未返回响应流")

                // 兼容部分未返回 SSE 而是直接返回完整 JSON 的中转站
                if (contentType.contains("application/json") && !contentType.contains("event-stream")) {
                    val fullBody = source.readUtf8()
                    parseOpenAiNonStream(fullBody)?.let { emitChunk(it) }
                    return
                }

                while (!source.exhausted()) {
                    currentCoroutineContext().ensureActive()
                    val line = source.readUtf8Line() ?: break
                    val trimmed = line.trim()
                    if (trimmed.isEmpty() || trimmed.startsWith(":")) continue
                    if (!trimmed.startsWith("data:")) continue

                    val data = trimmed.removePrefix("data:").trim()
                    if (data == "[DONE]") break

                    val root = runCatching { json.parseToJsonElement(data).jsonObject }.getOrNull()
                        ?: continue

                    root["error"]?.let { errElem ->
                        val msg = (errElem as? JsonObject)?.get("message")?.jsonPrimitive?.contentOrNull
                            ?: errElem.toString()
                        throw IOException("API 错误：$msg")
                    }

                    val choices = root["choices"] as? JsonArray ?: continue
                    val firstChoice = choices.firstOrNull() as? JsonObject ?: continue
                    val delta = firstChoice["delta"] as? JsonObject ?: continue

                    val textDelta = delta["content"]?.jsonPrimitive?.contentOrNull.orEmpty()
                    val reasoningDelta = delta["reasoning_content"]?.jsonPrimitive?.contentOrNull
                        ?: delta["reasoning"]?.jsonPrimitive?.contentOrNull
                        ?: ""

                    if (textDelta.isNotEmpty() || reasoningDelta.isNotEmpty()) {
                        emitChunk(StreamChunk(textDelta = textDelta, reasoningDelta = reasoningDelta))
                    }
                }
            }
        } finally {
            call.cancel()
        }
    }

    private suspend fun streamAnthropic(
        provider: ProviderConfig,
        modelId: String,
        history: List<ChatMessage>,
        systemPrompt: String,
        temperature: Float,
        imageMaxDimension: Int,
        thinkingEffort: ThinkingEffort,
        emitChunk: suspend (StreamChunk) -> Unit
    ) {
        val url = resolveAnthropicMessagesUrl(provider.baseUrl)
        val messagesArray = buildJsonArray {
            for (msg in history) {
                if (msg.isError || msg.role == MessageRole.SYSTEM) continue
                val roleStr = if (msg.role == MessageRole.USER) "user" else "assistant"
                if (msg.role == MessageRole.USER && msg.imagePaths.isNotEmpty()) {
                    val contentBlocks = buildJsonArray {
                        for (path in msg.imagePaths) {
                            val b64 = ImageUtils.encodeImageToBase64(path, imageMaxDimension)
                            if (!b64.isNullOrBlank()) {
                                add(buildJsonObject {
                                    put("type", "image")
                                    put("source", buildJsonObject {
                                        put("type", "base64")
                                        put("media_type", "image/jpeg")
                                        put("data", b64)
                                    })
                                })
                            }
                        }
                        add(buildJsonObject {
                            put("type", "text")
                            put("text", msg.content.ifBlank { "请描述并分析这张图片。" })
                        })
                    }
                    add(buildJsonObject {
                        put("role", roleStr)
                        put("content", contentBlocks)
                    })
                } else if (msg.content.isNotBlank()) {
                    add(buildJsonObject {
                        put("role", roleStr)
                        put("content", msg.content)
                    })
                }
            }
        }

        val lowerModel = modelId.lowercase()
        val isClaude5Plus = lowerModel.contains("-5-") ||
            lowerModel.contains("-5.") ||
            lowerModel.contains("fable")
        val useLegacyThinking = !isClaude5Plus &&
            thinkingEffort != ThinkingEffort.AUTO &&
            thinkingEffort != ThinkingEffort.OFF
        val sendThinkingParam = thinkingEffort != ThinkingEffort.AUTO && (isClaude5Plus || useLegacyThinking)

        val maxTokens = when (thinkingEffort) {
            ThinkingEffort.MAX -> 32768
            ThinkingEffort.HIGH -> 16384
            else -> 8192
        }

        val bodyJson = buildJsonObject {
            put("model", modelId)
            put("max_tokens", maxTokens)
            put("stream", true)
            if (!sendThinkingParam) {
                put("temperature", temperature.coerceIn(0f, 1f).toDouble())
            }
            if (thinkingEffort != ThinkingEffort.AUTO) {
                if (isClaude5Plus) {
                    put("thinking", buildJsonObject { put("type", "adaptive") })
                    val effort = when (thinkingEffort) {
                        ThinkingEffort.OFF, ThinkingEffort.LOW -> "low"
                        ThinkingEffort.MEDIUM -> "medium"
                        ThinkingEffort.HIGH -> "high"
                        ThinkingEffort.MAX -> "max"
                        else -> "medium"
                    }
                    put("output_config", buildJsonObject { put("effort", effort) })
                } else if (useLegacyThinking) {
                    val budget = when (thinkingEffort) {
                        ThinkingEffort.LOW -> 2048
                        ThinkingEffort.MEDIUM -> 6144
                        ThinkingEffort.HIGH -> 12288
                        ThinkingEffort.MAX -> 24576
                        else -> 4096
                    }
                    put("thinking", buildJsonObject {
                        put("type", "enabled")
                        put("budget_tokens", budget)
                    })
                }
            }
            if (systemPrompt.isNotBlank()) {
                put("system", systemPrompt.trim())
            }
            put("messages", messagesArray)
        }.toString()

        val request = Request.Builder()
            .url(url)
            .post(bodyJson.toRequestBody(jsonMediaType))
            .header("x-api-key", provider.apiKey.trim())
            .header("anthropic-version", "2023-06-01")
            .header("Accept", "text/event-stream")
            .header("Content-Type", "application/json")
            .build()

        val call = client.newCall(request)
        try {
            call.execute().use { response ->
                if (!response.isSuccessful) {
                    val errText = response.body?.string().orEmpty()
                    throw IOException(extractReadableError(response.code, errText))
                }
                val source = response.body?.source()
                    ?: throw IOException("Anthropic 未返回响应流")

                while (!source.exhausted()) {
                    currentCoroutineContext().ensureActive()
                    val line = source.readUtf8Line() ?: break
                    val trimmed = line.trim()
                    if (!trimmed.startsWith("data:")) continue
                    val data = trimmed.removePrefix("data:").trim()
                    if (data.isEmpty() || data == "[DONE]") continue

                    val root = runCatching { json.parseToJsonElement(data).jsonObject }.getOrNull()
                        ?: continue
                    val eventType = root["type"]?.jsonPrimitive?.contentOrNull.orEmpty()
                    when (eventType) {
                        "content_block_delta" -> {
                            val delta = root["delta"] as? JsonObject ?: continue
                            when (delta["type"]?.jsonPrimitive?.contentOrNull) {
                                "text_delta" -> {
                                    val text = delta["text"]?.jsonPrimitive?.contentOrNull.orEmpty()
                                    if (text.isNotEmpty()) emitChunk(StreamChunk(textDelta = text))
                                }
                                "thinking_delta" -> {
                                    val thinking = delta["thinking"]?.jsonPrimitive?.contentOrNull.orEmpty()
                                    if (thinking.isNotEmpty()) emitChunk(StreamChunk(reasoningDelta = thinking))
                                }
                            }
                        }
                        "error" -> {
                            val errMsg = (root["error"] as? JsonObject)
                                ?.get("message")?.jsonPrimitive?.contentOrNull
                                ?: "Claude 流式响应异常"
                            throw IOException(errMsg)
                        }
                        "message_stop" -> break
                    }
                }
            }
        } finally {
            call.cancel()
        }
    }

    private suspend fun streamGemini(
        provider: ProviderConfig,
        modelId: String,
        history: List<ChatMessage>,
        systemPrompt: String,
        temperature: Float,
        imageMaxDimension: Int,
        thinkingEffort: ThinkingEffort,
        emitChunk: suspend (StreamChunk) -> Unit
    ) {
        val url = resolveGeminiStreamUrl(provider.baseUrl, modelId, provider.apiKey.trim())
        val contentsArray = buildJsonArray {
            for (msg in history) {
                if (msg.isError || msg.role == MessageRole.SYSTEM) continue
                val roleStr = if (msg.role == MessageRole.USER) "user" else "model"
                val parts = buildJsonArray {
                    if (msg.role == MessageRole.USER) {
                        for (path in msg.imagePaths) {
                            val b64 = ImageUtils.encodeImageToBase64(path, imageMaxDimension)
                            if (!b64.isNullOrBlank()) {
                                add(buildJsonObject {
                                    put("inlineData", buildJsonObject {
                                        put("mimeType", "image/jpeg")
                                        put("data", b64)
                                    })
                                })
                            }
                        }
                    }
                    val text = when {
                        msg.content.isNotBlank() -> msg.content
                        msg.imagePaths.isNotEmpty() -> "请描述并分析这张图片。"
                        else -> ""
                    }
                    if (text.isNotBlank()) {
                        add(buildJsonObject { put("text", text) })
                    }
                }
                if (parts.isNotEmpty()) {
                    add(buildJsonObject {
                        put("role", roleStr)
                        put("parts", parts)
                    })
                }
            }
        }

        val lowerModel = modelId.lowercase()
        val isLegacyGemini25 = lowerModel.contains("gemini-2.5") || lowerModel.contains("gemini-2.0")
        val isGemini4Plus = lowerModel.contains("gemini-4")

        val bodyJson = buildJsonObject {
            if (systemPrompt.isNotBlank()) {
                put("systemInstruction", buildJsonObject {
                    put("parts", buildJsonArray {
                        add(buildJsonObject { put("text", systemPrompt.trim()) })
                    })
                })
            }
            put("contents", contentsArray)
            put("generationConfig", buildJsonObject {
                put("temperature", temperature.toDouble())
                if (thinkingEffort != ThinkingEffort.AUTO) {
                    if (isLegacyGemini25) {
                        val budget = when (thinkingEffort) {
                            ThinkingEffort.OFF -> 0
                            ThinkingEffort.LOW -> 2048
                            ThinkingEffort.MEDIUM -> 6144
                            ThinkingEffort.HIGH -> 12288
                            ThinkingEffort.MAX -> 24576
                            else -> -1
                        }
                        put("thinkingConfig", buildJsonObject {
                            put("thinkingBudget", budget)
                            if (budget > 0) put("includeThoughts", true)
                        })
                    } else {
                        val level = when (thinkingEffort) {
                            ThinkingEffort.OFF -> "MINIMAL"
                            ThinkingEffort.LOW -> "LOW"
                            ThinkingEffort.MEDIUM -> "MEDIUM"
                            ThinkingEffort.HIGH -> "HIGH"
                            ThinkingEffort.MAX -> if (isGemini4Plus) "XHIGH" else "HIGH"
                            else -> "MEDIUM"
                        }
                        put("thinkingConfig", buildJsonObject {
                            put("thinkingLevel", level)
                            put("includeThoughts", thinkingEffort != ThinkingEffort.OFF)
                        })
                    }
                }
            })
        }.toString()

        val request = Request.Builder()
            .url(url)
            .post(bodyJson.toRequestBody(jsonMediaType))
            .header("Accept", "text/event-stream")
            .header("Content-Type", "application/json")
            .build()

        val call = client.newCall(request)
        try {
            call.execute().use { response ->
                if (!response.isSuccessful) {
                    val errText = response.body?.string().orEmpty()
                    throw IOException(extractReadableError(response.code, errText))
                }
                val source = response.body?.source()
                    ?: throw IOException("Gemini 未返回响应流")

                while (!source.exhausted()) {
                    currentCoroutineContext().ensureActive()
                    val line = source.readUtf8Line() ?: break
                    val trimmed = line.trim()
                    if (!trimmed.startsWith("data:")) continue
                    val data = trimmed.removePrefix("data:").trim()
                    if (data.isEmpty() || data == "[DONE]") continue

                    val root = runCatching { json.parseToJsonElement(data).jsonObject }.getOrNull()
                        ?: continue
                    val candidates = root["candidates"] as? JsonArray ?: continue
                    val first = candidates.firstOrNull() as? JsonObject ?: continue
                    val content = first["content"] as? JsonObject ?: continue
                    val parts = content["parts"] as? JsonArray ?: continue

                    for (partElem in parts) {
                        val partObj = partElem as? JsonObject ?: continue
                        val text = partObj["text"]?.jsonPrimitive?.contentOrNull.orEmpty()
                        if (text.isEmpty()) continue
                        val isThought = partObj["thought"]?.jsonPrimitive?.booleanOrNull == true
                        if (isThought) {
                            emitChunk(StreamChunk(reasoningDelta = text))
                        } else {
                            emitChunk(StreamChunk(textDelta = text))
                        }
                    }
                }
            }
        } finally {
            call.cancel()
        }
    }

    /**
     * 一键拉取当前服务商的可用模型列表。
     */
    suspend fun fetchModels(provider: ProviderConfig): Result<List<String>> = withContext(Dispatchers.IO) {
        runCatching {
            val request = when (provider.protocol) {
                ApiProtocol.OPENAI_COMPATIBLE -> {
                    val builder = Request.Builder()
                        .url(resolveOpenAiModelsUrl(provider.baseUrl))
                        .get()
                    if (provider.apiKey.isNotBlank()) {
                        builder.header("Authorization", "Bearer ${provider.apiKey.trim()}")
                    }
                    builder.build()
                }
                ApiProtocol.ANTHROPIC -> {
                    val base = provider.baseUrl.trim().trimEnd('/')
                    val url = if (base.endsWith("/v1")) "$base/models" else "$base/v1/models"
                    Request.Builder()
                        .url(url)
                        .get()
                        .header("x-api-key", provider.apiKey.trim())
                        .header("anthropic-version", "2023-06-01")
                        .build()
                }
                ApiProtocol.GEMINI -> {
                    val base = provider.baseUrl.trim().trimEnd('/')
                    val prefix = if (base.endsWith("/v1beta")) base else "$base/v1beta"
                    Request.Builder()
                        .url("$prefix/models?key=${provider.apiKey.trim()}")
                        .get()
                        .build()
                }
            }

            client.newCall(request).execute().use { response ->
                val body = response.body?.string().orEmpty()
                if (!response.isSuccessful) {
                    throw IOException(extractReadableError(response.code, body))
                }
                val root = json.parseToJsonElement(body).jsonObject
                when (provider.protocol) {
                    ApiProtocol.GEMINI -> {
                        root["models"]?.jsonArray
                            ?.mapNotNull { elem ->
                                val obj = elem as? JsonObject ?: return@mapNotNull null
                                val methods = obj["supportedGenerationMethods"]?.jsonArray
                                    ?.mapNotNull { (it as? JsonPrimitive)?.contentOrNull }
                                    .orEmpty()
                                if (methods.isNotEmpty() && "generateContent" !in methods) {
                                    return@mapNotNull null
                                }
                                obj["name"]?.jsonPrimitive?.contentOrNull?.removePrefix("models/")
                            }
                            ?.distinct()
                            ?.sorted()
                            .orEmpty()
                    }
                    else -> {
                        root["data"]?.jsonArray
                            ?.mapNotNull { elem ->
                                (elem as? JsonObject)?.get("id")?.jsonPrimitive?.contentOrNull
                            }
                            ?.distinct()
                            ?.sorted()
                            .orEmpty()
                    }
                }
            }
        }
    }

    /**
     * 测试 API 连通性并测量延迟。
     */
    suspend fun testConnection(provider: ProviderConfig): ConnectionTestResult = withContext(Dispatchers.IO) {
        val start = System.currentTimeMillis()
        val fetched = fetchModels(provider)
        val latency = System.currentTimeMillis() - start
        if (fetched.isSuccess) {
            val count = fetched.getOrNull()?.size ?: 0
            return@withContext ConnectionTestResult(
                success = true,
                message = if (count > 0) "连接成功，检测到 $count 个可用模型（${latency}ms）"
                else "接口连接正常（${latency}ms）",
                latencyMs = latency
            )
        }
        // 若 /models 端点被部分中转站禁用，回退尝试最小对话请求验证
        val modelToTest = provider.activeModel.ifBlank { provider.brand.defaultModels.firstOrNull().orEmpty() }
        if (modelToTest.isBlank()) {
            return@withContext ConnectionTestResult(
                success = false,
                message = fetched.exceptionOrNull()?.message ?: "连接失败"
            )
        }
        return@withContext runCatching {
            val testMsg = ChatMessage(
                conversationId = "test",
                role = MessageRole.USER,
                content = "Hi"
            )
            var receivedAny = false
            streamChat(
                provider = provider,
                modelId = modelToTest,
                history = listOf(testMsg),
                systemPrompt = "Reply with OK.",
                temperature = 0f,
                imageMaxDimension = 512
            ).collect { chunk ->
                if (chunk.textDelta.isNotEmpty() || chunk.reasoningDelta.isNotEmpty()) {
                    receivedAny = true
                }
            }
            val totalLatency = System.currentTimeMillis() - start
            if (receivedAny) {
                ConnectionTestResult(
                    success = true,
                    message = "对话测试通过（${totalLatency}ms）",
                    latencyMs = totalLatency
                )
            } else {
                ConnectionTestResult(
                    success = false,
                    message = "已连接但未收到回复内容"
                )
            }
        }.getOrElse { err ->
            ConnectionTestResult(
                success = false,
                message = err.message ?: "连接失败，请检查 Base URL 与 API Key"
            )
        }
    }

    private fun parseOpenAiNonStream(body: String): StreamChunk? {
        val root = runCatching { json.parseToJsonElement(body).jsonObject }.getOrNull() ?: return null
        val message = (root["choices"] as? JsonArray)
            ?.firstOrNull()?.let { it as? JsonObject }
            ?.get("message") as? JsonObject ?: return null
        val content = message["content"]?.jsonPrimitive?.contentOrNull.orEmpty()
        val reasoning = message["reasoning_content"]?.jsonPrimitive?.contentOrNull.orEmpty()
        return if (content.isNotEmpty() || reasoning.isNotEmpty()) {
            StreamChunk(textDelta = content, reasoningDelta = reasoning)
        } else null
    }

    private fun resolveOpenAiChatUrl(rawBaseUrl: String): String {
        val base = rawBaseUrl.trim().trimEnd('/')
        if (base.endsWith("/chat/completions")) return base
        val hasVersionSegment = Regex(".*/v\\d+([a-z0-9_-]*)?$", RegexOption.IGNORE_CASE).matches(base) ||
            base.endsWith("/openai", ignoreCase = true)
        return if (hasVersionSegment) "$base/chat/completions" else "$base/v1/chat/completions"
    }

    private fun resolveOpenAiModelsUrl(rawBaseUrl: String): String {
        val base = rawBaseUrl.trim().trimEnd('/')
            .removeSuffix("/chat/completions")
        val hasVersionSegment = Regex(".*/v\\d+([a-z0-9_-]*)?$", RegexOption.IGNORE_CASE).matches(base) ||
            base.endsWith("/openai", ignoreCase = true)
        return if (hasVersionSegment) "$base/models" else "$base/v1/models"
    }

    private fun resolveAnthropicMessagesUrl(rawBaseUrl: String): String {
        val base = rawBaseUrl.trim().trimEnd('/')
        return when {
            base.endsWith("/messages") -> base
            base.endsWith("/v1") -> "$base/messages"
            else -> "$base/v1/messages"
        }
    }

    private fun resolveGeminiStreamUrl(rawBaseUrl: String, modelId: String, apiKey: String): String {
        val base = rawBaseUrl.trim().trimEnd('/')
        val cleanModel = modelId.trim().removePrefix("models/")
        val prefix = if (base.endsWith("/v1beta") || base.endsWith("/v1")) base else "$base/v1beta"
        return "$prefix/models/$cleanModel:streamGenerateContent?alt=sse&key=$apiKey"
    }

    private fun extractReadableError(code: Int, rawBody: String): String {
        val parsedMsg = runCatching {
            val obj = json.parseToJsonElement(rawBody).jsonObject
            (obj["error"] as? JsonObject)?.get("message")?.jsonPrimitive?.contentOrNull
                ?: obj["message"]?.jsonPrimitive?.contentOrNull
                ?: obj["detail"]?.jsonPrimitive?.contentOrNull
        }.getOrNull()

        val hint = when (code) {
            401 -> "认证失败，请检查 API Key 是否正确"
            403 -> "无权限访问该模型或接口受限"
            404 -> "接口路径或模型名称不存在，请检查 Base URL 与模型 ID"
            429 -> "请求频率超限或账户余额不足"
            in 500..599 -> "服务端暂时不可用，请稍后重试"
            else -> null
        }

        return buildString {
            append("HTTP $code")
            if (!hint.isNullOrBlank()) append(" · $hint")
            if (!parsedMsg.isNullOrBlank()) append("\n$parsedMsg")
        }
    }
}
