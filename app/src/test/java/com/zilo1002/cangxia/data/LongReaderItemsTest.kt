package com.zilo1002.cangxia.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * 2.5.5 windowed long reader: the item builder behind the LazyColumn reader. An ~83k
 * imported note must become many bounded chunk items (never one whole-body item),
 * in original order, with search/offset lookups landing on the right chunk.
 */
class LongReaderItemsTest {

    private fun longBody(): String {
        val sb = StringBuilder()
        var i = 0
        while (sb.length < 85000) {
            if (i > 0) sb.append("\n\n")
            sb.append("第").append(i).append("段：正文内容用来模拟导入长文，反复出现以接近八万字量级。")
            i++
        }
        return sb.toString()
    }

    @Test
    fun longBodyBecomesManyBoundedChunksInOrder() {
        val body = longBody()
        val segments = InlineMediaAnchors.parse(body)
        val items = LongReaderItems.build(segments, segments.map { emptyList() })
        val chunks = items.filterIsInstance<LongReaderItems.TextChunk>()
        assertTrue("85k body must split into many chunks, got ${chunks.size}", chunks.size > 20)
        assertTrue("every chunk bounded", chunks.all { it.chunkEnd - it.chunkStart <= ReaderTextSplit.MAX_CHARS })
        assertTrue("chunks cover the body from 0", chunks.first().chunkStart == 0)
        assertTrue("chunks are ordered and non-overlapping", chunks.zipWithNext().all { (a, b) -> b.chunkStart >= a.chunkEnd })
        assertTrue("last chunk reaches the end", chunks.last().chunkEnd == body.length)
        // Reconstruction: joining chunk texts restores the body apart from the single
        // newlines ReaderTextSplit consumes at line-break cuts (stacking re-adds them).
        val joined = chunks.joinToString("") { body.substring(it.chunkStart, it.chunkEnd) }
        assertTrue("only newline cuts may be consumed", (body.length - joined.length) <= chunks.size)
        assertEquals(joined.replace("\n", "").length, body.replace("\n", "").length)
    }

    @Test
    fun mediaAndDividerKeepTheirPlaceBetweenChunks() {
        val text = "甲".repeat(4500)
        val token = InlineMediaAnchors.token("photo", "0123456789ab")
        val body = text + token + "乙".repeat(4500) + DividerToken.of("dashed", "9C4A2E")!!.token() + "丙".repeat(10)
        val segments = InlineMediaAnchors.parse(body)
        val items = LongReaderItems.build(segments, segments.map { emptyList() })
        val mediaAt = items.indexOfFirst { it is LongReaderItems.MediaItem }
        val dividerAt = items.indexOfFirst { it is LongReaderItems.DividerItem }
        assertTrue("media item present", mediaAt >= 0)
        assertTrue("divider item present after media", dividerAt > mediaAt)
        assertTrue("long text before media chunked", mediaAt > 1)
        assertTrue("text after divider chunked last", items.last() is LongReaderItems.TextChunk)
    }

    @Test
    fun globalMatchLookupLandsOnRightChunk() {
        val body = longBody()
        val segments = InlineMediaAnchors.parse(body)
        val needle = "第100段"
        val matches = segments.map { seg -> TextSearch.find(seg.text.orEmpty(), needle) }
        val items = LongReaderItems.build(segments, matches)
        val idx = LongReaderItems.indexForGlobalMatch(segments, matches, items, 0)
        assertTrue("match must resolve to a chunk", idx >= 0)
        val chunk = items[idx] as LongReaderItems.TextChunk
        val at = body.indexOf(needle)
        assertTrue(
            "chunk must cover the match offset",
            at >= chunk.segmentStart + chunk.chunkStart && at < chunk.segmentStart + chunk.chunkEnd,
        )
        assertEquals(-1, LongReaderItems.indexForGlobalMatch(segments, matches, items, 99))
    }

    @Test
    fun bodyOffsetAndPixelOffsetLookups() {
        val body = longBody()
        val segments = InlineMediaAnchors.parse(body)
        val items = LongReaderItems.build(segments, segments.map { emptyList() })
        val tail = LongReaderItems.indexForBodyOffset(items, body.length - 1)
        assertEquals(items.size - 1, tail)
        assertEquals(0, LongReaderItems.indexForBodyOffset(items, 0))

        val heights = intArrayOf(100, 200, 300, 400)
        val starts = intArrayOf(0, 100, 300, 600)
        assertEquals(0, LongReaderItems.indexForPixelOffset(starts, heights, 0))
        assertEquals(1, LongReaderItems.indexForPixelOffset(starts, heights, 299))
        assertEquals(0, LongReaderItems.indexForPixelOffset(intArrayOf(0), intArrayOf(10), 9999))
        assertEquals(3, LongReaderItems.indexForPixelOffset(starts, heights, 99999))
        assertEquals(-1, LongReaderItems.indexForPixelOffset(intArrayOf(), intArrayOf(), 10))
    }


    @Test
    fun thresholdOnlyTriggersForLongBodies() {
        assertTrue(!LongReaderItems.isLong(6000))
        assertTrue(LongReaderItems.isLong(6001))
        assertTrue(LongReaderItems.isLong(82968))
    }
}
