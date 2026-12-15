package com.zilo1002.cangxia.ui.templates

import android.graphics.Bitmap
import android.graphics.ColorMatrix
import android.graphics.ColorMatrixColorFilter
import com.zilo1002.cangxia.R
import com.zilo1002.cangxia.data.ChoiceMarks
import com.zilo1002.cangxia.data.chineseNumber
import com.zilo1002.cangxia.util.tr
import java.time.Instant
import java.time.ZoneId
import kotlin.math.ceil

/*
 * 2.2.0 模板市集: the templates kept in their earlier drawings (scripts/art2.py t04, t12, t13, t15–t19, t23–t25),
 * at the drawing's dp. Text that can grow pushes what follows down; the page is never shorter than the drawing.
 */

private const val W = 340f
private val INKW = TplPainter.hex("#4A4540")
private val SUBW = TplPainter.hex("#9B8F84")
private val ROSE = TplPainter.hex("#B9786E")
private val SAGE = TplPainter.hex("#7E9A86")

private fun TplInput.v(key: String) = orHint(key)
private fun TplInput.titleOrHint() = doc.title.ifEmpty { if (sample) hint("title") else "" }
private fun TplInput.textLines() = doc.lines.filter { it.isNotBlank() }
private fun TplInput.zone() = Instant.ofEpochMilli(doc.date).atZone(ZoneId.systemDefault())

/** A photo drawn in a frame of [frame] colour, rotated by a PIL angle, with the drawings' soft shadow. */
private fun TplPainter.framedPhoto(
    bmp: Bitmap?, l: Float, t: Float, w: Float, h: Float, frame: Int, inset: Float, pilAngle: Float,
    shadowBlur: Float = 6f, shadowOff: Float = 4f, shadowAlpha: Int = 60, cx: Float = .5f, cy: Float = .5f,
    extra: (TplPainter.() -> Unit)? = null,
) = rotated(l + w / 2, t + h / 2, -pilAngle) {
    shadow(l, t, l + w, t + h, shadowBlur, shadowOff, shadowAlpha)
    rect(l, t, l + w, t + h, fill = frame)
    cover(bmp, l + inset, t + inset, w - 2 * inset, h - 2 * inset, cx, cy)
    extra?.invoke(this)
}

/** 04 阅读摘录 (art2.t04). */
internal fun drawT04(p: TplPainter, d: TplInput): Float {
    val bg = TplPainter.hex("#FBF8F2"); val m = 30f
    val quoteFont = p.sans(15f, 300)
    val quote = d.doc.text.ifEmpty { if (d.sample) d.template.sample(d.lang).body.lines().last() else "" }
    val quoteEnd = 300f + p.wrap(quote, quoteFont, W - 2 * m - 10f).size * 15f * 1.9f
    val noteFont = p.sans(11f, 300)
    val noteLines = p.wrap(d.v("note"), noteFont, W - 2 * m - 28f)
    val boxY = maxOf(430f, quoteEnd + 16f)
    val boxH = maxOf(96f, 34f + noteLines.size * 11f * 1.7f + 14f)
    val tagsY = maxOf(556f, boxY + boxH + 30f)
    val h = maxOf(600f, tagsY + 44f)
    if (d.drawBackground) {
        p.canvas?.drawColor(bg)
        d.photo(0)?.let { p.cover(it, 0f, 0f, W, 210f, .5f, .55f); p.fadeToColor(0f, 0f, W, 210f, .6f, bg) }
        p.grain(p.pageH, 5)
    } else d.photo(0)?.let { p.cover(it, 0f, 0f, W, 210f, .5f, .55f); p.fadeToColor(0f, 0f, W, 210f, .6f, bg) }
    p.polygon(listOf(W - 54f to 0f, W - 38f to 0f, W - 38f to 54f, W - 46f to 46f, W - 54f to 54f), fill = TplPainter.argb(185, 120, 110, 230))
    val title = d.titleOrHint()
    p.text(m, 206f, if (title.isEmpty()) "" else "\u300A$title\u300B", p.sans(19f), INKW)
    val aw = p.text(m, 238f, d.v("author"), p.sans(11f, 300), ROSE)
    val page = d.v("page")
    if (page.isNotEmpty()) p.text(m + aw + 11f, 236f, "\u00B7  " + (if (page.all { it.isDigit() }) "p.$page" else page), p.instrument(14f), ROSE)
    p.text(m - 4f, 262f, "\u201C", p.instrument(64f), TplPainter.argb(185, 120, 110, 140))
    p.para(m + 6f, 300f, quote, quoteFont, INKW, W - 2 * m - 10f, 1.9f)
    p.rect(m, boxY, W - m, boxY + boxH, fill = TplPainter.hex("#F4E9E4"), radius = 6f)
    p.text(m + 14f, boxY + 12f, d.label("note"), p.sans(9.5f, 500), ROSE)
    var ny = boxY + 34f
    noteLines.forEach { p.text(m + 14f, ny, it, noteFont, INKW); ny += 11f * 1.7f }
    val tags = d.doc.tags.ifEmpty { if (d.sample) listOf(tr(R.string.template_04_tag1), tr(R.string.template_04_tag2)) else emptyList() }
    p.text(m, tagsY, tags.joinToString("   ") { "# $it" }, p.sans(9.5f, 300), SUBW)
    return h
}

