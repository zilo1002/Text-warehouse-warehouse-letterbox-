package com.zilo1002.cangxia.ui.preview

/** Bounded share-card layout constants used by both rendering and its tests. */
internal const val SHARE_CARD_TEXT_LINE_HEIGHT = 50f
internal const val SHARE_CARD_ELLIPSIS_RESERVE = 50f
internal const val SHARE_CARD_VISUAL_MEDIA_HEIGHT = 278f
internal const val SHARE_CARD_VOICE_MEDIA_HEIGHT = 170f
internal const val SHARE_CARD_MISSING_MEDIA_HEIGHT = 154f

internal data class ShareCardTextFit(
    val lines: List<String>,
    val truncated: Boolean,
)

/**
 * Keeps the longest complete-line prefix that fits in the available height.
 * When the card is already known to overflow, [reserveEllipsis] leaves room for
 * the visible truncation marker instead of silently dropping an entire block.
 */
internal fun fitShareCardTextLines(
    lines: List<String>,
    availableHeight: Float,
    reserveEllipsis: Boolean = false,
): ShareCardTextFit {
    val textHeight = (availableHeight - if (reserveEllipsis) SHARE_CARD_ELLIPSIS_RESERVE else 0f)
        .coerceAtLeast(0f)
    val maxLines = (textHeight / SHARE_CARD_TEXT_LINE_HEIGHT).toInt().coerceAtLeast(0)
    val visible = lines.take(maxLines)
    return ShareCardTextFit(visible, visible.size < lines.size)
}

internal fun shareCardMediaHeight(kind: String): Float =
    if (kind in listOf("photo", "drawing", "video", "gif")) {
        SHARE_CARD_VISUAL_MEDIA_HEIGHT
    } else {
        SHARE_CARD_VOICE_MEDIA_HEIGHT
    }

/** 2.3.0: room under the last line of a share card (the old content bottom was the card's height − 112). */
internal const val SHARE_CARD_BOTTOM_PX = 124f

/** 2.3.0: the tallest share picture written; a longer letter is drawn whole, scaled down (narrower) to this height. */
internal const val SHARE_CARD_MAX_HEIGHT_PX = 12000

/**
 * 2.3.0: the bitmap size for a share picture whose drawing is [width] × [height] px: unchanged up to
 * [SHARE_CARD_MAX_HEIGHT_PX], else scaled down evenly so the whole drawing still fits (never cropped).
 */
internal fun shareImageSize(width: Float, height: Float, maxHeight: Int = SHARE_CARD_MAX_HEIGHT_PX): Pair<Int, Int> {
    val f = if (height <= maxHeight) 1f else maxHeight / height
    return kotlin.math.ceil(width * f).toInt().coerceAtLeast(1) to kotlin.math.ceil(height * f).toInt().coerceIn(1, maxHeight)
}

/** 2.3.0: what the last plain share card did (read by tests). */
internal object ShareCardDebug {
    @Volatile var logicalHeight: Int = 0
    @Volatile var truncated: Boolean = false
}
