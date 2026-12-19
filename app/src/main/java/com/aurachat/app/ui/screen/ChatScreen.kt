package com.aurachat.app.ui.screen

import android.Manifest
import android.content.pm.PackageManager
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.Code
import androidx.compose.material.icons.outlined.Key
import androidx.compose.material.icons.outlined.PhotoCamera
import androidx.compose.material.icons.outlined.Translate
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material3.DrawerValue
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalNavigationDrawer
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.rememberDrawerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import com.aurachat.app.data.model.ModelBrand
import com.aurachat.app.data.model.ProviderConfig
import com.aurachat.app.ui.MainViewModel
import com.aurachat.app.ui.components.ChatInputBar
import com.aurachat.app.ui.components.ChatTopBar
import com.aurachat.app.ui.components.ConversationDrawerContent
import com.aurachat.app.ui.components.FullScreenImageDialog
import com.aurachat.app.ui.components.MessageItem
import com.aurachat.app.ui.components.ModelPickerBottomSheet
import com.aurachat.app.ui.components.ThinkingEffortBottomSheet
import com.aurachat.app.ui.icons.ModelBrandAvatar
import com.aurachat.app.ui.theme.AuraTheme
import com.aurachat.app.util.ImageUtils
import kotlinx.coroutines.launch
import java.io.File

