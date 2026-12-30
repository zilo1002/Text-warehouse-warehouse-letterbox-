package com.zilo1002.cangxia.ui.editor.features
import com.zilo1002.cangxia.ui.theme.ThemeText
import androidx.compose.material3.MaterialTheme

import com.zilo1002.cangxia.util.tr

import com.zilo1002.cangxia.R

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.zilo1002.cangxia.ui.theme.CangxiaAccentDark
import com.zilo1002.cangxia.ui.theme.CangxiaBorder
import com.zilo1002.cangxia.ui.theme.CangxiaInk
import com.zilo1002.cangxia.ui.theme.CangxiaMuted
import com.zilo1002.cangxia.ui.theme.CangxiaPaper

/** One fold option: its key, label and description. */
data class FoldOption(
    val key: String,
    @androidx.annotation.StringRes val labelRes: Int,
    @androidx.annotation.StringRes val descriptionRes: Int,
) {
    val label: String get() = tr(labelRes)
    val description: String get() = tr(descriptionRes)
}

val FoldOptions: List<FoldOption> = listOf(
    FoldOption("none", R.string.fold_none, R.string.fold_none_desc),
    FoldOption("bi", R.string.fold_bi, R.string.fold_bi_desc),
    FoldOption("tri", R.string.fold_tri, R.string.fold_tri_desc),
)

data class FoldPaperSizeOption(val key: String, private val fixedLabel: String, private val fixedDimensions: String) {
    /** Paper names like A4 stay as they are; 方形 / 长页 follow the UI language. */
    val label: String get() = when (key) {
        "square" -> tr(R.string.paper_square)
        "long" -> tr(R.string.paper_long)
        ORIGINAL_PAPER_SIZE -> tr(R.string.paper_size_original)
        else -> fixedLabel
    }
    val dimensions: String get() = when (key) {
        "square" -> tr(R.string.paper_square_desc)
        "long" -> tr(R.string.paper_long_desc)
        ORIGINAL_PAPER_SIZE -> tr(R.string.paper_size_original_desc)
        else -> fixedDimensions
    }
}

/** Standard portrait sheet sizes; new letters default to 原版输出 ([DEFAULT_PAPER_SIZE]), existing notes keep their own size. */
val FoldPaperSizes = listOf(
    FoldPaperSizeOption("a3", "A3", "297 × 420 mm"),
    FoldPaperSizeOption("a4", "A4", "210 × 297 mm"),
    FoldPaperSizeOption("a5", "A5", "148 × 210 mm"),
    FoldPaperSizeOption("letter", "Letter", "216 × 279 mm"),
    FoldPaperSizeOption("legal", "Legal", "216 × 356 mm"),
    FoldPaperSizeOption("square", "", ""),
    FoldPaperSizeOption("long", "", ""),
    // 2.2.6 原版输出: the PDF exactly as the editor shows it (editor width, one continuous page, no reflow).
    FoldPaperSizeOption(ORIGINAL_PAPER_SIZE, "", ""),
)

/** 2.2.6: the 原版输出 paper size key (kept in Note.foldPaperSize like the others; older versions read it as A4). */
const val ORIGINAL_PAPER_SIZE = "original"

/** Default paper for a new letter: 原版输出. Existing notes keep their own foldPaperSize. */
const val DEFAULT_PAPER_SIZE = ORIGINAL_PAPER_SIZE

/** 2.2.6: height ÷ width of each paper size (the picker draws the page at these proportions). */
fun paperSizeRatio(size: String): Float = when (size) {
    "a3", "a4", "a5" -> 297f / 210f
    "letter" -> 279f / 216f
    "legal" -> 356f / 216f
    "square" -> 1f
    "long" -> 2f
    ORIGINAL_PAPER_SIZE -> 1.9f
    else -> 297f / 210f
}

fun foldPaperHeightDp(size: String): Dp = when (size) {
    "a3" -> 440.dp
    "a5" -> 300.dp
    "legal" -> 410.dp
    "square" -> 340.dp
    "long" -> 480.dp
    else -> 360.dp
}

fun foldPaperWidthFraction(size: String): Float = when (size) {
    "a3" -> 0.92f
    "a5" -> 0.62f
    "letter", "legal" -> 0.78f
    "square" -> 0.78f
    ORIGINAL_PAPER_SIZE -> 1f
    else -> 0.74f
}

/** How many panels a fold makes: "none" -> 1, "bi" -> 2, "tri" -> 3. */
fun foldPanels(fold: String): Int = when (fold) {
    "bi" -> 2
    "tri" -> 3
    else -> 1
}

@Composable
fun FoldPanel(
    selected: String,
    onSelected: (String) -> Unit,
) {
    Column(modifier = Modifier.fillMaxWidth()) {
        Row(modifier = Modifier.fillMaxWidth()) {
            for (option in FoldOptions) {
                val isSelected = selected == option.key
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(12.dp))
                        .background(if (isSelected) CangxiaPaper else Color.Transparent)
                        .border(
                            width = if (isSelected) 2.dp else 1.dp,
                            color = if (isSelected) CangxiaAccentDark else CangxiaBorder,
                            shape = RoundedCornerShape(12.dp),
                        )
                        .clickable { onSelected(option.key) }
                        .padding(horizontal = 8.dp, vertical = 12.dp),
                ) {
                    ThemeText(text = option.label, fontSize = 15.sp, color = CangxiaInk, backgroundForOutline = if (isSelected) CangxiaPaper else MaterialTheme.colorScheme.surface)
                    Spacer(modifier = Modifier.height(4.dp))
                    ThemeText(text = option.description, fontSize = 12.sp, color = CangxiaMuted, backgroundForOutline = if (isSelected) CangxiaPaper else MaterialTheme.colorScheme.surface)
                }
                if (option != FoldOptions.last()) Spacer(modifier = Modifier.width(8.dp))
            }
        }
        // 1.6.6: the fold is only visible where a folded letter is shown.
        Spacer(modifier = Modifier.height(10.dp))
        ThemeText(text = tr(R.string.fold_only_stack_hint), fontSize = 12.sp, color = CangxiaMuted, backgroundForOutline = MaterialTheme.colorScheme.surface)

    }
}

