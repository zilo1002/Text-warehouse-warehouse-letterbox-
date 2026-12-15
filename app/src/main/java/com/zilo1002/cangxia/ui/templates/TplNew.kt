package com.zilo1002.cangxia.ui.templates

import android.graphics.RectF
import com.zilo1002.cangxia.R
import com.zilo1002.cangxia.util.tr

/*
 * 2.2.0 模板市集: the three templates in the new visual system, drawn as scripts/art3.py draws them
 * (n01 清单, n09 入场券, n20 观影手记). Numbers are the drawing's dp; content that can grow pushes what follows down.
 */

private const val W = 340f

/** Text, or its grey hint in the market. */
internal fun TplInput.orHint(key: String, value: String = value(key)): String = value.ifEmpty { if (sample) hint(key) else "" }

/** 2.2.2: a field that has a printed default in the drawing (stamp, masthead, …): the writer's text, else the default. */
internal fun TplInput.fieldOr(key: String, default: String): String = value(key).trim().ifEmpty { default }

/** 01 清单 (art3.n01). */
internal fun drawT01(p: TplPainter, d: TplInput): Float {
    val m = 24f
    val items = d.checklist()
    val itemFont = p.serif(13.5f)
    val textW = (W - 2 * m) - 44f - 18f
    val rows = items.map { (t, _) -> p.wrap(t, itemFont, textW).ifEmpty { listOf("") } }
    val rowH = rows.map { 48f + (it.size - 1) * 13.5f * 1.5f }
    val cardH = 18f + rowH.sum() + 14f
    val cardTop = 178f
    val footerY = maxOf(564f, cardTop + cardH + 18f)
    val h = maxOf(600f, footerY + 36f)

    if (d.drawBackground) p.warmPaper(p.pageH, Tv.PAPER, Tv.FIBRE, 41)
    d.art("basket")?.let { il ->
        val w = 92f; val ih = w * il.height / il.width
        p.cover(il, W - m - 96f, 78f - ih, w, ih)
    }
    p.text(m, 34f, d.name, p.serif(30f, 700), Tv.INK)
    p.line(m, 84f, W - m, 84f, Tv.RUST, 1.6f)
    val subtitle = listOf(d.doc.title.ifEmpty { if (d.sample) d.hint("title") else "" }, d.shortDate()).filter { it.isNotEmpty() }.joinToString(" · ")
    p.text(m, 94f, subtitle, p.serif(11f), Tv.SUB)
    val marked = items.filter { it.second != null }
    val done = marked.count { it.second == true }
    p.text(m, 130f, tr(R.string.template_done), p.serif(10.5f), Tv.SUB)
    p.text(W - m, 130f, "$done / ${marked.size}", p.serif(10.5f), Tv.SUB, "ra")
    p.rect(m, 150f, W - m, 158f, fill = Tv.LINE, radius = 4f)
    if (marked.isNotEmpty() && done > 0) p.rect(m, 150f, m + (W - 2 * m) * done / marked.size, 158f, fill = Tv.GREEN, radius = 4f)

    p.rect(m, cardTop, W - m, cardTop + cardH, fill = Tv.CARD, stroke = Tv.LINE, strokeW = 1f, radius = 8f)
    var y = cardTop + 18f
    var markIndex = 0
    items.forEachIndexed { i, (_, checked) ->
        val cx = m + 24f; val cy = y + 12f
        if (checked != null) {
            p.circle(cx, cy, 9f, fill = if (checked) Tv.GREEN else null, stroke = Tv.GREEN, strokeW = 1.4f)
            if (checked) p.polyline(listOf(cx - 4f to cy, cx - 1f to cy + 4f, cx + 5f to cy - 4f), Tv.CARD, 1.8f)
            p.taps += RectF(m, y - 6f, W - m, y + rowH[i] - 6f) to markIndex
            markIndex++
        }
        var ly = y
        rows[i].forEachIndexed { k, line ->
            val wdt = p.text(m + 44f, ly, line, itemFont, if (checked == true) Tv.SUB else Tv.INK)
            if (checked == true) p.hline(m + 42f, m + 46f + wdt, ly + 13f, Tv.SUB, .9f)
            if (k < rows[i].size - 1) ly += 13.5f * 1.5f
        }
        if (i != items.size - 1) p.hline(m + 44f, W - m - 18f, y + rowH[i] - 10f, Tv.LINE, .8f)
        y += rowH[i]
    }
    p.text(m, footerY, tr(R.string.template_01_hint), p.serif(10.5f), Tv.SUB)
    p.text(W - m, footerY, "${d.template.id} · ${d.name}", p.serif(10.5f), Tv.SUB, "ra")
    return h
}

