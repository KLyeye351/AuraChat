package com.aurachat.app.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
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
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.EditNote
import androidx.compose.material.icons.outlined.Image
import androidx.compose.material.icons.outlined.PhotoCamera
import androidx.compose.material.icons.outlined.Psychology
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.rounded.ArrowUpward
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.ExpandLess
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.Menu
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import coil.compose.AsyncImage
import com.aurachat.app.data.model.ChatMessage
import com.aurachat.app.data.model.MessageRole
import com.aurachat.app.data.model.ModelBrand
import com.aurachat.app.data.model.ProviderConfig
import com.aurachat.app.data.model.ThinkingEffort
import com.aurachat.app.ui.icons.ModelBrandAvatar
import com.aurachat.app.ui.icons.ModelBrandIcon
import com.aurachat.app.ui.theme.AuraTheme
import java.io.File

/**
 * 极简顶部导航栏：左侧抽屉菜单 + 居中模型胶囊切换器（带热门模型图标） + 右侧新建对话。
 */
@Composable
fun ChatTopBar(
    activeProvider: ProviderConfig?,
    onMenuClick: () -> Unit,
    onModelPillClick: () -> Unit,
    onNewChatClick: () -> Unit
) {
    val colors = AuraTheme.colors
    val modelId = activeProvider?.activeModel.orEmpty()
    val brand = ModelBrand.detect(
        modelId = modelId,
        fallback = activeProvider?.brand ?: ModelBrand.CUSTOM,
        baseUrl = activeProvider?.baseUrl
    )
    val displayModel = formatShortModelName(modelId).ifBlank {
        activeProvider?.name ?: "选择模型"
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .background(colors.canvas)
            .statusBarsPadding()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(56.dp)
                .padding(horizontal = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            IconButton(onClick = onMenuClick) {
                Icon(
                    imageVector = Icons.Rounded.Menu,
                    contentDescription = "打开对话菜单",
                    tint = colors.textPrimary
                )
            }

            // 居中模型切换胶囊
            Row(
                modifier = Modifier
                    .clip(RoundedCornerShape(22.dp))
                    .background(colors.surfaceSubtle)
                    .border(0.75.dp, colors.hairlineBorder, RoundedCornerShape(22.dp))
                    .clickable(onClick = onModelPillClick)
                    .padding(start = 8.dp, end = 10.dp, top = 6.dp, bottom = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(7.dp)
            ) {
                ModelBrandIcon(
                    brand = brand,
                    modifier = Modifier.size(17.dp)
                )
                Text(
                    text = displayModel,
                    style = MaterialTheme.typography.titleSmall,
                    color = colors.textPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.widthIn(max = 180.dp)
                )
                Icon(
                    imageVector = Icons.Rounded.KeyboardArrowDown,
                    contentDescription = "切换模型",
                    tint = colors.textMuted,
                    modifier = Modifier.size(16.dp)
                )
            }

            IconButton(onClick = onNewChatClick) {
                Icon(
                    imageVector = Icons.Outlined.EditNote,
                    contentDescription = "新建对话",
                    tint = colors.textPrimary
                )
            }
        }
        HorizontalDivider(thickness = 0.5.dp, color = colors.hairlineBorder.copy(alpha = 0.7f))
    }
}

/**
 * 对话消息项：用户右侧简洁气泡（含相机/相册图片缩略图）+ AI 宽幅杂志式排版（带模型图标、思考折叠块与操作栏）。
 */
@Composable
fun MessageItem(
    message: ChatMessage,
    isStreamingThis: Boolean,
    onImageClick: (String) -> Unit,
    onCopy: (String) -> Unit,
    onRegenerate: () -> Unit
) {
    if (message.role == MessageRole.USER) {
        UserMessageItem(message = message, onImageClick = onImageClick)
    } else {
        AssistantMessageItem(
            message = message,
            isStreamingThis = isStreamingThis,
            onCopy = onCopy,
            onRegenerate = onRegenerate
        )
    }
}

@Composable
private fun UserMessageItem(
    message: ChatMessage,
    onImageClick: (String) -> Unit
) {
    val colors = AuraTheme.colors

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 6.dp),
        horizontalAlignment = Alignment.End
    ) {
        if (message.imagePaths.isNotEmpty()) {
            LazyRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                contentPadding = PaddingValues(bottom = if (message.content.isNotBlank()) 8.dp else 0.dp)
            ) {
                items(message.imagePaths) { path ->
                    AsyncImage(
                        model = File(path),
                        contentDescription = "已发送图片",
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .size(if (message.imagePaths.size == 1) 180.dp else 112.dp)
                            .clip(RoundedCornerShape(16.dp))
                            .border(0.75.dp, colors.hairlineBorder, RoundedCornerShape(16.dp))
                            .clickable { onImageClick(path) }
                    )
                }
            }
        }

        if (message.content.isNotBlank()) {
            Box(
                modifier = Modifier
                    .widthIn(max = 300.dp)
                    .clip(RoundedCornerShape(20.dp))
                    .background(colors.userBubble)
                    .padding(horizontal = 15.dp, vertical = 10.dp)
            ) {
                Text(
                    text = message.content,
                    style = MaterialTheme.typography.bodyLarge,
                    color = colors.textPrimary
                )
            }
        }
    }
}

