package com.zilo1002.cangxia.ui.editor.features

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.zilo1002.cangxia.R
import com.zilo1002.cangxia.ui.theme.CangxiaAccentDark
import com.zilo1002.cangxia.ui.theme.CangxiaBorder
import com.zilo1002.cangxia.ui.theme.CangxiaInk
import com.zilo1002.cangxia.ui.theme.CangxiaMuted

/** One background option: its key, display name, tab category and page colour. */
data class BackgroundOption(
    val key: String,
    val label: String,
    val category: String,
    val background: Color,
)

/** Dark backgrounds, whose text must be light (paper #FBFAF6). */
private val DarkBackgroundKeys = setOf("dark", "green", "navy", "blackgold", "code")

/** All background options. Categories: "simple" / "classic" / "cute". */
val BackgroundOptions: List<BackgroundOption> = listOf(
    BackgroundOption("paper", "纸白", "simple", Color(0xFFFBFAF6)),
    BackgroundOption("cream", "奶油", "simple", Color(0xFFF7ECD4)),
    BackgroundOption("sage", "鼠尾草绿", "simple", Color(0xFFE4EBE0)),
    BackgroundOption("sky", "天空蓝", "simple", Color(0xFFE4EDF2)),
    BackgroundOption("rose", "玫瑰粉", "simple", Color(0xFFF6E8E8)),
    BackgroundOption("plantBorder", "植物边饰", "simple", Color(0xFFF4F7EE)),
    BackgroundOption("dark", "墨色", "classic", Color(0xFF26251E)),
    BackgroundOption("green", "深绿", "classic", Color(0xFF2E4038)),
    BackgroundOption("navy", "藏青", "classic", Color(0xFF26324A)),
    BackgroundOption("blackgold", "黑金信纸", "classic", Color(0xFF191714)),
    BackgroundOption("silver", "银色信纸", "classic", Color(0xFFE2E4E6)),
    BackgroundOption("vintagePaper", "复古纸感", "classic", Color(0xFFE9D9B8)),
    BackgroundOption("code", "代码风格", "classic", Color(0xFF14231D)),
    BackgroundOption("pink", "粉红", "cute", Color(0xFFFBEFF3)),
    BackgroundOption("mint", "薄荷", "cute", Color(0xFFEAF6EF)),
    BackgroundOption("lavender", "薰衣草", "cute", Color(0xFFF0EAF7)),
    BackgroundOption("lemon", "柠檬黄", "cute", Color(0xFFFBF6DF)),
)

/**
 * Returns (pageBackground, textColor) for a background [key].
 * Dark keys return light paper text; light keys return ink text.
 * Unknown keys fall back to paper + ink.
 */
fun backgroundColors(key: String): Pair<Color, Color> {
    val option = BackgroundOptions.firstOrNull { it.key == key }
    val background = option?.background ?: Color(0xFFFBFAF6)
    val text = when (key) {
        "code" -> Color(0xFFB5E6C8)
        "blackgold" -> Color(0xFFE3C980)
        in DarkBackgroundKeys -> Color(0xFFFBFAF6)
        else -> Color(0xFF1F1E1D)
    }
    return background to text
}