/** 09 入场券 (art3.n09). */
internal fun drawT09(p: TplPainter, d: TplInput): Float {
    val m = 20f
    val tkL = m; val tkT = 34f; val tkW = W - 2 * m; val tkH = 360f
    val note = d.doc.text
    val noteFont = p.serif(12f)
    val photo = d.photo(0)
    val photoBottom = if (photo != null) 404f + 162f + 8f else tkT + tkH
    val noteH = if (note.isEmpty()) 0f else p.wrap(note, noteFont, W - 2 * m).size * 12f * 1.7f + 18f
    val h = maxOf(600f, photoBottom + noteH + 24f)
    if (d.drawBackground) p.warmPaper(p.pageH, Tv.PAPER, Tv.FIBRE, 42)

    p.shadow(tkL, tkT, tkL + tkW, tkT + tkH, 6f, 3f, 40, 10f)
    val cut = 232f
    p.layer {
        p.rect(tkL, tkT, tkL + tkW, tkT + tkH, fill = Tv.CARD, stroke = TplPainter.hex("#C9B9A6"), strokeW = 1f, radius = 10f)
        p.text(tkL + 18f, tkT + 18f, d.name, p.serif(26f, 700), Tv.RUST)
        p.text(tkL + 18f, tkT + 60f, d.doc.title.ifEmpty { if (d.sample) d.hint("title") else "" }, p.serif(12f), Tv.INK)
        var y = tkT + 92f
        for (key in listOf("date", "venue", "time", "seat", "price")) {
            p.text(tkL + 18f, y, d.label(key), p.serif(10.5f), Tv.SUB)
            p.text(tkL + 78f, y - 1f, d.orHint(key), p.serif(12.5f), Tv.INK)
            y += 26f
        }
        var x = tkL + 14f
        while (x < tkL + tkW - 10f) { p.oval(x, tkT + cut - 1.4f, x + 2.8f, tkT + cut + 1.4f, fill = Tv.LINE); x += 10f }
        p.barcode(tkL + 18f, tkL + tkW - 18f, tkT + 252f, 60f, Tv.INK, 12)
        val number = d.value("number").ifEmpty { d.format("yyyyMMdd") + "%04d".format((d.doc.date / 60_000 % 10_000).toInt()) }
        p.text(tkL + 18f, tkT + 322f, "No. $number", p.serif(10.5f), Tv.SUB)
        p.punch(tkL, tkT + cut, 10f)
        p.punch(tkL + tkW, tkT + cut, 10f)
    }
    p.ringStamp(W - m - 52f, 98f, 34f, d.fieldOr("stamp", tr(R.string.template_stamp_memorial)), Tv.RUST, -8f)

    if (photo != null) {
        val pw = 210f + 12f; val ph = 150f + 12f
        p.tape(W / 2 + 10f, 410f, 70f, 18f, -4f, TplPainter.argb(181, 82, 59, 90))
        val px = (W - pw) / 2 + 18f; val py = 404f
        p.rotated(px + pw / 2, py + ph / 2, 3f) {
            p.shadow(px, py, px + pw, py + ph, 6f, 4f, 60, 4f)
            p.rect(px, py, px + pw, py + ph, fill = Tv.FRAME, radius = 4f)
            p.cover(photo, px + 6f, py + 6f, 210f, 150f)
        }
        p.tape(W / 2 + 20f, 414f, 70f, 18f, -4f, TplPainter.argb(222, 205, 180, 200))
    }
    if (note.isNotEmpty()) p.para(m, photoBottom + 12f, note, noteFont, Tv.INK, W - 2 * m, 1.7f)
    return h
}

