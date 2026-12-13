package com.aurachat.app.ui.icons

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.aurachat.app.data.model.ModelBrand
import com.aurachat.app.ui.theme.AuraTheme
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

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
        brandAccent.copy(alpha = if (colors.isDark) 0.16f else 0.10f)
    } else {
        colors.surfaceSubtle
    }
    val borderColor = if (tintedBackground) {
        brandAccent.copy(alpha = if (colors.isDark) 0.28f else 0.20f)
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
 * 12 款热门 AI 模型高精度矢量图标（Canvas 数学几何绘制，任意分辨率清晰无锯齿）：
 * OpenAI / Claude / Gemini / DeepSeek / 通义千问 / Grok / Kimi / 智谱 GLM / Llama / Mistral / 豆包 / 自定义 API
 */
@Composable
fun ModelBrandIcon(
    brand: ModelBrand,
    modifier: Modifier = Modifier,
    tint: Color? = null
) {
    val isDark = AuraTheme.colors.isDark
    val defaultColor = tint ?: brand.accent(isDark)

    Canvas(modifier = modifier) {
        when (brand) {
            ModelBrand.OPENAI -> drawOpenAiLogo(defaultColor)
            ModelBrand.CLAUDE -> drawClaudeLogo(defaultColor)
            ModelBrand.GEMINI -> drawGeminiLogo(tint, isDark)
            ModelBrand.DEEPSEEK -> drawDeepSeekLogo(defaultColor, isDark)
            ModelBrand.QWEN -> drawQwenLogo(defaultColor)
            ModelBrand.GROK -> drawGrokLogo(defaultColor)
            ModelBrand.KIMI -> drawKimiLogo(defaultColor)
            ModelBrand.GLM -> drawGlmLogo(defaultColor)
            ModelBrand.LLAMA -> drawLlamaLogo(defaultColor)
            ModelBrand.MISTRAL -> drawMistralLogo(tint)
            ModelBrand.DOUBAO -> drawDoubaoLogo(defaultColor, isDark)
            ModelBrand.CUSTOM -> drawCustomApiLogo(defaultColor)
        }
    }
}

/** OpenAI: 经典六瓣交错花结 */
private fun DrawScope.drawOpenAiLogo(color: Color) {
    val s = size.minDimension
    val cx = size.width / 2f
    val cy = size.height / 2f
    val strokeW = s * 0.088f
    val petalWidth = s * 0.36f
    val petalHeight = s * 0.44f
    val offsetY = -s * 0.19f

    for (i in 0 until 6) {
        rotate(degrees = i * 60f, pivot = Offset(cx, cy)) {
            drawRoundRect(
                color = color,
                topLeft = Offset(cx - petalWidth / 2f + s * 0.06f, cy + offsetY - petalHeight / 2f),
                size = Size(petalWidth, petalHeight),
                cornerRadius = CornerRadius(petalWidth * 0.5f, petalWidth * 0.5f),
                style = Stroke(width = strokeW, cap = StrokeCap.Round, join = StrokeJoin.Round)
            )
        }
    }
}

/** Claude: Anthropic 经典放射星芒 */
private fun DrawScope.drawClaudeLogo(color: Color) {
    val s = size.minDimension
    val cx = size.width / 2f
    val cy = size.height / 2f
    val rays = 12
    val innerR = s * 0.13f

    for (i in 0 until rays) {
        val angleDeg = i * (360f / rays) - 90f
        val angleRad = angleDeg * (PI / 180.0)
        val outerR = if (i % 2 == 0) s * 0.45f else s * 0.34f
        val halfSpread = if (i % 2 == 0) 0.11 else 0.08

        val path = Path().apply {
            moveTo(
                cx + (innerR * cos(angleRad - halfSpread)).toFloat(),
                cy + (innerR * sin(angleRad - halfSpread)).toFloat()
            )
            lineTo(
                cx + (outerR * cos(angleRad)).toFloat(),
                cy + (outerR * sin(angleRad)).toFloat()
            )
            lineTo(
                cx + (innerR * cos(angleRad + halfSpread)).toFloat(),
                cy + (innerR * sin(angleRad + halfSpread)).toFloat()
            )
            close()
        }
        drawPath(path = path, color = color)
    }
    drawCircle(color = color, radius = innerR * 1.15f, center = Offset(cx, cy))
}

/** Gemini: Google 四角内凹星光（支持经典蓝紫渐变） */
private fun DrawScope.drawGeminiLogo(tint: Color?, isDark: Boolean) {
    val s = size.minDimension
    val cx = size.width / 2f
    val cy = size.height / 2f
    val r = s * 0.46f
    val c = r * 0.14f

    val path = Path().apply {
        moveTo(cx, cy - r)
        cubicTo(cx + c, cy - c, cx + c, cy - c, cx + r, cy)
        cubicTo(cx + c, cy + c, cx + c, cy + c, cx, cy + r)
        cubicTo(cx - c, cy + c, cx - c, cy + c, cx - r, cy)
        cubicTo(cx - c, cy - c, cx - c, cy - c, cx, cy - r)
        close()
    }

    if (tint != null) {
        drawPath(path = path, color = tint)
    } else {
        val gradient = Brush.linearGradient(
            colors = if (isDark) {
                listOf(Color(0xFF60A5FA), Color(0xFFA78BFA), Color(0xFFF472B6))
            } else {
                listOf(Color(0xFF2563EB), Color(0xFF7C3AED), Color(0xFFD96570))
            },
            start = Offset(cx - r, cy - r),
            end = Offset(cx + r, cy + r)
        )
        drawPath(path = path, brush = gradient)
    }
}

/** DeepSeek: 标志性蓝色鲸鱼轮廓 */
private fun DrawScope.drawDeepSeekLogo(color: Color, isDark: Boolean) {
    val w = size.width
    val h = size.height

    // 鲸鱼主体与上扬尾鳍
    val whale = Path().apply {
        moveTo(w * 0.14f, h * 0.54f)
        cubicTo(w * 0.16f, h * 0.25f, w * 0.48f, h * 0.18f, w * 0.72f, h * 0.34f)
        cubicTo(w * 0.79f, h * 0.24f, w * 0.87f, h * 0.20f, w * 0.93f, h * 0.24f)
        cubicTo(w * 0.88f, h * 0.35f, w * 0.84f, h * 0.42f, w * 0.81f, h * 0.48f)
        cubicTo(w * 0.87f, h * 0.52f, w * 0.91f, h * 0.58f, w * 0.89f, h * 0.65f)
        cubicTo(w * 0.80f, h * 0.60f, w * 0.75f, h * 0.58f, w * 0.70f, h * 0.62f)
        cubicTo(w * 0.56f, h * 0.80f, w * 0.22f, h * 0.80f, w * 0.14f, h * 0.54f)
        close()
    }
    drawPath(path = whale, color = color)

    // 鲸鱼眼睛留白点
    val eyeColor = if (isDark) Color(0xFF151518) else Color(0xFFFFFFFF)
    drawCircle(
        color = eyeColor,
        radius = size.minDimension * 0.055f,
        center = Offset(w * 0.34f, h * 0.47f)
    )
}

/** 通义千问 Qwen: 几何六角棱星环结 */
private fun DrawScope.drawQwenLogo(color: Color) {
    val s = size.minDimension
    val cx = size.width / 2f
    val cy = size.height / 2f
    val outerR = s * 0.44f
    val innerR = s * 0.21f
    val strokeW = s * 0.095f

    val outerHex = Path().apply {
        for (i in 0 until 6) {
            val angle = (i * 60.0 - 30.0) * PI / 180.0
            val x = cx + (outerR * cos(angle)).toFloat()
            val y = cy + (outerR * sin(angle)).toFloat()
            if (i == 0) moveTo(x, y) else lineTo(x, y)
        }
        close()
    }
    drawPath(
        path = outerHex,
        color = color,
        style = Stroke(width = strokeW, join = StrokeJoin.Round)
    )

    // 内部交错三角连线形成通义棱面感
    for (i in 0 until 3) {
        val a1 = (i * 120.0 - 30.0) * PI / 180.0
        val a2 = (i * 120.0 + 30.0) * PI / 180.0
        drawLine(
            color = color,
            start = Offset(cx + (outerR * cos(a1)).toFloat(), cy + (outerR * sin(a1)).toFloat()),
            end = Offset(cx + (innerR * cos(a2)).toFloat(), cy + (innerR * sin(a2)).toFloat()),
            strokeWidth = strokeW * 0.85f,
            cap = StrokeCap.Round
        )
    }
    drawCircle(
        color = color,
        radius = innerR * 0.52f,
        center = Offset(cx, cy)
    )
}

/** Grok: xAI 标志性斜切轨道日蚀 */
private fun DrawScope.drawGrokLogo(color: Color) {
    val s = size.minDimension
    val cx = size.width / 2f
    val cy = size.height / 2f
    val r = s * 0.36f
    val strokeW = s * 0.11f

    // 开口圆环
    drawArc(
        color = color,
        startAngle = 35f,
        sweepAngle = 295f,
        useCenter = false,
        topLeft = Offset(cx - r, cy - r),
        size = Size(r * 2f, r * 2f),
        style = Stroke(width = strokeW, cap = StrokeCap.Round)
    )
    // 标志性斜贯光线
    drawLine(
        color = color,
        start = Offset(cx - s * 0.34f, cy + s * 0.36f),
        end = Offset(cx + s * 0.38f, cy - s * 0.38f),
        strokeWidth = strokeW,
        cap = StrokeCap.Round
    )
}

/** Kimi: 月之暗面弯月 + 右上星光 */
private fun DrawScope.drawKimiLogo(color: Color) {
    val w = size.width
    val h = size.height
    val s = size.minDimension

    // 饱满新月
    val moon = Path().apply {
        moveTo(w * 0.56f, h * 0.14f)
        cubicTo(w * 0.24f, h * 0.15f, w * 0.12f, h * 0.44f, w * 0.24f, h * 0.69f)
        cubicTo(w * 0.36f, h * 0.91f, w * 0.69f, h * 0.90f, w * 0.84f, h * 0.68f)
        cubicTo(w * 0.62f, h * 0.72f, w * 0.44f, h * 0.56f, w * 0.46f, h * 0.36f)
        cubicTo(w * 0.47f, h * 0.26f, w * 0.51f, h * 0.19f, w * 0.56f, h * 0.14f)
        close()
    }
    drawPath(path = moon, color = color)

    // 右上四角星
    val sx = w * 0.74f
    val sy = h * 0.27f
    val sr = s * 0.14f
    val star = Path().apply {
        moveTo(sx, sy - sr)
        quadraticTo(sx, sy, sx + sr, sy)
        quadraticTo(sx, sy, sx, sy + sr)
        quadraticTo(sx, sy, sx - sr, sy)
        quadraticTo(sx, sy, sx, sy - sr)
        close()
    }
    drawPath(path = star, color = color)
}

/** 智谱 GLM: 几何晶体 Z 形徽标 */
private fun DrawScope.drawGlmLogo(color: Color) {
    val w = size.width
    val h = size.height
    val strokeW = size.minDimension * 0.115f

    val zPath = Path().apply {
        moveTo(w * 0.22f, h * 0.24f)
        lineTo(w * 0.78f, h * 0.24f)
        lineTo(w * 0.24f, h * 0.76f)
        lineTo(w * 0.78f, h * 0.76f)
    }
    drawPath(
        path = zPath,
        color = color,
        style = Stroke(width = strokeW, cap = StrokeCap.Round, join = StrokeJoin.Round)
    )
    // 右上角智谱跃点
    drawCircle(
        color = color,
        radius = strokeW * 0.62f,
        center = Offset(w * 0.78f, h * 0.46f)
    )
}

/** Llama / Meta: 连续无限丝带环 */
private fun DrawScope.drawLlamaLogo(color: Color) {
    val w = size.width
    val h = size.height
    val strokeW = size.minDimension * 0.11f

    val infinity = Path().apply {
        moveTo(w * 0.50f, h * 0.50f)
        cubicTo(w * 0.62f, h * 0.24f, w * 0.90f, h * 0.24f, w * 0.88f, h * 0.52f)
        cubicTo(w * 0.87f, h * 0.78f, w * 0.62f, h * 0.74f, w * 0.50f, h * 0.50f)
        cubicTo(w * 0.38f, h * 0.26f, w * 0.13f, h * 0.22f, w * 0.12f, h * 0.48f)
        cubicTo(w * 0.10f, h * 0.76f, w * 0.38f, h * 0.76f, w * 0.50f, h * 0.50f)
    }
    drawPath(
        path = infinity,
        color = color,
        style = Stroke(width = strokeW, cap = StrokeCap.Round, join = StrokeJoin.Round)
    )
}

/** Mistral: 标志性 5 阶像素色块 M */
private fun DrawScope.drawMistralLogo(tint: Color?) {
    val w = size.width
    val h = size.height
    val cellW = w * 0.145f
    val cellH = h * 0.145f
    val startX = (w - cellW * 5f) / 2f
    val startY = (h - cellH * 5f) / 2f

    // 5x5 像素矩阵组成 Mistral 标志性阶梯 M
    val rows = listOf(
        Pair(Color(0xFFFFD800), listOf(0, 4)),
        Pair(Color(0xFFFFAF00), listOf(0, 1, 3, 4)),
        Pair(Color(0xFFFF8205), listOf(0, 1, 2, 3, 4)),
        Pair(Color(0xFFFA500F), listOf(0, 2, 4)),
        Pair(Color(0xFFE10500), listOf(0, 4))
    )

    rows.forEachIndexed { rIdx, (rowColor, cols) ->
        val c = tint ?: rowColor
        cols.forEach { cIdx ->
            drawRect(
                color = c,
                topLeft = Offset(startX + cIdx * cellW, startY + rIdx * cellH),
                size = Size(cellW + 0.5f, cellH + 0.5f)
            )
        }
    }
}

/** 豆包 Doubao: 圆润现代对话豆芽徽标 */
private fun DrawScope.drawDoubaoLogo(color: Color, isDark: Boolean) {
    val w = size.width
    val h = size.height
    val s = size.minDimension

    val bubble = Path().apply {
        moveTo(w * 0.50f, h * 0.14f)
        cubicTo(w * 0.76f, h * 0.14f, w * 0.88f, h * 0.30f, w * 0.88f, h * 0.50f)
        cubicTo(w * 0.88f, h * 0.72f, w * 0.72f, h * 0.84f, w * 0.48f, h * 0.84f)
        cubicTo(w * 0.38f, h * 0.84f, w * 0.28f, h * 0.81f, w * 0.18f, h * 0.86f)
        cubicTo(w * 0.22f, h * 0.74f, w * 0.12f, h * 0.64f, w * 0.12f, h * 0.50f)
        cubicTo(w * 0.12f, h * 0.28f, w * 0.26f, h * 0.14f, w * 0.50f, h * 0.14f)
        close()
    }
    drawPath(path = bubble, color = color)

    val dotColor = if (isDark) Color(0xFF151518) else Color(0xFFFFFFFF)
    drawCircle(color = dotColor, radius = s * 0.065f, center = Offset(w * 0.39f, h * 0.48f))
    drawCircle(color = dotColor, radius = s * 0.065f, center = Offset(w * 0.61f, h * 0.48f))
}

/** 自定义 API: 极简星链节点徽标 */
private fun DrawScope.drawCustomApiLogo(color: Color) {
    val s = size.minDimension
    val cx = size.width / 2f
    val cy = size.height / 2f
    val r = s * 0.32f
    val strokeW = s * 0.085f

    val nodes = listOf(
        Offset(cx, cy - r),
        Offset(cx + r * 0.88f, cy + r * 0.55f),
        Offset(cx - r * 0.88f, cy + r * 0.55f)
    )
    for (n in nodes) {
        drawLine(
            color = color.copy(alpha = 0.75f),
            start = Offset(cx, cy),
            end = n,
            strokeWidth = strokeW,
            cap = StrokeCap.Round
        )
        drawCircle(color = color, radius = s * 0.095f, center = n)
    }
    drawCircle(color = color, radius = s * 0.115f, center = Offset(cx, cy))
}
