package com.zilo1002.cangxia.ui.editor

import android.graphics.Color as AndroidColor
import androidx.compose.foundation.border
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.Slider
import androidx.compose.material3.Text
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.zilo1002.cangxia.ui.theme.CangxiaAccentDark
import com.zilo1002.cangxia.ui.theme.CangxiaBorder
import com.zilo1002.cangxia.ui.theme.CangxiaInk
import com.zilo1002.cangxia.ui.theme.CangxiaMuted

private val TextureChoices = listOf(
    "none" to "素面", "linen" to "亚麻", "dots" to "细点", "floral" to "花朵",
    "grid" to "方格", "waves" to "波纹", "stars" to "星点", "gold" to "金箔",
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun EnvelopeTexturePickerSheet(
    colorHex: String,
    patternKey: String,
    imageSelected: Boolean,
    onColorChanged: (String) -> Unit,
    onPatternChanged: (String) -> Unit,
    onUploadImage: () -> Unit,
    onRemoveImage: () -> Unit,
    onDismiss: () -> Unit,
) {
    val hsv = remember(colorHex) {
        val values = FloatArray(3)
        runCatching { AndroidColor.colorToHSV(AndroidColor.parseColor(colorHex), values) }
        values
    }
    var hue by remember(colorHex) { mutableFloatStateOf(hsv[0]) }
    var brightness by remember(colorHex) { mutableFloatStateOf(hsv[2].coerceIn(.25f, 1f)) }
    fun applyColor(h: Float, v: Float) {
        val c = AndroidColor.HSVToColor(floatArrayOf(h, .28f, v))
        onColorChanged("#%06X".format(c and 0xFFFFFF))
    }
    ModalBottomSheet(onDismissRequest = onDismiss) {
        Column(Modifier.fillMaxWidth().padding(horizontal = 20.dp).padding(bottom = 28.dp)) {
            Text("信封质感", fontSize = 19.sp, color = CangxiaInk)
            Spacer(Modifier.height(10.dp))
            Text("底色 · 拖动选择色相", fontSize = 14.sp, color = CangxiaInk)
            Slider(value = hue, onValueChange = { hue = it; applyColor(it, brightness) }, valueRange = 0f..360f)
            Text("明度", fontSize = 13.sp, color = CangxiaInk)
            Slider(value = brightness, onValueChange = { brightness = it; applyColor(hue, it) }, valueRange = .25f..1f)
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Button(onClick = onUploadImage) { Text(if (imageSelected) "更换背景图" else "上传背景图") }
                if (imageSelected) Button(onClick = onRemoveImage) { Text("移除图片") }
            }
            Spacer(Modifier.height(12.dp))
            Text("纹样", fontSize = 14.sp, color = CangxiaInk)
            Row(
                Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(9.dp),
            ) {
                TextureChoices.forEach { (key, label) ->
                    Column(
                        Modifier.width(70.dp).clip(RoundedCornerShape(10.dp))
                            .border(if (patternKey == key) 2.dp else 1.dp, if (patternKey == key) CangxiaAccentDark else CangxiaBorder, RoundedCornerShape(10.dp))
                            .clickable { onPatternChanged(key) }
                            .padding(8.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                    ) {
                        EnvelopeArt(
                            style = EnvelopeStyle.PLAIN,
                            modifier = Modifier.fillMaxWidth().height(42.dp),
                            colorHex = colorHex,
                            patternKey = key,
                        )
                        Spacer(Modifier.height(4.dp))
                        Text(label, fontSize = 11.sp, color = CangxiaInk)
                    }
                }
            }
            Spacer(Modifier.height(8.dp))
            Text("底色、纹样和图片会一起呈现在信封上。", fontSize = 12.sp, color = CangxiaInk)
        }
    }
}

/** Free HSV color picker and note-background photo selector (not envelope decoration). */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun NoteBackgroundPickerSheet(
    colorHex: String,
    imageSelected: Boolean,
    onColorChanged: (String) -> Unit,
    onUploadImage: () -> Unit,
    onRemoveImage: () -> Unit,
    onDismiss: () -> Unit,
) {
    val hsv = remember(colorHex) {
        val values = FloatArray(3)
        runCatching { AndroidColor.colorToHSV(AndroidColor.parseColor(colorHex), values) }
        values
    }
    var hue by remember(colorHex) { mutableFloatStateOf(hsv[0]) }
    var saturation by remember(colorHex) { mutableFloatStateOf(hsv[1]) }
    var brightness by remember(colorHex) { mutableFloatStateOf(hsv[2]) }
    fun apply(h: Float, s: Float, v: Float) {
        val color = AndroidColor.HSVToColor(floatArrayOf(h, s, v))
        onColorChanged("#%06X".format(color and 0xFFFFFF))
    }
    ModalBottomSheet(onDismissRequest = onDismiss) {
        Column(Modifier.fillMaxWidth().padding(horizontal = 20.dp).padding(bottom = 28.dp)) {
            Text("笔记背景", fontSize = 19.sp, color = CangxiaInk)
            Spacer(Modifier.height(8.dp))
            Text("自由选择颜色", fontSize = 14.sp, color = CangxiaInk)
            androidx.compose.foundation.layout.Box(
                Modifier.fillMaxWidth().height(52.dp).clip(RoundedCornerShape(12.dp))
                    .background(androidx.compose.ui.graphics.Color(AndroidColor.HSVToColor(floatArrayOf(hue, saturation, brightness))))
                    .border(1.dp, CangxiaBorder, RoundedCornerShape(12.dp)),
            )
            Text("色相", fontSize = 12.sp, color = CangxiaMuted)
            Slider(value = hue, onValueChange = { hue = it; apply(it, saturation, brightness) }, valueRange = 0f..360f)
            Text("饱和度", fontSize = 12.sp, color = CangxiaMuted)
            Slider(value = saturation, onValueChange = { saturation = it; apply(hue, it, brightness) }, valueRange = 0f..1f)
            Text("明度", fontSize = 12.sp, color = CangxiaMuted)
            Slider(value = brightness, onValueChange = { brightness = it; apply(hue, saturation, it) }, valueRange = 0f..1f)
            Spacer(Modifier.height(8.dp))
            Button(onClick = onUploadImage, modifier = Modifier.fillMaxWidth()) { Text("选择照片作为笔记背景") }
            if (imageSelected) {
                androidx.compose.material3.TextButton(onClick = onRemoveImage, modifier = Modifier.fillMaxWidth()) { Text("移除背景照片") }
            }
            Text("照片背景会显示在笔记正文中，回看时各视图也会显示缩小后的照片。", fontSize = 12.sp, color = CangxiaMuted)
        }
    }
}
