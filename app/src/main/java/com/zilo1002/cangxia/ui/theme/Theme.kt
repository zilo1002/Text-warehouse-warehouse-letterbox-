package com.zilo1002.cangxia.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

/** The selected local palette is applied throughout the app. */
@Composable
fun CangxiaTheme(content: @Composable () -> Unit) {
    val palette = CangxiaPalettes.current
    val scheme = if (palette.isDark) {
        darkColorScheme(
            primary = palette.accent,
            onPrimary = Color(0xFF211C12),
            primaryContainer = palette.accentSoft,
            onPrimaryContainer = palette.ink,
            secondary = palette.accent,
            onSecondary = Color(0xFF211C12),
            background = palette.background,
            onBackground = palette.ink,
            surface = palette.paper,
            onSurface = palette.ink,
            surfaceVariant = palette.background,
            onSurfaceVariant = palette.muted,
            outline = palette.border,
            error = Color(0xFFFFB4AB),
            onError = Color(0xFF690005),
        )
    } else {
        lightColorScheme(
            primary = palette.accent,
            onPrimary = palette.ink,
            primaryContainer = palette.accentSoft,
            onPrimaryContainer = palette.ink,
            secondary = palette.accentDark,
            onSecondary = palette.paper,
            background = palette.background,
            onBackground = palette.ink,
            surface = palette.paper,
            onSurface = palette.ink,
            surfaceVariant = palette.background,
            onSurfaceVariant = palette.muted,
            outline = palette.border,
            error = palette.accentDark,
            onError = palette.paper,
        )
    }
    MaterialTheme(colorScheme = scheme, typography = CangxiaTypography, content = content)
}
