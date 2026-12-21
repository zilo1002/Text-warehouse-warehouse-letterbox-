package com.zilo1002.cangxia.ui.editor.features
import com.zilo1002.cangxia.ui.theme.ThemeText

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.FormatAlignCenter
import androidx.compose.material.icons.filled.FormatAlignLeft
import androidx.compose.material.icons.filled.FormatAlignRight
import androidx.compose.material.icons.filled.FormatIndentIncrease
import androidx.compose.material.icons.filled.FormatIndentDecrease
import androidx.compose.material3.Icon
import androidx.compose.material3.Slider
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.zilo1002.cangxia.R
import com.zilo1002.cangxia.data.ParaStyle
import com.zilo1002.cangxia.ui.theme.CangxiaAccentDark
import com.zilo1002.cangxia.ui.theme.CangxiaInk
import com.zilo1002.cangxia.ui.theme.CangxiaMuted
import com.zilo1002.cangxia.ui.theme.CangxiaPaper
import com.zilo1002.cangxia.util.tr

/**
 * 2.0.0 段落 panel (right of 字体 in the toolbar): 对齐, 段落背景 (presets + 自定义), 字间距, 行间距, 首行缩进, 悬挂缩进.
 * Nothing selected = the whole letter; a selection = only the paragraphs it touches.
 */
@Composable
fun ParagraphPanel(
    selectionOnly: Boolean,
    currentAlign: String,
    onAlign: (String) -> Unit,
    currentParagraphColor: String?,
    onParagraphColor: (String?) -> Unit,
    letterSpacing: Float?,
    onLetterSpacing: (Float?) -> Unit,
    lineHeight: Float?,
    onLineHeight: (Float?) -> Unit,
    indentActive: Boolean,
    onIndent: () -> Unit,
    hangActive: Boolean,
    onHang: () -> Unit,
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .verticalScroll(rememberScrollState())
            .background(CangxiaPaper)
            .padding(16.dp),
    ) {
        ThemeText(text = tr(R.string.para_title), fontSize = 18.sp, color = CangxiaInk, backgroundForOutline = CangxiaPaper)
        ThemeText(
            text = tr(if (selectionOnly) R.string.para_selected_only else R.string.para_whole_hint),
            fontSize = 12.sp,
            color = if (selectionOnly) CangxiaAccentDark else CangxiaMuted,
        backgroundForOutline = CangxiaPaper,)
        Spacer(Modifier.height(14.dp))

        // 对齐 + 首行缩进 + 悬挂缩进.
        ThemeText(text = tr(R.string.m2_font_align), fontSize = 14.sp, color = CangxiaMuted, backgroundForOutline = CangxiaPaper)
        Spacer(Modifier.height(8.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            for ((align, icon, description) in listOf(
                Triple("left", Icons.Default.FormatAlignLeft, tr(R.string.align_left)),
                Triple("center", Icons.Default.FormatAlignCenter, tr(R.string.align_center)),
                Triple("right", Icons.Default.FormatAlignRight, tr(R.string.align_right)),
            )) {
                val on = currentAlign == align
                ToolChip(on = on, description = description, onClick = { onAlign(align) }) {
                    Icon(icon, contentDescription = null, tint = if (on) CangxiaPaper else CangxiaMuted)
                }
            }
        }
        Spacer(Modifier.height(14.dp))
        ThemeText(text = tr(R.string.para_indents), fontSize = 14.sp, color = CangxiaMuted, backgroundForOutline = CangxiaPaper)
        Spacer(Modifier.height(8.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(16.dp), verticalAlignment = Alignment.CenterVertically) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                ToolChip(on = indentActive, description = tr(R.string.font_indent), onClick = onIndent) {
                    Icon(Icons.Default.FormatIndentIncrease, contentDescription = null, tint = if (indentActive) CangxiaPaper else CangxiaMuted)
                }
                Spacer(Modifier.width(8.dp))
                ThemeText(tr(R.string.font_indent), fontSize = 14.sp, color = CangxiaInk, backgroundForOutline = CangxiaPaper)
            }
            Row(verticalAlignment = Alignment.CenterVertically) {
                ToolChip(on = hangActive, description = tr(R.string.para_hang), onClick = onHang) {
                    Icon(Icons.Default.FormatIndentDecrease, contentDescription = null, tint = if (hangActive) CangxiaPaper else CangxiaMuted)
                }
                Spacer(Modifier.width(8.dp))
                ThemeText(tr(R.string.para_hang), fontSize = 14.sp, color = CangxiaInk, backgroundForOutline = CangxiaPaper)
            }
        }
        ThemeText(text = tr(R.string.para_hang_hint), fontSize = 12.sp, color = CangxiaMuted, modifier = Modifier.padding(top = 4.dp), backgroundForOutline = CangxiaPaper)

        // 字间距 / 行间距.
        Spacer(Modifier.height(14.dp))
        SpacingSlider(
            label = tr(R.string.para_letter_spacing),
            value = letterSpacing,
            range = ParaStyle.LETTER_SPACING_RANGE,
            normal = 0f,
            shown = { "%.2f".format(it) },
            onValue = onLetterSpacing,
        )
        SpacingSlider(
            label = tr(R.string.para_line_height),
            value = lineHeight,
            range = ParaStyle.LINE_HEIGHT_RANGE,
            normal = 1.4f,
            shown = { "%.1f×".format(it) },
            onValue = onLineHeight,
        )

        // 段落背景: presets and a custom colour, like 字体颜色.
        Spacer(Modifier.height(14.dp))
        ThemeText(text = tr(R.string.font_para_bg), fontSize = 14.sp, color = CangxiaMuted, backgroundForOutline = CangxiaPaper)
        Spacer(Modifier.height(8.dp))
        SwatchRow(colors = ParagraphColors, selected = currentParagraphColor, onPick = { onParagraphColor(it) }, onClear = { onParagraphColor(null) })
        Spacer(Modifier.height(10.dp))
        CustomFontColor(
            currentColorHex = "#" + (currentParagraphColor ?: ParagraphColors.first()),
            onColor = { hex -> onParagraphColor(hex.removePrefix("#")) },
            custom = currentParagraphColor != null && ParagraphColors.none { it.equals(currentParagraphColor, ignoreCase = true) },
        )
        Spacer(Modifier.height(24.dp))
    }
}

/** A labelled slider with a 默认 button; [value] null = the normal spacing (shown at [normal]). */
@Composable
private fun SpacingSlider(
    label: String,
    value: Float?,
    range: ClosedFloatingPointRange<Float>,
    normal: Float,
    shown: (Float) -> String,
    onValue: (Float?) -> Unit,
) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        ThemeText(label, fontSize = 14.sp, color = CangxiaMuted, modifier = Modifier.width(56.dp), backgroundForOutline = CangxiaPaper)
        Slider(
            value = (value ?: normal).coerceIn(range),
            onValueChange = { onValue((Math.round(it * 100f) / 100f).coerceIn(range)) },
            valueRange = range,
            modifier = Modifier.weight(1f),
        )
        ThemeText(
            text = if (value == null) tr(R.string.para_spacing_normal) else shown(value),
            fontSize = 13.sp,
            color = CangxiaInk,
            modifier = Modifier.width(48.dp).padding(start = 6.dp),
        backgroundForOutline = CangxiaPaper,)
        TextButton(onClick = { onValue(null) }, enabled = value != null) { ThemeText(tr(R.string.para_spacing_reset), fontSize = 13.sp, backgroundForOutline = CangxiaPaper) }
    }
}
