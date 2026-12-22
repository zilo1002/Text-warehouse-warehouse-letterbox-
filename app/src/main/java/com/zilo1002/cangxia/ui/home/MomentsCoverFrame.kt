package com.zilo1002.cangxia.ui.home

import android.content.Context
import android.graphics.Bitmap
import android.media.MediaMetadataRetriever
import com.zilo1002.cangxia.data.MediaFiles
import java.io.ByteArrayOutputStream

/** Extract one representative sync frame once and persist it beside app-owned media for restart-safe preview/background use. */
internal object MomentsCoverFrame {
    fun extractBitmap(context: Context, videoName: String): Bitmap? = runCatching {
        val retriever = MediaMetadataRetriever()
        try {
            retriever.setDataSource(MediaFiles.file(context, videoName).absolutePath)
            retriever.getFrameAtTime(1_000_000L, MediaMetadataRetriever.OPTION_CLOSEST_SYNC)
                ?: retriever.getFrameAtTime(0L, MediaMetadataRetriever.OPTION_CLOSEST_SYNC)
        } finally { retriever.release() }
    }.getOrNull()

    fun extractAndStore(context: Context, videoName: String): String? {
        val bitmap = extractBitmap(context, videoName) ?: return null
        return try {
            val scaled = if (maxOf(bitmap.width, bitmap.height) > 1280) {
                val ratio = 1280f / maxOf(bitmap.width, bitmap.height)
                Bitmap.createScaledBitmap(bitmap, (bitmap.width * ratio).toInt().coerceAtLeast(1), (bitmap.height * ratio).toInt().coerceAtLeast(1), true)
            } else bitmap
            try {
                ByteArrayOutputStream().use { output ->
                    check(scaled.compress(Bitmap.CompressFormat.JPEG, 84, output))
                    MediaFiles.saveBytes(context, output.toByteArray(), "jpg")
                }
            } finally { if (scaled !== bitmap) scaled.recycle() }
        } catch (_: Exception) { null } finally { bitmap.recycle() }
    }

    fun read(context: Context, fileName: String): Bitmap? = runCatching {
        val file = MediaFiles.file(context, fileName)
        if (file.isFile) android.graphics.BitmapFactory.decodeFile(file.absolutePath) else null
    }.getOrNull()

    /** On Android 8–11 RenderEffect is unavailable; blur a small cached keyframe off the UI thread. */
    fun readBlurred(context: Context, videoName: String, frameName: String?): Bitmap? {
        val source = frameName?.let { read(context, it) } ?: extractBitmap(context, videoName) ?: return null
        return try { blurredCopy(source) } finally { source.recycle() }
    }

    /** Three inexpensive box-blur passes on a downsampled copy, then filtered upscale for old APIs. */
    fun blurredCopy(source: Bitmap): Bitmap {
        val longest = maxOf(source.width, source.height)
        val factor = minOf(1f, 160f / longest)
        val width = (source.width * factor).toInt().coerceAtLeast(1)
        val height = (source.height * factor).toInt().coerceAtLeast(1)
        val small = Bitmap.createScaledBitmap(source, width, height, true)
        try {
            var pixels = IntArray(width * height)
            small.getPixels(pixels, 0, width, 0, 0, width, height)
            repeat(3) { pixels = boxBlurPass(pixels, width, height, radius = 7) }
            val blurredSmall = Bitmap.createBitmap(pixels, width, height, Bitmap.Config.ARGB_8888)
            val result = Bitmap.createScaledBitmap(blurredSmall, source.width, source.height, true)
            if (result !== blurredSmall) blurredSmall.recycle()
            return result
        } finally { if (small !== source) small.recycle() }
    }

    private fun boxBlurPass(source: IntArray, width: Int, height: Int, radius: Int): IntArray {
        val horizontal = IntArray(source.size)
        for (y in 0 until height) for (x in 0 until width) {
            var a = 0; var r = 0; var g = 0; var b = 0; var n = 0
            for (dx in -radius..radius) {
                val pixel = source[y * width + (x + dx).coerceIn(0, width - 1)]
                a += pixel ushr 24 and 0xFF; r += pixel ushr 16 and 0xFF
                g += pixel ushr 8 and 0xFF; b += pixel and 0xFF; n++
            }
            horizontal[y * width + x] = (a / n shl 24) or (r / n shl 16) or (g / n shl 8) or (b / n)
        }
        val output = IntArray(source.size)
        for (x in 0 until width) for (y in 0 until height) {
            var a = 0; var r = 0; var g = 0; var b = 0; var n = 0
            for (dy in -radius..radius) {
                val pixel = horizontal[(y + dy).coerceIn(0, height - 1) * width + x]
                a += pixel ushr 24 and 0xFF; r += pixel ushr 16 and 0xFF
                g += pixel ushr 8 and 0xFF; b += pixel and 0xFF; n++
            }
            output[y * width + x] = (a / n shl 24) or (r / n shl 16) or (g / n shl 8) or (b / n)
        }
        return output
    }
}
