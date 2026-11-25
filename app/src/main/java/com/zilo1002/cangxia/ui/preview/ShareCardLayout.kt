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
    if (kind in listOf("photo", "drawing", "video")) {
        SHARE_CARD_VISUAL_MEDIA_HEIGHT
    } else {
        SHARE_CARD_VOICE_MEDIA_HEIGHT
    }