/** Characters of the 竖排 columns: each body line, wrapped at [perColumn] characters. */
internal fun verticalColumns(lines: List<String>, perColumn: Int): List<String> =
    lines.flatMap { line -> if (line.isEmpty()) listOf("") else line.chunked(perColumn) }

/** 12 竖排信笺 (art2.t12). */
internal fun drawT12(p: TplPainter, d: TplInput): Float {
    val paper = TplPainter.hex("#F4EFE3"); val red = TplPainter.argb(176, 58, 46, 150); val ink = TplPainter.hex("#2F2A26")
    val x0 = 34f; val x1 = W - 34f; val gridH = 318f; val cols = 9; val cw = (x1 - x0) / cols
    val f = p.sans(14f, 300); val pitch = 14f * 1.22f
    val perColumn = ((gridH - 10f) / pitch).toInt()
    val body = d.doc.lines.ifEmpty { if (d.sample) d.template.sample(d.lang).body.lines() else emptyList() }
    val dateLine = "\u3000\u3000\u3000" + d.letterDate()
    val columns = verticalColumns(body, perColumn) + dateLine
    val blocks = maxOf(1, ceil(columns.size / cols.toFloat()).toInt())
    val h = maxOf(600f, 250f + blocks * (gridH + 24f) + 8f)
    if (d.drawBackground) p.canvas?.drawColor(paper)
    d.art("plum")?.let { p.cover(it, 0f, 0f, W, 256f, 0f, 0f); p.fadeToColor(0f, 0f, W, 256f, .9f, paper) }
    if (d.drawBackground) p.grain(p.pageH, 5)
    for (b in 0 until blocks) {
        val y0 = 250f + b * (gridH + 24f); val y1 = y0 + gridH
        p.rect(x0, y0, x1, y1, stroke = red, strokeW = 1.2f)
        for (k in 1 until cols) p.line(x0 + k * cw, y0, x0 + k * cw, y1, red, 1f)
        for (i in 0 until cols) {
            val text = columns.getOrNull(b * cols + i) ?: break
            p.vtext(x1 - cw * (i + .5f), y0 + 10f, text, f, ink, 1.22f)
        }
        if (b == blocks - 1) p.seal(x0 + cw * .5f, y1 - 26f, 30f, TplPainter.argb(178, 52, 40, 230), tr(R.string.template_seal_cangxia))
    }
    return h
}

/** 十二月十五日 for Chinese / Japanese, the short date otherwise. */
private fun TplInput.letterDate(): String {
    val z = zone()
    return if (lang.startsWith("zh") || lang == "ja") chineseNumber(z.monthValue) + "\u6708" + chineseNumber(z.dayOfMonth) + "\u65E5" else shortDate()
}

