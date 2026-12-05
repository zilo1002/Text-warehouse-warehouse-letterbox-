package com.zilo1002.cangxia.ui.editor.features

import com.zilo1002.cangxia.util.tr

import android.graphics.Color as AndroidColor
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.OutlinedTextField
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.graphics.Brush
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.FormatAlignCenter
import androidx.compose.material.icons.filled.FormatAlignLeft
import androidx.compose.material.icons.filled.FormatAlignRight
import androidx.compose.material.icons.filled.FormatIndentIncrease
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Slider
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.zilo1002.cangxia.R
import com.zilo1002.cangxia.ui.theme.CangxiaAccentDark
import com.zilo1002.cangxia.ui.theme.CangxiaBorder
import com.zilo1002.cangxia.ui.theme.CangxiaInk
import com.zilo1002.cangxia.ui.theme.CangxiaMuted
import com.zilo1002.cangxia.ui.theme.CangxiaPaper

/**
 * Colour swatches: the hex string handed back through [onColor], and its colour.
 * 1.7.3: three rows of seven — deep inks (the original set), bright colours, and light colours for dark paper.
 */
val FontColors: List<Pair<String, Color>> = listOf(
    // 深色
    "#1F1E1D" to Color(0xFF1F1E1D),
    "#6B675E" to Color(0xFF6B675E),
    "#9C4A2E" to Color(0xFF9C4A2E),
    "#B3261E" to Color(0xFFB3261E),
    "#5F7A61" to Color(0xFF5F7A61),
    "#3E6B8A" to Color(0xFF3E6B8A),
    "#A8576B" to Color(0xFFA8576B),
    // 鲜艳
    "#E0752D" to Color(0xFFE0752D),
    "#D4A017" to Color(0xFFD4A017),
    "#2E8B57" to Color(0xFF2E8B57),
    "#00897B" to Color(0xFF00897B),
    "#1E88E5" to Color(0xFF1E88E5),
    "#7E57C2" to Color(0xFF7E57C2),
    "#E91E63" to Color(0xFFE91E63),
    // 浅色
    "#FFFFFF" to Color(0xFFFFFFFF),
    "#F3EDE2" to Color(0xFFF3EDE2),
    "#C9C5BC" to Color(0xFFC9C5BC),
    "#F2D58A" to Color(0xFFF2D58A),
    "#F4B9C8" to Color(0xFFF4B9C8),
    "#BFDDBF" to Color(0xFFBFDDBF),
    "#AFCFEA" to Color(0xFFAFCFEA),
)

/** Swatches per row in the font panel. */
internal const val FONT_COLOR_ROW = 7

/** 1.7.4: "#abc" / "AABBCC" / "#aabbcc" → "#AABBCC"; anything else is null (the custom colour's hex field). */
internal fun normalizeFontHex(input: String): String? {
    val raw = input.trim().removePrefix("#")
    val six = when {
        raw.length == 3 -> raw.map { "$it$it" }.joinToString("")
        raw.length == 6 -> raw
        else -> return null
    }
    return if (six.all { it.isDigit() || it.lowercaseChar() in 'a'..'f' }) "#" + six.uppercase() else null
}

/** True when [hex] is one of the preset swatches (so the custom swatch is not the selected one). */
internal fun isPresetFontColor(hex: String): Boolean = FontColors.any { it.first.equals(hex, ignoreCase = true) }

/**
 * Font panel: alignment (left / center / right), size slider (14–24sp),
 * colour swatches and a font list with a preview line in each font.
 * All state lives with the caller; every change reports through a callback.
 */
