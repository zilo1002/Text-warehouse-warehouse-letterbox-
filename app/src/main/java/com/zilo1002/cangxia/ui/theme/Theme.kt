package com.zilo1002.cangxia.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp

/** On-accent ink for dark palettes (accent is a light tone there). */
internal val CangxiaDarkOnAccent = Color(0xFF211C12)

/** The selected local palette is applied throughout the app as a full Material 3 colour scheme. */
@Composable
fun CangxiaTheme(content: @Composable () -> Unit) {
    val palette = CangxiaPalettes.current
    // Container tones step from the paper towards the background so dialogs, menus and sheets stay on the
    // palette instead of Material's default lavender containers.
    val c0 = palette.paper
    val c1 = lerp(palette.paper, palette.background, 0.35f)
    val c2 = lerp(palette.paper, palette.background, 0.6f)
    val c3 = lerp(palette.paper, palette.background, 0.85f)
    val c4 = palette.background
    val scheme = if (palette.isDark) {
        darkColorScheme(
            primary = palette.accent,
            onPrimary = CangxiaDarkOnAccent,
            primaryContainer = palette.accentSoft,
            onPrimaryContainer = palette.ink,
            inversePrimary = palette.accentDark,
            secondary = palette.accent,
            onSecondary = CangxiaDarkOnAccent,
            secondaryContainer = palette.accentSoft,
            onSecondaryContainer = palette.ink,
            tertiary = palette.accent,
            onTertiary = CangxiaDarkOnAccent,
            tertiaryContainer = palette.accentSoft,
            onTertiaryContainer = palette.ink,
            background = palette.background,
            onBackground = palette.ink,
            surface = palette.paper,
            onSurface = palette.ink,
            surfaceVariant = palette.background,
            onSurfaceVariant = palette.muted,
            surfaceTint = palette.accent,
            inverseSurface = palette.ink,
            inverseOnSurface = palette.background,
            outline = palette.border,
            outlineVariant = palette.border,
            surfaceBright = c0,
            surfaceDim = c4,
            surfaceContainerLowest = c4,
            surfaceContainerLow = c3,
            surfaceContainer = c2,
            surfaceContainerHigh = c1,
            surfaceContainerHighest = c0,
            error = Color(0xFFFFB4AB),
            onError = Color(0xFF690005),
        )
    } else {
        lightColorScheme(
            primary = palette.accent,
            onPrimary = palette.ink,
            primaryContainer = palette.accentSoft,
            onPrimaryContainer = palette.ink,
            inversePrimary = palette.accentSoft,
            secondary = palette.accentDark,
            onSecondary = palette.paper,
            secondaryContainer = palette.accentSoft,
            onSecondaryContainer = palette.ink,
            tertiary = palette.accentDark,
            onTertiary = palette.paper,
            tertiaryContainer = palette.accentSoft,
            onTertiaryContainer = palette.ink,
            background = palette.background,
            onBackground = palette.ink,
            surface = palette.paper,
            onSurface = palette.ink,
            surfaceVariant = palette.background,
            onSurfaceVariant = palette.muted,
            surfaceTint = palette.accent,
            inverseSurface = palette.ink,
            inverseOnSurface = palette.paper,
            outline = palette.border,
            outlineVariant = palette.border,
            surfaceBright = c0,
            surfaceDim = c4,
            surfaceContainerLowest = c0,
            surfaceContainerLow = c1,
            surfaceContainer = c2,
            surfaceContainerHigh = c1,
            surfaceContainerHighest = c3,
            error = palette.accentDark,
            onError = palette.paper,
        )
    }
    MaterialTheme(colorScheme = scheme, typography = CangxiaTypography, content = content)
}