@Composable
fun ChatScreen(
    viewModel: MainViewModel,
    onOpenApiConfig: () -> Unit,
    onOpenSettings: () -> Unit
) {
    val context = LocalContext.current
    val colors = AuraTheme.colors
    val scope = rememberCoroutineScope()

    val providers by viewModel.providers.collectAsState()
    val conversations by viewModel.conversations.collectAsState()
    val activeConversationId by viewModel.activeConversationId.collectAsState()
    val activeProvider by viewModel.activeProvider.collectAsState()
    val settings by viewModel.settings.collectAsState()
    val messages by viewModel.messages.collectAsState()
    val inputText by viewModel.inputText.collectAsState()
    val pendingImages by viewModel.pendingImages.collectAsState()
    val isStreaming by viewModel.isStreaming.collectAsState()
    val streamingMessageId by viewModel.streamingMessageId.collectAsState()
    val isProcessingImage by viewModel.isProcessingImage.collectAsState()

    val drawerState = rememberDrawerState(initialValue = DrawerValue.Closed)
    val listState = rememberLazyListState()
    val snackbarHostState = remember { SnackbarHostState() }

    var showModelPicker by remember { mutableStateOf(false) }
    var showThinkingSheet by remember { mutableStateOf(false) }
    var previewImagePath by remember { mutableStateOf<String?>(null) }
    var pendingCameraFile by remember { mutableStateOf<File?>(null) }

    // 接收 ViewModel 轻提示
    LaunchedEffect(Unit) {
        viewModel.toastEvents.collect { msg ->
            snackbarHostState.showSnackbar(msg)
        }
    }

    // 收到新消息或流式输出时平滑滚动到底部
    LaunchedEffect(messages.size, messages.lastOrNull()?.content?.length) {
        if (messages.isNotEmpty()) {
            listState.animateScrollToItem(messages.lastIndex)
        }
    }

    // 抽屉打开时按系统返回键优先关闭抽屉
    BackHandler(enabled = drawerState.isOpen) {
        scope.launch { drawerState.close() }
    }

    // 系统相机 TakePicture 启动器
    val takePictureLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.TakePicture()
    ) { success ->
        val capturedFile = pendingCameraFile
        pendingCameraFile = null
        if (success && capturedFile != null) {
            viewModel.onCameraPhotoCaptured(capturedFile)
        } else if (capturedFile != null) {
            runCatching { capturedFile.delete() }
        }
    }

    fun launchSystemCamera() {
        runCatching {
            val target = ImageUtils.createCameraCaptureTarget(context)
            pendingCameraFile = target.file
            takePictureLauncher.launch(target.uri)
        }.onFailure {
            viewModel.showToast("无法打开系统相机，请确认设备支持拍照")
        }
    }

    // 运行时相机权限申请器
    val cameraPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            launchSystemCamera()
        } else {
            viewModel.showToast("未授予相机权限，可在系统设置开启或改用相册选图")
        }
    }

    fun requestCameraAndCapture() {
        val granted = ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.CAMERA
        ) == PackageManager.PERMISSION_GRANTED
        if (granted) {
            launchSystemCamera()
        } else {
            cameraPermissionLauncher.launch(Manifest.permission.CAMERA)
        }
    }

    // Android 原生 Photo Picker（支持多选，无需存储权限）
    val galleryPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickMultipleVisualMedia(MainViewModel.MAX_ATTACHMENTS)
    ) { uris ->
        if (uris.isNotEmpty()) {
            viewModel.onGalleryImagesSelected(uris)
        }
    }

    val configuredCount = remember(providers) { providers.count { it.isConfigured } }

    ModalNavigationDrawer(
        drawerState = drawerState,
        drawerContent = {
            ConversationDrawerContent(
                conversations = conversations,
                activeConversationId = activeConversationId,
                configuredProviderCount = configuredCount,
                onNewChat = {
                    viewModel.startNewChat()
                    scope.launch { drawerState.close() }
                },
                onSelectConversation = { id ->
                    viewModel.selectConversation(id)
                    scope.launch { drawerState.close() }
                },
                onDeleteConversation = { id ->
                    viewModel.deleteConversation(id)
                },
                onOpenApiConfig = {
                    scope.launch { drawerState.close() }
                    onOpenApiConfig()
                },
                onOpenSettings = {
                    scope.launch { drawerState.close() }
                    onOpenSettings()
                }
            )
        }
    ) {
        Scaffold(
            containerColor = colors.canvas,
            snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
            topBar = {
                ChatTopBar(
                    activeProvider = activeProvider,
                    onMenuClick = { scope.launch { drawerState.open() } },
                    onModelPillClick = { showModelPicker = true },
                    onNewChatClick = { viewModel.startNewChat() }
                )
            },
            bottomBar = {
                Column(modifier = Modifier.fillMaxWidth()) {
                    // 未配置 API Key 时的轻量引导条
                    val currentProvider = activeProvider
                    if (currentProvider == null || !currentProvider.isConfigured) {
                        UnconfiguredApiBanner(
                            providerName = currentProvider?.name,
                            onConfigureClick = onOpenApiConfig
                        )
                    }
                    ChatInputBar(
                        text = inputText,
                        pendingImages = pendingImages,
                        thinkingEffort = settings.thinkingEffort,
                        isStreaming = isStreaming,
                        isProcessingImage = isProcessingImage,
                        onTextChange = viewModel::updateInputText,
                        onCameraClick = { requestCameraAndCapture() },
                        onGalleryClick = {
                            galleryPickerLauncher.launch(
                                PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                            )
                        },
                        onThinkingClick = { showThinkingSheet = true },
                        onRemoveImage = viewModel::removePendingImage,
                        onPreviewImage = { previewImagePath = it },
                        onSendClick = {
                            val ok = viewModel.sendMessage()
                            if (!ok) onOpenApiConfig()
                        },
                        onStopClick = viewModel::stopGeneration
                    )
                }
            }
        ) { innerPadding ->
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
            ) {
                if (messages.isEmpty()) {
                    EmptyChatWelcome(
                        activeProvider = activeProvider,
                        onPromptSelected = { prompt ->
                            val ok = viewModel.sendMessage(overrideText = prompt)
                            if (!ok) {
                                viewModel.updateInputText(prompt)
                                onOpenApiConfig()
                            }
                        },
                        onCameraPromptClick = {
                            if (inputText.isBlank()) {
                                viewModel.updateInputText("请帮我识别并详细分析这张照片中的内容")
                            }
                            requestCameraAndCapture()
                        }
                    )
                } else {
                    LazyColumn(
                        state = listState,
                        modifier = Modifier.fillMaxSize(),
                        contentPadding = PaddingValues(top = 12.dp, bottom = 20.dp)
                    ) {
                        items(messages, key = { it.id }) { msg ->
                            MessageItem(
                                message = msg,
                                isStreamingThis = isStreaming && streamingMessageId == msg.id,
                                onImageClick = { previewImagePath = it },
                                onCopy = { viewModel.showToast(it) },
                                onRegenerate = {
                                    val ok = viewModel.regenerateMessage(msg)
                                    if (!ok) onOpenApiConfig()
                                }
                            )
                        }
                    }
                }
            }
        }
    }

    if (showModelPicker) {
        ModelPickerBottomSheet(
            providers = providers,
            activeProviderId = activeProvider?.id,
            activeModelId = activeProvider?.activeModel,
            onDismiss = { showModelPicker = false },
            onSelectModel = { pid, mid -> viewModel.selectModel(pid, mid) },
            onOpenApiConfig = onOpenApiConfig
        )
    }

    if (showThinkingSheet) {
        ThinkingEffortBottomSheet(
            currentEffort = settings.thinkingEffort,
            onSelect = viewModel::setThinkingEffort,
            onDismiss = { showThinkingSheet = false }
        )
    }

    previewImagePath?.let { path ->
        FullScreenImageDialog(
            imagePath = path,
            onDismiss = { previewImagePath = null }
        )
    }
}

