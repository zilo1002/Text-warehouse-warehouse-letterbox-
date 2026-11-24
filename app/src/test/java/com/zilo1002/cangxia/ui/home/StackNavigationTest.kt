package com.zilo1002.cangxia.ui.home

import org.junit.Assert.assertEquals
import org.junit.Test

class StackNavigationTest {
    @Test
    fun olderMovesForwardInNewestFirstStack() {
        assertEquals(1, stackIndexTowardOlder(index = 0, size = 3))
        assertEquals(2, stackIndexTowardOlder(index = 1, size = 3))
        assertEquals(2, stackIndexTowardOlder(index = 2, size = 3))
    }

    @Test
    fun newerMovesBackwardAndStopsAtNewest() {
        assertEquals(0, stackIndexTowardNewer(index = 0))
        assertEquals(0, stackIndexTowardNewer(index = 1))
        assertEquals(1, stackIndexTowardNewer(index = 2))
    }

    @Test
    fun emptyStackHasSafeIndex() {
        assertEquals(0, stackIndexTowardOlder(index = 0, size = 0))
    }
}
