package com.aurachat.app.ui.icons

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.aurachat.app.R
import com.aurachat.app.data.model.ModelBrand
import com.aurachat.app.ui.theme.AuraTheme

/**
 * 带柔和圆形底托的热门模型图标徽章，适用于顶栏模型切换、AI 回复头像与服务商卡片。
 */
@Composable
fun ModelBrandAvatar(
    brand: ModelBrand,
    modifier: Modifier = Modifier,
    size: Dp = 28.dp,
    iconFraction: Float = 0.62f,
    showBorder: Boolean = true,
    tintedBackground: Boolean = false
) {
    val colors = AuraTheme.colors
    val brandAccent = brand.accent(colors.isDark)
    val bg = if (tintedBackground) {
        brandAccent.copy(alpha = if (colors.isDark) 0.14f else 0.08f)
    } else {
        colors.surfaceSubtle
    }
    val borderColor = if (tintedBackground) {
        brandAccent.copy(alpha = if (colors.isDark) 0.26f else 0.18f)
    } else {
        colors.hairlineBorder
    }

    Box(
        modifier = modifier
            .size(size)
            .clip(CircleShape)
            .background(bg)
            .then(
                if (showBorder) Modifier.border(0.75.dp, borderColor, CircleShape)
                else Modifier
            ),
        contentAlignment = Alignment.Center
    ) {
        ModelBrandIcon(
            brand = brand,
            modifier = Modifier.size(size * iconFraction)
        )
    }
}

/**
 * 12 款热门 AI 模型官方标准矢量图标（源自 @lobehub/icons 标准 SVG 转换的原生 VectorDrawable）：
 * - OpenAI / Grok / Custom 自动随浅色/深色模式切换黑白墨色
 * - Kimi 的字母 K 自动适配深浅模式，右上圆点保留标志性科技蓝 (#1783FF)
 * - Claude / Gemini / DeepSeek / 通义千问 / 智谱 GLM / Meta / Mistral / 豆包 还原官方标准彩色矢量
 */
@Composable
fun ModelBrandIcon(
    brand: ModelBrand,
    modifier: Modifier = Modifier,
    tint: Color? = null
) {
    val colors = AuraTheme.colors

    if (brand == ModelBrand.KIMI) {
        val bodyTint = tint ?: colors.textPrimary
        val dotFilter = tint?.let { ColorFilter.tint(it) }
        Box(modifier = modifier, contentAlignment = Alignment.Center) {
            Image(
                painter = painterResource(id = R.drawable.ic_brand_kimi_body),
                contentDescription = brand.displayName,
                colorFilter = ColorFilter.tint(bodyTint),
                contentScale = ContentScale.Fit,
                modifier = Modifier.fillMaxSize()
            )
            Image(
                painter = painterResource(id = R.drawable.ic_brand_kimi_dot),
                contentDescription = null,
                colorFilter = dotFilter,
                contentScale = ContentScale.Fit,
                modifier = Modifier.fillMaxSize()
            )
        }
        return
    }

    val resId = when (brand) {
        ModelBrand.OPENAI -> R.drawable.ic_brand_openai
        ModelBrand.CLAUDE -> R.drawable.ic_brand_claude
        ModelBrand.GEMINI -> R.drawable.ic_brand_gemini
        ModelBrand.DEEPSEEK -> R.drawable.ic_brand_deepseek
        ModelBrand.QWEN -> R.drawable.ic_brand_qwen
        ModelBrand.GROK -> R.drawable.ic_brand_grok
        ModelBrand.GLM -> R.drawable.ic_brand_zhipu
        ModelBrand.LLAMA -> R.drawable.ic_brand_meta
        ModelBrand.MISTRAL -> R.drawable.ic_brand_mistral
        ModelBrand.DOUBAO -> R.drawable.ic_brand_doubao
        ModelBrand.CUSTOM -> R.drawable.ic_brand_custom
        ModelBrand.KIMI -> R.drawable.ic_brand_kimi_body
    }

    val resolvedFilter = when {
        tint != null -> ColorFilter.tint(tint)
        brand == ModelBrand.OPENAI || brand == ModelBrand.GROK -> ColorFilter.tint(colors.textPrimary)
        brand == ModelBrand.CUSTOM -> ColorFilter.tint(colors.textSecondary)
        else -> null
    }

    Image(
        painter = painterResource(id = resId),
        contentDescription = brand.displayName,
        colorFilter = resolvedFilter,
        contentScale = ContentScale.Fit,
        modifier = modifier
    )
}
