package com.zilo1002.cangxia.ui.editor

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/** 2.5.5.8: the time wheels cycle — 23 is followed by 00 and 59 by 00 in both directions. */
class TimeWheelLogicTest {
    @Test
    fun theWheelWrapsAtBothEnds() {
        val hours = 0..23
        val minutes = 0..59
        // The start index shows the selected value.
        assertEquals(23, cyclicWheelValue(hours, cyclicWheelStartIndex(23, hours)))
        assertEquals(0, cyclicWheelValue(hours, cyclicWheelStartIndex(0, hours)))
        assertEquals(59, cyclicWheelValue(minutes, cyclicWheelStartIndex(59, minutes)))
        // One step past the top value wraps to 00; one step before 00 wraps to the top value.
        assertEquals(0, cyclicWheelValue(hours, cyclicWheelStartIndex(23, hours) + 1))
        assertEquals(23, cyclicWheelValue(hours, cyclicWheelStartIndex(0, hours) - 1))
        assertEquals(0, cyclicWheelValue(minutes, cyclicWheelStartIndex(59, minutes) + 1))
        assertEquals(59, cyclicWheelValue(minutes, cyclicWheelStartIndex(0, minutes) - 1))
        // Every minute is reachable (no coarse 00/10/20 steps), and a full cycle returns to the same value.
        for (m in 0..59) {
            assertEquals(m, cyclicWheelValue(minutes, cyclicWheelStartIndex(m, minutes)))
            assertEquals(m, cyclicWheelValue(minutes, cyclicWheelStartIndex(m, minutes) + 60))
        }
        // The start sits deep in the repeated middle, far from either end of the virtual list.
        assertTrue(cyclicWheelStartIndex(0, minutes) > 1000)
        assertTrue(cyclicWheelStartIndex(0, minutes) < 59 * 201 - 1000)
    }
}
