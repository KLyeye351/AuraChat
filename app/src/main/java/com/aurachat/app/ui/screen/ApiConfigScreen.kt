package com.aurachat.app.ui.screen

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.outlined.CloudDownload
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Visibility
import androidx.compose.material.icons.outlined.VisibilityOff
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.NetworkCheck
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.aurachat.app.data.model.ApiProtocol
import com.aurachat.app.data.model.ModelBrand
import com.aurachat.app.data.model.ProviderConfig
import com.aurachat.app.data.network.ConnectionTestResult
import com.aurachat.app.ui.MainViewModel
import com.aurachat.app.ui.components.formatShortModelName
import com.aurachat.app.ui.icons.ModelBrandAvatar
import com.aurachat.app.ui.icons.ModelBrandIcon
import com.aurachat.app.ui.theme.AuraTheme
import kotlinx.coroutines.launch

@Composable
fun ApiConfigScreen(
    viewModel: MainViewModel,
    onBack: () -> Unit
) {
    val colors = AuraTheme.colors
    val providers by viewModel.providers.collectAsState()

    var showBrandPresetSheet by remember { mutableStateOf(false) }
    var editingProvider by remember { mutableStateOf<ProviderConfig?>(null) }
    var isCreatingNew by remember { mutableStateOf(false) }

    BackHandler {
        if (editingProvider != null) {
            editingProvider = null
        } else {
            onBack()
        }
    }

    if (editingProvider != null) {
        ProviderEditorScreen(
            initialProvider = editingProvider!!,
            isNew = isCreatingNew,
            viewModel = viewModel,
            onBack = { editingProvider = null },
            onSaved = { updated, selectNow ->
                viewModel.saveProvider(updated, selectImmediately = selectNow)
                editingProvider = null
            },
            onDeleted = { target ->
                viewModel.deleteProvider(target)
                editingProvider = null
            }
        )
        return
    }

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
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        IconButton(onClick = onBack) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                                contentDescription = "返回",
                                tint = colors.textPrimary
                            )
                        }
                        Text(
                            text = "API 与模型配置",
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                            color = colors.textPrimary
                        )
                    }

                    Row(
                        modifier = Modifier
                            .padding(end = 8.dp)
                            .clip(RoundedCornerShape(18.dp))
                            .background(MaterialTheme.colorScheme.primary)
                            .clickable { showBrandPresetSheet = true }
                            .padding(horizontal = 12.dp, vertical = 7.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Add,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onPrimary,
                            modifier = Modifier.size(16.dp)
                        )
                        Text(
                            text = "添加服务商",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onPrimary
                        )
                    }
                }
                HorizontalDivider(thickness = 0.5.dp, color = colors.hairlineBorder)
            }
        }
    ) { innerPadding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            item {
                Text(
                    text = "支持接入任意 OpenAI 兼容中转站、Anthropic Claude、Google Gemini 及本地 Ollama。点击下方卡片填入你的 API Key。",
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.textSecondary,
                    modifier = Modifier.padding(horizontal = 2.dp, vertical = 2.dp)
                )
            }

            items(providers, key = { it.id }) { provider ->
                ProviderConfigCard(
                    provider = provider,
                    onClick = {
                        isCreatingNew = false
                        editingProvider = provider
                    },
                    onUseClick = {
                        viewModel.selectModel(provider.id, provider.activeModel)
                    }
                )
            }

            item {
                Spacer(modifier = Modifier.height(8.dp))
            }
        }
    }

    if (showBrandPresetSheet) {
        BrandPresetPickerSheet(
            onDismiss = { showBrandPresetSheet = false },
            onBrandSelected = { brand ->
                showBrandPresetSheet = false
                isCreatingNew = true
                editingProvider = ProviderConfig(
                    name = brand.displayName,
                    brand = brand,
                    protocol = brand.defaultProtocol,
                    baseUrl = brand.defaultBaseUrl,
                    apiKey = "",
                    models = brand.defaultModels,
                    selectedModel = brand.defaultModels.firstOrNull().orEmpty(),
                    isSelected = false
                )
            }
        )
    }
}