/*
 * 1.6.6 paper creases (replaces the dashed FoldDivider line).
 *
 * A fold is drawn as a real crease, never as a 1px line: around each fold a narrow band where the paper darkens
 * towards the crease from one side (the valley's shadow) and a thin highlight on the other side (the ridge catching
 * light), and every other panel is a touch darker, as if the panels tilt a few degrees against each other. A few faint
 * paper fibres cross the crease. Strengths depend on the paper's luminance so it reads on light and dark papers.
 * Only shown where the user sees a folded letter: 信封抽取 / 信封叠放 (the page and the letter opened from it).
 */

/** Crease positions as fractions of the paper height: bi → [1/2], tri → [1/3, 2/3], none → []. */
fun creaseFractions(panels: Int): List<Float> = (1 until panels.coerceAtLeast(1)).map { it.toFloat() / panels }

/** How strong a crease is drawn on a paper of [paperLuminance] (0 = black … 1 = white). */
data class CreaseStyle(
    /** Peak shadow alpha (black) right at the crease. */
    val shadow: Float,
    /** Peak highlight alpha (white) just past the crease. */
    val highlight: Float,
    /** Extra darkening of every other (tilted) panel. */
    val panelShade: Float,
    /** Alpha of the faint fibres. */
    val fibre: Float,
)

fun creaseStyle(paperLuminance: Float): CreaseStyle {
    val l = paperLuminance.coerceIn(0f, 1f)
    // Dark papers need a stronger shadow and a weaker highlight; light papers the other way round.
    return CreaseStyle(
        shadow = 0.10f + (1f - l) * 0.22f,
        highlight = 0.10f + l * 0.30f,
        panelShade = 0.018f + (1f - l) * 0.05f,
        fibre = 0.05f + (1f - l) * 0.05f,
    )
}

/** Shadow band above the crease and highlight band below it, as dp. */
internal const val CREASE_SHADOW_DP = 14f
internal const val CREASE_HIGHLIGHT_DP = 5f

/** Draw-only crease overlay (it never changes the paper's size). [panels] 2 or 3; 1 draws nothing. */
fun Modifier.paperCreases(panels: Int, paper: Color): Modifier {
    if (panels <= 1) return this
    val style = creaseStyle(paper.luminance())
    val fractions = creaseFractions(panels)
    // 1.8.1: shading, gradients and fibres are built once per size (fibres from a fixed seed per crease, so they
    // never flicker) and the paper is kept in its own layer.
    return graphicsLayer { }.drawWithCache {
        val shadowPx = CREASE_SHADOW_DP.dp.toPx()
        val highlightPx = CREASE_HIGHLIGHT_DP.dp.toPx()
        // Tilted panels: every second panel a little darker.
        val edges = listOf(0f) + fractions.map { it * size.height } + listOf(size.height)
        val panelShade = Color.Black.copy(alpha = style.panelShade)
        val fibre = Color.Black.copy(alpha = style.fibre)
        val creaseYs = fractions.map { it * size.height }
        val shadowBrushes = creaseYs.map { y ->
            // Valley shadow: transparent → darkest at the crease.
            Brush.verticalGradient(
                0f to Color.Transparent, 0.65f to Color.Black.copy(alpha = style.shadow * 0.35f), 1f to Color.Black.copy(alpha = style.shadow),
                startY = y - shadowPx, endY = y,
            )
        }
        val highlightBrushes = creaseYs.map { y ->
            // Ridge highlight just past the crease, fading out quickly.
            Brush.verticalGradient(
                0f to Color.White.copy(alpha = style.highlight), 1f to Color.Transparent,
                startY = y, endY = y + highlightPx,
            )
        }
        // Faint paper fibres across the crease (fixed pattern per crease, so it never flickers).
        val fibreStarts = ArrayList<Offset>()
        val fibreEnds = ArrayList<Offset>()
        fractions.forEachIndexed { index, f ->
            val y = creaseYs[index]
            val random = java.util.Random((f * 1000).toLong())
            repeat((size.width / 18f).toInt().coerceIn(6, 60)) {
                val x = random.nextFloat() * size.width
                val len = 2f + random.nextFloat() * 5f
                fibreStarts += Offset(x, y - len)
                fibreEnds += Offset(x + random.nextFloat() * 2f - 1f, y + len * 0.6f)
            }
        }
        val fibresPerCrease = if (fractions.isEmpty()) 0 else fibreStarts.size / fractions.size
        onDrawWithContent {
            drawContent()
            for (i in 1 until edges.size - 1 step 2) {
                drawRect(panelShade, topLeft = Offset(0f, edges[i]), size = Size(size.width, edges[i + 1] - edges[i]))
            }
            for (index in creaseYs.indices) {
                val y = creaseYs[index]
                drawRect(shadowBrushes[index], topLeft = Offset(0f, y - shadowPx), size = Size(size.width, shadowPx))
                drawRect(highlightBrushes[index], topLeft = Offset(0f, y), size = Size(size.width, highlightPx))
                for (k in index * fibresPerCrease until (index + 1) * fibresPerCrease) {
                    drawLine(fibre, fibreStarts[k], fibreEnds[k], strokeWidth = 0.6f)
                }
            }
        }
    }
}
