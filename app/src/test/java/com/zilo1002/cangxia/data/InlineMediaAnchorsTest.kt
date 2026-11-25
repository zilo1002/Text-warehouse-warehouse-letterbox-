package com.zilo1002.cangxia.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class InlineMediaAnchorsTest {
    @Test
    fun parsesAnchorsInBodyOrderAndKeepsSurroundingText() {
        val body = "前文\n${InlineMediaAnchors.token("photo", "abc123def456")}中段${InlineMediaAnchors.token("voice", "123456abcdef")}结尾"
        val parts = InlineMediaAnchors.parse(body)
        assertEquals(listOf("前文\n", "abc123def456", "中段", "123456abcdef", "结尾"), parts.map { it.anchorId ?: it.text })
        assertEquals("〔媒体:图片:abc123def456〕", parts[1].token)
    }

    @Test
    fun deletingOrMovingTextMovesAnchorWithoutChangingItsIdentity() {
        val photo = InlineMediaAnchors.token("photo", "abc123def456")
        val voice = InlineMediaAnchors.token("voice", "123456abcdef")
        val edited = "开头 $voice 后来 $photo"
        assertEquals(listOf("123456abcdef", "abc123def456"), InlineMediaAnchors.parse(edited).mapNotNull { it.anchorId })
        assertEquals("开头  后来 $photo", InlineMediaAnchors.remove(edited, "123456abcdef"))
    }

    @Test
    fun parsedSegmentsKeepSourceRangesAndEmptyEditableBoundaries() {
        val photo = InlineMediaAnchors.token("photo", "abc123def456")
        val voice = InlineMediaAnchors.token("voice", "123456abcdef")
        val body = "$photo$voice end"
        val parts = InlineMediaAnchors.parse(body)
        assertEquals(listOf("", photo, "", voice, " end"), parts.map { it.text ?: it.token })
        assertEquals(listOf(0, 0, photo.length, photo.length, photo.length + voice.length), parts.map { it.start })
        assertEquals(listOf(0, photo.length, photo.length, photo.length + voice.length, body.length), parts.map { it.endExclusive })
    }

    @Test
    fun attachmentMetadataRemainsCompatibleWithLegacyExtras() {
        assertEquals("abcdef123456", InlineMediaAnchors.anchorIdFromExtra("5|anchor=abcdef123456|xfm=1.2,0,2,3"))
        assertEquals("5", InlineMediaAnchors.semanticExtra("5|anchor=abcdef123456|xfm=1.2,0,2,3"))
        assertEquals("17", InlineMediaAnchors.semanticExtra("17"))
        assertEquals("portrait", InlineMediaAnchors.semanticExtra("portrait|xfm=1.25,13,22,-8"))
        assertNull(InlineMediaAnchors.anchorIdFromExtra("portrait|xfm=1.25,13,22,-8"))
    }
}
