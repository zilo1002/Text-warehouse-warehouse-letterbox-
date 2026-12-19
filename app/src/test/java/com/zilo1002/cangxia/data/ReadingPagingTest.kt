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
}
