package com.zilo1002.cangxia.ui.editor.features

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
    val label: String,
    val description: String,
)

val FoldOptions: List<FoldOption> = listOf(
    FoldOption("none", "不折叠", "一张平整的信纸"),
    FoldOption("bi", "二折叠", "中间对折一次"),
    FoldOption("tri", "三折叠", "一张纸分成三栏"),
)

data class FoldPaperSizeOption(val key: String, val label: String, val dimensions: String)

/** Standard portrait sheet sizes; existing notes default to A4. */
val FoldPaperSizes = listOf(
    FoldPaperSizeOption("a4", "A4", "210 × 297 mm"),
    FoldPaperSizeOption("a5", "A5", "148 × 210 mm"),
    FoldPaperSizeOption("letter", "Letter", "216 × 279 mm"),
)

fun foldPaperHeightDp(size: String): Dp = when (size) {
    "a5" -> 254.dp
    "letter" -> 338.dp
    else -> 360.dp
}

fun foldPaperWidthFraction(size: String): Float = when (size) {
    "a5" -> 0.522f
    "letter" -> 0.761f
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
    selectedPaperSize: String,
    onSelected: (String) -> Unit,
    onPaperSizeSelected: (String) -> Unit,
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
        if (selected != "none") {
            Spacer(modifier = Modifier.height(10.dp))
            Text("折叠信纸尺寸", fontSize = 13.sp, color = CangxiaMuted)
            Spacer(modifier = Modifier.height(6.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                FoldPaperSizes.forEach { size ->
                    val chosen = size.key == selectedPaperSize
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(10.dp))
                            .background(if (chosen) CangxiaPaper else Color.Transparent)
                            .border(1.dp, if (chosen) CangxiaAccentDark else CangxiaBorder, RoundedCornerShape(10.dp))
                            .clickable { onPaperSizeSelected(size.key) }
                            .padding(horizontal = 8.dp, vertical = 8.dp),
                    ) {
                        Text(size.label, fontSize = 14.sp, color = CangxiaInk)
                        Text(size.dimensions, fontSize = 10.sp, color = CangxiaMuted)
                    }
                }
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
