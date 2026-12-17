package com.zilo1002.cangxia.ui.templates

import android.graphics.Color

/**
 * 2.3.2 相框: the pictures a writer added with 「添加照片」 (「相框：」 lines) are framed and placed in the largest free
 * space of any template's drawing — the gap between its text / pictures. When no gap is tall enough, invisible lines
 * are added to the letter's text so a flowing template grows to make one (a fixed-size template keeps its size and the
 * frames shrink to the gap). The template itself is drawn exactly as before.
 */
object TplFrames {
    /** An invisible line (zero-width space): takes a row of the template's text, draws nothing. */
    const val SPACER = '\u200B'
    private const val WIDTH = 340f
    private const val SIDE = 26f
    private const val GAP = 10f
    private const val MIN_ROW = 90f
    private const val WANT_ROW = 170f
    private const val PER_ROW = 2

    /** Largest vertical gap (top, bottom) in dp between [bands] inside 0..[height], or null. */
    internal fun largestGap(bands: List<FloatArray>, height: Float): Pair<Float, Float>? {
        val sorted = bands.filter { it[1] > it[0] }.sortedBy { it[0] }
        if (sorted.isEmpty()) return 40f to height - 24f
        var best: Pair<Float, Float>? = null
        var cursor = sorted.first()[1]
        for (b in sorted.drop(1)) {
            if (b[0] > cursor && (best == null || b[0] - cursor > best.second - best.first)) best = cursor to b[0]
            cursor = maxOf(cursor, b[1])
        }
        val tail = height - 24f
        if (tail > cursor && (best == null || tail - cursor > best.second - best.first)) best = cursor to tail
        return best
    }

    /** Height in dp the frames want: rows of [PER_ROW] at [MIN_ROW] at least. */
    internal fun needed(count: Int): Float {
        val rows = (count + PER_ROW - 1) / PER_ROW
        return rows * MIN_ROW + (rows - 1) * GAP + 2 * GAP
    }

    fun draw(inner: TplRenderer, p: TplPainter, d: TplInput): Float {
        val need = needed(d.framePhotos.size)
        var input = d
        var gap: Pair<Float, Float>? = null
        var lastHeight = -1f
        var pad = 0
        for (attempt in 0 until 4) {
            val m = TplPainter(null, 1f).also { it.bands = ArrayList(); it.fontOverride = p.fontOverride; it.pageH = p.pageH }
            d.applyColors(m)
            val h = inner.draw(m, input)
            gap = largestGap(m.bands.orEmpty(), h)
            val room = gap?.let { it.second - it.first } ?: 0f
            if (room >= need || h <= lastHeight || attempt == 3) break
            lastHeight = h
            pad += ((need - room) / 16f).toInt() + 1
            input = d.withDoc(d.doc.copy(lines = d.doc.lines + List(pad) { SPACER.toString() }))
        }
        val height = inner.draw(p, input)
        val (top, bottom) = gap ?: return height
        place(p, d, top + GAP, bottom - GAP)
        return height
    }

    private fun place(p: TplPainter, d: TplInput, top: Float, bottom: Float) {
        val photos = d.framePhotos
        val rows = photos.chunked(PER_ROW)
        val rowH = ((bottom - top - (rows.size - 1) * GAP) / rows.size).coerceIn(40f, WANT_ROW)
        var y = top
        for (row in rows) {
            val cellW = (WIDTH - 2 * SIDE - (row.size - 1) * GAP) / row.size
            val w = minOf(cellW, rowH * 1.4f)
            val total = w * row.size + GAP * (row.size - 1)
            var x = (WIDTH - total) / 2
            for (bmp in row) {
                p.shadow(x, y, x + w, y + rowH, blur = 4f, off = 2f, alpha = 40)
                p.rect(x, y, x + w, y + rowH, fill = Color.WHITE, stroke = Color.argb(40, 0, 0, 0), strokeW = .8f)
                p.cover(bmp, x + 5f, y + 5f, w - 10f, rowH - 10f)
                x += w + GAP
            }
            y += rowH + GAP
        }
    }
}