/** 13 明信片 (art2.t13). */
internal fun drawT13(p: TplPainter, d: TplInput): Float {
    val fw = W - 56f; val fh = (fw * 2 * .66f).toInt() / 2f
    val bodyFont = p.sans(9.5f, 300)
    val text = d.doc.text
    val bodyLines = p.wrap(text, bodyFont, fw * .56f - 26f)
    val backH = maxOf(fh, 40f + bodyLines.size * 9.5f * 1.75f + 16f)
    val h = maxOf(600f, 300f + backH + 40f)
    if (d.drawBackground) { p.canvas?.drawColor(TplPainter.hex("#E6E9EA")); p.grain(p.pageH, 6) }
    val photo = d.photo(0)
    p.framedPhoto(photo, 26f, 36f, fw, fh, TplPainter.hex("#FBFAF5"), 8f, 3f)
    p.rotated(28f + fw / 2, 300f + backH / 2, 2f) {
        p.shadow(28f, 300f, 28f + fw, 300f + backH, 6f, 4f, 60)
        val l = 28f; val t = 300f
        p.rect(l, t, l + fw, t + backH, fill = TplPainter.hex("#FBF8F0"))
        p.text(l + 14f, t + 10f, "POST CARD", p.instrument(15f), SAGE)
        p.line(l + fw * .56f, t + 34f, l + fw * .56f, t + backH - 16f, TplPainter.argb(126, 154, 134, 140), 1f)
        var y = t + 40f
        bodyLines.forEach { p.text(l + 14f, y, it, bodyFont, INKW); y += 9.5f * 1.75f }
        val sx = l + fw - 64f; val sy = t + 12f
        p.rect(sx, sy, sx + 48f, sy + 58f, stroke = ROSE, strokeW = 1f)
        p.cover(photo, sx + 4f, sy + 4f, 40f, 50f, .85f, .3f)
        for (k in 0 until 3) p.line(l + fw * .6f, t + 100f + k * 22f, l + fw - 14f, t + 100f + k * 22f, TplPainter.argb(155, 143, 132, 160), 1f)
        p.text(l + fw * .6f, t + 80f, listOf(d.label("to"), d.v("to")).filter { it.isNotEmpty() }.joinToString(" "), p.sans(9f, 300), INKW)
    }
    p.postmark(W - 132f, 330f, 30f, TplPainter.argb(185, 120, 110, 170), d.v("place").uppercase(), d.dotDate(), p.inter(8f, 600), p.inter(6f))
    return h
}

/** A 借书卡 row: (borrowed, title, returned) from "11.02 书名 11.20". */
internal fun libraryRow(line: String): Triple<String, String, String> {
    val parts = line.trim().split(Regex("\\s+"))
    val date = Regex("^[0-9][0-9./\\-]*$")
    if (parts.isEmpty()) return Triple("", "", "")
    val first = parts.first().takeIf { date.matches(it) }.orEmpty()
    val rest = if (first.isNotEmpty()) parts.drop(1) else parts
    val last = rest.lastOrNull()?.takeIf { rest.size > 1 && date.matches(it) }.orEmpty()
    val title = (if (last.isNotEmpty()) rest.dropLast(1) else rest).joinToString(" ")
    return Triple(first, title, last)
}

/** 15 借书卡 (art2.t15). */
internal fun drawT15(p: TplPainter, d: TplInput): Float {
    val rowsText = d.textLines().map(::libraryRow)
    val rows = rowsText + List(maxOf(0, 5 - rowsText.size)) { Triple("", "", "") }
    val cardT = 70f; val cardL = 30f; val cw = W - 60f
    val pocketY = cardT + 80f + rows.size * 46f + 20f
    val cardH = pocketY - cardT + 100f
    val h = maxOf(600f, pocketY + 170f + 30f)
    if (d.drawBackground) { p.canvas?.drawColor(TplPainter.hex("#93A3A8")); p.grain(p.pageH, 8) }
    val ink = TplPainter.hex("#2F2B26"); val pur = TplPainter.argb(92, 70, 140, 200); val blue = TplPainter.argb(120, 150, 190, 140)
    p.rotated(cardL + cw / 2, cardT + cardH / 2, -2f) {
        p.shadow(cardL, cardT, cardL + cw, cardT + cardH, 5f, 3f, 60)
        p.rect(cardL, cardT, cardL + cw, cardT + cardH, fill = TplPainter.hex("#F4EEDC"))
        val l = cardL; val t = cardT
        p.text(l + 16f, t + 14f, d.name, p.sans(18f, 700), ink)
        p.text(l + cw - 16f, t + 20f, "LIBRARY CARD", p.mono(10f), TplPainter.hex("#7A715F"), "ra")
        val cols = floatArrayOf(16f, 84f, cw - 84f, cw - 16f)
        p.hline(l + 16f, l + cw - 16f, t + 52f, ink, 1.2f)
        listOf(R.string.template_15_out, R.string.template_15_book, R.string.template_15_back).forEachIndexed { i, res ->
            p.text(l + cols[i] + 4f, t + 58f, tr(res), p.sans(9.5f, 500), ink)
        }
        p.hline(l + 16f, l + cw - 16f, t + 80f, ink, .8f)
        var y = t + 80f
        for ((a, b, c) in rows) {
            y += 46f
            p.hline(l + 16f, l + cw - 16f, y, blue, .8f)
            val titleLines = p.wrap(b, p.sans(12f, 300), cols[2] - cols[1] - 8f).take(2)
            titleLines.forEachIndexed { k, s -> p.text(l + cols[1] + 4f, y - 30f + k * 14f - (titleLines.size - 1) * 7f, s, p.sans(12f, 300), ink) }
            for ((txt, x) in listOf(a to cols[0], c to cols[2])) if (txt.isNotEmpty()) {
                val ang = java.util.Random(txt.hashCode().toLong()).nextFloat() * 12f - 6f
                p.rotated(l + x + 34f, y - 22f, -ang) { p.text(l + x + 34f, y - 22f, txt, p.mono(12f, true), pur, "mm") }
            }
        }
        for (x in floatArrayOf(cols[1], cols[2])) p.line(l + x, t + 52f, l + x, y, blue, 1f)
    }
    val pw = W - 40f
    p.shadow(20f, pocketY, 20f + pw, pocketY + 170f, 6f, -2f, 80)
    p.rect(20f, pocketY, 20f + pw, pocketY + 170f, fill = TplPainter.hex("#B88B5C"))
    p.text(20f + pw / 2, pocketY + 70f, tr(R.string.template_15_pocket), p.sans(14f, 700), TplPainter.argb(250, 240, 220, 220), "mm")
    p.text(20f + pw / 2, pocketY + 96f, tr(R.string.template_15_due), p.sans(9f), TplPainter.argb(250, 240, 220, 200), "mm")
    return h
}

