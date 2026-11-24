package com.zilo1002.cangxia.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable

private val CangxiaColorScheme = lightColorScheme(
    primary = CangxiaAccent,
    onPrimary = CangxiaInk,
    primaryContainer = CangxiaAccentSoft,
    onPrimaryContainer = CangxiaInk,
    secondary = CangxiaAccentDark,
    onSecondary = CangxiaPaper,
    background = CangxiaBackground,
    onBackground = CangxiaInk,
    surface = CangxiaPaper,
    onSurface = CangxiaInk,
    surfaceVariant = CangxiaBackground,
    onSurfaceVariant = CangxiaMuted,
    outline = CangxiaBorder,
    error = CangxiaAccentDark,
    onError = CangxiaPaper,
)

/**
 * The one and only theme of 仓匣 V1.0: 橙光白.
 * Eye-protection is a background swap handled by the screens themselves
 * (CangxiaEyeProtectBackground), not a second theme.
 */
@Composable
fun CangxiaTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = CangxiaColorScheme,
        typography = CangxiaTypography,
        content = content,
    )
}
