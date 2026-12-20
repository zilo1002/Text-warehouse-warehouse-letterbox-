package com.zilo1002.cangxia.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/** 2.4.0 阅读翻页: pure page maths behind the paged reader modes. */
class ReadingPagingTest {
    @Test fun pageCountRoundsUpAndStaysAtLeastOne() {
        assertEquals(1, ReadingPaging.pageCount(0, 800))
        assertEquals(1, ReadingPaging.pageCount(800, 800))
        assertEquals(2, ReadingPaging.pageCount(801, 800))
        assertEquals(3, ReadingPaging.pageCount(2000, 800))
        assertEquals(1, ReadingPaging.pageCount(2000, 0))
        assertEquals(1, ReadingPaging.pageCount(2000, -5))
    }

    @Test fun pageOfClampsToThePageRange() {
        assertEquals(0, ReadingPaging.pageOf(0, 800, 3))
        assertEquals(0, ReadingPaging.pageOf(799, 800, 3))
        assertEquals(1, ReadingPaging.pageOf(800, 800, 3))
        assertEquals(2, ReadingPaging.pageOf(99999, 800, 3))
        assertEquals(0, ReadingPaging.pageOf(-400, 800, 3))
        assertEquals(0, ReadingPaging.pageOf(1600, 0, 3))
        assertEquals(0, ReadingPaging.pageOf(1600, 800, 1))
    }

    @Test fun offsetsAndStepping() {
        assertEquals(0, ReadingPaging.offsetForPage(0, 800))
        assertEquals(1600, ReadingPaging.offsetForPage(2, 800))
        assertEquals(1, ReadingPaging.step(0, 1, 3))
        assertEquals(0, ReadingPaging.step(0, -1, 3))
        assertEquals(2, ReadingPaging.step(2, 1, 3))
        assertEquals(0, ReadingPaging.step(0, 1, 1))
        // Volume keys: up advances, down goes back.
        assertEquals(2, ReadingPaging.step(1, 1, 4))
        assertEquals(0, ReadingPaging.step(1, -1, 4))
    }
    @Test
    fun switchingModeLandsOnThePageHoldingTheScrollOffset() {
        // 2.4.8.9: carrying the place across a mode switch uses the same page maths - the paged
        // reader starts on the page holding the old scroll offset, and that page's top offset
        // maps back to the same page (no passage skipped at the boundary).
        assertEquals(3, ReadingPaging.pageOf(2500, 800, 13))
        assertEquals(2400, ReadingPaging.offsetForPage(3, 800))
        assertEquals(3, ReadingPaging.pageOf(ReadingPaging.offsetForPage(3, 800), 800, 13))
        assertEquals(0, ReadingPaging.pageOf(0, 800, 13))
        assertEquals(12, ReadingPaging.pageOf(99999, 800, 13))
    }

    @Test
    fun landPageStaysOnRealPages() {
        // 2.4.9.2: switches land page-top aligned on the page holding the carried offset; an offset
        // past the end clamps to the last page (whose top shows the tail), never a blank page.
        assertEquals(3, ReadingPaging.landPage(2500, 800, 10400))
        assertEquals(3, ReadingPaging.landPage(2400, 800, 10400))
        assertEquals(0, ReadingPaging.landPage(0, 800, 10400))
        assertEquals(0, ReadingPaging.landPage(-400, 800, 10400))
        assertEquals(0, ReadingPaging.landPage(1600, 0, 10400))
        assertEquals(0, ReadingPaging.landPage(1600, 800, 0))
        assertEquals(12, ReadingPaging.landPage(99999, 800, 10400))
        // A short tail: the last page top is inside the content, so the tail stays visible.
        assertEquals(12, ReadingPaging.landPage(99999, 800, 9601))
        assertTrue(ReadingPaging.offsetForPage(ReadingPaging.landPage(99999, 800, 9601), 800)  < 9601)
    }

    @Test
    fun clampPagePullsStalePagesBack() {
        assertEquals(2, ReadingPaging.clampPage(4, 2000, 800))
        assertEquals(1, ReadingPaging.clampPage(1, 2000, 800))
        assertEquals(0, ReadingPaging.clampPage(3, 0, 800))
        assertEquals(0, ReadingPaging.clampPage(-1, 2000, 800))
    }

}
