package com.zilo1002.cangxia.ui.paper

import androidx.compose.foundation.layout.Spacer
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.layout.layout
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.text.style.LineHeightStyle
import com.zilo1002.cangxia.data.PaperWriting
import com.zilo1002.cangxia.data.RuleStyle
import kotlin.math.roundToInt

/**
 * 2.2.6 版面适配纸 in Compose (editor and reader): the paper's lines / grid drawn from the text's real layout, so they
 * line up whatever the paragraph does (its own 行间距, a wrapped line, an empty line), and every block — text,
 * picture, divider — takes whole rows, so the text after a picture lands back on the grid.
 *
 * [lineHPx] is a whole number of pixels (see [linePx]): every row, block and snap is then exact, with no drift down a
 * long letter. [textLeftPx] is where the text starts inside a block (the cells start there).
 */
data class PaperRulingSpec(
    val key: String,
    val lineHPx: Float,
    val textPx: Float,
    val style: RuleStyle,
    val textLeftPx: Float,
) {
    companion object {
        /** The ruled papers' line height in whole pixels, for text of [fontPx] at [lineEm]. */
        fun linePx(fontPx: Float, lineEm: Float): Float = (fontPx * lineEm).roundToInt().coerceAtLeast(2).toFloat()

        /**
         * Text on ruled paper: each line exactly one row tall and the glyphs centred in it (no trimming of the first
         * and last line), so line N's top is N rows down.
         */
        val LINE_STYLE = LineHeightStyle(alignment = LineHeightStyle.Alignment.Center, trim = LineHeightStyle.Trim.None)
    }
}

/**
 * Draws [spec]'s rules under each laid-out line of [layout] (whose first line starts [topPx] down this block), then
 * whole rows down to the block's bottom (counted up from the bottom, which is on the grid).
 */
fun DrawScope.drawTextRuling(spec: PaperRulingSpec, layout: TextLayoutResult?, topPx: Float = 0f) {
    val lh = spec.lineHPx
    if (lh <= 1f) return
    drawIntoCanvas { c ->
        val canvas = c.nativeCanvas
        var lastBottom = topPx
        if (layout != null) {
            for (i in 0 until layout.lineCount) {
                val top = topPx + layout.getLineTop(i)
                val bottom = topPx + layout.getLineBottom(i)
                if (bottom - top < 1f) continue
                PaperArt.drawRuleRow(canvas, spec.key, 0f, top, size.width, bottom - top, spec.textPx, density, spec.textLeftPx, spec.style)
                lastBottom = bottom
            }
        }
        val rest = size.height - lastBottom
        val rows = (rest / lh + .01f).toInt()
        if (rows > 0) {
            val start = size.height - rows * lh
            PaperArt.drawRuling(canvas, spec.key, 0f, start, size.width, rows * lh, lh, spec.textPx, density, spec.textLeftPx, spec.style)
        }
    }
}

/** A picture / divider / any block on 版面适配纸: whole rows behind it (rules continue around a photo), rounded up. */
fun Modifier.paperRowsBlock(spec: PaperRulingSpec?): Modifier {
    if (spec == null) return this
    return this
        .drawBehind {
            drawIntoCanvas { c ->
                PaperArt.drawRuling(c.nativeCanvas, spec.key, 0f, 0f, size.width, size.height, spec.lineHPx, spec.textPx, density, spec.textLeftPx, spec.style)
            }
        }
        .snapToPaperRows(spec.lineHPx)
}

/** The block's height rounded up to whole rows of [lineHPx] (its content stays at the top). */
fun Modifier.snapToPaperRows(lineHPx: Float): Modifier {
    if (lineHPx <= 1f) return this
    return layout { measurable, constraints ->
        val placeable = measurable.measure(constraints.copy(minHeight = 0))
        val snapped = PaperWriting.snapToRows(placeable.height.toFloat(), lineHPx).roundToInt()
        val h = snapped.coerceAtLeast(constraints.minHeight).let { if (constraints.hasBoundedHeight) it.coerceAtMost(constraints.maxHeight) else it }
        layout(placeable.width, h) { placeable.place(0, 0) }
    }
}

/** The page's rows below [fromPx] (where the last block ends, on the grid) down to its foot. */
@Composable
fun PaperRowsBelow(spec: PaperRulingSpec, fromPx: Float, modifier: Modifier = Modifier) {
    Spacer(
        modifier.drawBehind {
            val from = fromPx.coerceAtLeast(0f)
            val rows = ((size.height - from) / spec.lineHPx + .01f).toInt()
            if (rows > 0) drawIntoCanvas { c ->
                PaperArt.drawRuling(c.nativeCanvas, spec.key, 0f, from, size.width, rows * spec.lineHPx, spec.lineHPx, spec.textPx, density, spec.textLeftPx, spec.style)
            }
        },
    )
}