/** 16 食谱卡 (art2.t16). */
internal fun drawT16(p: TplPainter, d: TplInput): Float {
    val bg = TplPainter.hex("#FFFDF8"); val m = 28f; val tomato = TplPainter.hex("#C4553F")
    val photo = d.photo(0)
    val dy = if (photo != null) 0f else -180f
    val ingredients = ArrayList<Pair<String, Boolean>>(); val steps = ArrayList<String>()
    for (line in d.textLines()) {
        val t = line.trimStart(); val c = t.first()
        if (ChoiceMarks.isBox(c) || ChoiceMarks.isRadio(c)) ingredients += t.drop(1).trim() to (c == ChoiceMarks.BOX_ON || c == ChoiceMarks.RADIO_ON)
        else steps += t.replace(Regex("^[0-9]+[.\u3001)]\\s*"), "")
    }
    val ingRows = (ingredients.size + 1) / 2
    val stepsY = 308f + ingRows * 24f + 12f + dy
    val stepFont = p.sans(11f, 300)
    var end = stepsY + 26f
    steps.forEach { end += p.wrap(it, stepFont, W - 2 * m - 20f).size * 11f * 1.7f + 8f }
    val h = maxOf(600f, end + 30f)
    if (d.drawBackground) p.canvas?.drawColor(bg)
    if (photo != null) { p.cover(photo, 0f, 0f, W, 220f); p.fadeToColor(0f, 0f, W, 220f, .75f, bg) }
    if (d.drawBackground) p.grain(p.pageH, 4)
    p.text(m, 214f + dy, d.titleOrHint(), p.sans(26f, 300), INKW)
    p.text(m, 252f + dy, listOf("serves", "time", "from").map { d.v(it) }.filter { it.isNotEmpty() }.joinToString("  \u00B7  "), p.sans(9.5f, 300), SUBW)
    p.text(m, 282f + dy, "Ingredients", p.instrument(16f), tomato)
    ingredients.forEachIndexed { i, (t, c) ->
        val x = m + (i % 2) * 140f; val y = 308f + (i / 2) * 24f + dy
        p.rect(x, y + 3f, x + 12f, y + 15f, fill = if (c) TplPainter.argb(196, 85, 63, 160) else null, stroke = tomato, strokeW = 1.2f, radius = 2f)
        p.text(x + 20f, y, t, p.sans(11f, 300), INKW)
    }
    p.text(m, stepsY, "Steps", p.instrument(16f), tomato)
    var y = stepsY + 26f
    steps.forEachIndexed { i, t ->
        p.text(m, y - 1f, "${i + 1}", p.instrument(17f), tomato)
        y = p.para(m + 20f, y, t, stepFont, INKW, W - 2 * m - 20f, 1.7f) + 8f
    }
    return h
}

/** A receipt line: (item, amount) when the line ends with a number. */
internal fun receiptLine(line: String): Pair<String, String> {
    val m = Regex("^(.*?)\\s+([0-9]+(?:[.,][0-9]{1,2})?)$").find(line.trim()) ?: return line.trim() to ""
    return m.groupValues[1] to m.groupValues[2]
}

