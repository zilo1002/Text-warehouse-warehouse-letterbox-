package com.zilo1002.cangxia.ui.editor

import com.zilo1002.cangxia.util.tr

import com.zilo1002.cangxia.R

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
            Text(tr(R.string.note_background), fontSize = 19.sp, color = CangxiaInk)
            Spacer(Modifier.height(8.dp))
            Text(tr(R.string.pick_color_freely), fontSize = 14.sp, color = CangxiaInk)
            androidx.compose.foundation.layout.Box(
                Modifier.fillMaxWidth().height(52.dp).clip(RoundedCornerShape(12.dp))
                    .background(androidx.compose.ui.graphics.Color(AndroidColor.HSVToColor(floatArrayOf(hue, saturation, brightness))))
                    .border(1.dp, CangxiaBorder, RoundedCornerShape(12.dp)),
            )
            Text(tr(R.string.hue), fontSize = 12.sp, color = CangxiaMuted)
            Slider(value = hue, onValueChange = { hue = it; apply(it, saturation, brightness) }, valueRange = 0f..360f)
            Text(tr(R.string.saturation), fontSize = 12.sp, color = CangxiaMuted)
            Slider(value = saturation, onValueChange = { saturation = it; apply(hue, it, brightness) }, valueRange = 0f..1f)
            Text(tr(R.string.brightness), fontSize = 12.sp, color = CangxiaMuted)
            Slider(value = brightness, onValueChange = { brightness = it; apply(hue, saturation, it) }, valueRange = 0f..1f)
            Spacer(Modifier.height(8.dp))
            Button(onClick = onUploadImage, modifier = Modifier.fillMaxWidth()) { Text(tr(R.string.bg_pick_photo)) }
            if (imageSelected) {
                androidx.compose.material3.TextButton(onClick = onRemoveImage, modifier = Modifier.fillMaxWidth()) { Text(tr(R.string.bg_remove_photo)) }
            }
            Text(tr(R.string.bg_photo_hint), fontSize = 12.sp, color = CangxiaMuted)
        }
    }
}
