package com.zilo1002.cangxia.ui.templates

/**
 * 2.2.6 PDF 分页 for template letters (pure arithmetic, no Android): the template is no longer cut into fixed-height
 * slices. Its real content height is measured first (TplLayoutRecord), then:
 *
 * 1. it fits in one page → one page of the standard size;
 * 2. it is a little taller — up to [LONG_PAGE_LIMIT] (1.5) pages → ONE long page as tall as the content plus its
 *    margins: background, frame, signature and seal whole, nothing cut, nothing scaled;
 * 3. it is longer → standard pages in one PDF. A page breaks only where nothing is drawn across — between
 *    paragraphs or after a sentence (。！？… or a line that ends a paragraph), between whole 竖排 columns / blocks,
 *    never through a character, a picture, a rule or a box — and each page takes as much as fits. Every page keeps the
 *    template's frame: continuation pages get the drawing's top edge ([band] dp of background and frame) and every
 *    page its bottom edge. The last page may be a long page too (≤ 1.5 pages), so no page ends with a tiny tail; a
 *    page that would stay more than 40 % empty because the next unbreakable piece (a 竖排 block of columns, a picture)
 *    does not fit becomes a long page holding that piece whole.
 *
 * Sizes are dp of the 340 dp wide drawing; a page's height in dp is pageHeightPt × 340 / pageWidthPt.
 * Only page height and where pages break change: the template's font size, its vertical writing and type area never do.
 */
object TemplatePagination {
    /** "A little taller" means up to this many standard pages: such a letter is one long page. */
    const val LONG_PAGE_LIMIT = 1.5f

    /** Height (dp) of the top / bottom edge taken from the drawing's background and frame for each page. */
    const val BAND = 28f

    /** Space kept under the last content before the bottom edge (dp). */
    const val TAIL_PAD = 14f

    /** A page must take at least this share of its room before an earlier break is used (else rules relax). */
    const val MIN_FILL = .3f

    /**
     * A standard page filled less than this because the next unbreakable piece does not fit becomes a long page
     * (≤ [LONG_PAGE_LIMIT]) holding that piece whole, rather than leaving a large blank.
     */
    const val LONG_FILL = .6f

    /** Characters that end a sentence (a page may break after a line ending with one). */
    private const val SENTENCE_END = "。！？!?.…；;」』”\"）)：:"

    enum class Kind { SINGLE, LONG, PAGED, ORIGINAL }

    data class TextLine(val top: Float, val bottom: Float, val text: String, val inColumn: Boolean = false)

    /** One copy of a strip of the drawing onto a page: rows [srcTop, srcBottom) to [dstTop]; [chrome] = frame only. */
    data class Segment(val srcTop: Float, val srcBottom: Float, val dstTop: Float, val chrome: Boolean = false) {
        val height: Float get() = srcBottom - srcTop
    }

    data class Page(val heightDp: Float, val segments: List<Segment>, val long: Boolean = false)

    data class Plan(val kind: Kind, val pages: List<Page>, val contentHeight: Float)

    /** Where a page may break: spans that must not be cut, strict (whole sentences) and relaxed (whole lines). */
    class BreakMap(val strict: List<FloatArray>, val relaxed: List<FloatArray>) {
        /** The lowest allowed break in (lo, hi], or null. Strict first, then relaxed; never below lo + minAdvance. */
        fun breakIn(lo: Float, hi: Float, minAdvance: Float): Float? =
            lowestAllowed(strict, lo, hi, minAdvance) ?: lowestAllowed(relaxed, lo, hi, minAdvance)
    }

    /** Merges overlapping spans (sorted by top). */
    fun merge(spans: List<FloatArray>): List<FloatArray> {
        val sorted = spans.filter { it[1] > it[0] }.sortedBy { it[0] }
        val out = ArrayList<FloatArray>()
        for (sp in sorted) {
            val last = out.lastOrNull()
            if (last != null && sp[0] < last[1]) last[1] = maxOf(last[1], sp[1]) else out += floatArrayOf(sp[0], sp[1])
        }
        return out
    }

    /** Largest y in (lo + minAdvance, hi] not strictly inside a merged span. */
    fun lowestAllowed(merged: List<FloatArray>, lo: Float, hi: Float, minAdvance: Float): Float? {
        if (hi <= lo + minAdvance) return null
        var y = hi
        // Walk up: if y falls inside a span, move to that span's top (which is free, the spans being merged).
        for (sp in merged.asReversed()) {
            if (sp[0] >= y) continue
            if (sp[1] > y && sp[0] < y) y = sp[0]
            if (sp[1] <= y) break
        }
        return if (y > lo + minAdvance) y else null
    }

    /** Whether [line] ends a sentence or a paragraph (a page may break right after it). */
    fun endsSentence(line: String): Boolean {
        val t = line.trimEnd()
        return t.isEmpty() || t.last() in SENTENCE_END
    }

