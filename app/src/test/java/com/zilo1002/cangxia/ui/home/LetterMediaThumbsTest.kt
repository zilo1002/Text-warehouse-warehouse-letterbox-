package com.zilo1002.cangxia.ui.home

import com.zilo1002.cangxia.data.Attachment
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/** 1.7.1: thumbnails outside the letter in 网格 / 卡片 / 动态. */
class LetterMediaThumbsTest {
    private fun att(id: Long, kind: String, position: Int, path: String = "m$id.jpg", extra: String = "") =
        Attachment(id = id, noteId = 1, kind = kind, path = path, extra = extra, position = position, createdAt = 1000L - id)

    @Test
    fun onlyPicturesDrawingsAndVideosInLetterOrder() {
        val list = listOf(att(5, "video", 3), att(1, "voice", 0), att(4, "drawing", 2, extra = "picture"), att(3, "photo", 1), att(6, "sticker", 4))
        assertEquals(listOf(3L, 4L, 5L), letterThumbMedia(list).map { it.id })
    }

    @Test
    fun stickersAndBlankPathsAreSkipped() {
        assertTrue(letterThumbMedia(listOf(att(1, "drawing", 0, extra = "sticker"), att(2, "photo", 1, path = ""))).isEmpty())
    }

    @Test
    fun stripCountsTheRest() {
        val list = (1L..6L).map { att(it, "photo", it.toInt()) }
        val strip = thumbStrip(list, GRID_THUMBS)
        assertEquals(listOf(1L, 2L, 3L), strip.shown.map { it.id })
        assertEquals(3, strip.more)
        assertEquals(0, thumbStrip(list.take(2), GRID_THUMBS).more)
        assertTrue(thumbStrip(emptyList(), FEED_THUMBS).shown.isEmpty())
    }

    @Test
    fun firstThumbIsTheWaterfallCover() {
        val list = listOf(att(9, "video", 2), att(8, "photo", 0, extra = ""), att(7, "drawing", 1, extra = "sticker"))
        assertEquals(waterfallCover(list), letterThumbMedia(list).first())
    }
}