@Composable
private fun ProviderConfigCard(
    provider: ProviderConfig,
    onClick: () -> Unit,
    onUseClick: () -> Unit
) {
    val colors = AuraTheme.colors
    val borderColor = if (provider.isSelected) {
        MaterialTheme.colorScheme.primary.copy(alpha = 0.45f)
    } else {
        colors.hairlineBorder
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(18.dp))
            .background(colors.surfaceSubtle)
            .border(if (provider.isSelected) 1.25.dp else 0.75.dp, borderColor, RoundedCornerShape(18.dp))
            .clickable(onClick = onClick)
            .padding(14.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                modifier = Modifier.weight(1f),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                ModelBrandAvatar(
                    brand = provider.brand,
                    size = 40.dp,
                    iconFraction = 0.58f,
                    tintedBackground = true
                )
                Column(modifier = Modifier.weight(1f)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(
                            text = provider.name,
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                            color = colors.textPrimary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(6.dp))
                                .background(colors.surfaceElevated)
                                .padding(horizontal = 6.dp, vertical = 2.dp)
                        ) {
                            Text(
                                text = provider.protocol.shortLabel,
                                style = MaterialTheme.typography.labelSmall,
                                color = colors.textSecondary
                            )
                        }
                    }
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = provider.baseUrl,
                        style = MaterialTheme.typography.bodySmall,
                        color = colors.textMuted,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            Spacer(modifier = Modifier.width(8.dp))

            // 状态标签
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(5.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(7.dp)
                        .clip(CircleShape)
                        .background(if (provider.isConfigured) colors.success else colors.textMuted.copy(alpha = 0.45f))
                )
                Text(
                    text = if (provider.isConfigured) "已配置" else "未填 Key",
                    style = MaterialTheme.typography.labelSmall,
                    color = if (provider.isConfigured) colors.success else colors.textMuted
                )
            }
        }

        Spacer(modifier = Modifier.height(10.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = "当前模型：${formatShortModelName(provider.activeModel).ifBlank { "未设置" }} · 共 ${provider.models.size} 个",
                style = MaterialTheme.typography.labelSmall,
                color = colors.textSecondary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f)
            )

            if (provider.isSelected) {
                Text(
                    text = "使用中",
                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                    color = colors.textPrimary
                )
            } else if (provider.isConfigured) {
                Text(
                    text = "设为默认",
                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Medium),
                    color = colors.textSecondary,
                    modifier = Modifier
                        .clip(RoundedCornerShape(8.dp))
                        .clickable(onClick = onUseClick)
                        .padding(horizontal = 8.dp, vertical = 3.dp)
                )
            }
        }
    }
}