/** 17 收据小票 (art2.t17). */
internal fun drawT17(p: TplPainter, d: TplInput): Float {
    val rw = 250f; val l = (W - rw) / 2; val t = 40f
    val ink = TplPainter.argb(40, 40, 44, 235); val mf = p.mono(10.5f)
    val items = d.textLines().map(::receiptLine)
    val c = l + rw / 2
    var y = t + 94f + items.size * 22f
    y += 14f + 26f + 30f + 16f + 22f + 26f
    val rh = maxOf(520f, y - t + 36f + 40f)
    val h = maxOf(600f, t + rh + 40f)
    if (d.drawBackground) { p.canvas?.drawColor(TplPainter.hex("#C9CFD3")); p.grain(p.pageH, 7) }
    p.rotated(l + rw / 2, t + rh / 2, 2f) {
        p.shadow(l, t, l + rw, t + rh, 6f, 4f, 70)
        p.layer {
            p.rect(l, t, l + rw, t + rh, fill = TplPainter.hex("#FBFBF8"))
            var x = l
            while (x < l + rw) {
                p.punchTriangle(x, t, 6f); p.punchTriangle(x, t + rh, -6f)
                x += 10f
            }
            p.text(c, t + 24f, tr(R.string.template_17_shop), p.sans(14f, 700), ink, "ma")
            p.text(c, t + 46f, d.titleOrHint().let { if (it.isEmpty()) "RECEIPT" else "$it \u00B7 RECEIPT" }, p.sans(9f), ink, "ma")
            p.text(c, t + 62f, d.format("yyyy-MM-dd  HH:mm"), mf, ink, "ma")
            p.dashed(l + 14f, l + rw - 14f, t + 84f, ink, 3f, 2f, 1f)
            var yy = t + 94f
            var total = 0.0
            for ((name, amount) in items) {
                p.text(l + 14f, yy, name, p.sans(10f), ink)
                if (amount.isNotEmpty()) { p.text(l + rw - 14f, yy, amount, mf, ink, "ra"); total += amount.replace(',', '.').toDoubleOrNull() ?: 0.0 }
                yy += 22f
            }
            p.dashed(l + 14f, l + rw - 14f, yy + 4f, ink, 3f, 2f, 1f); yy += 14f
            p.text(l + 14f, yy, tr(R.string.template_17_total), p.sans(11f, 700), ink)
            p.text(l + rw - 14f, yy, "%.2f".format(java.util.Locale.ROOT, total), p.mono(13f, true), ink, "ra"); yy += 26f
            p.text(l + 14f, yy, d.label("rating"), p.sans(10f), ink)
            p.text(l + rw - 14f, yy, d.v("rating"), p.sans(10f), ink, "ra"); yy += 30f
            p.dashed(l + 14f, l + rw - 14f, yy, ink, 3f, 2f, 1f); yy += 16f
            p.text(c, yy, d.value("closing").ifEmpty { tr(R.string.template_17_closing) }, p.sans(12f, 500), ink, "ma"); yy += 22f
            p.text(c, yy, "THANK YOU \u00B7 COME AGAIN", p.mono(8.5f), ink, "ma"); yy += 26f
            p.barcode(l + 30f, l + rw - 30f, yy, 36f, ink, 9, intArrayOf(2, 3))
        }
    }
    return h
}

/** 18 梦境记录 (art2.t18). */
internal fun drawT18(p: TplPainter, d: TplInput): Float {
    val sil = TplPainter.hex("#E6E1F2"); val lav = TplPainter.hex("#B3A9D6"); val m = 30f
    val bodyFont = p.sans(11.5f, 300)
    val body = d.doc.text
    val y = 352f
    val bodyEnd = y + 74f + p.wrap(body, bodyFont, W - 2 * m).size * 11.5f * 1.95f
    val chipsY = maxOf(548f, bodyEnd + 20f)
    val h = maxOf(600f, chipsY + 52f)
    val night = TplPainter.argb(16, 21, 42)
    if (d.drawBackground) p.canvas?.drawColor(night)
    val art = d.photo(0) ?: d.art("dream")
    p.cover(art, 0f, 0f, W, 332f, .5f, 0f)
    p.fadeToColor(0f, 300f, W, 60f, 0f, night)
    if (d.drawBackground) p.grain(p.pageH, 6)
    p.text(m, 30f, "Dream Log", p.instrument(15f), lav)
    val number = d.v("number")
    if (number.isNotEmpty()) p.text(W - m, 30f, "No. $number", p.instrument(15f), lav, "ra")
    p.text(m, y, d.titleOrHint(), p.sans(26f, 300), sil)
    val meta = listOfNotNull(
        d.format("MM.dd"),
        d.v("woke").takeIf { it.isNotEmpty() }?.let { tr(R.string.template_18_woke, it) },
        d.v("slept").takeIf { it.isNotEmpty() }?.let { tr(R.string.template_18_slept, it) },
    ).joinToString("  \u00B7  ")
    p.text(m, y + 42f, meta, p.sans(9.5f, 300), lav)
    for (k in 0 until 5) {
        val cx = W - m - 10f - k * 22f; val cy = y + 16f
        p.circle(cx, cy, 7f, fill = if (k == 2) TplPainter.argb(230, 225, 242, 230) else null, stroke = lav, strokeW = 1f)
    }
    p.para(m, y + 74f, body, bodyFont, sil, W - 2 * m, 1.95f)
    listOf("lucid", "mood", "repeat").forEachIndexed { i, key ->
        val x = m + i * 96f
        p.rect(x, chipsY, x + 88f, chipsY + 22f, stroke = TplPainter.argb(179, 169, 214, 160), strokeW = 1f, radius = 11f)
        p.text(x + 44f, chipsY + 11f, "${d.label(key)} \u00B7 ${d.v(key)}", p.sans(9f, 300), lav, "mm")
    }
    return h
}

