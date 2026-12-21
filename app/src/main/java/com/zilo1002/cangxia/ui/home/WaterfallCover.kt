package com.zilo1002.cangxia.ui.home

import com.zilo1002.cangxia.data.Attachment

/*
 * 瀑布流 cover rules (pure logic, unit-tested in WaterfallCoverTest).
 *
 * 1.6.6: the cover is ONLY a picture the user inserted into the letter body: the first photo / drawing / video by
 * its position in the letter (small drawn stickers excluded). The uploaded 背景图 is no longer a cover (1.6.5 used
 * it as one); it now only gives the card its colour (see WaterfallTint.kt). No inserted picture → no cover, the card
 * is text only. The cover keeps the picture's own shape, clamped between 2:3 (tall) and 16:9 (wide).
 */

private val CoverKinds = setOf("photo", "drawing", "video", "gif")

/** First picture, drawing or video in the letter, by its order in the letter (small drawn stickers excluded). */
internal fun waterfallCover(attachments: List<Attachment>): Attachment? =
    attachments
        .filter { com.zilo1002.cangxia.data.MediaKinds.effectiveKind(it.kind, it.path) in CoverKinds && it.path.isNotBlank() && !(it.kind == "drawing" && it.extra == "sticker") }
        .minWithOrNull(compareBy<Attachment> { it.position }.thenBy { it.createdAt }.thenBy { it.id })

/** Tallest cover shape (width / height): 2:3. */
internal const val WATERFALL_MIN_RATIO = 2f / 3f
/** Widest cover shape (width / height): 16:9. */
internal const val WATERFALL_MAX_RATIO = 16f / 9f
/** Shape reserved while a cover is still decoding (the first time only; afterwards the real shape is cached). */
internal const val WATERFALL_PLACEHOLDER_RATIO = 3f / 4f

/** Cover shape (width / height) of a [width]×[height] picture, clamped to 2:3 … 16:9. Bad sizes give the placeholder. */
internal fun waterfallCoverRatio(width: Int, height: Int): Float {
    if (width <= 0 || height <= 0) return WATERFALL_PLACEHOLDER_RATIO
    return (width.toFloat() / height).coerceIn(WATERFALL_MIN_RATIO, WATERFALL_MAX_RATIO)
}

/** Preview lines under a cover (a 小红书-style caption); text-only cards show up to [WATERFALL_MAX_PREVIEW_LINES]. */
internal const val WATERFALL_COVER_PREVIEW_LINES = 3

/** Phones (and the narrow list pane in 双栏阅读) get exactly two columns; wider panes adapt. */
internal const val WATERFALL_FIXED_COLUMNS_BELOW_DP = 600f
internal const val WATERFALL_PHONE_COLUMNS = 2
internal const val WATERFALL_MIN_COLUMN_DP = 170f

/** Column count rule, mirrored by the composable: 2 below 600dp, otherwise as many ≥170dp columns as fit. */
internal fun waterfallColumnsFor(widthDp: Float, paddingDp: Float = 20f, spacingDp: Float = 8f): Int =
    if (widthDp < WATERFALL_FIXED_COLUMNS_BELOW_DP) WATERFALL_PHONE_COLUMNS
    else maxOf(WATERFALL_PHONE_COLUMNS, ((widthDp - paddingDp + spacingDp) / (WATERFALL_MIN_COLUMN_DP + spacingDp)).toInt())
