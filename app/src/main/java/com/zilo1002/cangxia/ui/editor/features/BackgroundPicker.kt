package com.zilo1002.cangxia.ui.editor.features

import com.zilo1002.cangxia.util.tr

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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.graphics.graphicsLayer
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
    @androidx.annotation.StringRes val labelRes: Int,
    val category: String,
    val background: Color,
) {
    val label: String get() = tr(labelRes)
}

/** Dark backgrounds, whose text must be light (paper #FBFAF6). */
private val DarkBackgroundKeys = setOf("dark", "green", "navy", "blackgold", "code", "blueprint", "starry")

/** All background options. Categories: "simple" / "classic" / "cute". */
val BackgroundOptions: List<BackgroundOption> = listOf(
    BackgroundOption("paper", R.string.bg_paper, "simple", Color(0xFFFBFAF6)),
    BackgroundOption("cream", R.string.bg_cream, "simple", Color(0xFFF7ECD4)),
    BackgroundOption("sage", R.string.bg_sage, "simple", Color(0xFFE4EBE0)),
    BackgroundOption("sky", R.string.bg_sky, "simple", Color(0xFFE4EDF2)),
    BackgroundOption("rose", R.string.bg_rose, "simple", Color(0xFFF6E8E8)),
    BackgroundOption("plantBorder", R.string.bg_plant_border, "simple", Color(0xFFF4F7EE)),
    BackgroundOption("dark", R.string.bg_dark, "classic", Color(0xFF26251E)),
    BackgroundOption("green", R.string.bg_green, "classic", Color(0xFF2E4038)),
    BackgroundOption("navy", R.string.bg_navy, "classic", Color(0xFF26324A)),
    BackgroundOption("blackgold", R.string.bg_blackgold, "classic", Color(0xFF191714)),
    BackgroundOption("silver", R.string.bg_silver, "classic", Color(0xFFE2E4E6)),
    BackgroundOption("vintagePaper", R.string.bg_vintage_paper, "classic", Color(0xFFE9D9B8)),
    BackgroundOption("code", R.string.bg_code, "classic", Color(0xFF14231D)),
    BackgroundOption("pink", R.string.bg_pink, "cute", Color(0xFFFBEFF3)),
    BackgroundOption("mint", R.string.bg_mint, "cute", Color(0xFFEAF6EF)),
    BackgroundOption("lavender", R.string.bg_lavender, "cute", Color(0xFFF0EAF7)),
    BackgroundOption("lemon", R.string.bg_lemon, "cute", Color(0xFFFBF6DF)),
    BackgroundOption("lined", R.string.bg_lined, "simple", Color(0xFFFFFEFA)),
    BackgroundOption("gridPaper", R.string.bg_grid_paper, "simple", Color(0xFFF7FAFC)),
    BackgroundOption("dottedPaper", R.string.bg_dotted_paper, "simple", Color(0xFFFFFEFA)),
    BackgroundOption("kraft", R.string.bg_kraft, "classic", Color(0xFFE6D0AD)),
    BackgroundOption("watercolor", R.string.bg_watercolor, "classic", Color(0xFFF4EDE3)),
    BackgroundOption("marble", R.string.bg_marble, "classic", Color(0xFFF0F0EC)),
    BackgroundOption("blueprint", R.string.bg_blueprint, "classic", Color(0xFF243B59)),
    BackgroundOption("starry", R.string.bg_starry, "classic", Color(0xFF26304A)),
    BackgroundOption("floralPaper", R.string.bg_floral_paper, "cute", Color(0xFFF8F1EA)),
)

/**
 * Returns (pageBackground, textColor) for a background [key].
 * Dark keys return light paper text; light keys return ink text.
 * Unknown keys fall back to paper + ink.
 */
