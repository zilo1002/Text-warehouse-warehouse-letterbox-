package com.zilo1002.cangxia.ui.editor
import com.zilo1002.cangxia.ui.theme.ThemeText
import androidx.compose.material3.MaterialTheme

import kotlin.math.roundToInt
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
import androidx.compose.foundation.verticalScroll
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
    focusX: Float = .5f,
    focusY: Float = .5f,
    onFocusChanged: (Float, Float) -> Unit = { _, _ -> },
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
    com.zilo1002.cangxia.ui.theme.ThemedModalBottomSheet(onDismissRequest = onDismiss) {
        Column(Modifier.fillMaxWidth().verticalScroll(rememberScrollState()).padding(horizontal = 20.dp).padding(bottom = 28.dp)) {
            ThemeText(tr(R.string.note_background), fontSize = 19.sp, fontFamily = com.zilo1002.cangxia.ui.theme.CangxiaPopupTitleFamily, color = com.zilo1002.cangxia.ui.theme.CangxiaPopupTitleInk, backgroundForOutline = MaterialTheme.colorScheme.surface)
            Spacer(Modifier.height(8.dp))
            ThemeText(tr(R.string.pick_color_freely), fontSize = 14.sp, color = CangxiaInk, backgroundForOutline = MaterialTheme.colorScheme.surface)
            androidx.compose.foundation.layout.Box(
                Modifier.fillMaxWidth().height(52.dp).clip(RoundedCornerShape(12.dp))
                    .background(androidx.compose.ui.graphics.Color(AndroidColor.HSVToColor(floatArrayOf(hue, saturation, brightness))))
                    .border(1.dp, CangxiaBorder, RoundedCornerShape(12.dp)),
            )
            ThemeText(tr(R.string.hue), fontSize = 12.sp, color = CangxiaMuted, backgroundForOutline = MaterialTheme.colorScheme.surface)
            Slider(value = hue, onValueChange = { hue = it; apply(it, saturation, brightness) }, valueRange = 0f..360f)
            ThemeText(tr(R.string.saturation), fontSize = 12.sp, color = CangxiaMuted, backgroundForOutline = MaterialTheme.colorScheme.surface)
            Slider(value = saturation, onValueChange = { saturation = it; apply(hue, it, brightness) }, valueRange = 0f..1f)
            ThemeText(tr(R.string.brightness), fontSize = 12.sp, color = CangxiaMuted, backgroundForOutline = MaterialTheme.colorScheme.surface)
            Slider(value = brightness, onValueChange = { brightness = it; apply(hue, saturation, it) }, valueRange = 0f..1f)
            Spacer(Modifier.height(8.dp))
            Button(onClick = onUploadImage, modifier = Modifier.fillMaxWidth()) { ThemeText(tr(R.string.bg_pick_photo), backgroundForOutline = MaterialTheme.colorScheme.surface) }
            if (imageSelected) {
                androidx.compose.material3.TextButton(onClick = onRemoveImage, modifier = Modifier.fillMaxWidth()) { ThemeText(tr(R.string.bg_remove_photo), backgroundForOutline = MaterialTheme.colorScheme.surface) }
                // 1.6.4: the picture covers the whole page; choose which part stays in view, and how strongly it is dimmed.
                val context = androidx.compose.ui.platform.LocalContext.current
                val scrim = com.zilo1002.cangxia.ui.photo.rememberPhotoScrimPercent()
                ThemeText(tr(R.string.bg_photo_scrim) + "  " + scrim + "%", fontSize = 12.sp, color = CangxiaMuted, backgroundForOutline = MaterialTheme.colorScheme.surface)
                Slider(
                    value = scrim.toFloat(),
                    onValueChange = { com.zilo1002.cangxia.ui.photo.PhotoScrim.set(context, it.roundToInt()) },
                    valueRange = 0f..com.zilo1002.cangxia.ui.photo.PhotoScrim.MAX.toFloat(),
                    steps = com.zilo1002.cangxia.ui.photo.PhotoScrim.MAX / 5 - 1,
                )
                ThemeText(tr(R.string.bg_photo_scrim_hint), fontSize = 12.sp, color = CangxiaMuted, backgroundForOutline = MaterialTheme.colorScheme.surface)
                Spacer(Modifier.height(8.dp))
                var fx by remember(focusX) { mutableFloatStateOf(focusX) }
                var fy by remember(focusY) { mutableFloatStateOf(focusY) }
                ThemeText(tr(R.string.bg_photo_position_x), fontSize = 12.sp, color = CangxiaMuted, backgroundForOutline = MaterialTheme.colorScheme.surface)
                Slider(value = fx, onValueChange = { fx = it; onFocusChanged(it, fy) }, valueRange = 0f..1f)
                ThemeText(tr(R.string.bg_photo_position_y), fontSize = 12.sp, color = CangxiaMuted, backgroundForOutline = MaterialTheme.colorScheme.surface)
                Slider(value = fy, onValueChange = { fy = it; onFocusChanged(fx, it) }, valueRange = 0f..1f)
            }
            ThemeText(tr(R.string.bg_photo_hint), fontSize = 12.sp, color = CangxiaMuted, backgroundForOutline = MaterialTheme.colorScheme.surface)
        }
    }
}