/**
 * Bottom sheet for picking the letter-paper background.
 * Tabs: 全部 / 简单的 / 经典的 / 可爱的. Tapping an option calls
 * [onSelected] with its key; the caller applies [backgroundColors].
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun BackgroundPickerSheet(
    selectedKey: String,
    onSelected: (key: String) -> Unit,
    onDismiss: () -> Unit,
) {
    var tab by remember { mutableIntStateOf(0) }
    val tabs = listOf(
        R.string.m2_bg_all to null as String?,
        R.string.m2_bg_simple to "simple",
        R.string.m2_bg_classic to "classic",
        R.string.m2_bg_cute to "cute",
    )
    val shown = BackgroundOptions.filter { (_, _, category, _) ->
        tabs[tab].second == null || category == tabs[tab].second
    }

    ModalBottomSheet(onDismissRequest = onDismiss) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(bottom = 32.dp),
        ) {
            Text(
                text = stringResource(R.string.m2_bg_title),
                fontSize = 18.sp,
                color = CangxiaInk,
                modifier = Modifier.padding(horizontal = 20.dp),
            )
            Spacer(modifier = Modifier.height(12.dp))
            TabRow(selectedTabIndex = tab) {
                tabs.forEachIndexed { index, (labelRes, _) ->
                    Tab(
                        selected = tab == index,
                        onClick = { tab = index },
                        text = {
                            Text(
                                text = stringResource(labelRes),
                                color = if (tab == index) CangxiaAccentDark else CangxiaMuted,
                            )
                        },
                    )
                }
            }
            Spacer(modifier = Modifier.height(8.dp))
            LazyColumn(modifier = Modifier.fillMaxWidth()) {
                items(shown, key = { it.key }) { option ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { onSelected(option.key) }
                            .padding(horizontal = 20.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Box(
                            modifier = Modifier
                                .size(44.dp)
                                .clip(RoundedCornerShape(8.dp))
                                .background(option.background)
                                .border(1.dp, CangxiaBorder, RoundedCornerShape(8.dp)),
                        ) {
                            if (option.key == "plantBorder") PlantBorderDecoration(Modifier.matchParentSize())
                        }
                        Spacer(modifier = Modifier.width(12.dp))
                        Text(
                            text = option.label,
                            fontSize = 16.sp,
                            color = CangxiaInk,
                            modifier = Modifier.weight(1f),
                        )
                        if (selectedKey == option.key) {
                            Icon(
                                Icons.Default.Check,
                                contentDescription = null,
                                tint = CangxiaAccentDark,
                            )
                        }
                    }
                }
            }
        }
    }
}

/** Decorative botanical border for the dedicated plant-paper template. */
@Composable
fun PlantBorderDecoration(modifier: Modifier = Modifier) {
    Canvas(modifier = modifier) {
        val tone = Color(0xFF82966F).copy(alpha = 0.78f)
        val light = Color(0xFFADC09A).copy(alpha = 0.72f)
        val inset = 14.dp.toPx()
        val top = inset
        val bottom = size.height - inset
        val left = inset
        val right = size.width - inset
        // Fine stems around the edge leave a wide, clear writing area.
        drawLine(tone, Offset(left, top), Offset(left, bottom), 1.2.dp.toPx())
        drawLine(tone, Offset(right, top), Offset(right, bottom), 1.2.dp.toPx())
        drawLine(tone, Offset(left, top), Offset(right, top), 1.2.dp.toPx())
        drawLine(tone, Offset(left, bottom), Offset(right, bottom), 1.2.dp.toPx())
        val step = 36.dp.toPx()
        var y = top + step * 0.65f
        while (y < bottom - step * 0.35f) {
            rotate(-35f, pivot = Offset(left, y)) {
                drawOval(light, Offset(left - 1.dp.toPx(), y - 8.dp.toPx()), Size(15.dp.toPx(), 7.dp.toPx()))
            }
            rotate(35f, pivot = Offset(right, y + step * 0.45f)) {
                drawOval(light, Offset(right - 14.dp.toPx(), y + step * 0.45f - 3.dp.toPx()), Size(15.dp.toPx(), 7.dp.toPx()))
            }
            y += step
        }
        var x = left + step * 0.65f
        while (x < right - step * 0.35f) {
            rotate(25f, pivot = Offset(x, top)) {
                drawOval(light, Offset(x - 3.dp.toPx(), top - 1.dp.toPx()), Size(7.dp.toPx(), 15.dp.toPx()))
            }
            rotate(-25f, pivot = Offset(x + step * 0.45f, bottom)) {
                drawOval(light, Offset(x + step * 0.45f - 3.dp.toPx(), bottom - 14.dp.toPx()), Size(7.dp.toPx(), 15.dp.toPx()))
            }
            x += step
        }
    }
}