/** A prescription line: (remedy, dose), split at two or more spaces or a tab. */
internal fun prescriptionLine(line: String): Pair<String, String> {
    val parts = line.trim().split(Regex("\\s{2,}|\\t"), limit = 2)
    return parts[0] to parts.getOrElse(1) { "" }
}

/** 19 情绪处方笺 (art2.t19). */
internal fun drawT19(p: TplPainter, d: TplInput): Float {
    val teal = TplPainter.hex("#3F7F78"); val ink = TplPainter.hex("#2A2E2D"); val red = TplPainter.argb(186, 52, 48, 220)
    val pl = 20f; val pt = 36f; val cw = W - 40f
    val sympFont = p.sans(11f, 300)
    val sympEnd = 160f + p.wrap(d.v("symptom"), sympFont, cw - 32f).size * 11f * 1.7f
    val rpY = maxOf(208f, sympEnd + 10f)
    val items = d.textLines().map(::prescriptionLine)
    var y = rpY + 44f + items.size * 34f
    val adviceY = y + 10f
    val line = maxOf(470f, adviceY + 30f)
    val paperH = maxOf(530f, line + 60f)
    val h = maxOf(600f, pt + paperH + 34f)
    if (d.drawBackground) { p.canvas?.drawColor(TplPainter.hex("#DCE6E2")); p.grain(p.pageH, 5) }
    p.shadow(pl, pt, pl + cw, pt + paperH, 5f, 3f, 50)
    p.rect(pl, pt, pl + cw, pt + paperH, fill = TplPainter.hex("#FBFCFA"))
    fun X(v: Float) = pl + v
    fun Y(v: Float) = pt + v
    p.text(X(cw / 2), Y(18f), tr(R.string.template_19_clinic), p.sans(16f, 700), teal, "ma")
    p.text(X(cw / 2), Y(42f), tr(R.string.template_19_paper), p.sans(12f, 300), teal, "ma")
    p.rect(X(cw - 66f), Y(16f), X(cw - 16f), Y(36f), stroke = teal, strokeW = 1f, radius = 3f)
    p.text(X(cw - 41f), Y(26f), tr(R.string.template_19_normal), p.sans(9f), teal, "mm")
    p.hline(X(16f), X(cw - 16f), Y(68f), teal, 1.2f)
    val grid = listOf(d.label("name") to d.v("name"), tr(R.string.template_19_date) to d.dotDate(), d.label("dept") to d.v("dept"), d.label("fee") to d.v("fee"))
    grid.forEachIndexed { i, (k, v) ->
        val x = X(16f + (i % 2) * 150f); val yy = Y(78f + (i / 2) * 24f)
        p.text(x, yy, "$k\uFF1A", p.sans(10f), teal)
        p.text(x + 40f, yy, v, p.sans(10.5f, 500), ink)
    }
    p.hline(X(16f), X(cw - 16f), Y(130f), teal, .6f)
    p.text(X(16f), Y(140f), d.label("symptom"), p.sans(10f, 500), teal)
    p.para(X(16f), Y(160f), d.v("symptom"), sympFont, ink, cw - 32f, 1.7f)
    p.text(X(14f), Y(rpY), "Rp.", p.instrument(30f), teal)
    y = rpY + 44f
    for ((name, dose) in items) {
        p.text(X(30f), Y(y), name, p.sans(12f), ink)
        p.text(X(cw - 18f), Y(y), dose, p.sans(10.5f, 300), ink, "ra")
        p.dashed(X(30f), X(cw - 18f), Y(y + 22f), TplPainter.argb(63, 127, 120, 90), 2f, 3f)
        y += 34f
    }
    val advice = d.v("advice")
    if (advice.isNotEmpty()) p.text(X(16f), Y(adviceY), "${d.label("advice")}\uFF1A$advice", p.sans(10.5f, 300), ink)
    p.hline(X(16f), X(cw - 16f), Y(line), teal, .6f)
    p.text(X(16f), Y(line + 12f), "${d.label("doctor")}\uFF1A", p.sans(10f), teal)
    p.text(X(54f), Y(line + 10f), d.v("doctor"), p.sans(13f, 300), ink)
    p.seal(W - 80f, pt + paperH - 36f, 46f, red, tr(R.string.template_19_seal), -8f)
    return h
}