@Composable
private fun AssistantMessageItem(
    message: ChatMessage,
    isStreamingThis: Boolean,
    onCopy: (String) -> Unit,
    onRegenerate: () -> Unit
) {
    val colors = AuraTheme.colors
    val clipboard = LocalClipboardManager.current
    val brand = ModelBrand.detect(message.modelId)
    var reasoningExpanded by remember(message.id) { mutableStateOf(false) }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 10.dp)
    ) {
        // 模型图标与名称抬头
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            ModelBrandAvatar(
                brand = brand,
                size = 24.dp,
                iconFraction = 0.62f,
                tintedBackground = true
            )
            Text(
                text = formatShortModelName(message.modelId.orEmpty())
                    .ifBlank { message.providerName ?: "AuraChat" },
                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                color = colors.textPrimary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            if (isStreamingThis) {
                StreamingPulseDot()
            }
        }

        Spacer(modifier = Modifier.height(8.dp))

        // 可折叠的深度思考过程（支持 DeepSeek R1 / Claude Thinking / Gemini Thinking）
        if (message.reasoningContent.isNotBlank()) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 10.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(colors.surfaceSubtle)
                    .border(0.75.dp, colors.hairlineBorder, RoundedCornerShape(12.dp))
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { reasoningExpanded = !reasoningExpanded }
                        .padding(horizontal = 12.dp, vertical = 9.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = if (isStreamingThis && message.content.isBlank()) "正在深度思考…" else "思考过程",
                        style = MaterialTheme.typography.labelMedium,
                        color = colors.textSecondary
                    )
                    Icon(
                        imageVector = if (reasoningExpanded) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore,
                        contentDescription = "展开或收起思考过程",
                        tint = colors.textMuted,
                        modifier = Modifier.size(18.dp)
                    )
                }
                AnimatedVisibility(visible = reasoningExpanded) {
                    Text(
                        text = message.reasoningContent,
                        style = MaterialTheme.typography.bodySmall,
                        color = colors.textSecondary,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(start = 12.dp, end = 12.dp, bottom = 10.dp)
                    )
                }
            }
        }

        // 正文内容（Markdown 渲染或等待骨架点）
        if (message.content.isBlank() && isStreamingThis) {
            Text(
                text = "正在生成回复…",
                style = MaterialTheme.typography.bodyMedium,
                color = colors.textMuted
            )
        } else {
            MarkdownText(
                markdown = message.content,
                textColor = if (message.isError) colors.danger else colors.textPrimary
            )
        }

        // 回复操作栏（复制 / 重新生成）
        if (!isStreamingThis && message.content.isNotBlank()) {
            Spacer(modifier = Modifier.height(6.dp))
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                SmallIconAction(
                    icon = Icons.Rounded.ContentCopy,
                    contentDescription = "复制回复",
                    onClick = {
                        clipboard.setText(AnnotatedString(message.content))
                        onCopy("已复制回复内容")
                    }
                )
                SmallIconAction(
                    icon = Icons.Rounded.Refresh,
                    contentDescription = "重新生成",
                    onClick = onRegenerate
                )
            }
        }
    }
}