/** 20 观影手记 (art3.n20). */
internal fun drawT20(p: TplPainter, d: TplInput): Float {
    val m = 22f
    val photo = d.photo(0)
    val shift = if (photo != null) 0f else -222f
    val quote = d.orHint("line")
    val note = d.doc.text.ifEmpty { if (d.sample) d.hint("note") else "" }
    val qFont = p.serif(13.5f, 500); val nFont = p.serif(11f)
    val boxW = W - 2 * m
    val qLines = if (quote.isEmpty()) emptyList() else p.wrap("\u201C$quote\u201D", qFont, boxW - 32f)
    val nLines = if (note.isEmpty()) emptyList() else p.wrap(note, nFont, boxW - 32f)
    val boxH = maxOf(106f, 36f + qLines.size * 13.5f * 1.6f + (if (nLines.isEmpty()) 0f else 12f + nLines.size * 11f * 1.7f) + 14f)
    val boxTop = 252f + shift + 84f + 52f + 40f
    val footerY = maxOf(576f, boxTop + boxH + 24f)
    val h = maxOf(600f, footerY + 24f)
    if (d.drawBackground) p.warmPaper(p.pageH, Tv.PAPER, Tv.FIBRE, 43)

    if (photo != null) {
        val pw = W - 2 * m; val ph = 196f + 12f
        p.tape(W / 2, 30f, 84f, 20f, 2f, TplPainter.argb(47, 93, 74, 80))
        p.rotated(m + pw / 2, 30f + ph / 2, 1f) {
            p.shadow(m, 30f, m + pw, 30f + ph, 6f, 4f, 55, 4f)
            p.rect(m, 30f, m + pw, 30f + ph, fill = Tv.FRAME, radius = 4f)
            p.cover(photo, m + 6f, 36f, pw - 12f, 196f)
        }
        p.tape(W / 2, 30f, 84f, 20f, 2f, TplPainter.argb(200, 215, 200, 190))
    }
    var y = 252f + shift
    p.text(m, y, d.name, p.serif(26f, 700), Tv.INK)
    p.line(m, y + 46f, W - m, y + 46f, Tv.RUST, 1.6f)
    val film = d.doc.title.ifEmpty { if (d.sample) d.hint("title") else "" }
    val sub = listOf(if (film.isEmpty()) "" else "\u300A$film\u300B", d.dotDate(), d.orHint("times")).filter { it.isNotEmpty() }.joinToString(" · ")
    p.text(m, y + 54f, sub, p.serif(11f), Tv.SUB)
    y += 84f
    for (key in listOf("cinema", "company")) {
        p.text(m, y, d.label(key), p.serif(10.5f), Tv.SUB)
        p.text(m + 56f, y - 1f, d.orHint(key), p.serif(12.5f), Tv.INK)
        y += 26f
    }
    p.text(m, y + 4f, d.label("rating"), p.serif(10.5f), Tv.SUB)
    val rating = ratingOf(d.orHint("rating"))
    for (k in 0 until 5) {
        val cx = m + 66f + k * 22f; val cy = y + 12f
        if (k < rating) p.star(cx, cy, 8f, Tv.RUST) else p.star(cx, cy, 8f, null, Tv.RUST, 1f)
    }
    y += 40f
    p.rect(m, y, m + boxW, y + boxH, fill = Tv.CARD, stroke = Tv.LINE, strokeW = 1f, radius = 8f)
    p.text(m + 16f, y + 12f, d.label("line"), p.serif(11f, 600), Tv.GREEN)
    var ty = y + 36f
    qLines.forEach { p.text(m + 16f, ty, it, qFont, Tv.INK); ty += 13.5f * 1.6f }
    if (nLines.isNotEmpty()) {
        ty = maxOf(ty + 12f - 13.5f * 1.6f + 13.5f * 1.6f, y + 70f)
        nLines.forEach { p.text(m + 16f, ty, it, nFont, Tv.SUB); ty += 11f * 1.7f }
    }
    p.ringStamp(W - m - 34f, 268f + shift, 24f, d.fieldOr("stamp", tr(R.string.template_stamp_seen)), Tv.GREEN, 10f)
    p.text(W - m, footerY, d.name, p.serif(10.5f), Tv.SUB, "ra")
    return h
}

/** ★★★★☆, "4", "4/5" or "4 星" → 4 (0–5). */
internal fun ratingOf(raw: String): Int {
    val stars = raw.count { it == '\u2605' }
    if (stars > 0) return stars.coerceAtMost(5)
    return raw.firstOrNull { it.isDigit() }?.digitToInt()?.coerceIn(0, 5) ?: 0
}