    /** Whether [line] starts a new paragraph (indented with full-width spaces). */
    fun startsParagraph(line: String): Boolean = line.startsWith("\u3000") || line.startsWith("  ")

    /**
     * Break spans from what the measuring pass found. Every text line, picture, column and small shape is whole in
     * both maps; the strict map also glues consecutive lines of one paragraph unless the first ends a sentence.
     */
    fun breakMap(keeps: List<FloatArray>, lines: List<TextLine>): BreakMap {
        val base = ArrayList<FloatArray>(keeps.size + lines.size)
        base += keeps.map { floatArrayOf(it[0], it[1]) }
        for (l in lines) base += floatArrayOf(l.top, l.bottom)
        val relaxed = merge(base)
        val glue = ArrayList<FloatArray>(base)
        val flow = lines.filter { !it.inColumn }
        for (i in 0 until flow.size - 1) {
            val a = flow[i]; val b = flow[i + 1]
            val h = a.bottom - a.top
            val sameFlow = b.top > a.top && b.top - a.bottom <= 1.2f * h
            if (sameFlow && !endsSentence(a.text) && !startsParagraph(b.text)) glue += floatArrayOf(a.top, b.bottom)
        }
        return BreakMap(merge(glue), relaxed)
    }

    /**
     * The pages for a drawing [totalH] dp tall whose content ends at [contentBottom], on pages [pageH] dp tall.
     * [original] (原版输出) gives one page of the whole drawing, exactly as it is shown.
     */
    fun plan(
        totalH: Float, contentBottom: Float, pageH: Float, map: BreakMap, original: Boolean = false, band: Float = BAND,
        /** 2.2.9: the pictures (top, bottom), for the picture rule of [pictureBreak]. */
        pictures: List<FloatArray> = emptyList(),
    ): Plan {
        if (original || pageH <= 0f) return Plan(Kind.ORIGINAL, listOf(Page(totalH, listOf(Segment(0f, totalH, 0f)), long = true)), totalH)
        // The real height: the content and a little room, then the drawing's bottom edge (frame, margin).
        val cEnd = minOf(totalH - band, maxOf(contentBottom + TAIL_PAD, band * 2)).coerceAtLeast(0f)
        val realH = cEnd + band
        val bottomBand = Segment(totalH - band, totalH, 0f, chrome = true)
        fun withBottom(page: List<Segment>, h: Float) = page + bottomBand.copy(dstTop = h - band)
        if (realH <= pageH + .5f) {
            // 1. One standard page: the content, background filling the rest, the bottom edge at the page foot.
            val segs = ArrayList<Segment>()
            segs += Segment(0f, cEnd, 0f)
            segs += filler(cEnd, pageH - band, cEnd, totalH, band)
            return Plan(Kind.SINGLE, listOf(Page(pageH, withBottom(segs, pageH))), realH)
        }
        if (realH <= pageH * LONG_PAGE_LIMIT) {
            // 2. One long page, exactly as tall as the content and its margins.
            return Plan(Kind.LONG, listOf(Page(realH, withBottom(listOf(Segment(0f, cEnd, 0f)), realH), long = true)), realH)
        }
        // 3. Standard pages, each filled to its last allowed break.
        val pages = ArrayList<Page>()
        var pos = 0f
        while (pos < cEnd - .5f && pages.size < 200) {
            val first = pages.isEmpty()
            val top = if (first) 0f else band
            val room = pageH - top - band
            val remaining = cEnd - pos
            if (!first && top + remaining + band <= pageH * LONG_PAGE_LIMIT && pictureBreak(pos, cEnd, room, pictures, map) >= cEnd - .5f) {
                // The rest fits on one last page (a long one when taller than a standard page).
                val h = maxOf(pageH, top + remaining + band)
                val segs = ArrayList<Segment>()
                segs += Segment(0f, band, 0f, chrome = true)
                segs += Segment(pos, cEnd, top)
                segs += filler(top + remaining, h - band, cEnd, totalH, band)
                pages += Page(h, withBottom(segs, h), long = h > pageH + .5f)
                pos = cEnd
                break
            }
            var br = map.breakIn(pos, pos + room, room * MIN_FILL)
            var h = pageH
            if (br == null || br - pos < room * LONG_FILL) {
                // The next unbreakable piece (a 竖排 block, a picture, a long sentence) does not fit and the page would
                // stay largely empty, or be cut: take it whole on a long page instead (still ≤ 1.5 pages).
                val longRoom = pageH * LONG_PAGE_LIMIT - top - band
                val alt = map.breakIn(pos, pos + longRoom, room * MIN_FILL)
                if (alt != null && alt - pos > room && (br == null || alt > br)) { br = alt; h = top + (alt - pos) + band }
            }
            // 2.2.9: never cut: with nothing breakable in reach the page grows to the end of the piece at its foot.
            var end = br ?: spanEnd(map.relaxed, pos + room)
            end = pictureBreak(pos, end, room, pictures, map)
            // 2.3.1: a piece taller than [MAX_PIECE_PAGES] pages (a frame round everything, one endless block) is cut
            // at the page foot after all — kept whole it made one giant page past what a PDF page may hold.
            if (end - pos > pageH * MAX_PIECE_PAGES - top - band) {
                end = minOf(cEnd, map.breakIn(pos, pos + room, room * MIN_FILL) ?: (pos + room))
                h = pageH
            }
            // Always move on, so pagination ends whatever the drawing holds.
            if (end <= pos + .5f) end = minOf(cEnd, pos + room).coerceAtLeast(pos + 1f)
            if (end - pos > room + .5f) h = maxOf(h, top + (end - pos) + band)
            else if (h > pageH + .5f && top + (end - pos) + band < h) h = maxOf(pageH, top + (end - pos) + band)
            val segs = ArrayList<Segment>()
            if (!first) segs += Segment(0f, band, 0f, chrome = true)
            segs += Segment(pos, end, top)
            segs += filler(top + (end - pos), h - band, end, totalH, band)
            pages += Page(h, withBottom(segs, h), long = h > pageH + .5f)
            pos = end
        }
        return Plan(Kind.PAGED, pages, realH)
    }

