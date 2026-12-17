package com.zilo1002.cangxia.ui.paper

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.RectF
import com.zilo1002.cangxia.data.RuleStyle
import kotlin.math.sqrt

/**
 * 2.3.1 PDF 导出: a paper ([PaperArt.drawPage]) drawn once into a picture and placed on a PDF page as that picture.
 *
 * Drawn as shapes, a textured paper is thousands of see-through dots and fibres; written into a PDF on every page (and
 * for template letters once per strip of every page) it made the file enormous and PdfRenderer took minutes per page,
 * so the preview never appeared. One picture, reused for every page of the same size, is stored in the PDF once.
 * At most [maxPixels] pixels (about 2× the page in points for A4); [release] frees it once the PDF is written.
 */
class PaperRaster(
    private val key: String,
    private val width: Float,
    private val height: Float,
    private val dp: Float,
    private val ruling: Boolean = true,
    private val style: RuleStyle = RuleStyle.DEFAULT,
    private val maxPixels: Long = 1_600_000L,
) {
    private var bitmap: Bitmap? = null
    private var failed = false
    private val paint = Paint(Paint.FILTER_BITMAP_FLAG)

    /** Picture scale for a page [w] × [h] pt under [maxPixels] (at most 2 pixels per point). */
    internal fun scale(): Float = rasterScale(width, height, maxPixels)

    fun draw(c: Canvas) {
        if (width <= 0f || height <= 0f) return
        val b = bitmap ?: if (failed) null else render().also { bitmap = it; failed = it == null }
        if (b == null) {
            PaperArt.drawPage(c, key, width, height, dp, fill = true, ruling = ruling, style = style)
            return
        }
        c.drawBitmap(b, null, RectF(0f, 0f, width, height), paint)
    }

    private fun render(): Bitmap? = runCatching {
        val k = scale()
        val w = (width * k).toInt().coerceAtLeast(1)
        val h = (height * k).toInt().coerceAtLeast(1)
        val bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bmp)
        canvas.scale(w / width, h / height)
        PaperArt.drawPage(canvas, key, width, height, dp, fill = true, ruling = ruling, style = style)
        // 2.3.2: an immutable copy keeps one picture id, so the PDF stores it once instead of once per page
        // (a mutable bitmap was embedded again on every page, making long letters slow to write and to preview).
        bmp.copy(Bitmap.Config.ARGB_8888, false)?.also { bmp.recycle() } ?: bmp
    }.getOrNull()

    fun release() {
        bitmap?.recycle()
        bitmap = null
    }

    companion object {
        /** Pixels per point for a picture of [w] × [h] points holding at most [maxPixels] pixels (≤ 2). */
        fun rasterScale(w: Float, h: Float, maxPixels: Long): Float {
            if (w <= 0f || h <= 0f) return 1f
            return minOf(2f, sqrt(maxPixels / (w.toDouble() * h)).toFloat()).coerceAtLeast(.05f)
        }
    }
}
