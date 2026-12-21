package com.zilo1002.cangxia.ui.templates
import com.zilo1002.cangxia.ui.theme.ThemeText
import com.zilo1002.cangxia.ui.theme.CangxiaPaper

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.zilo1002.cangxia.R
import com.zilo1002.cangxia.ui.editor.features.FontColors
import com.zilo1002.cangxia.ui.theme.CangxiaAccentDark
import com.zilo1002.cangxia.ui.theme.CangxiaBorder
import com.zilo1002.cangxia.util.tr

/**
 * 2.3.2 模板颜色: pick the template's 文字 / 强调 / 线条 colour from the font colour swatches (「默认」 = the template's own,
 * which keeps 2.2.9's light text on a dark background), and 「＋ 添加照片」 for a 相框 in the template's free space.
 * Colours are "RRGGBB" (null = default), saved with the letter's ParaStyle.
 */
@Composable
fun TemplateColorBar(
    ink: String?,
    accent: String?,
    line: String?,
    textColor: Color,
    hintColor: Color,
    onChange: (ink: String?, accent: String?, line: String?) -> Unit,
    onAddPhoto: () -> Unit,
) {
    var target by rememberSaveable { mutableIntStateOf(-1) }
    val shape = RoundedCornerShape(14.dp)
    val values = listOf(ink, accent, line)
    val labels = listOf(R.string.tpl_color_ink, R.string.tpl_color_accent, R.string.tpl_color_line)
    Column(Modifier.fillMaxWidth()) {
        Row(Modifier.horizontalScroll(rememberScrollState()), verticalAlignment = Alignment.CenterVertically) {
            ThemeText(tr(R.string.tpl_colors_title), fontSize = 13.sp, color = hintColor, modifier = Modifier.padding(end = 10.dp), backgroundForOutline = CangxiaPaper)
            labels.forEachIndexed { i, label ->
                val on = target == i
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .padding(end = 8.dp)
                        .clip(shape)
                        .background(if (on) CangxiaAccentDark else Color.Transparent)
                        .border(1.dp, if (on) CangxiaAccentDark else CangxiaBorder, shape)
                        .clickable { target = if (on) -1 else i }
                        .padding(horizontal = 10.dp, vertical = 6.dp),
                ) {
                    values[i]?.let { hex -> Swatch(swatchColor(hex), selected = false, size = 12) {}; Spacer(Modifier.width(6.dp)) }
                    ThemeText(tr(label), fontSize = 13.sp, color = if (on) Color.White else textColor, backgroundForOutline = if (on) CangxiaAccentDark else CangxiaPaper)
                }
            }
            TextButton(onClick = onAddPhoto) { ThemeText(tr(R.string.tpl_add_photo), fontSize = 13.sp, backgroundForOutline = CangxiaPaper) }
        }
        if (target in 0..2) {
            fun set(hex: String?) {
                val next = values.toMutableList().also { it[target] = hex?.removePrefix("#") }
                onChange(next[0], next[1], next[2])
            }
            Row(Modifier.horizontalScroll(rememberScrollState()).padding(top = 6.dp), verticalAlignment = Alignment.CenterVertically) {
                val current = values[target]
                ThemeText(
                    tr(R.string.tpl_color_default), fontSize = 12.sp, color = if (current == null) Color.White else textColor,
                    modifier = Modifier
                        .padding(end = 8.dp)
                        .clip(shape)
                        .background(if (current == null) CangxiaAccentDark else Color.Transparent)
                        .border(1.dp, if (current == null) CangxiaAccentDark else CangxiaBorder, shape)
                        .clickable { set(null) }
                        .padding(horizontal = 10.dp, vertical = 5.dp),
                backgroundForOutline = if (current == null) CangxiaAccentDark else CangxiaPaper,)
                for ((hex, color) in FontColors) {
                    Swatch(color, selected = current != null && hex.removePrefix("#").equals(current, ignoreCase = true), size = 28) { set(hex) }
                    Spacer(Modifier.width(6.dp))
                }
            }
        }
    }
}

private fun swatchColor(hex: String): Color =
    runCatching { Color(android.graphics.Color.parseColor("#" + hex.removePrefix("#"))) }.getOrDefault(Color.Gray)

@Composable
private fun Swatch(color: Color, selected: Boolean, size: Int, onClick: () -> Unit) {
    Box(
        Modifier
            .size(size.dp)
            .clip(CircleShape)
            .background(color)
            .border(if (selected) 2.dp else 1.dp, if (selected) CangxiaAccentDark else CangxiaBorder, CircleShape)
            .clickable(onClick = onClick),
    )
}
