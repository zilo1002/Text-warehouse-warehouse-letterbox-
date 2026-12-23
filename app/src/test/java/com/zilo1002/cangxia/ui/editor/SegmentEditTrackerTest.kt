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

    @Test fun spliceInsideLaterChunkRebuildsWholeBodyAndKeepsFollowingChunks() {
        // 2.5.4: a long imported body edits as bounded chunks. Editing chunk 2 must splice into the
        // whole body at that chunk's offsets and leave every following chunk untouched.
        val body = "甲".repeat(2000) + "乙".repeat(2000) + "丙".repeat(2000)
        val tracker = SegmentEditTracker(2000, 4000)
        // Type one char in the middle of chunk 2 before any recomposition.
        var updated = tracker.splice(body, "乙".repeat(1000) + "X" + "乙".repeat(999))
        assertEquals("甲".repeat(2000) + "乙".repeat(1000) + "X" + "乙".repeat(999) + "丙".repeat(2000), updated)
        // A second rapid edit (still before recomposition re-derives the segment) replaces the
        // first instead of doubling it, per the 2.0.7 tracker contract.
        updated = tracker.splice(updated, "乙".repeat(1000) + "XY" + "乙".repeat(999))
        assertEquals("甲".repeat(2000) + "乙".repeat(1000) + "XY" + "乙".repeat(999) + "丙".repeat(2000), updated)
    }

    @Test fun keepsTextAfterTheBlock() {
        val tracker = SegmentEditTracker(0, 2)
        assertEquals("ab<x>TAIL", tracker.splice("abTAIL", "ab<").let { tracker.splice(it, "ab<x>") })
    }
}
