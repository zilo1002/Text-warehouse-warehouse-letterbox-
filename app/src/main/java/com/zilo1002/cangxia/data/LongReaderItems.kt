package com.zilo1002.cangxia.data

/**
 * 2.5.5 windowed reader items for very long plain notes.
 *
 * 2.5.4 real-device regression: after the chunk-stacking fix, tapping an imported
 * 82,968-word note flash-crashed again, exactly like 2.5.2.9. The paged reader still
 * measured the WHOLE note as one column inside wrapContentHeight(unbounded = true)
 * (readerSlice), and the scroll reader measured the whole column too, so the device
 * again built one layout tens of thousands of pixels tall and died measuring/drawing it.
 * Robolectric's software renderer does not enforce the device layer/text limits, which
 * is why the 2.5.4 replicas passed locally.
 *
 * The reader now renders a long plain note through a LazyColumn fed by these items:
 * only the chunks near the viewport are ever composed or measured, so no single
 * layout is taller than one bounded chunk. This builder is pure data (no Compose),
 * so the windowing contract is unit-testable without a device.
 */
object LongReaderItems {
    /** Body length above which the plain reader switches to the windowed list. */
    const val LONG_THRESHOLD = 6000

    sealed interface Item {
        val key: String
    }

    /** One bounded text chunk of one source segment. Offsets are into the segment text. */
    data class TextChunk(
        val segmentIndex: Int,
        val segmentStart: Int,
        val chunkStart: Int,
        val chunkEnd: Int,
        /** Global search-match index of this segment's first match (sum of earlier segments). */
        val matchBase: Int,
    ) : Item {
        override val key: String get() = "t-$segmentIndex-$chunkStart"
    }

    data class DividerItem(val segmentIndex: Int) : Item {
        override val key: String get() = "d-$segmentIndex"
    }

    /** Inline media (or a missing-attachment token); drawn stacked in the long reader. */
    data class MediaItem(val segmentIndex: Int) : Item {
        override val key: String get() = "m-$segmentIndex"
    }

    fun isLong(bodyLength: Int): Boolean = bodyLength > LONG_THRESHOLD

    /**
     * [segments] / [segmentMatches] are the reader's usual parse (InlineMediaAnchors.parse)
     * and per-segment search matches. Text segments are cut with [ReaderTextSplit] so chunk
     * texts concatenated (with each consumed newline restored by the stacking) reproduce the
     * segment; media and divider blocks keep their order.
     */
    fun build(
        segments: List<InlineMediaSegment>,
        segmentMatches: List<List<IntRange>>,
    ): List<Item> {
        val out = ArrayList<Item>()
        var matchBase = 0
        segments.forEachIndexed { index, segment ->
            val matches = segmentMatches.getOrElse(index) { emptyList() }
            when {
                segment.divider != null -> out += DividerItem(index)
                segment.anchorId != null -> out += MediaItem(index)
                else -> {
                    val text = segment.text.orEmpty()
                    if (text.isNotEmpty()) {
                        for ((chunkStart, chunkEnd) in ReaderTextSplit.chunks(text)) {
                            if (chunkEnd > chunkStart) {
                                out += TextChunk(index, segment.start, chunkStart, chunkEnd, matchBase)
                            }
                        }
                    }
                }
            }
            matchBase += matches.size
        }
        return out
    }

    /**
     * Item index holding global search match [globalIndex] (0-based over all segments'
     * matches), or -1 when there is no such match. The lazy list adds the header item
     * before these, so callers scroll to `index + 1`.
     */
    fun indexForGlobalMatch(
        segments: List<InlineMediaSegment>,
        segmentMatches: List<List<IntRange>>,
        items: List<Item>,
        globalIndex: Int,
    ): Int {
        if (globalIndex < 0) return -1
        var base = 0
        segments.forEachIndexed { index, segment ->
            val matches = segmentMatches.getOrElse(index) { emptyList() }
            if (globalIndex < base + matches.size) {
                val range = matches[globalIndex - base]
                val at = range.first
                return items.indexOfFirst { it is TextChunk && it.segmentIndex == index && at >= it.chunkStart && at < it.chunkEnd }
            }
            base += matches.size
        }
        return -1
    }

    /** Item index holding body offset [bodyOffset], or -1 when no text chunk covers it. */
    fun indexForBodyOffset(items: List<Item>, bodyOffset: Int): Int =
        items.indexOfFirst {
            it is TextChunk && bodyOffset >= it.segmentStart + it.chunkStart && bodyOffset < it.segmentStart + it.chunkEnd
        }

    /** Item index whose estimated pixel span [starts]..[starts]+[heights] contains [offsetPx]. */
    fun indexForPixelOffset(starts: IntArray, heights: IntArray, offsetPx: Int): Int {
        if (starts.isEmpty() || heights.isEmpty()) return -1
        val target = offsetPx.coerceAtLeast(0)
        var lo = 0
        var hi = starts.size - 1
        var ans = starts.size - 1
        while (lo <= hi) {
            val mid = (lo + hi) / 2
            if (starts[mid] <= target) { ans = mid; lo = mid + 1 } else hi = mid - 1
        }
        return ans
    }
}