fun backgroundColors(key: String): Pair<Color, Color> {
    val custom = key.removePrefix("custom:").takeIf { key.startsWith("custom:") }
    val customColor = custom?.let { raw -> runCatching {
        val hex = raw.removePrefix("#")
        require(hex.length == 6)
        Color(0xFF000000L or hex.toLong(16))
    }.getOrNull() }
    val option = BackgroundOptions.firstOrNull { it.key == key }
    val background = customColor ?: option?.background ?: Color(0xFFFBFAF6)
    val text = when {
        customColor != null -> {
            val luminance = .2126f * customColor.red + .7152f * customColor.green + .0722f * customColor.blue
            if (luminance < .45f) Color(0xFFFFFCF5) else Color(0xFF1F1E1D)
        }
        key == "code" -> Color(0xFFB5E6C8)
        key == "blackgold" -> Color(0xFFE3C980)
        key in DarkBackgroundKeys -> Color(0xFFFBFAF6)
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
    selectedPaperSize: String = "a4",
    onSelected: (key: String) -> Unit,
    onPaperSizeSelected: (String) -> Unit = {},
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

    HalfScreenSheet(onDismissRequest = onDismiss, scroll = false) {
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
            Text(tr(R.string.paper_size_hint), fontSize = 13.sp, color = CangxiaMuted, modifier = Modifier.padding(horizontal = 20.dp))
            Row(
                modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()).padding(horizontal = 16.dp, vertical = 6.dp),
                horizontalArrangement = androidx.compose.foundation.layout.Arrangement.spacedBy(8.dp),
            ) {
                FoldPaperSizes.forEach { size ->
                    val selected = selectedPaperSize == size.key
                    Text(
                        text = size.label,
                        color = if (selected) Color.White else CangxiaInk,
                        modifier = Modifier.clip(RoundedCornerShape(16.dp))
                            .background(if (selected) CangxiaAccentDark else Color.Transparent)
                            .border(1.dp, if (selected) CangxiaAccentDark else CangxiaBorder, RoundedCornerShape(16.dp))
                            .clickable { onPaperSizeSelected(size.key) }
                            .padding(horizontal = 12.dp, vertical = 7.dp),
                    )
                }
            }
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
            PaperPatternDecoration(option.key, Modifier.matchParentSize())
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

/** Low-contrast printable-style texture for paper and envelope previews. */
@Composable
fun PaperPatternDecoration(key: String, modifier: Modifier = Modifier) {
    if (key !in PaperPatternKeys) return
    // 1.8.1: the pattern is worked out once per size and kept in its own layer, so typing or scrolling the
    // letter above it does not redraw every line and dot.
    Spacer(
        modifier = modifier.graphicsLayer { }.drawWithCache {
            val tone = when (key) {
                "blueprint", "starry" -> Color.White.copy(alpha = 0.16f)
                "kraft" -> Color(0xFF805B37).copy(alpha = 0.16f)
                else -> Color(0xFF65766D).copy(alpha = 0.13f)
            }
            val step = 22.dp.toPx()
            // Lines as (start, end, stroke width) and dots as centres, in drawing order.
            val lineStarts = ArrayList<Offset>()
            val lineEnds = ArrayList<Offset>()
            val lineWidths = ArrayList<Float>()
            fun line(start: Offset, end: Offset, width: Float) { lineStarts += start; lineEnds += end; lineWidths += width }
            val dots = ArrayList<Offset>()
            val dotRadius = when (key) { "starry" -> 1.5.dp.toPx(); "floralPaper" -> 2.dp.toPx(); else -> 1.dp.toPx() }
            val stems = ArrayList<Pair<Offset, Offset>>()
            when (key) {
                "lined" -> {
                    var y = step
                    while (y < size.height) { line(Offset(0f, y), Offset(size.width, y), 0.8.dp.toPx()); y += step }
                }
                "gridPaper", "blueprint" -> {
                    var x = 0f
                    while (x < size.width) { line(Offset(x, 0f), Offset(x, size.height), 0.7.dp.toPx()); x += step }
                    var y = 0f
                    while (y < size.height) { line(Offset(0f, y), Offset(size.width, y), 0.7.dp.toPx()); y += step }
                }
                "dottedPaper", "starry", "floralPaper", "watercolor", "marble" -> {
                    var y = step / 2
                    while (y < size.height) {
                        var x = step / 2
                        while (x < size.width) {
                            dots += Offset(x, y)
                            if (key == "floralPaper") stems += Offset(x, y) to Offset(x + 4.dp.toPx(), y - 4.dp.toPx())
                            x += step
                        }
                        y += step
                    }
                }
                "kraft" -> {
                    var y = 0f
                    while (y < size.height) { line(Offset(0f, y), Offset(size.width, y), 0.5.dp.toPx()); y += step * 1.5f }
                }
            }
            val stemWidth = 1.dp.toPx()
            onDrawBehind {
                for (i in lineStarts.indices) drawLine(tone, lineStarts[i], lineEnds[i], lineWidths[i])
                if (stems.isEmpty()) {
                    for (dot in dots) drawCircle(tone, dotRadius, dot)
                } else {
                    for (i in dots.indices) {
                        drawCircle(tone, dotRadius, dots[i])
                        drawLine(tone, stems[i].first, stems[i].second, stemWidth)
                    }
                }
            }
        },
    )
}

private val PaperPatternKeys = setOf("lined", "gridPaper", "dottedPaper", "kraft", "watercolor", "marble", "blueprint", "starry", "floralPaper")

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
