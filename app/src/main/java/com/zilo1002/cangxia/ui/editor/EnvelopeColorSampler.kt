package com.zilo1002.cangxia.ui.editor

import android.content.Context
import android.graphics.BitmapFactory
import com.zilo1002.cangxia.data.MediaFiles
import com.zilo1002.cangxia.ui.editor.features.BackgroundOptions
import java.util.Locale

/** Samples a representative dominant color for the selected envelope cover. */
fun sampleEnvelopeColor(context: Context, fileName: String): String? = runCatching {
    val file = MediaFiles.file(context, fileName)
    if (!file.isFile) return null
    val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
    BitmapFactory.decodeFile(file.absolutePath, bounds)
    if (bounds.outWidth <= 0 || bounds.outHeight <= 0) return null
    val largest = maxOf(bounds.outWidth, bounds.outHeight)
    val sample = (largest / 256).coerceAtLeast(1)
    val bitmap = BitmapFactory.decodeFile(file.absolutePath, BitmapFactory.Options().apply { inSampleSize = sample })
        ?: return null
    try {
        val pixels = IntArray(bitmap.width * bitmap.height)
        bitmap.getPixels(pixels, 0, bitmap.width, 0, 0, bitmap.width, bitmap.height)
        dominantEnvelopeHex(pixels)
    } finally {
        bitmap.recycle()
    }
}.getOrNull()

/** Quantized histogram ignores transparent pixels and remains deterministic for previews/tests. */
fun dominantEnvelopeHex(pixels: IntArray): String? {
    if (pixels.isEmpty()) return null
    val bins = IntArray(4096)
    var valid = 0
    for (color in pixels) {
        val alpha = color ushr 24 and 0xFF
        if (alpha < 128) continue
        val key = ((color ushr 20 and 0xF) shl 8) or ((color ushr 12 and 0xF) shl 4) or (color ushr 4 and 0xF)
        bins[key]++
        valid++
    }
    if (valid == 0) return null
    val key = bins.indices.maxByOrNull { bins[it] } ?: return null
    val red = ((key ushr 8 and 0xF) * 17 + 8).coerceAtMost(255)
    val green = ((key ushr 4 and 0xF) * 17 + 8).coerceAtMost(255)
    val blue = ((key and 0xF) * 17 + 8).coerceAtMost(255)
    return "#%02X%02X%02X".format(Locale.ROOT, red, green, blue)
}

/** Mutes a photo's dominant color into a light envelope tint while retaining its hue. */
fun restrainedEnvelopeTint(hex: String, whiteMix: Float = 0.72f): String {
    val digits = hex.removePrefix("#")
    require(digits.length == 6)
    val mix = whiteMix.coerceIn(0f, 1f)
    fun channel(offset: Int): Int {
        val source = digits.substring(offset, offset + 2).toInt(16)
        return (source + (255 - source) * mix).toInt().coerceIn(0, 255)
    }
    return "#%02X%02X%02X".format(Locale.ROOT, channel(0), channel(2), channel(4))
}

/** Uses the exact selected paper color, so every view shows the same envelope tint. */
fun envelopeTintForBackground(backgroundKey: String): String {
    val color = BackgroundOptions.firstOrNull { it.key == backgroundKey }?.background ?: return "#FFFFFF"
    val red = (color.red * 255f).toInt().coerceIn(0, 255)
    val green = (color.green * 255f).toInt().coerceIn(0, 255)
    val blue = (color.blue * 255f).toInt().coerceIn(0, 255)
    return "#%02X%02X%02X".format(Locale.ROOT, red, green, blue)
}
