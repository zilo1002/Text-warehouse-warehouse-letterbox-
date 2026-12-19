package com.zilo1002.cangxia.ui.templates

import android.graphics.Bitmap
import com.zilo1002.cangxia.R
import com.zilo1002.cangxia.data.InlineMediaAnchors
import com.zilo1002.cangxia.data.templates.CollectionBook
import com.zilo1002.cangxia.util.tr

/*
 * 2.2.4 收集册: the still drawing of a collection — market cover, share picture and PDF. In the reader the same
 * pages turn like an album (CollectionAlbum). Each page is a card: the picture on the left, its words on the right.
 * Numbers are dp of the 340 dp design; more pages make the letter taller.
 */

private const val W = 340f

/** One page as drawn: its picture (null when none was chosen) and its words. */
internal data class CollectionPage(val photo: Bitmap?, val text: String, val photos: List<Bitmap> = listOfNotNull(photo), val videoCovers: Set<Int> = emptySet())

/** The pages of [d]: the letter's pages with their photos, or in the market the sample text with the sample pictures. */
internal fun collectionPages(d: TplInput): List<CollectionPage> {
    val entries = CollectionBook.shown(CollectionBook.parse(d.doc.raw))
    return entries.mapIndexed { k, e ->
        // 2.2.7: every picture of the page (up to 9), drawn as a grid in the same place.
        // 2.4.0: a video's first frame stands in for its cover here too (share picture and PDF included).
        val resolved = if (d.sample) emptyList() else e.anchors.mapNotNull { a -> d.doc.anchorPhotos[a]?.let { a to d.photo(it) } }
        // Indices run over the pictures actually drawn, so a missing cover cannot shift a later video's play mark.
        val pairs = resolved.filter { it.second != null }
        val photos = if (d.sample) listOfNotNull(d.photo(k)) else pairs.map { it.second!! }
        val videoCovers = if (d.sample) emptySet() else pairs.mapIndexedNotNull { idx, (a, _) -> if (e.isVideo(a)) idx else null }.toSet()
        CollectionPage(photos.firstOrNull(), InlineMediaAnchors.withoutTokens(e.text).trim(), photos, videoCovers)
    }
}

