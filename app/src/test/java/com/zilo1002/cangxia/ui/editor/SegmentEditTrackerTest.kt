package com.zilo1002.cangxia.ui.editor

import org.junit.Assert.assertEquals
import org.junit.Test

class SegmentEditTrackerTest {
    @Test fun twoEditsBeforeRecompositionDoNotDouble() {
        // Block after a picture token at 0..5, empty text block at 5..5; the keyboard types （ then （）.
        var body = "TOKEN"
        val tracker = SegmentEditTracker(5, 5)
        body = tracker.splice(body, "（")
        body = tracker.splice(body, "（）")
        assertEquals("TOKEN（）", body)
    }

    @Test fun keepsTextAfterTheBlock() {
        val tracker = SegmentEditTracker(0, 2)
        assertEquals("ab<x>TAIL", tracker.splice("abTAIL", "ab<").let { tracker.splice(it, "ab<x>") })
    }
}
