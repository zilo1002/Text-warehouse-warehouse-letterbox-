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
 * 2.4.9.8: a Material icon that stays readable on its real background. When [tint] cannot be read on
 * [background] (contrast below [READABLE_CONTRAST_MIN]), thin copies of the same glyph are drawn
 * underneath at a 1dp step in the eight neighbouring directions, in the outline colour from
 * [iconOutlineColor] (black on light grounds, white on dark ones) — a fine line around the silhouette.
 * The icon itself keeps its exact colour, shape and size; the copies carry no semantics and no clicks.
 * When the contrast is already enough, this draws exactly one plain icon.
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
    val outline = if (CangxiaPalettes.current.outlineEnabled) iconOutlineColor(tint, background, chosenOutline) else null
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
