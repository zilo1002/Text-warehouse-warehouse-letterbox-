package com.zilo1002.cangxia.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.ui.unit.dp
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import com.zilo1002.cangxia.ui.editor.features.rememberFontFamily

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
    // 2.5.1.4: Material defaults (dialogs, menus, settings — every surface outside note content)
    // take the theme ink literal, with no readability flip; inside a note the editor/reader keep
    // their own flipped effective colour. The stored choice is untouched either way.
    val displayInk = palette.ink
    // 2.5.2.8: two-tone downloadable themes (Christmas) carry a light backdrop ink for text
    // sitting directly on the dark background; paper surfaces keep [displayInk].
    val backdropInk = palette.effectiveBackdropInk
    val scheme = if (palette.isDark) {
        darkColorScheme(
            primary = palette.accent,
            onPrimary = CangxiaDarkOnAccent,
            primaryContainer = palette.accentSoft,
            onPrimaryContainer = displayInk,
            inversePrimary = palette.accentDark,
            secondary = palette.accent,
            onSecondary = CangxiaDarkOnAccent,
            // 2.5.5.3 深海灯塔信: 选中胶囊落板岩蓝卡面（与效果图卡面同源），奶油字在其上达标。
            secondaryContainer = if (palette.isLighthouseLetter) palette.paper else palette.accentSoft,
            onSecondaryContainer = displayInk,
            tertiary = palette.accent,
            onTertiary = CangxiaDarkOnAccent,
            tertiaryContainer = palette.accentSoft,
            onTertiaryContainer = displayInk,
            background = palette.background,
            onBackground = backdropInk,
            surface = palette.paper,
            onSurface = displayInk,
            surfaceVariant = palette.background,
            onSurfaceVariant = palette.muted,
            surfaceTint = palette.accent,
            inverseSurface = displayInk,
            inverseOnSurface = if (palette.backdropInk != null) palette.paper else palette.background,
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
            // 2.5.5.3 落日邮筒: 焦橙主填充上的字用 onAccent 白（酒红墨在焦橙上仅 2.77:1，保存钮会看不清）。
            onPrimary = if (palette.isSunsetPostbox) (palette.card.onAccent ?: displayInk) else displayInk,
            primaryContainer = palette.accentSoft,
            onPrimaryContainer = displayInk,
            inversePrimary = palette.accentSoft,
            secondary = palette.accentDark,
            onSecondary = palette.paper,
            secondaryContainer = when {
                palette.isDeskCreamPink -> palette.accent
                palette.isNeoBrutalism -> NeoKeyYellow
                palette.isSunsetPostbox -> palette.accent
                else -> palette.accentSoft
            },
            onSecondaryContainer = when {
                palette.isDeskCreamPink -> palette.paper
                palette.isNeoBrutalism -> NeoOutline
                palette.isSunsetPostbox -> (palette.card.onAccent ?: displayInk)
                else -> displayInk
            },
            tertiary = palette.accentDark,
            onTertiary = palette.paper,
            tertiaryContainer = palette.accentSoft,
            onTertiaryContainer = displayInk,
            background = palette.background,
            onBackground = backdropInk,
            surface = palette.paper,
            onSurface = displayInk,
            surfaceVariant = palette.background,
            onSurfaceVariant = palette.muted,
            surfaceTint = palette.accent,
            inverseSurface = displayInk,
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
            error = if (palette.isPlushStarBlue) PlushEarPink else palette.accentDark,
            onError = if (palette.isPlushStarBlue) displayInk else palette.paper,
        )
    }
    // 2.5.2.8 四套全局主题各自的圆角（菜单/对话框/抽屉项都吃这套形状）；其它主题保持默认形状。
    val shapes = when {
        palette.isNeoBrutalism -> Shapes(
            extraSmall = RoundedCornerShape(2.dp), small = RoundedCornerShape(2.dp),
            medium = RoundedCornerShape(2.dp), large = RoundedCornerShape(2.dp),
            extraLarge = RoundedCornerShape(2.dp),
        )
        palette.isPlushStarBlue -> Shapes(
            extraSmall = RoundedCornerShape(8.dp), small = RoundedCornerShape(16.dp),
            medium = RoundedCornerShape(24.dp), large = RoundedCornerShape(24.dp),
            extraLarge = RoundedCornerShape(28.dp),
        )
        palette.isDeskCreamPink -> Shapes(
            extraSmall = RoundedCornerShape(8.dp), small = RoundedCornerShape(12.dp),
            medium = RoundedCornerShape(16.dp), large = RoundedCornerShape(20.dp),
            extraLarge = RoundedCornerShape(24.dp),
        )
        palette.isChristmasB -> Shapes(
            extraSmall = RoundedCornerShape(8.dp), small = RoundedCornerShape(14.dp),
            medium = RoundedCornerShape(18.dp), large = RoundedCornerShape(22.dp),
            extraLarge = RoundedCornerShape(26.dp),
        )
        palette.isLighthouseLetter -> Shapes(
            extraSmall = RoundedCornerShape(8.dp), small = RoundedCornerShape(12.dp),
            medium = RoundedCornerShape(16.dp), large = RoundedCornerShape(20.dp),
            extraLarge = RoundedCornerShape(24.dp),
        )
        palette.isSunsetPostbox -> Shapes(
            extraSmall = RoundedCornerShape(8.dp), small = RoundedCornerShape(14.dp),
            medium = RoundedCornerShape(18.dp), large = RoundedCornerShape(22.dp),
            extraLarge = RoundedCornerShape(26.dp),
        )
        else -> Shapes()
    }
    MaterialTheme(colorScheme = scheme, typography = themedTypography(palette.themeFontKey), shapes = shapes, content = content)
}

/**
 * 2.4.9.8 自定义主题字体: when the (custom) theme carries a chosen font, every text style uses that
 * family (sizes, weights and line heights stay as in [CangxiaTypography]); a font that still has to
 * download shows the default family until it arrives, exactly like note text. Blank = the built-in
 * editorial pairing, unchanged.
 */
@Composable
private fun themedTypography(fontKey: String): Typography {
    if (fontKey.isBlank()) return CangxiaTypography
    val (family, _) = rememberFontFamily(fontKey)
    val d = Typography()
    fun TextStyleCopy(style: androidx.compose.ui.text.TextStyle) = style.copy(fontFamily = family)
    return Typography(
        displayLarge = TextStyleCopy(d.displayLarge),
        displayMedium = TextStyleCopy(d.displayMedium),
        displaySmall = TextStyleCopy(CangxiaTypography.displaySmall),
        headlineLarge = TextStyleCopy(d.headlineLarge),
        headlineMedium = TextStyleCopy(d.headlineMedium),
        headlineSmall = TextStyleCopy(d.headlineSmall),
        titleLarge = TextStyleCopy(CangxiaTypography.titleLarge),
        titleMedium = TextStyleCopy(CangxiaTypography.titleMedium),
        titleSmall = TextStyleCopy(d.titleSmall),
        bodyLarge = TextStyleCopy(CangxiaTypography.bodyLarge),
        bodyMedium = TextStyleCopy(CangxiaTypography.bodyMedium),
        bodySmall = TextStyleCopy(d.bodySmall),
        labelLarge = TextStyleCopy(d.labelLarge),
        labelMedium = TextStyleCopy(CangxiaTypography.labelMedium),
        labelSmall = TextStyleCopy(d.labelSmall),
    )
}