    /** 2.3.1: an unbreakable piece is kept whole on one page only up to this many standard pages tall. */
    const val MAX_PIECE_PAGES = 4f

    /** A picture taller than this share of a page's room is "large": it gets a page of its own. */
    const val LARGE_PICTURE = .5f

    /** At most this many small pictures share a page. */
    const val PICTURES_PER_PAGE = 2

    /** The bottom of the merged span holding [y] (y itself when it is free). */
    fun spanEnd(merged: List<FloatArray>, y: Float): Float {
        for (sp in merged) if (sp[0] < y && sp[1] > y) return sp[1]
        return y
    }

    /**
     * 2.2.9 picture rule for a page from [pos] that would end at [end]: a large picture (taller than [LARGE_PICTURE]
     * of the room) stands alone — the page breaks before it when something is above it, else right after it; small
     * pictures go at most [PICTURES_PER_PAGE] to a page (the page breaks before the next one). A picture is never cut.
     */
    fun pictureBreak(pos: Float, end: Float, room: Float, pictures: List<FloatArray>, map: BreakMap): Float {
        if (pictures.isEmpty()) return end
        val onPage = pictures.filter { it[0] >= pos - .5f && it[0] < end - .5f }.sortedBy { it[0] }
        var out = end
        var small = 0
        for (p in onPage) {
            if (p[0] >= out - .5f) break
            val large = p[1] - p[0] > room * LARGE_PICTURE
            val free = p[0] > pos + .5f && map.relaxed.none { it[0] < p[0] - .25f && it[1] > p[0] + .25f }
            if (large) {
                out = if (free) p[0] else maxOf(spanEnd(map.relaxed, p[1]), p[1])
                break
            }
            small++
            if (small > PICTURES_PER_PAGE && free) { out = p[0]; break }
        }
        // A picture is never cut at the page foot.
        for (p in pictures) if (p[0] < out - .25f && p[1] > out + .25f) out = if (p[0] > pos + .5f) p[0] else spanEnd(map.relaxed, p[1])
        return if (out > pos + .5f) out else end
    }

    /**
     * Background-and-frame rows (chrome) filling a page from [from] to [to]: taken from the drawing just after
     * [srcFrom] (so the frame's sides run on), repeated when the gap is taller than what is there.
     */
    private fun filler(from: Float, to: Float, srcFrom: Float, totalH: Float, band: Float): List<Segment> {
        val out = ArrayList<Segment>()
        var dst = from
        val lo = band
        val hi = (totalH - band).coerceAtLeast(lo + 1f)
        var src = srcFrom.coerceIn(lo, hi)
        var guard = 0
        while (to - dst > .25f && guard++ < 400) {
            if (src >= hi - .25f) src = lo
            val take = minOf(to - dst, hi - src)
            out += Segment(src, src + take, dst, chrome = true)
            dst += take; src += take
        }
        return out
    }

    /** A page's height in dp of the 340 dp drawing for a page [widthPt] × [heightPt]. */
    fun pageHeightDp(widthPt: Int, heightPt: Int): Float = heightPt * 340f / widthPt

    /** Keep-together limit for shapes on such pages: a box taller than this is a frame (it may span pages). */
    fun keepMaxFor(pageH: Float, band: Float = BAND): Float = minOf(360f, (pageH - 2 * band) * .85f)
}
