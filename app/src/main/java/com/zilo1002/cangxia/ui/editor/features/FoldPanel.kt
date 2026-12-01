package com.zilo1002.cangxia.ui.editor.features

import com.zilo1002.cangxia.util.tr

import com.zilo1002.cangxia.R

import androidx.compose.foundation.Canvas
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
import androidx.compose.ui.graphics.PathEffect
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
        else -> fixedLabel
    }
    val dimensions: String get() = when (key) {
        "square" -> tr(R.string.paper_square_desc)
        "long" -> tr(R.string.paper_long_desc)
        else -> fixedDimensions
    }
}

/** Standard portrait sheet sizes; existing notes default to A4. */
val FoldPaperSizes = listOf(
    FoldPaperSizeOption("a3", "A3", "297 × 420 mm"),
    FoldPaperSizeOption("a4", "A4", "210 × 297 mm"),
    FoldPaperSizeOption("a5", "A5", "148 × 210 mm"),
    FoldPaperSizeOption("letter", "Letter", "216 × 279 mm"),
    FoldPaperSizeOption("legal", "Legal", "216 × 356 mm"),
    FoldPaperSizeOption("square", "", ""),
    FoldPaperSizeOption("long", "", ""),
)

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
                    Text(text = option.label, fontSize = 15.sp, color = CangxiaInk)
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(text = option.description, fontSize = 12.sp, color = CangxiaMuted)
                }
                if (option != FoldOptions.last()) Spacer(modifier = Modifier.width(8.dp))
            }
        }

    }
}

/** A small dashed line marking where the paper folds. */
@Composable
fun FoldDivider() {
    Canvas(
        modifier = Modifier
            .fillMaxWidth()
            .height(2.dp),
    ) {
        drawLine(
            color = CangxiaMuted,
            start = Offset(0f, size.height / 2f),
            end = Offset(size.width, size.height / 2f),
            strokeWidth = 2.dp.toPx(),
            pathEffect = PathEffect.dashPathEffect(floatArrayOf(12f, 8f), 0f),
        )
    }
}
