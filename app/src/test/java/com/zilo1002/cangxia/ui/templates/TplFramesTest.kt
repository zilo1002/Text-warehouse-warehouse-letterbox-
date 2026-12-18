package com.zilo1002.cangxia.ui.templates

import com.zilo1002.cangxia.data.templates.frameAnchors
import com.zilo1002.cangxia.data.templates.withFrameLine
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/** 2.3.2 相框: the free space is the largest gap between content bands; 「相框：」 lines carry their picture. */
class TplFramesTest {
    @Test
    fun largestGapBetweenBands() {
        val bands = listOf(floatArrayOf(20f, 60f), floatArrayOf(70f, 200f), floatArrayOf(480f, 500f))
        assertEquals(200f to 480f, TplFrames.largestGap(bands, 600f))
        assertEquals(500f to 576f, TplFrames.largestGap(bands + listOf(floatArrayOf(210f, 470f)), 600f))
    }

    @Test
    fun frameLineRoundTrip() {
        val body = withFrameLine("你好", "a1b2c3d4e5f6", "zh")
        assertTrue(body.startsWith("你好\n相框："))
        assertEquals(setOf("a1b2c3d4e5f6"), frameAnchors(body))
        assertTrue(frameAnchors("相框说明：没有图片").isEmpty())
    }
}
