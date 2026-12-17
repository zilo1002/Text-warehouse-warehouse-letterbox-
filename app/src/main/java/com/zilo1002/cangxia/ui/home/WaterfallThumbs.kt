package com.zilo1002.cangxia.ui.home

import android.content.Context
import android.graphics.Bitmap
import android.util.LruCache
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.graphics.asImageBitmap
import com.zilo1002.cangxia.data.Attachment

/**
 * Decoded 瀑布流 covers from letter media, downsampled (longest edge ≤ [WATERFALL_THUMB_MAX_PX]) and kept in memory,
 * so scrolling back up shows them at once and at their real shape (no height jump, no re-decode).
 */
internal const val WATERFALL_THUMB_MAX_PX = 640

internal object WaterfallThumbCache {
    private val cache = object : LruCache<String, ImageBitmap>(24 * 1024 * 1024) {
        override fun sizeOf(key: String, value: ImageBitmap): Int = value.width * value.height * 4
    }

    private fun key(attachment: Attachment) = "${attachment.kind}:${attachment.path}"

    fun peek(attachment: Attachment): ImageBitmap? = cache.get(key(attachment))

    /** 2.2.9 清理缓存: drops the decoded covers (they are decoded again when shown). */
    fun clear() = cache.evictAll()

    /** Decodes off the main thread (call from Dispatchers.IO). Null when the file is gone or cannot be read. */
    fun load(context: Context, attachment: Attachment): ImageBitmap? {
        cache.get(key(attachment))?.let { return it }
        val decoded = loadAttachmentThumbnail(context, attachment, videoMaxPx = WATERFALL_THUMB_MAX_PX) ?: return null
        val longest = maxOf(decoded.width, decoded.height)
        val result = if (longest <= WATERFALL_THUMB_MAX_PX) decoded else runCatching {
            // Video frames come back at full size; bring them down like the pictures.
            val source = decoded.asAndroidBitmap()
            val scale = WATERFALL_THUMB_MAX_PX.toFloat() / longest
            Bitmap.createScaledBitmap(
                source,
                (source.width * scale).toInt().coerceAtLeast(1),
                (source.height * scale).toInt().coerceAtLeast(1),
                true,
            ).asImageBitmap()
        }.getOrDefault(decoded)
        cache.put(key(attachment), result)
        return result
    }
}
