package com.zilo1002.cangxia.ui.home

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.dp
import com.zilo1002.cangxia.data.Note
import com.zilo1002.cangxia.ui.editor.NoteBackgroundImage
import com.zilo1002.cangxia.ui.editor.features.backgroundColors

@Composable
internal fun rememberEnvelopeStackTint(note: Note): String {
    val color = backgroundColors(note.backgroundKey).first
    return "#%02X%02X%02X".format((color.red * 255).toInt(), (color.green * 255).toInt(), (color.blue * 255).toInt())
}

@Composable
internal fun StackEnvelopeArt(tintHex: String, modifier: Modifier = Modifier, imageFileName: String = "") {
    val tint = envelopeStackColor(tintHex)
    Box(modifier.clip(RoundedCornerShape(5.dp)).background(tint).border(1.dp, Color(0xFFD9D9D9), RoundedCornerShape(5.dp))) {
        if (imageFileName.isNotBlank()) NoteBackgroundImage(imageFileName, Modifier.fillMaxSize(), androidx.compose.ui.layout.ContentScale.Fit)
        Canvas(Modifier.fillMaxSize()) {
            val fold = Path().apply {
                moveTo(0f, 0f); lineTo(size.width / 2f, size.height * .56f); lineTo(size.width, 0f)
                moveTo(0f, size.height); lineTo(size.width / 2f, size.height * .48f); lineTo(size.width, size.height)
            }
            drawPath(fold, Color(0xFFD9D9D9), style = Stroke(width = 1.dp.toPx()))
        }
    }
}

internal fun envelopeStackColor(hex: String): Color = runCatching {
    val digits = hex.removePrefix("#")
    require(digits.length == 6)
    Color(
        red = digits.substring(0, 2).toInt(16) / 255f,
        green = digits.substring(2, 4).toInt(16) / 255f,
        blue = digits.substring(4, 6).toInt(16) / 255f,
    )
}.getOrDefault(Color.White)