@Composable
private fun SmallIconAction(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    contentDescription: String,
    onClick: () -> Unit
) {
    val colors = AuraTheme.colors
    Box(
        modifier = Modifier
            .size(30.dp)
            .clip(CircleShape)
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            imageVector = icon,
            contentDescription = contentDescription,
            tint = colors.textMuted,
            modifier = Modifier.size(15.dp)
        )
    }
}

@Composable
private fun StreamingPulseDot() {
    val colors = AuraTheme.colors
    val infiniteTransition = rememberInfiniteTransition(label = "streamPulse")
    val alpha by infiniteTransition.animateFloat(
        initialValue = 0.25f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(650),
            repeatMode = RepeatMode.Reverse
        ),
        label = "pulseAlpha"
    )
    Box(
        modifier = Modifier
            .size(7.dp)
            .alpha(alpha)
            .clip(CircleShape)
            .background(colors.textPrimary)
    )
}

/**
 * 底部极简双行悬浮输入胶囊：上方全宽输入框，下方工具栏含相机拍照、相册选图、思考深度一键调节与发送/停止按钮。
 */
@Composable
fun ChatInputBar(
    text: String,
    pendingImages: List<String>,
    thinkingEffort: ThinkingEffort,
    isStreaming: Boolean,
    isProcessingImage: Boolean,
    onTextChange: (String) -> Unit,
    onCameraClick: () -> Unit,
    onGalleryClick: () -> Unit,
    onThinkingClick: () -> Unit,
    onRemoveImage: (String) -> Unit,
    onPreviewImage: (String) -> Unit,
    onSendClick: () -> Unit,
    onStopClick: () -> Unit
) {
    val colors = AuraTheme.colors
    val canSend = text.isNotBlank() || pendingImages.isNotEmpty()
    val isThinkingActive = thinkingEffort != ThinkingEffort.AUTO && thinkingEffort != ThinkingEffort.OFF

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .background(colors.canvas)
            .navigationBarsPadding()
            .imePadding()
            .padding(horizontal = 14.dp, vertical = 10.dp)
    ) {
        // 已选/已拍图片缩略图条
        AnimatedVisibility(visible = pendingImages.isNotEmpty() || isProcessingImage) {
            LazyRow(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 8.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                items(pendingImages, key = { it }) { path ->
                    Box(modifier = Modifier.size(66.dp)) {
                        AsyncImage(
                            model = File(path),
                            contentDescription = "待发送图片",
                            contentScale = ContentScale.Crop,
                            modifier = Modifier
                                .fillMaxSize()
                                .clip(RoundedCornerShape(14.dp))
                                .border(0.75.dp, colors.hairlineBorder, RoundedCornerShape(14.dp))
                                .clickable { onPreviewImage(path) }
                        )
                        Box(
                            modifier = Modifier
                                .align(Alignment.TopEnd)
                                .padding(4.dp)
                                .size(20.dp)
                                .clip(CircleShape)
                                .background(Color.Black.copy(alpha = 0.68f))
                                .clickable { onRemoveImage(path) },
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Close,
                                contentDescription = "移除图片",
                                tint = Color.White,
                                modifier = Modifier.size(12.dp)
                            )
                        }
                    }
                }
                if (isProcessingImage) {
                    item {
                        Box(
                            modifier = Modifier
                                .size(66.dp)
                                .clip(RoundedCornerShape(14.dp))
                                .background(colors.surfaceElevated),
                            contentAlignment = Alignment.Center
                        ) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(20.dp),
                                strokeWidth = 2.dp,
                                color = colors.textSecondary
                            )
                        }
                    }
                }
            }
        }

        // 双行圆角输入胶囊（类 ChatGPT / Claude 宽敞排版）
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(24.dp))
                .background(colors.surfaceElevated)
                .border(0.75.dp, colors.hairlineBorder, RoundedCornerShape(24.dp))
                .padding(start = 14.dp, end = 10.dp, top = 12.dp, bottom = 8.dp)
        ) {
            // 顶部全宽多行输入区
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 26.dp, max = 136.dp)
                    .padding(horizontal = 2.dp),
                contentAlignment = Alignment.CenterStart
            ) {
                if (text.isEmpty()) {
                    Text(
                        text = if (pendingImages.isNotEmpty()) "添加图片提问说明…" else "输入消息，或拍照提问…",
                        style = MaterialTheme.typography.bodyLarge,
                        color = colors.textMuted,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                BasicTextField(
                    value = text,
                    onValueChange = onTextChange,
                    textStyle = MaterialTheme.typography.bodyLarge.copy(color = colors.textPrimary),
                    cursorBrush = SolidColor(colors.textPrimary),
                    maxLines = 5,
                    modifier = Modifier.fillMaxWidth()
                )
            }

            Spacer(modifier = Modifier.height(8.dp))

            // 底部快捷工具栏：相机 / 相册 / 思考深度胶囊 + 发送按钮
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    IconButton(
                        onClick = onCameraClick,
                        modifier = Modifier.size(34.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.PhotoCamera,
                            contentDescription = "调用相机拍照",
                            tint = colors.textSecondary,
                            modifier = Modifier.size(20.dp)
                        )
                    }

                    IconButton(
                        onClick = onGalleryClick,
                        modifier = Modifier.size(34.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Image,
                            contentDescription = "从相册选择图片",
                            tint = colors.textSecondary,
                            modifier = Modifier.size(20.dp)
                        )
                    }

                    Spacer(modifier = Modifier.width(4.dp))

                    // 思考深度快捷切换胶囊
                    Row(
                        modifier = Modifier
                            .clip(RoundedCornerShape(16.dp))
                            .background(
                                if (isThinkingActive) MaterialTheme.colorScheme.primary.copy(alpha = 0.10f)
                                else colors.canvas.copy(alpha = 0.7f)
                            )
                            .border(
                                0.75.dp,
                                if (isThinkingActive) MaterialTheme.colorScheme.primary.copy(alpha = 0.35f)
                                else colors.hairlineBorder,
                                RoundedCornerShape(16.dp)
                            )
                            .clickable(onClick = onThinkingClick)
                            .padding(horizontal = 9.dp, vertical = 5.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Psychology,
                            contentDescription = "调节思考深度",
                            tint = if (isThinkingActive) colors.textPrimary else colors.textSecondary,
                            modifier = Modifier.size(15.dp)
                        )
                        Text(
                            text = thinkingEffort.badgeLabel,
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontWeight = if (isThinkingActive) FontWeight.SemiBold else FontWeight.Medium
                            ),
                            color = if (isThinkingActive) colors.textPrimary else colors.textSecondary
                        )
                    }
                }

                // 发送 / 停止生成按钮
                val buttonBg = when {
                    isStreaming -> MaterialTheme.colorScheme.primary
                    canSend -> MaterialTheme.colorScheme.primary
                    else -> colors.hairlineBorder
                }
                val iconTint = when {
                    isStreaming || canSend -> MaterialTheme.colorScheme.onPrimary
                    else -> colors.textMuted
                }

                Box(
                    modifier = Modifier
                        .size(36.dp)
                        .clip(CircleShape)
                        .background(buttonBg)
                        .clickable(enabled = isStreaming || canSend) {
                            if (isStreaming) onStopClick() else onSendClick()
                        },
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = if (isStreaming) Icons.Rounded.Stop else Icons.Rounded.ArrowUpward,
                        contentDescription = if (isStreaming) "停止生成" else "发送消息",
                        tint = iconTint,
                        modifier = Modifier.size(19.dp)
                    )
                }
            }
        }
    }
}