/** 23 35mm 底片条 (art2.t23). */
internal fun drawT23(p: TplPainter, d: TplInput): Float {
    val captions = d.doc.lines.filter { it.isNotBlank() }
    val frames = maxOf(4, captions.size, d.doc.photos.size)
    val sx = 28f; val sw = 150f; val fh = 122f; val org = TplPainter.hex("#E08A3A")
    val stripH = maxOf(560f, 26f + frames * (fh + 18f))
    val h = maxOf(600f, 20f + stripH + 20f)
    if (d.drawBackground) { p.canvas?.drawColor(TplPainter.hex("#1F1C19")); p.grain(p.pageH, 9) }
    p.rect(sx, 20f, sx + sw, 20f + stripH, fill = TplPainter.argb(70, 48, 30))
    var yy = 6f
    while (yy < stripH) {
        for (x in floatArrayOf(6f, sw - 16f)) p.rect(sx + x, 20f + yy, sx + x + 10f, 20f + yy + 8f, fill = TplPainter.hex("#120F0D"), radius = 2f)
        yy += 16f
    }
    val capFont = p.sans(11f, 300)
    for (i in 0 until frames) {
        val y = 20f + 26f + i * (fh + 18f)
        val photo = d.photo(i)
        if (photo != null) p.cover(photo, sx + 22f, y, sw - 44f, fh) else p.rect(sx + 22f, y, sx + sw - 22f, y + fh, fill = TplPainter.hex("#2A2420"))
        val n = "${12 + i}A"
        p.text(sx + 4f, y + fh / 2, n, p.mono(7f, true), org, "lm")
        val cy = y + fh / 2
        p.text(sx + sw + 20f, cy - 16f, n, p.mono(13f), org)
        var ty = cy + 6f
        p.wrap(captions.getOrElse(i) { "" }, capFont, W - (sx + sw + 20f) - 14f).take(3).forEach { p.text(sx + sw + 20f, ty, it, capFont, TplPainter.hex("#EDE6D6")); ty += 11f * 1.5f }
    }
    p.text(sx + sw + 20f, 26f, d.titleOrHint().ifEmpty { "CANGXIA 400" }, p.mono(10f), org)
    return h
}

/** 24 报纸头版 (art2.t24). */
internal fun drawT24(p: TplPainter, d: TplInput): Float {
    val m = 18f; val ink = TplPainter.hex("#1A1A1A")
    val headFont = p.sans(36f, 900)
    val headLines = p.wrap(d.titleOrHint(), headFont, W - 2 * m)
    val shift = (headLines.size - 1).coerceAtLeast(0) * 44f
    val colw = (W - 2 * m - 24f) / 3
    val colFont = p.sans(8.8f)
    val textLines = p.wrap(d.doc.text, colFont, colw)
    val perCol = maxOf(5, ceil(textLines.size / 3f).toInt())
    val colTop = 398f + shift
    val colBottom = colTop + perCol * 8.8f * 1.65f
    val ruleY = maxOf(492f + shift, colBottom + 12f)
    val h = maxOf(600f, ruleY + 40f)
    if (d.drawBackground) p.canvas?.drawColor(TplPainter.hex("#ECE6D8"))
    p.text(W / 2, 20f, tr(R.string.template_24_masthead), p.sans(34f, 900), ink, "ma")
    p.hline(m, W - m, 70f, ink, 2f); p.hline(m, W - m, 74f, ink, .6f)
    p.text(m, 78f, d.format(tr(R.string.template_24_date)), p.sans(8.5f), ink)
    p.text(W - m, 78f, tr(R.string.template_24_issue, d.v("issue")), p.sans(8.5f), ink, "ra")
    p.hline(m, W - m, 94f, ink, .6f)
    var y = 102f
    headLines.forEach { p.text(m, y, it, headFont, ink); y += 44f }
    p.text(m, 150f + shift, d.v("subtitle"), p.sans(20f, 700), ink)
    d.photo(0)?.let { bmp ->
        p.canvas?.let { c ->
            val gray = android.graphics.Paint().apply { colorFilter = ColorMatrixColorFilter(ColorMatrix().apply { setSaturation(0f) }) }
            c.saveLayer(null, gray); p.cover(bmp, m, 186f + shift, W - 2 * m, 190f); c.restore()
        }
    }
    val caption = d.v("caption")
    if (caption.isNotEmpty()) p.text(m, 380f + shift, tr(R.string.template_24_caption, caption), p.sans(7.5f), ink)
    for (i in 0 until 3) {
        val x = m + i * (colw + 12f)
        var ty = colTop
        textLines.drop(i * perCol).take(perCol).forEach { p.text(x, ty, it, colFont, ink); ty += 8.8f * 1.65f }
        if (i > 0) p.line(x - 6f, colTop, x - 6f, colBottom, ink, .5f)
    }
    p.hline(m, W - m, ruleY, ink, .6f)
    p.text(W / 2, ruleY + 14f, tr(R.string.template_24_footer), p.sans(8f), ink, "ma")
    if (d.drawBackground) p.grain(p.pageH, 8)
    return h
}