@Composable
private fun EmptyChatWelcome(
    activeProvider: ProviderConfig?,
    onPromptSelected: (String) -> Unit,
    onCameraPromptClick: () -> Unit
) {
    val colors = AuraTheme.colors
    val activeBrand = ModelBrand.detect(
        modelId = activeProvider?.activeModel,
        fallback = activeProvider?.brand ?: ModelBrand.OPENAI,
        baseUrl = activeProvider?.baseUrl
    )

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        ModelBrandAvatar(
            brand = activeBrand,
            size = 54.dp,
            iconFraction = 0.56f,
            tintedBackground = true
        )
        Spacer(modifier = Modifier.height(18.dp))
        Text(
            text = "今天想聊点什么？",
            style = MaterialTheme.typography.headlineSmall,
            color = colors.textPrimary,
            textAlign = TextAlign.Center
        )
        Spacer(modifier = Modifier.height(6.dp))
        Text(
            text = "支持自由接入多平台 API 与拍照识图提问",
            style = MaterialTheme.typography.bodySmall,
            color = colors.textMuted,
            textAlign = TextAlign.Center
        )

        Spacer(modifier = Modifier.height(28.dp))

        // 2x2 极简灵感卡片
        Column(
            modifier = Modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                SuggestionCard(
                    icon = Icons.Outlined.PhotoCamera,
                    title = "拍照识图",
                    subtitle = "拍摄题目、文档或物体",
                    modifier = Modifier.weight(1f),
                    onClick = onCameraPromptClick
                )
                SuggestionCard(
                    icon = Icons.Outlined.AutoAwesome,
                    title = "梳理思路",
                    subtitle = "帮你总结要点与大纲",
                    modifier = Modifier.weight(1f),
                    onClick = { onPromptSelected("请帮我把一个复杂想法整理成清晰的结构化大纲。") }
                )
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                SuggestionCard(
                    icon = Icons.Outlined.Code,
                    title = "代码助手",
                    subtitle = "编写、排错或重构代码",
                    modifier = Modifier.weight(1f),
                    onClick = { onPromptSelected("请用 Kotlin 写一个简洁的防抖函数并附带使用示例。") }
                )
                SuggestionCard(
                    icon = Icons.Outlined.Translate,
                    title = "自然润色",
                    subtitle = "中英互译与表达优化",
                    modifier = Modifier.weight(1f),
                    onClick = { onPromptSelected("请帮我将一段中文工作邮件润色得更专业、简洁、得体。") }
                )
            }
        }
    }
}

@Composable
private fun SuggestionCard(
    icon: ImageVector,
    title: String,
    subtitle: String,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    val colors = AuraTheme.colors
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(16.dp))
            .background(colors.surfaceSubtle)
            .border(0.75.dp, colors.hairlineBorder, RoundedCornerShape(16.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 14.dp)
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = colors.textSecondary,
            modifier = Modifier.size(19.dp)
        )
        Spacer(modifier = Modifier.height(10.dp))
        Text(
            text = title,
            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Medium),
            color = colors.textPrimary
        )
        Spacer(modifier = Modifier.height(2.dp))
        Text(
            text = subtitle,
            style = MaterialTheme.typography.bodySmall,
            color = colors.textMuted,
            maxLines = 1
        )
    }
}

@Composable
private fun UnconfiguredApiBanner(
    providerName: String?,
    onConfigureClick: () -> Unit
) {
    val colors = AuraTheme.colors
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 14.dp, vertical = 4.dp)
            .clip(RoundedCornerShape(14.dp))
            .background(colors.surfaceSubtle)
            .border(0.75.dp, colors.hairlineBorder, RoundedCornerShape(14.dp))
            .clickable(onClick = onConfigureClick)
            .padding(horizontal = 14.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Row(
            modifier = Modifier.weight(1f),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Icon(
                imageVector = Icons.Outlined.Key,
                contentDescription = null,
                tint = colors.textSecondary,
                modifier = Modifier.size(18.dp)
            )
            Column {
                Text(
                    text = if (!providerName.isNullOrBlank()) {
                        "尚未为「$providerName」填入 API Key"
                    } else {
                        "尚未配置可用的 AI 接口"
                    },
                    style = MaterialTheme.typography.labelLarge,
                    color = colors.textPrimary
                )
                Text(
                    text = "点此填入你自己的 API Key 与接口地址",
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.textMuted
                )
            }
        }
        Icon(
            imageVector = Icons.Rounded.ChevronRight,
            contentDescription = "前往配置",
            tint = colors.textMuted,
            modifier = Modifier.size(20.dp)
        )
    }
}