/**
 * 思考深度调节底部弹窗：支持默认 / 关闭 / 浅度 / 中度 / 深度 / 极致六档调节。
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ThinkingEffortBottomSheet(
    currentEffort: ThinkingEffort,
    onSelect: (ThinkingEffort) -> Unit,
    onDismiss: () -> Unit
) {
    val colors = AuraTheme.colors
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = colors.canvas,
        contentColor = colors.textPrimary,
        dragHandle = null
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 14.dp, bottom = 20.dp, start = 18.dp, end = 18.dp)
        ) {
            Box(
                modifier = Modifier
                    .align(Alignment.CenterHorizontally)
                    .width(36.dp)
                    .height(4.dp)
                    .clip(RoundedCornerShape(2.dp))
                    .background(colors.hairlineBorder)
            )
            Spacer(modifier = Modifier.height(14.dp))
            Text(
                text = "思考深度调节",
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                color = colors.textPrimary
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = "自动适配 DeepSeek、GPT-6、Claude、Gemini、通义千问等主流推理参数",
                style = MaterialTheme.typography.bodySmall,
                color = colors.textMuted
            )
            Spacer(modifier = Modifier.height(14.dp))

            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                ThinkingEffort.entries.forEach { effort ->
                    val selected = effort == currentEffort
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(14.dp))
                            .background(if (selected) colors.surfaceElevated else Color.Transparent)
                            .border(
                                width = if (selected) 1.dp else 0.5.dp,
                                color = if (selected) MaterialTheme.colorScheme.primary.copy(alpha = 0.45f)
                                else colors.hairlineBorder.copy(alpha = 0.6f),
                                shape = RoundedCornerShape(14.dp)
                            )
                            .clickable {
                                onSelect(effort)
                                onDismiss()
                            }
                            .padding(horizontal = 14.dp, vertical = 11.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(
                            modifier = Modifier.weight(1f),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            ThinkingLevelIndicator(
                                levelBars = effort.levelBars,
                                active = selected
                            )
                            Column {
                                Text(
                                    text = effort.label,
                                    style = MaterialTheme.typography.bodyMedium.copy(
                                        fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium
                                    ),
                                    color = colors.textPrimary
                                )
                                Text(
                                    text = effort.description,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = colors.textMuted
                                )
                            }
                        }
                        if (selected) {
                            Icon(
                                imageVector = Icons.Rounded.Check,
                                contentDescription = "已选中",
                                tint = colors.textPrimary,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ThinkingLevelIndicator(
    levelBars: Int,
    active: Boolean
) {
    val colors = AuraTheme.colors
    val filledColor = if (active) colors.textPrimary else colors.textSecondary
    val emptyColor = colors.hairlineBorder

    Box(
        modifier = Modifier
            .size(30.dp)
            .clip(RoundedCornerShape(9.dp))
            .background(colors.surfaceSubtle),
        contentAlignment = Alignment.Center
    ) {
        if (levelBars < 0) {
            Icon(
                imageVector = Icons.Outlined.Psychology,
                contentDescription = null,
                tint = filledColor,
                modifier = Modifier.size(17.dp)
            )
        } else {
            Row(
                verticalAlignment = Alignment.Bottom,
                horizontalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                val heights = listOf(5.dp, 8.dp, 11.dp, 14.dp)
                heights.forEachIndexed { idx, h ->
                    Box(
                        modifier = Modifier
                            .width(3.dp)
                            .height(h)
                            .clip(RoundedCornerShape(1.5.dp))
                            .background(if (idx < levelBars) filledColor else emptyColor)
                    )
                }
            }
        }
    }
}

/**
 * 模型快速切换底部弹窗：按服务商分组展示所有模型及其对应热门品牌图标。
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ModelPickerBottomSheet(
    providers: List<ProviderConfig>,
    activeProviderId: String?,
    activeModelId: String?,
    onDismiss: () -> Unit,
    onSelectModel: (providerId: String, modelId: String) -> Unit,
    onOpenApiConfig: () -> Unit
) {
    val colors = AuraTheme.colors
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = colors.canvas,
        contentColor = colors.textPrimary,
        dragHandle = null
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 14.dp, bottom = 20.dp)
        ) {
            // 顶部拖拽指示条
            Box(
                modifier = Modifier
                    .align(Alignment.CenterHorizontally)
                    .width(36.dp)
                    .height(4.dp)
                    .clip(RoundedCornerShape(2.dp))
                    .background(colors.hairlineBorder)
            )
            Spacer(modifier = Modifier.height(14.dp))

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "切换模型",
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                    color = colors.textPrimary
                )
                Row(
                    modifier = Modifier
                        .clip(RoundedCornerShape(16.dp))
                        .background(colors.surfaceSubtle)
                        .border(0.75.dp, colors.hairlineBorder, RoundedCornerShape(16.dp))
                        .clickable {
                            onDismiss()
                            onOpenApiConfig()
                        }
                        .padding(horizontal = 12.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Settings,
                        contentDescription = null,
                        tint = colors.textSecondary,
                        modifier = Modifier.size(15.dp)
                    )
                    Text(
                        text = "管理 API",
                        style = MaterialTheme.typography.labelMedium,
                        color = colors.textPrimary
                    )
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            LazyColumn(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 440.dp),
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 4.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                providers.forEach { provider ->
                    item(key = "header_${provider.id}") {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(start = 6.dp, end = 6.dp, top = 10.dp, bottom = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                ModelBrandIcon(
                                    brand = provider.brand,
                                    modifier = Modifier.size(14.dp)
                                )
                                Text(
                                    text = provider.name,
                                    style = MaterialTheme.typography.labelMedium,
                                    color = colors.textSecondary
                                )
                            }
                            Text(
                                text = if (provider.isConfigured) "已就绪" else "待填 Key",
                                style = MaterialTheme.typography.labelSmall,
                                color = if (provider.isConfigured) colors.success else colors.textMuted
                            )
                        }
                    }

                    val modelList = provider.models.ifEmpty {
                        listOfNotNull(provider.selectedModel.takeIf { it.isNotBlank() })
                    }
                    items(
                        items = modelList,
                        key = { "${provider.id}_$it" }
                    ) { modelId ->
                        val isSelected = provider.id == activeProviderId && modelId == activeModelId
                        val itemBrand = ModelBrand.detect(
                            modelId = modelId,
                            fallback = provider.brand,
                            baseUrl = provider.baseUrl
                        )
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(14.dp))
                                .background(if (isSelected) colors.surfaceElevated else Color.Transparent)
                                .clickable {
                                    onSelectModel(provider.id, modelId)
                                    onDismiss()
                                }
                                .padding(horizontal = 12.dp, vertical = 11.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(
                                modifier = Modifier.weight(1f),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                ModelBrandAvatar(
                                    brand = itemBrand,
                                    size = 28.dp,
                                    tintedBackground = true
                                )
                                Column {
                                    Text(
                                        text = formatShortModelName(modelId),
                                        style = MaterialTheme.typography.bodyMedium.copy(
                                            fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Normal
                                        ),
                                        color = colors.textPrimary,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    if (modelId.contains("/")) {
                                        Text(
                                            text = modelId,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = colors.textMuted,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                }
                            }
                            if (isSelected) {
                                Icon(
                                    imageVector = Icons.Rounded.Check,
                                    contentDescription = "当前选中",
                                    tint = colors.textPrimary,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

/**
 * 全屏图片预览弹层（点击已拍或已发送的照片查看大图）。
 */
@Composable
fun FullScreenImageDialog(
    imagePath: String,
    onDismiss: () -> Unit
) {
    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color.Black.copy(alpha = 0.94f))
                .clickable(onClick = onDismiss),
            contentAlignment = Alignment.Center
        ) {
            AsyncImage(
                model = File(imagePath),
                contentDescription = "全屏图片预览",
                contentScale = ContentScale.Fit,
                modifier = Modifier
                    .fillMaxSize()
                    .padding(16.dp)
            )
            IconButton(
                onClick = onDismiss,
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .statusBarsPadding()
                    .padding(16.dp)
                    .clip(CircleShape)
                    .background(Color.White.copy(alpha = 0.16f))
            ) {
                Icon(
                    imageVector = Icons.Rounded.Close,
                    contentDescription = "关闭预览",
                    tint = Color.White
                )
            }
        }
    }
}

fun formatShortModelName(modelId: String): String {
    if (modelId.isBlank()) return ""
    return modelId.substringAfterLast('/')
}
