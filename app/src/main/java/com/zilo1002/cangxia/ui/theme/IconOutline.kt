package com.zilo1002.cangxia.ui.theme

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import kotlin.math.roundToInt

/**
 * Interface Material icon with the theme outline. On a custom theme with the outline
 * switch on, every such icon is outlined in the chosen colour — or a visible automatic
 * colour contrasting with both tint and ground. Built-in themes keep the older
 * readability-only outline. Thin copies of the glyph are drawn underneath at a 1dp step
 * in eight directions; the icon keeps its exact colour, shape and size.
 */
@Composable
fun OutlinedThemeIcon(
    imageVector: ImageVector,
    contentDescription: String?,
    tint: Color,
    background: Color,
    modifier: Modifier = Modifier.size(24.dp),
    // 2.5.1.8: the writer-chosen outline colour (persisted in the theme); null = automatic.
    chosenOutline: Color? = null,
) {
    val palette = CangxiaPalettes.current
    val outline = resolveThemeOutlineColor(
        fill = tint, grounds = listOf(background),
        chosenOutline = chosenOutline ?: palette.outlineColor,
        enabled = palette.outlineEnabled,
        // Same rule as interface text: a custom theme's outline switch outlines every
        // interface icon too (editor top row included), not only unreadable ones.
        always = palette.key == UserTheme.KEY,
        autoCandidates = listOf(palette.accent, palette.accentDark),
    )
    Box(modifier) {
        if (outline != null) {
            val step = with(LocalDensity.current) { ICON_OUTLINE_STEP_DP.dp.roundToPx() }
            val diag = (step * 0.7071f).roundToInt()
            for ((dx, dy) in listOf(
                step to 0, -step to 0, 0 to step, 0 to -step,
                diag to diag, diag to -diag, -diag to diag, -diag to -diag,
            )) {
                Icon(
                    imageVector, contentDescription = null, tint = outline,
                    modifier = Modifier.fillMaxSize().offset { IntOffset(dx, dy) },
                )
            }
        }
        Icon(imageVector, contentDescription = contentDescription, tint = tint, modifier = Modifier.fillMaxSize())
    }
}
