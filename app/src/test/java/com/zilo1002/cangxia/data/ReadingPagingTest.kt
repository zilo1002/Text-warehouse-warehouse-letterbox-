package com.zilo1002.cangxia.data

import org.junit.Assert.assertEquals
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
    fun anchorSliceKeepsThePassageInsideItsPage() {
        // 2.4.9.1: a carried offset lands on its page shifted by the in-page remainder, so switching
        // modes keeps the passage that was at the top of the viewport there, not back at a page top.
        assertEquals(3 to 100, ReadingPaging.anchorSlice(2500, 800, 13))
        assertEquals(3 to 0, ReadingPaging.anchorSlice(2400, 800, 13))
        assertEquals(0 to 0, ReadingPaging.anchorSlice(0, 800, 13))
        assertEquals(0 to 0, ReadingPaging.anchorSlice(-400, 800, 13))
        assertEquals(0 to 0, ReadingPaging.anchorSlice(1600, 0, 3))
        assertEquals(12 to 799, ReadingPaging.anchorSlice(99999, 800, 13))
        // Round trip: page top + in-page remainder is the carried offset again.
        val (page, inPage) = ReadingPaging.anchorSlice(2500, 800, 13)
        assertEquals(2500, ReadingPaging.offsetForPage(page, 800) + inPage)
    }

}
