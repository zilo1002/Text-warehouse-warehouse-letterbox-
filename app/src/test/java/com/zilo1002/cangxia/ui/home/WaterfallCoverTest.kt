package com.zilo1002.cangxia.ui.home

import com.zilo1002.cangxia.data.Attachment
import com.zilo1002.cangxia.data.Note
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

/** 瀑布流: cover choice (1.6.6: inserted body media only, never the uploaded background), cover shape clamping and columns. */
class WaterfallCoverTest {
    private fun att(id: Long, kind: String, position: Int, path: String = "m$id.jpg", extra: String = "") =
        Attachment(id = id, noteId = 1, kind = kind, path = path, extra = extra, position = position, createdAt = 1000L - id)

    private val photoNote = Note(id = 1, title = "蓝莓", body = "Hbb", backgroundKey = "photo", envelopeBackgroundPath = "bg.jpg", envelopeCropX = .2f, envelopeCropY = .9f)
    private val plainNote = Note(id = 2, title = "无图", body = "一行")

    @Test
    fun firstInsertedPictureIsTheCover() {
        val cover = waterfallCover(listOf(att(1, "voice", 0), att(2, "photo", 1)))
        assertEquals(att(2, "photo", 1), cover)
    }

    @Test
    fun firstMediaIsByPositionInTheLetterNotByNewest() {
        // observeAllAttachments() is ordered newest first; the cover must still be the first one in the letter.
        val list = listOf(att(5, "video", 2), att(4, "drawing", 1), att(3, "photo", 0))
        assertEquals(3L, waterfallCover(list)?.id)
    }

    @Test
    fun drawnStickersAndBlankPathsAreNotCovers() {
        assertNull(waterfallCover(listOf(att(1, "drawing", 0, extra = "sticker"), att(2, "photo", 1, path = ""), att(3, "voice", 2), att(4, "sticker", 3))))
        assertEquals(5L, waterfallCover(listOf(att(1, "drawing", 0, extra = "sticker"), att(5, "drawing", 1, extra = "picture")))?.id)
    }

    @Test
    fun uploadedBackgroundIsNeverTheCoverAnyMore() {
        // 1.6.6: the background picture only colours the card; the cover comes from inserted pictures only.
        assertNull(waterfallCover(emptyList()))
        assertNull(waterfallCover(listOf(att(1, "voice", 0))))
        assertEquals(WaterfallTintSource("bg.jpg"), waterfallTintSource(photoNote))
    }

    @Test
    fun insertedVideoIsACoverToo() {
        assertEquals(7L, waterfallCover(listOf(att(7, "video", 0), att(8, "photo", 1)))?.id)
    }

    @Test
    fun backgroundPathWithoutThePhotoKeyGivesNoTint() {
        assertNull(waterfallTintSource(photoNote.copy(backgroundKey = "paper")))
        assertNull(waterfallTintSource(photoNote.copy(envelopeBackgroundPath = "")))
        assertNull(waterfallTintSource(plainNote))
    }

    @Test
    fun coverShapeKeepsThePictureBetweenTwoToThreeAndSixteenToNine() {
        assertEquals(4f / 3f, waterfallCoverRatio(1200, 900), 1e-4f)      // landscape photo: kept
        assertEquals(3f / 4f, waterfallCoverRatio(900, 1200), 1e-4f)      // portrait photo: kept
        assertEquals(2f / 3f, waterfallCoverRatio(1080, 1620), 1e-4f)     // exactly 2:3: kept
        assertEquals(2f / 3f, waterfallCoverRatio(1080, 2400), 1e-4f)     // phone screenshot: clamped to 2:3
        assertEquals(16f / 9f, waterfallCoverRatio(3000, 1000), 1e-4f)    // panorama: clamped to 16:9
        assertEquals(1f, waterfallCoverRatio(500, 500), 1e-4f)
        assertEquals(WATERFALL_PLACEHOLDER_RATIO, waterfallCoverRatio(0, 100), 0f)
    }

    @Test
    fun phonesAndTheNarrowListPaneGetTwoColumnsWideWindowsMore() {
        assertEquals(2, waterfallColumnsFor(392f))   // 1080px phone
        assertEquals(2, waterfallColumnsFor(320f))   // 双栏阅读 list pane (1.6.4 Adaptive(160dp) gave 1 column here)
        assertEquals(2, waterfallColumnsFor(599f))
        assertEquals(4, waterfallColumnsFor(800f))
        assertTrue(waterfallColumnsFor(1280f) >= 6)
    }

    @Test
    fun waterfallUsesFixedTwoColumnsBelowSixHundredDp() {
        val src = File("src/main/java/com/zilo1002/cangxia/ui/home/HomeLayoutViews.kt").readText()
        assertTrue(src.contains("StaggeredGridCells.Fixed(WATERFALL_PHONE_COLUMNS)"))
        assertTrue(src.contains("waterfallCover("))
        assertTrue(src.contains("waterfallTintSource("))
        assertFalse(src.contains("WaterfallBackgroundCover("))
    }
}
