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

    @Test
    fun dividerTokensParseAsTheirOwnBlocks() {
        val divider = DividerToken.of("dashed", "#9c4a2e")!!
        assertEquals("〔分割线:dashed:9C4A2E〕", divider.token())
        assertEquals(divider, DividerToken.parse(divider.token()))
        assertNull(DividerToken.of("wavy", "9C4A2E"))
        assertNull(DividerToken.of("solid", "12"))
        assertNull(DividerToken.parse("〔分割线:wavy:9C4A2E〕"))
        val photo = InlineMediaAnchors.token("photo", "abc123def456")
        val body = "上面${divider.token()}下面$photo${DividerToken("double", "1F1E1D").token()}"
        val parts = InlineMediaAnchors.parse(body)
        assertEquals(listOf("上面", null, "下面", null, "", null, ""), parts.map { it.text })
        assertEquals(listOf(false, true, false, true, false, true, false), parts.map { it.isBlock })
        assertEquals(divider, parts[1].divider)
        assertNull(parts[1].anchorId)
        assertEquals("abc123def456", parts[3].anchorId)
        assertEquals("double", parts[5].divider?.style)
        assertEquals(body.length, parts.last().endExclusive)
        assertEquals(divider.token(), body.substring(parts[1].start, parts[1].endExclusive))
    }

    @Test
    fun dividerTokensAreStrippedFromPlainText() {
        val divider = DividerToken("solid", "6B675E").token()
        val photo = InlineMediaAnchors.token("photo", "abc123def456")
        assertEquals("第一段\n第二段", InlineMediaAnchors.withoutTokens("第一段${divider}第二段"))
        assertEquals("前\n\n\n后", InlineMediaAnchors.withoutTokens("前\n$divider\n${photo}后"))
        assertEquals("没有分割线", DividerToken.strip("没有分割线"))
        assertEquals(true, DividerToken.containsAny("a${divider}b"))
        assertEquals(false, DividerToken.containsAny("〔分割线:bad〕"))
    }
}
