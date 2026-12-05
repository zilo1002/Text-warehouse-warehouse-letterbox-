package com.zilo1002.cangxia.ui.home

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.util.Base64
import androidx.compose.ui.graphics.toArgb
import com.zilo1002.cangxia.data.MediaFiles
import com.zilo1002.cangxia.data.Note
import com.zilo1002.cangxia.ui.editor.features.backgroundColors
import com.zilo1002.cangxia.ui.photo.PhotoScrim
import com.zilo1002.cangxia.ui.photo.averageLuminance
import com.zilo1002.cangxia.ui.photo.hasPhotoBackground
import com.zilo1002.cangxia.ui.photo.photoPalette
import java.io.ByteArrayOutputStream
import java.util.concurrent.ConcurrentHashMap

/** 1.8.0: (background, text) of a letter's paper for the opened card; null keeps the page's default paper. */
internal fun letterStackPaperColors(note: Note): Pair<String, String>? {
    if (note.backgroundKey == "paper" || note.backgroundKey == "photo") return null
    val (background, text) = backgroundColors(note.backgroundKey)
    return argbHex(background.toArgb()) to argbHex(text.toArgb())
}

private fun argbHex(argb: Int): String = "#%06X".format(argb and 0xFFFFFF)

/**
 * The uploaded picture of a letter for the opened card, as JSON {src, ink, scrim, x, y}: a downscaled JPEG data URL
 * (the page's CSP allows data: images only), the text colour and scrim matching the reader. Cached per picture.
 */
internal object LetterStackPhoto {
    private const val MAX_PX = 900
    private val cache = ConcurrentHashMap<String, Pair<String, Float>>()

    fun json(context: Context, note: Note): String {
        if (!hasPhotoBackground(note.backgroundKey, note.envelopeBackgroundPath)) return ""
        val (src, luminance) = cache[note.envelopeBackgroundPath] ?: load(context, note.envelopeBackgroundPath)
            ?.also { cache[note.envelopeBackgroundPath] = it } ?: return ""
        val percent = PhotoScrim.read(context.getSharedPreferences("cangxia_preferences", Context.MODE_PRIVATE))
        val palette = photoPalette(luminance, percent)
        val scrim = palette.scrim
        val scrimCss = "rgba(%d,%d,%d,%.2f)".format(
            java.util.Locale.ROOT,
            (scrim.red * 255).toInt(), (scrim.green * 255).toInt(), (scrim.blue * 255).toInt(), scrim.alpha,
        )
        return org.json.JSONObject()
            .put("src", src)
            .put("ink", argbHex(palette.text.toArgb()))
            .put("scrim", scrimCss)
            .put("x", (note.envelopeCropX.coerceIn(0f, 1f) * 100).toInt())
            .put("y", (note.envelopeCropY.coerceIn(0f, 1f) * 100).toInt())
            .toString()
    }

    private fun load(context: Context, path: String): Pair<String, Float>? = runCatching {
        val file = MediaFiles.file(context, path)
        if (!file.isFile) return@runCatching null
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        BitmapFactory.decodeFile(file.absolutePath, bounds)
        var sample = 1
        while (maxOf(bounds.outWidth, bounds.outHeight) / sample > MAX_PX * 2) sample *= 2
        val decoded = BitmapFactory.decodeFile(file.absolutePath, BitmapFactory.Options().apply { inSampleSize = sample })
            ?: return@runCatching null
        val scale = minOf(1f, MAX_PX.toFloat() / maxOf(decoded.width, decoded.height))
        val bitmap = if (scale < 1f) {
            Bitmap.createScaledBitmap(decoded, (decoded.width * scale).toInt().coerceAtLeast(1), (decoded.height * scale).toInt().coerceAtLeast(1), true)
                .also { if (it !== decoded) decoded.recycle() }
        } else decoded
        val small = Bitmap.createScaledBitmap(bitmap, 24, 24, true)
        val pixels = IntArray(24 * 24)
        small.getPixels(pixels, 0, 24, 0, 0, 24, 24)
        if (small !== bitmap) small.recycle()
        val out = ByteArrayOutputStream()
        bitmap.compress(Bitmap.CompressFormat.JPEG, 82, out)
        bitmap.recycle()
        ("data:image/jpeg;base64," + Base64.encodeToString(out.toByteArray(), Base64.NO_WRAP)) to averageLuminance(pixels)
    }.getOrNull()
}