internal fun drawT26(p: TplPainter, d: TplInput): Float {
    val m = 22f
    val cardL = m; val cardR = W - m
    val photoS = 118f
    val textX = cardL + 12f + photoS + 14f
    val textW = cardR - 14f - textX
    val bodyFont = p.serif(12f)
    val numFont = p.sans(9.5f, 700)
    val pages = collectionPages(d).ifEmpty { listOf(CollectionPage(null, "")) }
    // The reader's album back scrolls to the full words; the still drawing (share / PDF) must not cut them at
    // 14 lines — the card grows instead, and TemplatePagination breaks it between lines.
    val wrapped = pages.map { pg -> p.wrap(pg.text, bodyFont, textW) }
    val heights = wrapped.map { lines -> maxOf(photoS + 24f, 40f + lines.size * 19f) }
    val top = 118f
    val gap = 14f
    val end = top + heights.sum() + gap * (pages.size - 1)
    val footerY = maxOf(566f, end + 24f)
    val h = maxOf(600f, footerY + 28f)

    if (d.drawBackground) p.warmPaper(p.pageH, Tv.PAPER, Tv.FIBRE, 26)
    p.text(m, 28f, d.name, p.serif(28f, 700), Tv.INK)
    p.text(W - m, 44f, tr(R.string.collection_page_count, pages.size), p.sans(10f, 500), Tv.SUB, "ra")
    p.line(m, 76f, W - m, 76f, Tv.RUST, 1.6f)
    val title = d.doc.title.ifEmpty { if (d.sample) d.hint("title") else "" }
    p.text(m, 86f, listOf(title, d.dotDate()).filter { it.isNotEmpty() }.joinToString(" \u00B7 "), p.serif(11f), Tv.SUB)

    var y = top
    pages.forEachIndexed { i, pg ->
        val ch = heights[i]
        // 2.4.4: PDF 按页写时只画当前条带里的卡片，条带外的整张跳过（画布本来就裁掉，阴影/图片/文字白算）。
        // 测量与记录时 canvas 为 null、不跳；留 16dp 余量让跨界卡片的阴影边完整画出。
        if (p.canvas != null && (y + ch < p.visibleTop - 16f || y > p.visibleBottom + 16f)) {
            y += ch + gap
            return@forEachIndexed
        }
        p.shadow(cardL, y, cardR, y + ch, 5f, 2f, 26, 8f)
        p.rect(cardL, y, cardR, y + ch, fill = Tv.CARD, stroke = Tv.LINE, strokeW = 1f, radius = 8f)
        // The picture, framed like a print; an empty frame until one is chosen.
        val px = cardL + 12f; val py = y + 12f
        p.rect(px - 3f, py - 3f, px + photoS + 3f, py + photoS + 3f, fill = Tv.FRAME, stroke = Tv.LINE, strokeW = .8f, radius = 3f)
        if (pg.photos.size > 1) {
            val (cols, rows) = CollectionBook.gridOf(pg.photos.size)
            val g = 2f
            val cw = (photoS - g * (cols - 1)) / cols; val chh = (photoS - g * (rows - 1)) / rows
            pg.photos.forEachIndexed { k, bmp ->
                val gx = px + (k % cols) * (cw + g); val gy = py + (k / cols) * (chh + g)
                p.cover(bmp, gx, gy, cw, chh, radius = 1f)
                if (k in pg.videoCovers) drawPlayMark(p, gx + cw / 2f, gy + chh / 2f, minOf(cw, chh) * 0.22f)
            }
        } else if (pg.photo != null) {
            p.cover(pg.photo, px, py, photoS, photoS, radius = 2f)
            if (0 in pg.videoCovers) drawPlayMark(p, px + photoS / 2f, py + photoS / 2f, photoS * 0.2f)
        } else drawPicturePlaceholder(p, px, py, photoS, photoS)
        p.text(textX, y + 14f, "%02d".format(i + 1), numFont, Tv.RUST)
        p.hline(textX, cardR - 14f, y + 30f, Tv.LINE, .7f)
        wrapped[i].forEachIndexed { k, line -> p.text(textX, y + 38f + k * 19f, line, bodyFont, Tv.INK) }
        y += ch + gap
    }
    p.text(W - m, footerY, d.name, p.serif(10.5f), Tv.SUB, "ra")
    return h
}

/** 2.4.0: the little play mark on a video cover (still drawing, share picture and PDF). */
internal fun drawPlayMark(p: TplPainter, cx: Float, cy: Float, r: Float) {
    val ink = TplPainter.hex("#B5523B")
    val fill = TplPainter.hex("#FBF8F2")
    p.circle(cx, cy, r, fill = fill)
    p.polygon(listOf(cx - r * 0.32f to cy - r * 0.45f, cx - r * 0.32f to cy + r * 0.45f, cx + r * 0.55f to cy), fill = ink)
}

/** An empty picture place: a pale frame with a small mountain-and-sun mark and 图片 under it. */
internal fun drawPicturePlaceholder(p: TplPainter, l: Float, t: Float, w: Float, h: Float) {
    p.rect(l, t, l + w, t + h, fill = TplPainter.hex("#EFE7DA"), stroke = TplPainter.hex("#CDBFAA"), strokeW = 1f, radius = 3f)
    val cx = l + w / 2; val cy = t + h / 2 - 6f
    val mark = TplPainter.hex("#B9AC97")
    p.polygon(listOf(cx - 18f to cy + 10f, cx - 6f to cy - 4f, cx + 2f to cy + 5f, cx + 8f to cy - 1f, cx + 18f to cy + 10f), fill = mark)
    p.circle(cx + 10f, cy - 10f, 3.5f, fill = mark)
    p.text(cx, cy + 16f, tr(R.string.template_image_placeholder), p.sans(9f, 500), mark, "ma")
}