@Composable
fun FontPanel(
    currentFamily: String,
    currentSizeSp: Float,
    currentColorHex: String,
    currentAlign: String,
    /** 1.6.8: text is selected, so the alignment buttons change only the selected lines. */
    selectionOnly: Boolean = false,
    onFamily: (String) -> Unit,
    onSize: (Float) -> Unit,
    onColor: (String) -> Unit,
    onAlign: (String) -> Unit,
    /** 1.8.6 首行缩进: whether the button shows as on for the current cursor / selection. */
    indentActive: Boolean = false,
    onIndent: () -> Unit = {},
    /** 1.8.6 字体高亮 colour of the selection (RRGGBB) or null; null from [onHighlight] clears. */
    currentHighlight: String? = null,
    onHighlight: (String?) -> Unit = {},
    /** 1.8.6 段落背景 colour of the cursor's paragraph (RRGGBB) or null; null from [onParagraphColor] clears. */
    currentParagraphColor: String? = null,
    onParagraphColor: (String?) -> Unit = {},
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .verticalScroll(rememberScrollState())
            .background(CangxiaPaper)
            .padding(16.dp),
    ) {
        Text(
            text = stringResource(R.string.m2_font_title),
            fontSize = 18.sp,
            color = CangxiaInk,
        )
        Spacer(modifier = Modifier.height(16.dp))

        // Alignment.
        Text(text = stringResource(R.string.m2_font_align), fontSize = 14.sp, color = CangxiaMuted)
        Text(
            text = stringResource(if (selectionOnly) R.string.align_selected_lines_only else R.string.align_select_lines_hint),
            fontSize = 12.sp,
            color = if (selectionOnly) CangxiaAccentDark else CangxiaMuted,
        )
        Spacer(modifier = Modifier.height(8.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            for ((align, icon, description) in listOf(
                Triple("left", Icons.Default.FormatAlignLeft, tr(R.string.align_left)),
                Triple("center", Icons.Default.FormatAlignCenter, tr(R.string.align_center)),
                Triple("right", Icons.Default.FormatAlignRight, tr(R.string.align_right)),
            )) {
                IconButton(
                    onClick = { onAlign(align) },
                    modifier = Modifier
                        .clip(RoundedCornerShape(8.dp))
                        .background(
                            if (currentAlign == align) CangxiaAccentDark else Color.Transparent,
                        )
                        .border(1.dp, CangxiaBorder, RoundedCornerShape(8.dp)),
                ) {
                    Icon(
                        icon,
                        contentDescription = description,
                        tint = if (currentAlign == align) CangxiaPaper else CangxiaInk,
                    )
                }
            }
            // 1.8.6 首行缩进: no selection = every paragraph; a selection (even one character) = only those paragraphs.
            IconButton(
                onClick = onIndent,
                modifier = Modifier
                    .clip(RoundedCornerShape(8.dp))
                    .background(if (indentActive) CangxiaAccentDark else Color.Transparent)
                    .border(1.dp, CangxiaBorder, RoundedCornerShape(8.dp)),
            ) {
                Icon(
                    Icons.Default.FormatIndentIncrease,
                    contentDescription = tr(R.string.font_indent),
                    tint = if (indentActive) CangxiaPaper else CangxiaInk,
                )
            }
        }
        Spacer(modifier = Modifier.height(4.dp))
        Text(text = tr(R.string.font_indent_hint), fontSize = 12.sp, color = CangxiaMuted)

        Spacer(modifier = Modifier.height(16.dp))

        // Size slider, 14–24sp in 1sp steps.
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                text = stringResource(R.string.m2_font_size),
                fontSize = 14.sp,
                color = CangxiaMuted,
            )
            Slider(
                value = currentSizeSp,
                onValueChange = onSize,
                valueRange = 14f..24f,
                steps = 9,
                modifier = Modifier.weight(1f),
            )
            Text(
                text = "${currentSizeSp.toInt()}sp",
                fontSize = 14.sp,
                color = CangxiaInk,
            )
        }

        Spacer(modifier = Modifier.height(8.dp))

        // Colour swatches.
        Text(text = stringResource(R.string.m2_font_color), fontSize = 14.sp, color = CangxiaMuted)
        Spacer(modifier = Modifier.height(8.dp))
        for ((rowIndex, rowColors) in FontColors.chunked(FONT_COLOR_ROW).withIndex()) {
        if (rowIndex > 0) Spacer(modifier = Modifier.height(10.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            for ((hex, color) in rowColors) {
                Box(
                    modifier = Modifier
                        .size(36.dp)
                        .clip(CircleShape)
                        .background(color)
                        .border(
                            width = if (currentColorHex.equals(hex, ignoreCase = true)) 2.dp else 1.dp,
                            color = if (currentColorHex.equals(hex, ignoreCase = true)) {
                                CangxiaAccentDark
                            } else {
                                CangxiaBorder
                            },
                            shape = CircleShape,
                        )
                        .clickable { onColor(hex) },
                    contentAlignment = Alignment.Center,
                ) {
                    if (currentColorHex.equals(hex, ignoreCase = true)) {
                        Icon(
                            Icons.Default.Check,
                            contentDescription = hex,
                            tint = if (color.luminance() > 0.5f) Color(0xFF1F1E1D) else Color.White,
                            modifier = Modifier.size(18.dp),
                        )
                    }
                }
            }
        }
        }

        // 1.7.4: 自定义颜色 — any colour by hue / saturation / brightness or a hex code; applies live.
        Spacer(modifier = Modifier.height(10.dp))
        CustomFontColor(currentColorHex = currentColorHex, onColor = onColor)

        // 1.8.6 字体高亮: marks the selected characters; works together with 段落背景.
        Spacer(modifier = Modifier.height(16.dp))
        Text(text = tr(R.string.font_highlight), fontSize = 14.sp, color = CangxiaMuted)
        Text(
            text = tr(if (selectionOnly) R.string.font_highlight_selected else R.string.font_highlight_hint),
            fontSize = 12.sp,
            color = if (selectionOnly) CangxiaAccentDark else CangxiaMuted,
        )
        Spacer(modifier = Modifier.height(8.dp))
        SwatchRow(colors = HighlightColors, selected = currentHighlight, onPick = { onHighlight(it) }, onClear = { onHighlight(null) })

        // 1.8.6 段落背景: a full-width block behind each paragraph the selection (or the cursor) is in.
        Spacer(modifier = Modifier.height(16.dp))
        Text(text = tr(R.string.font_para_bg), fontSize = 14.sp, color = CangxiaMuted)
        Text(text = tr(R.string.font_para_bg_hint), fontSize = 12.sp, color = CangxiaMuted)
        Spacer(modifier = Modifier.height(8.dp))
        SwatchRow(colors = ParagraphColors, selected = currentParagraphColor, onPick = { onParagraphColor(it) }, onClear = { onParagraphColor(null) })

        Spacer(modifier = Modifier.height(16.dp))

        // Font picker: 中文 / English / 我的字体, each row previewed in its own font (loaded lazily).
        FontPicker(currentFamily = currentFamily, onFamily = onFamily)
    }
}