/**
 * 12 款热门模型品牌快速选择面板，一键预填官方接口与默认模型。
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun BrandPresetPickerSheet(
    onDismiss: () -> Unit,
    onBrandSelected: (ModelBrand) -> Unit
) {
    val colors = AuraTheme.colors
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val allBrands = ModelBrand.entries
    val rows = remember { allBrands.chunked(3) }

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
                .padding(horizontal = 18.dp, vertical = 14.dp)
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
                text = "选择模型服务商模板",
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                color = colors.textPrimary
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = "内置热门模型图标与接口地址，也支持任意中转站自定义",
                style = MaterialTheme.typography.bodySmall,
                color = colors.textMuted
            )
            Spacer(modifier = Modifier.height(16.dp))

            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                rows.forEach { rowBrands ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        rowBrands.forEach { brand ->
                            Column(
                                modifier = Modifier
                                    .weight(1f)
                                    .clip(RoundedCornerShape(16.dp))
                                    .background(colors.surfaceSubtle)
                                    .border(0.75.dp, colors.hairlineBorder, RoundedCornerShape(16.dp))
                                    .clickable { onBrandSelected(brand) }
                                    .padding(vertical = 14.dp, horizontal = 8.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                ModelBrandAvatar(
                                    brand = brand,
                                    size = 36.dp,
                                    iconFraction = 0.58f,
                                    tintedBackground = true
                                )
                                Text(
                                    text = brand.displayName,
                                    style = MaterialTheme.typography.labelMedium,
                                    color = colors.textPrimary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                        repeat(3 - rowBrands.size) {
                            Spacer(modifier = Modifier.weight(1f))
                        }
                    }
                }
            }
            Spacer(modifier = Modifier.height(12.dp))
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ProviderEditorScreen(
    initialProvider: ProviderConfig,
    isNew: Boolean,
    viewModel: MainViewModel,
    onBack: () -> Unit,
    onSaved: (ProviderConfig, Boolean) -> Unit,
    onDeleted: (ProviderConfig) -> Unit
) {
    val colors = AuraTheme.colors
    val scope = rememberCoroutineScope()

    var name by remember { mutableStateOf(initialProvider.name) }
    var brand by remember { mutableStateOf(initialProvider.brand) }
    var protocol by remember { mutableStateOf(initialProvider.protocol) }
    var baseUrl by remember { mutableStateOf(initialProvider.baseUrl) }
    var apiKey by remember { mutableStateOf(initialProvider.apiKey) }
    var keyVisible by remember { mutableStateOf(false) }

    val models = remember {
        mutableStateListOf<String>().apply { addAll(initialProvider.models) }
    }
    var selectedModel by remember { mutableStateOf(initialProvider.activeModel) }
    var newModelInput by remember { mutableStateOf("") }

    var isFetchingModels by remember { mutableStateOf(false) }
    var isTesting by remember { mutableStateOf(false) }
    var statusFeedback by remember { mutableStateOf<ConnectionTestResult?>(null) }

    fun buildDraft(): ProviderConfig {
        val cleanModels = models.map { it.trim() }.filter { it.isNotBlank() }.distinct()
        val finalSelected = selectedModel.takeIf { it in cleanModels }
            ?: cleanModels.firstOrNull().orEmpty()
        return initialProvider.copy(
            name = name.trim().ifBlank { brand.displayName },
            brand = brand,
            protocol = protocol,
            baseUrl = baseUrl.trim(),
            apiKey = apiKey.trim(),
            models = cleanModels,
            selectedModel = finalSelected
        )
    }

    val fieldColors = OutlinedTextFieldDefaults.colors(
        focusedBorderColor = MaterialTheme.colorScheme.primary,
        unfocusedBorderColor = colors.hairlineBorder,
        focusedContainerColor = colors.surfaceSubtle,
        unfocusedContainerColor = colors.surfaceSubtle,
        cursorColor = colors.textPrimary,
        focusedTextColor = colors.textPrimary,
        unfocusedTextColor = colors.textPrimary
    )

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
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        IconButton(onClick = onBack) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                                contentDescription = "返回",
                                tint = colors.textPrimary
                            )
                        }
                        Text(
                            text = if (isNew) "新增 API 服务商" else "编辑服务商",
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                            color = colors.textPrimary
                        )
                    }

                    if (!isNew) {
                        IconButton(onClick = { onDeleted(initialProvider) }) {
                            Icon(
                                imageVector = Icons.Outlined.DeleteOutline,
                                contentDescription = "删除服务商",
                                tint = colors.danger
                            )
                        }
                    }
                }
                HorizontalDivider(thickness = 0.5.dp, color = colors.hairlineBorder)
            }
        },
        bottomBar = {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(colors.canvas)
                    .border(0.5.dp, colors.hairlineBorder)
                    .navigationBarsPadding()
                    .padding(horizontal = 16.dp, vertical = 12.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedButton(
                    onClick = {
                        val draft = buildDraft()
                        if (draft.baseUrl.isBlank()) {
                            statusFeedback = ConnectionTestResult(false, "请先填写 Base URL")
                            return@OutlinedButton
                        }
                        isTesting = true
                        statusFeedback = null
                        scope.launch {
                            statusFeedback = viewModel.testProviderConnection(draft)
                            isTesting = false
                        }
                    },
                    enabled = !isTesting,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    if (isTesting) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(16.dp),
                            strokeWidth = 2.dp,
                            color = colors.textPrimary
                        )
                    } else {
                        Icon(
                            imageVector = Icons.Rounded.NetworkCheck,
                            contentDescription = null,
                            modifier = Modifier.size(17.dp)
                        )
                    }
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(text = if (isTesting) "测试中…" else "测试连接")
                }

                Button(
                    onClick = {
                        val draft = buildDraft()
                        onSaved(draft, draft.isConfigured)
                    },
                    shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.primary,
                        contentColor = MaterialTheme.colorScheme.onPrimary
                    ),
                    modifier = Modifier.weight(1.3f)
                ) {
                    Text(
                        text = "保存并使用",
                        fontWeight = FontWeight.Medium
                    )
                }
            }
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .imePadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // 1. 品牌图标选择器
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = "品牌图标",
                    style = MaterialTheme.typography.labelLarge,
                    color = colors.textSecondary
                )
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(ModelBrand.entries) { itemBrand ->
                        val active = brand == itemBrand
                        Column(
                            modifier = Modifier
                                .clip(RoundedCornerShape(14.dp))
                                .background(if (active) colors.surfaceElevated else colors.surfaceSubtle)
                                .border(
                                    width = if (active) 1.25.dp else 0.75.dp,
                                    color = if (active) MaterialTheme.colorScheme.primary else colors.hairlineBorder,
                                    shape = RoundedCornerShape(14.dp)
                                )
                                .clickable { brand = itemBrand }
                                .padding(horizontal = 12.dp, vertical = 9.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            ModelBrandIcon(
                                brand = itemBrand,
                                modifier = Modifier.size(20.dp)
                            )
                            Text(
                                text = itemBrand.displayName,
                                style = MaterialTheme.typography.labelSmall,
                                color = if (active) colors.textPrimary else colors.textMuted
                            )
                        }
                    }
                }
            }

            // 2. 名称
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(
                    text = "服务商名称",
                    style = MaterialTheme.typography.labelLarge,
                    color = colors.textSecondary
                )
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    placeholder = { Text("例如：OpenAI / 我的中转站", color = colors.textMuted) },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    colors = fieldColors,
                    modifier = Modifier.fillMaxWidth()
                )
            }

            // 3. 接口协议类型
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = "接口协议",
                    style = MaterialTheme.typography.labelLarge,
                    color = colors.textSecondary
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    ApiProtocol.entries.forEach { p ->
                        val selected = protocol == p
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
                                .clickable { protocol = p }
                                .padding(vertical = 10.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = p.shortLabel,
                                style = MaterialTheme.typography.labelMedium,
                                color = if (selected) MaterialTheme.colorScheme.onPrimary else colors.textPrimary
                            )
                        }
                    }
                }
                Text(
                    text = protocol.description,
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.textMuted
                )
            }

            // 4. Base URL
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(
                    text = "API 接口地址（Base URL）",
                    style = MaterialTheme.typography.labelLarge,
                    color = colors.textSecondary
                )
                OutlinedTextField(
                    value = baseUrl,
                    onValueChange = { baseUrl = it },
                    placeholder = { Text(brand.defaultBaseUrl, color = colors.textMuted) },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Uri),
                    shape = RoundedCornerShape(14.dp),
                    colors = fieldColors,
                    modifier = Modifier.fillMaxWidth()
                )
            }

            // 5. API Key
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(
                    text = "API Key",
                    style = MaterialTheme.typography.labelLarge,
                    color = colors.textSecondary
                )
                OutlinedTextField(
                    value = apiKey,
                    onValueChange = { apiKey = it },
                    placeholder = { Text(brand.keyHint, color = colors.textMuted) },
                    singleLine = true,
                    visualTransformation = if (keyVisible) VisualTransformation.None else PasswordVisualTransformation(),
                    trailingIcon = {
                        IconButton(onClick = { keyVisible = !keyVisible }) {
                            Icon(
                                imageVector = if (keyVisible) Icons.Outlined.VisibilityOff else Icons.Outlined.Visibility,
                                contentDescription = if (keyVisible) "隐藏密钥" else "显示密钥",
                                tint = colors.textSecondary
                            )
                        }
                    },
                    shape = RoundedCornerShape(14.dp),
                    colors = fieldColors,
                    modifier = Modifier.fillMaxWidth()
                )
            }

            // 6. 测试反馈提示条
            statusFeedback?.let { result ->
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .background(
                            if (result.success) colors.success.copy(alpha = 0.10f)
                            else colors.danger.copy(alpha = 0.10f)
                        )
                        .border(
                            0.75.dp,
                            if (result.success) colors.success.copy(alpha = 0.35f)
                            else colors.danger.copy(alpha = 0.35f),
                            RoundedCornerShape(12.dp)
                        )
                        .padding(horizontal = 12.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = result.message,
                        style = MaterialTheme.typography.bodySmall,
                        color = if (result.success) colors.success else colors.danger
                    )
                }
            }

            // 7. 模型列表管理（支持一键从 API 拉取 + 手动添加）
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "可用模型（点选设为默认）",
                        style = MaterialTheme.typography.labelLarge,
                        color = colors.textSecondary
                    )
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(12.dp))
                                .background(colors.surfaceSubtle)
                                .border(0.75.dp, colors.hairlineBorder, RoundedCornerShape(12.dp))
                                .clickable {
                                    models.clear()
                                    models.addAll(brand.defaultModels)
                                    selectedModel = brand.defaultModels.firstOrNull().orEmpty()
                                    statusFeedback = ConnectionTestResult(
                                        true,
                                        "已重置为「${brand.displayName}」最新官方推荐模型"
                                    )
                                }
                                .padding(horizontal = 9.dp, vertical = 6.dp)
                        ) {
                            Text(
                                text = "最新推荐",
                                style = MaterialTheme.typography.labelSmall,
                                color = colors.textSecondary
                            )
                        }
                        Row(
                            modifier = Modifier
                                .clip(RoundedCornerShape(12.dp))
                                .background(colors.surfaceSubtle)
                                .border(0.75.dp, colors.hairlineBorder, RoundedCornerShape(12.dp))
                                .clickable(enabled = !isFetchingModels) {
                                    val draft = buildDraft()
                                    if (draft.baseUrl.isBlank()) {
                                        statusFeedback = ConnectionTestResult(false, "请先填写 Base URL 再拉取模型")
                                        return@clickable
                                    }
                                    isFetchingModels = true
                                    statusFeedback = null
                                    scope.launch {
                                        val res = viewModel.fetchModelsForProvider(draft)
                                        isFetchingModels = false
                                        res.onSuccess { fetched ->
                                            if (fetched.isEmpty()) {
                                                statusFeedback = ConnectionTestResult(false, "接口返回了空的模型列表，请手动添加")
                                            } else {
                                                val merged = (models + fetched).distinct()
                                                models.clear()
                                                models.addAll(merged)
                                                if (selectedModel.isBlank()) {
                                                    selectedModel = merged.first()
                                                }
                                                statusFeedback = ConnectionTestResult(
                                                    true,
                                                    "已成功拉取 ${fetched.size} 个模型"
                                                )
                                            }
                                        }.onFailure { err ->
                                            statusFeedback = ConnectionTestResult(
                                                false,
                                                err.message ?: "拉取模型列表失败"
                                            )
                                        }
                                    }
                                }
                                .padding(horizontal = 10.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(5.dp)
                        ) {
                            if (isFetchingModels) {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(13.dp),
                                    strokeWidth = 1.8.dp,
                                    color = colors.textPrimary
                                )
                            } else {
                                Icon(
                                    imageVector = Icons.Outlined.CloudDownload,
                                    contentDescription = null,
                                    tint = colors.textPrimary,
                                    modifier = Modifier.size(15.dp)
                                )
                            }
                            Text(
                                text = if (isFetchingModels) "拉取中…" else "拉取模型",
                                style = MaterialTheme.typography.labelSmall,
                                color = colors.textPrimary
                            )
                        }
                    }
                }

                // 手动添加自定义模型 ID
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedTextField(
                        value = newModelInput,
                        onValueChange = { newModelInput = it },
                        placeholder = { Text("输入模型 ID，如 deepseek-flash / gpt-6.3-astra", color = colors.textMuted) },
                        singleLine = true,
                        shape = RoundedCornerShape(14.dp),
                        colors = fieldColors,
                        modifier = Modifier.weight(1f)
                    )
                    Box(
                        modifier = Modifier
                            .size(50.dp)
                            .clip(RoundedCornerShape(14.dp))
                            .background(MaterialTheme.colorScheme.primary)
                            .clickable {
                                val trimmed = newModelInput.trim()
                                if (trimmed.isNotEmpty()) {
                                    if (trimmed !in models) models.add(0, trimmed)
                                    selectedModel = trimmed
                                    newModelInput = ""
                                }
                            },
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Add,
                            contentDescription = "添加模型",
                            tint = MaterialTheme.colorScheme.onPrimary
                        )
                    }
                }

                // 已添加的模型标签流（每个标签自动匹配对应热门模型图标）
                FlowRow(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    models.forEach { m ->
                        val isDefault = m == selectedModel
                        val detectedBrand = ModelBrand.detect(m, fallback = brand, baseUrl = baseUrl)
                        Row(
                            modifier = Modifier
                                .clip(RoundedCornerShape(12.dp))
                                .background(if (isDefault) colors.surfaceElevated else colors.surfaceSubtle)
                                .border(
                                    width = if (isDefault) 1.25.dp else 0.75.dp,
                                    color = if (isDefault) MaterialTheme.colorScheme.primary else colors.hairlineBorder,
                                    shape = RoundedCornerShape(12.dp)
                                )
                                .clickable { selectedModel = m }
                                .padding(start = 9.dp, end = 6.dp, top = 7.dp, bottom = 7.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            ModelBrandIcon(
                                brand = detectedBrand,
                                modifier = Modifier.size(14.dp)
                            )
                            Text(
                                text = formatShortModelName(m),
                                style = MaterialTheme.typography.labelMedium.copy(
                                    fontWeight = if (isDefault) FontWeight.SemiBold else FontWeight.Normal
                                ),
                                color = colors.textPrimary
                            )
                            if (isDefault) {
                                Icon(
                                    imageVector = Icons.Rounded.Check,
                                    contentDescription = "默认",
                                    tint = colors.textPrimary,
                                    modifier = Modifier.size(13.dp)
                                )
                            }
                            Icon(
                                imageVector = Icons.Rounded.Close,
                                contentDescription = "移除模型",
                                tint = colors.textMuted,
                                modifier = Modifier
                                    .size(15.dp)
                                    .clickable {
                                        models.remove(m)
                                        if (selectedModel == m) {
                                            selectedModel = models.firstOrNull().orEmpty()
                                        }
                                    }
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(16.dp))
        }
    }
}
