package com.aurachat.app.ui.screen

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.outlined.Shield
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.aurachat.app.BuildConfig
import com.aurachat.app.data.local.ThemeMode
import com.aurachat.app.data.local.UserSettings
import com.aurachat.app.data.model.ThinkingEffort
import com.aurachat.app.ui.MainViewModel
import com.aurachat.app.ui.theme.AuraTheme
import java.util.Locale

@Composable
fun SettingsScreen(
    viewModel: MainViewModel,
    onBack: () -> Unit
) {
    val colors = AuraTheme.colors
    val settings by viewModel.settings.collectAsState()

    var promptDraft by remember(settings.systemPrompt) { mutableStateOf(settings.systemPrompt) }
    var tempSlider by remember(settings.temperature) { mutableFloatStateOf(settings.temperature) }

    BackHandler(onBack = onBack)

    Scaffold(
        containerColor = colors.canvas,
        topBar = {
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
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(onClick = onBack) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                            contentDescription = "返回",
                            tint = colors.textPrimary
                        )
                    }
                    Text(
                        text = "应用设置",
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                        color = colors.textPrimary
                    )
                }
                HorizontalDivider(thickness = 0.5.dp, color = colors.hairlineBorder)
            }
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 16.dp),
            verticalArrangement = Arrangement.spacedBy(20.dp)
        ) {
            // 1. 外观主题
            SettingsSection(title = "外观主题") {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    ThemeMode.entries.forEach { mode ->
                        val selected = settings.themeMode == mode
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(12.dp))
                                .background(
                                    if (selected) MaterialTheme.colorScheme.primary else colors.surfaceSubtle
                                )
                                .border(
                                    0.75.dp,
                                    if (selected) MaterialTheme.colorScheme.primary else colors.hairlineBorder,
                                    RoundedCornerShape(12.dp)
                                )
                                .clickable { viewModel.setThemeMode(mode) }
                                .padding(vertical = 10.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = mode.label,
                                style = MaterialTheme.typography.labelMedium,
                                color = if (selected) MaterialTheme.colorScheme.onPrimary else colors.textPrimary
                            )
                        }
                    }
                }
            }

            // 2. 拍照与图片上传清晰度
            SettingsSection(title = "拍照与图片上传分辨率") {
                val options = listOf(
                    1024 to "标准 (1024px)",
                    1280 to "高清 (1280px)",
                    1920 to "超清 (1920px)"
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    options.forEach { (dim, label) ->
                        val selected = settings.imageMaxDimension == dim
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(12.dp))
                                .background(
                                    if (selected) MaterialTheme.colorScheme.primary else colors.surfaceSubtle
                                )
                                .border(
                                    0.75.dp,
                                    if (selected) MaterialTheme.colorScheme.primary else colors.hairlineBorder,
                                    RoundedCornerShape(12.dp)
                                )
                                .clickable { viewModel.setImageMaxDimension(dim) }
                                .padding(vertical = 10.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = label,
                                style = MaterialTheme.typography.labelSmall,
                                color = if (selected) MaterialTheme.colorScheme.onPrimary else colors.textPrimary
                            )
                        }
                    }
                }
                Text(
                    text = "相机拍照后会自动校正方向并按所选分辨率压缩，兼顾视觉识别精度与上传速度。",
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.textMuted
                )
            }

            // 3. 默认思考深度
            SettingsSection(title = "默认思考深度（Thinking Effort）") {
                val effortRows = remember { ThinkingEffort.entries.chunked(3) }
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    effortRows.forEach { rowItems ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            rowItems.forEach { effort ->
                                val selected = settings.thinkingEffort == effort
                                Box(
                                    modifier = Modifier
                                        .weight(1f)
                                        .clip(RoundedCornerShape(12.dp))
                                        .background(
                                            if (selected) MaterialTheme.colorScheme.primary else colors.surfaceSubtle
                                        )
                                        .border(
                                            0.75.dp,
                                            if (selected) MaterialTheme.colorScheme.primary else colors.hairlineBorder,
                                            RoundedCornerShape(12.dp)
                                        )
                                        .clickable { viewModel.setThinkingEffort(effort) }
                                        .padding(vertical = 10.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = effort.label,
                                        style = MaterialTheme.typography.labelMedium,
                                        color = if (selected) MaterialTheme.colorScheme.onPrimary else colors.textPrimary
                                    )
                                }
                            }
                        }
                    }
                }
                Text(
                    text = "${settings.thinkingEffort.label}：${settings.thinkingEffort.description}（也可在对话输入框下方随时切换）",
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.textMuted
                )
            }

            // 4. Temperature 采样温度
            SettingsSection(title = "创造力（Temperature）") {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "数值越低越严谨稳定，越高越具发散性",
                        style = MaterialTheme.typography.bodySmall,
                        color = colors.textMuted
                    )
                    Text(
                        text = String.format(Locale.US, "%.1f", tempSlider),
                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                        color = colors.textPrimary
                    )
                }
                Slider(
                    value = tempSlider,
                    onValueChange = { tempSlider = it },
                    onValueChangeFinished = { viewModel.setTemperature(tempSlider) },
                    valueRange = 0f..1.5f,
                    steps = 14,
                    colors = SliderDefaults.colors(
                        thumbColor = MaterialTheme.colorScheme.primary,
                        activeTrackColor = MaterialTheme.colorScheme.primary,
                        inactiveTrackColor = colors.hairlineBorder
                    )
                )
            }

            // 4. 全局系统提示词
            SettingsSection(
                title = "全局系统提示词（System Prompt）",
                trailingActionText = "恢复默认",
                onTrailingAction = {
                    promptDraft = UserSettings.DEFAULT_SYSTEM_PROMPT
                    viewModel.setSystemPrompt(UserSettings.DEFAULT_SYSTEM_PROMPT)
                }
            ) {
                OutlinedTextField(
                    value = promptDraft,
                    onValueChange = {
                        promptDraft = it
                        viewModel.setSystemPrompt(it)
                    },
                    minLines = 3,
                    maxLines = 6,
                    shape = RoundedCornerShape(14.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = MaterialTheme.colorScheme.primary,
                        unfocusedBorderColor = colors.hairlineBorder,
                        focusedContainerColor = colors.surfaceSubtle,
                        unfocusedContainerColor = colors.surfaceSubtle,
                        cursorColor = colors.textPrimary,
                        focusedTextColor = colors.textPrimary,
                        unfocusedTextColor = colors.textPrimary
                    ),
                    modifier = Modifier.fillMaxWidth()
                )
            }

            // 5. 本地隐私保障提示卡片
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(16.dp))
                    .background(colors.surfaceSubtle)
                    .border(0.75.dp, colors.hairlineBorder, RoundedCornerShape(16.dp))
                    .padding(14.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalAlignment = Alignment.Top
            ) {
                Icon(
                    imageVector = Icons.Outlined.Shield,
                    contentDescription = null,
                    tint = colors.textSecondary,
                    modifier = Modifier.size(20.dp)
                )
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(
                        text = "纯本地直连架构",
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Medium),
                        color = colors.textPrimary
                    )
                    Text(
                        text = "你的 API Key、历史对话以及相机拍摄的图片全部保存在本机私有存储中，网络请求由手机直接发送至你配置的 API 地址，不经过任何第三方中转服务器。",
                        style = MaterialTheme.typography.bodySmall,
                        color = colors.textSecondary
                    )
                }
            }

            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = "AuraChat v${BuildConfig.VERSION_NAME}",
                style = MaterialTheme.typography.labelSmall,
                color = colors.textMuted,
                modifier = Modifier.align(Alignment.CenterHorizontally)
            )
        }
    }
}

@Composable
private fun SettingsSection(
    title: String,
    trailingActionText: String? = null,
    onTrailingAction: (() -> Unit)? = null,
    content: @Composable () -> Unit
) {
    val colors = AuraTheme.colors
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.labelLarge,
                color = colors.textSecondary
            )
            if (trailingActionText != null && onTrailingAction != null) {
                Text(
                    text = trailingActionText,
                    style = MaterialTheme.typography.labelSmall,
                    color = colors.textMuted,
                    modifier = Modifier
                        .clip(RoundedCornerShape(8.dp))
                        .clickable(onClick = onTrailingAction)
                        .padding(horizontal = 6.dp, vertical = 2.dp)
                )
            }
        }
        content()
    }
}
