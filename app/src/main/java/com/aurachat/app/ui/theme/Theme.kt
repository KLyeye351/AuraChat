package com.aurachat.app.ui.theme

import android.app.Activity
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalView
import androidx.core.view.WindowCompat
import com.aurachat.app.data.local.ThemeMode

/**
 * 极简纯净风扩展语义色板（类 ChatGPT / Claude 低饱和黑白灰体系）。
 */
@Immutable
data class AuraExtendedColors(
    val isDark: Boolean,
    val canvas: Color,
    val surfaceSubtle: Color,
    val surfaceElevated: Color,
    val userBubble: Color,
    val codeBackground: Color,
    val codeHeaderBackground: Color,
    val hairlineBorder: Color,
    val textPrimary: Color,
    val textSecondary: Color,
    val textMuted: Color,
    val success: Color,
    val warning: Color,
    val danger: Color
)

private val LightExtendedColors = AuraExtendedColors(
    isDark = false,
    canvas = Color(0xFFFFFFFF),
    surfaceSubtle = Color(0xFFF7F7F8),
    surfaceElevated = Color(0xFFF2F2F5),
    userBubble = Color(0xFFF2F2F5),
    codeBackground = Color(0xFFF6F7F9),
    codeHeaderBackground = Color(0xFFECEEF2),
    hairlineBorder = Color(0xFFE6E6EA),
    textPrimary = Color(0xFF111114),
    textSecondary = Color(0xFF5C5C66),
    textMuted = Color(0xFF93939E),
    success = Color(0xFF16A34A),
    warning = Color(0xFFD97706),
    danger = Color(0xFFDC2626)
)

private val DarkExtendedColors = AuraExtendedColors(
    isDark = true,
    canvas = Color(0xFF0E0E10),
    surfaceSubtle = Color(0xFF151518),
    surfaceElevated = Color(0xFF1D1D22),
    userBubble = Color(0xFF232329),
    codeBackground = Color(0xFF16171B),
    codeHeaderBackground = Color(0xFF1F2127),
    hairlineBorder = Color(0xFF28282F),
    textPrimary = Color(0xFFF3F4F6),
    textSecondary = Color(0xFFA1A1AA),
    textMuted = Color(0xFF6B6B76),
    success = Color(0xFF4ADE80),
    warning = Color(0xFFFBBF24),
    danger = Color(0xFFF87171)
)

private val LightMaterialColors = lightColorScheme(
    primary = Color(0xFF111114),
    onPrimary = Color(0xFFFFFFFF),
    primaryContainer = Color(0xFFEDEDEF),
    onPrimaryContainer = Color(0xFF111114),
    secondary = Color(0xFF52525B),
    onSecondary = Color(0xFFFFFFFF),
    secondaryContainer = Color(0xFFF2F2F5),
    onSecondaryContainer = Color(0xFF18181B),
    background = Color(0xFFFFFFFF),
    onBackground = Color(0xFF111114),
    surface = Color(0xFFFFFFFF),
    onSurface = Color(0xFF111114),
    surfaceVariant = Color(0xFFF4F4F6),
    onSurfaceVariant = Color(0xFF5C5C66),
    outline = Color(0xFFD4D4DC),
    outlineVariant = Color(0xFFE6E6EA),
    error = Color(0xFFDC2626),
    onError = Color(0xFFFFFFFF)
)

private val DarkMaterialColors = darkColorScheme(
    primary = Color(0xFFF4F4F5),
    onPrimary = Color(0xFF111114),
    primaryContainer = Color(0xFF27272D),
    onPrimaryContainer = Color(0xFFF4F4F5),
    secondary = Color(0xFFA1A1AA),
    onSecondary = Color(0xFF111114),
    secondaryContainer = Color(0xFF1E1E24),
    onSecondaryContainer = Color(0xFFE4E4E7),
    background = Color(0xFF0E0E10),
    onBackground = Color(0xFFF3F4F6),
    surface = Color(0xFF0E0E10),
    onSurface = Color(0xFFF3F4F6),
    surfaceVariant = Color(0xFF1B1B20),
    onSurfaceVariant = Color(0xFFA1A1AA),
    outline = Color(0xFF3A3A44),
    outlineVariant = Color(0xFF28282F),
    error = Color(0xFFF87171),
    onError = Color(0xFF111114)
)

val LocalAuraColors = staticCompositionLocalOf { LightExtendedColors }

object AuraTheme {
    val colors: AuraExtendedColors
        @Composable
        get() = LocalAuraColors.current
}

@Composable
fun AuraChatTheme(
    themeMode: ThemeMode = ThemeMode.SYSTEM,
    content: @Composable () -> Unit
) {
    val isDark = when (themeMode) {
        ThemeMode.SYSTEM -> isSystemInDarkTheme()
        ThemeMode.LIGHT -> false
        ThemeMode.DARK -> true
    }

    val extendedColors = if (isDark) DarkExtendedColors else LightExtendedColors
    val materialColors = if (isDark) DarkMaterialColors else LightMaterialColors

    val view = LocalView.current
    if (!view.isInEditMode) {
        SideEffect {
            val window = (view.context as? Activity)?.window ?: return@SideEffect
            val insetsController = WindowCompat.getInsetsController(window, view)
            insetsController.isAppearanceLightStatusBars = !isDark
            insetsController.isAppearanceLightNavigationBars = !isDark
        }
    }

    CompositionLocalProvider(LocalAuraColors provides extendedColors) {
        MaterialTheme(
            colorScheme = materialColors,
            typography = AuraTypography,
            content = content
        )
    }
}