/** The custom-colour swatch (a colour wheel, or the chosen colour when it is not a preset) and its HSV editor. */
@Composable
private fun CustomFontColor(currentColorHex: String, onColor: (String) -> Unit) {
    var open by remember { mutableStateOf(false) }
    val custom = !isPresetFontColor(currentColorHex)
    val currentColor = remember(currentColorHex) {
        runCatching { Color(AndroidColor.parseColor(currentColorHex)) }.getOrDefault(Color(0xFF1F1E1D))
    }
    Row(verticalAlignment = Alignment.CenterVertically) {
        Box(
            modifier = Modifier
                .size(36.dp)
                .clip(CircleShape)
                .then(
                    if (custom) Modifier.background(currentColor)
                    else Modifier.background(
                        Brush.sweepGradient(
                            listOf(
                                Color(0xFFFF4D4D), Color(0xFFFFC94D), Color(0xFF7BE07B), Color(0xFF4DD2FF),
                                Color(0xFF6B6BFF), Color(0xFFE05CE0), Color(0xFFFF4D4D),
                            ),
                        ),
                    ),
                )
                .border(if (custom) 2.dp else 1.dp, if (custom) CangxiaAccentDark else CangxiaBorder, CircleShape)
                .clickable { open = !open },
            contentAlignment = Alignment.Center,
        ) {
            if (custom) {
                Icon(
                    Icons.Default.Check,
                    contentDescription = currentColorHex,
                    tint = if (currentColor.luminance() > 0.5f) Color(0xFF1F1E1D) else Color.White,
                    modifier = Modifier.size(18.dp),
                )
            }
        }
        Spacer(modifier = Modifier.width(10.dp))
        Text(
            text = tr(R.string.font_color_custom) + if (custom) "  " + currentColorHex.uppercase() else "",
            fontSize = 14.sp,
            color = CangxiaInk,
            modifier = Modifier.clickable { open = !open },
        )
    }
    if (!open) return
    // Sliders keep their own state while open, so dragging saturation to 0 does not lose the hue.
    val start = remember {
        FloatArray(3).also { runCatching { AndroidColor.colorToHSV(AndroidColor.parseColor(currentColorHex), it) } }
    }
    var hue by remember { mutableFloatStateOf(start[0]) }
    var saturation by remember { mutableFloatStateOf(start[1]) }
    var brightness by remember { mutableFloatStateOf(start[2]) }
    var hexText by remember { mutableStateOf(currentColorHex.uppercase()) }
    fun apply(h: Float, sat: Float, v: Float) {
        val hex = "#%06X".format(AndroidColor.HSVToColor(floatArrayOf(h, sat, v)) and 0xFFFFFF)
        hexText = hex
        onColor(hex)
    }
    Spacer(modifier = Modifier.height(8.dp))
    Box(
        Modifier.fillMaxWidth().height(40.dp).clip(RoundedCornerShape(10.dp))
            .background(Color(AndroidColor.HSVToColor(floatArrayOf(hue, saturation, brightness))))
            .border(1.dp, CangxiaBorder, RoundedCornerShape(10.dp)),
    )
    Text(tr(R.string.hue), fontSize = 12.sp, color = CangxiaMuted)
    Slider(value = hue, onValueChange = { hue = it; apply(it, saturation, brightness) }, valueRange = 0f..360f)
    Text(tr(R.string.saturation), fontSize = 12.sp, color = CangxiaMuted)
    Slider(value = saturation, onValueChange = { saturation = it; apply(hue, it, brightness) }, valueRange = 0f..1f)
    Text(tr(R.string.brightness), fontSize = 12.sp, color = CangxiaMuted)
    Slider(value = brightness, onValueChange = { brightness = it; apply(hue, saturation, it) }, valueRange = 0f..1f)
    OutlinedTextField(
        value = hexText,
        onValueChange = { text ->
            hexText = text.take(7)
            normalizeFontHex(text)?.let { hex ->
                val hsv = FloatArray(3)
                AndroidColor.colorToHSV(AndroidColor.parseColor(hex), hsv)
                hue = hsv[0]; saturation = hsv[1]; brightness = hsv[2]
                onColor(hex)
            }
        },
        label = { Text(tr(R.string.font_color_hex)) },
        singleLine = true,
        modifier = Modifier.fillMaxWidth(),
    )
}
