package com.zilo1002.cangxia.ui.preview

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.RectF
import com.zilo1002.cangxia.data.PlacedSticker
import com.zilo1002.cangxia.data.StickerLayer

/**
 * 2.0.0: draws the 贴纸层 onto a plain canvas (分享卡片, 导出 PDF), where the reader's layout does not exist.
 * A sticker keeps its place across the body's width (x is a fraction of it) and its size and height relative to the
 * body as the phone showed it: [bodyWidthDp] is the width the stickers were placed on, scaled to [width] here.
 */
internal object StickerCanvas {
    /** The body width the stickers are measured against (a phone screen minus the editor's side padding). */
    const val DEFAULT_BODY_WIDTH_DP = 360f

    /** Each sticker's box, in canvas units relative to the body's top-left (for paging). */
    fun boxes(stickers: List<PlacedSticker>, width: Float, bodyWidthDp: Float = DEFAULT_BODY_WIDTH_DP): List<Pair<PlacedSticker, RectF>> {
        val k = width / bodyWidthDp
        return stickers.map { s ->
            val cx = s.x * width
            val cy = s.y * k
            val w = s.w * k
            val h = s.h * k
            s to RectF(cx - w / 2f, cy - h / 2f, cx + w / 2f, cy + h / 2f)
        }
    }

    fun draw(context: Context, canvas: Canvas, sticker: PlacedSticker, box: RectF) {
        val save = canvas.save()
        canvas.rotate(sticker.rotation, box.centerX(), box.centerY())
        if (sticker.flip) canvas.scale(-1f, 1f, box.centerX(), box.centerY())
        if (sticker.kind == PlacedSticker.KIND_EMOJI) {
            val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply { textSize = box.height() * .78f; textAlign = Paint.Align.CENTER }
            // Same as the reader: the glyph fills the box's height and is stretched to its width/height ratio.
            canvas.scale(box.width() / box.height(), 1f, box.centerX(), box.centerY())
            val fm = paint.fontMetrics
            canvas.drawText(sticker.value, box.centerX(), box.centerY() - (fm.ascent + fm.descent) / 2f, paint)
        } else {
            bitmapOf(context, sticker)?.let { bmp ->
                canvas.drawBitmap(bmp, null, box, Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG))
                bmp.recycle()
            }
        }
        // Doodle overlay over the sticker, same box (already rotated/flipped with it).
        sticker.doodle?.let { doodle ->
            bitmapOf(context, sticker.copy(kind = PlacedSticker.KIND_DRAWN, value = doodle))?.let { bmp ->
                canvas.drawBitmap(bmp, null, box, Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG))
                bmp.recycle()
            }
        }
        canvas.restoreToCount(save)
    }

    private fun bitmapOf(context: Context, s: PlacedSticker): Bitmap? = runCatching {
        if (s.value.contains("..")) return null
        if (s.kind == PlacedSticker.KIND_DRAWN) {
            if (!StickerLayer.isPlainFileName(s.value)) return null
            val f = com.zilo1002.cangxia.data.MediaFiles.file(context, s.value).takeIf { it.isFile } ?: return null
            val opts = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            BitmapFactory.decodeFile(f.path, opts)
            var sample = 1
            while (maxOf(opts.outWidth, opts.outHeight) / sample > 1024) sample *= 2
            BitmapFactory.decodeFile(f.path, BitmapFactory.Options().apply { inSampleSize = sample })
        } else context.assets.open("stickers/${s.value}.webp").use { BitmapFactory.decodeStream(it) }
    }.getOrNull()
}