/** 25 月度回顾 (art2.t25). */
internal fun drawT25(p: TplPainter, d: TplInput): Float {
    val m = 28f
    val h = 600f
    if (d.drawBackground) { p.canvas?.drawColor(TplPainter.hex("#FAF7F1")); p.grain(p.pageH, 4) }
    val title = d.titleOrHint().ifEmpty { d.format("MMMM") }
    val tw = p.text(m, 34f, title, p.sans(40f, 300), INKW)
    p.text(m + maxOf(120f, tw + 10f), 54f, "a month in letters", p.instrument(16f), ROSE)
    p.hline(m, m + 30f, 100f, ROSE, 1f)
    listOf("letters" to R.string.template_25_unit_letters, "words" to R.string.template_25_unit_words, "pictures" to R.string.template_25_unit_pictures).forEachIndexed { i, (key, unit) ->
        val x = m + i * 96f
        p.text(x, 116f, d.v(key), p.instrument(34f), INKW)
        p.text(x, 160f, tr(unit), p.sans(10f, 300), SUBW)
    }
    p.text(m, 196f, tr(R.string.template_25_moods), p.sans(11f, 500), INKW)
    val pal = intArrayOf(TplPainter.argb(185, 120, 110, 170), TplPainter.argb(126, 154, 134, 170), TplPainter.argb(201, 170, 110, 170), TplPainter.argb(140, 150, 185, 170), TplPainter.argb(210, 200, 190, 170))
    val pick = intArrayOf(0, 0, 1, 1, 1, 2, 3, 4)
    val r = java.util.Random(11)
    for (k in 0 until 30) {
        val x = m + (k % 10) * 29f; val y = 222f + (k / 10) * 30f
        p.oval(x, y, x + 20f, y + 20f, fill = pal[pick[r.nextInt(pick.size)]])
    }
    p.text(m, 326f, "${d.label("mood")}  \u00B7  ${d.v("mood")}", p.sans(10.5f, 300), INKW)
    p.text(m, 352f, d.label("photo"), p.sans(11f, 500), INKW)
    p.framedPhoto(null, m, 380f, 140f, 130f, TplPainter.hex("#FFFFFF"), 0f, -3f, 4f, 3f, 50) {
        cover(d.photo(0), m + 5f, 385f, 130f, 100f)
        rect(m + 5f, 485f, m + 135f, 505f, fill = TplPainter.hex("#FFFFFF"))
        text(m + 8f, 490f, d.v("photo"), sans(8f, 300), SUBW)
    }
    val x2 = m + 160f
    p.text(x2, 392f, d.label("longest"), p.sans(10f, 300), SUBW)
    val longest = d.v("longest")
    p.text(x2, 412f, if (longest.isEmpty()) "" else "\u300A$longest\u300B", p.sans(12f), INKW)
    val nw = p.text(x2, 434f, d.v("longestWords"), p.instrument(16f), ROSE)
    p.text(x2 + nw + 6f, 438f, tr(R.string.template_25_words), p.sans(10f, 300), ROSE)
    p.text(x2, 470f, d.label("latest"), p.sans(10f, 300), SUBW)
    val latest = d.v("latest")
    val hour = latest.substringBefore(':').trim().toIntOrNull()
    val part = when (hour) { null -> ""; in 0..5 -> tr(R.string.template_25_dawn); in 6..11 -> tr(R.string.template_25_morning); in 12..17 -> tr(R.string.template_25_afternoon); else -> tr(R.string.template_25_evening) }
    val pw = p.text(x2, 492f, part, p.sans(11f, 300), INKW)
    p.text(x2 + pw + (if (part.isEmpty()) 0f else 8f), 488f, latest, p.instrument(17f), INKW)
    return h
}
