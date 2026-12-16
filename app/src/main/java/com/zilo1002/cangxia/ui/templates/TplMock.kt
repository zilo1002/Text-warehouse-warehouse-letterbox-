package com.zilo1002.cangxia.ui.templates

import android.graphics.Bitmap
import android.graphics.ColorMatrix
import android.graphics.ColorMatrixColorFilter
import android.graphics.RectF
import com.zilo1002.cangxia.R
import com.zilo1002.cangxia.data.ChoiceMarks
import com.zilo1002.cangxia.data.chineseNumber
import com.zilo1002.cangxia.data.templates.MonthStats
import com.zilo1002.cangxia.data.templates.MoodTone
import com.zilo1002.cangxia.ui.editor.features.MoodOptions
import com.zilo1002.cangxia.util.tr
import java.time.YearMonth
import kotlin.math.ceil

/*
 * 2.2.0 模板市集: the templates drawn from the 2.2.0 mockups (02 图文杂志, 03 自然物语, 05 旅行纪念, 06 项目档案,
 * 07 档案卡, 08 手帐日报, 10 杂志内页, 11 展览说明牌) and 25 月度回顾 with its real monthly numbers.
 * Coordinates are dp of the 340 dp design (the 780 px mockups at 340 / 780). The mockups' photos are replaced by
 * Cangxia's own illustrations (assets/templates/art, made by tools/template_art); the notebook and newspaper
 * backgrounds are drawn here in code.
 */

private const val W = 340f

/** The 780 × 1180 px mockups are 340 × 514 dp: the pages drawn from them are at least this tall. */
private const val PAGE = 514f
private val INK = TplPainter.hex("#2B2622")
private val GREY = TplPainter.hex("#8A7E72")
private val RUST = TplPainter.hex("#B5523B")
private val GREEN = TplPainter.hex("#2F5D4A")

private fun TplInput.mTitle() = doc.title.ifEmpty { if (sample) hint("title") else "" }
private fun TplInput.mText() = doc.lines.filter { it.isNotBlank() }.map { it.trim() }

/** Footer of 图文杂志: "07 · 图文杂志" (just the name without an issue number). */
internal fun magazineFooter(issue: String, name: String): String =
    if (issue.isBlank()) name else "${issue.trim()} \u00B7 $name"

/** Stops of a route: "车站 → 老街 → 河边", "a -> b", "a > b", "a、b" or "a, b". */
internal fun routeStops(route: String): List<String> =
    route.split(Regex("\\s*(?:→|->|⟶|＞|>|、|,|，|/)\\s*")).map { it.trim() }.filter { it.isNotEmpty() }

/** A progress line of 项目档案: ("分类梳理", 100) from "分类梳理 100%". */
internal fun progressLine(line: String): Pair<String, Int>? {
    val m = Regex("^(.+?)\\s*[:：]?\\s*([0-9]{1,3})\\s*[%％]$").find(line.trim()) ?: return null
    val label = m.groupValues[1].trim()
    if (label.isEmpty()) return null
    return label to m.groupValues[2].toInt().coerceIn(0, 100)
}

// ———————————————————————————————————————— paper effects (code-drawn) ————————————————————————————————————————

/** A notebook lying on a desk: desk paper, a lighter ruled sheet with a soft spine shadow and margin rule. */
internal fun TplPainter.notebookPaper(h: Float, seed: Int, desk: Int, sheet: Int, rule: Int) = asBackground {
    warmPaper(h, desk, TplPainter.hex("#D9CCB6"), seed)
    shadow(12f, 10f, W - 8f, h - 8f, 8f, 3f, 40)
    rect(12f, 10f, W - 8f, h - 8f, fill = sheet, radius = 3f)
    var y = 40f
    while (y < h - 16f) { hline(16f, W - 12f, y, rule, .6f); y += 24f }
    line(34f, 12f, 34f, h - 10f, TplPainter.argb(200, 150, 140, 70), .7f)
    // the spine: a soft darkening along the left edge of the sheet
    for (i in 0 until 8) rect(12f + i * 1.5f, 10f, 13.5f + i * 1.5f, h - 8f, fill = TplPainter.argb(60, 40, 20, 18 - i * 2))
    grain(h, 5)
}

/** An old newspaper page drawn in grey (08's picture when the writer adds none): columns, headline, two portraits. */
internal fun TplPainter.oldNewspaper(l: Float, t: Float, w: Float, h: Float, seed: Int) {
    val c = canvas ?: return
    c.save(); c.clipRect(l * s, t * s, (l + w) * s, (t + h) * s)
    rect(l, t, l + w, t + h, fill = TplPainter.hex("#E4DED0"))
    val r = java.util.Random(seed.toLong())
    val ink = TplPainter.argb(60, 56, 50, 120)
    rect(l + 8f, t + 8f, l + w - 8f, t + 22f, fill = TplPainter.argb(40, 38, 34, 170))
    hline(l + 8f, l + w - 8f, t + 26f, ink, 1f)
    rect(l + 8f, t + 30f, l + w * .62f, t + 38f, fill = TplPainter.argb(50, 48, 44, 140))
    val cols = 4; val cw = (w - 16f - (cols - 1) * 5f) / cols
    for (k in 0 until cols) {
        val x = l + 8f + k * (cw + 5f)
        var y = t + 44f
        while (y < t + h - 6f) {
            val len = cw * (0.55f + r.nextFloat() * 0.45f)
            hline(x, x + len, y, ink, .9f)
            y += 3.4f
        }
        if (k > 0) line(x - 2.5f, t + 44f, x - 2.5f, t + h - 6f, TplPainter.argb(60, 56, 50, 90), .4f)
    }
    // two oval portraits
    for ((cx, cy) in listOf(l + w * .3f to t + h * .58f, l + w * .72f to t + h * .5f)) {
        oval(cx - 18f, cy - 24f, cx + 18f, cy + 24f, fill = TplPainter.hex("#CFC8B8"), stroke = TplPainter.argb(50, 46, 40, 150), strokeW = .8f)
        circle(cx, cy - 6f, 7f, fill = TplPainter.argb(70, 64, 58, 150))
        oval(cx - 13f, cy + 4f, cx + 13f, cy + 30f, fill = TplPainter.argb(70, 64, 58, 150))
    }
    // foxing and aged edges
    repeat(30) {
        circle(l + r.nextFloat() * w, t + r.nextFloat() * h, 1f + r.nextFloat() * 4f, fill = TplPainter.argb(140, 110, 60, 25 + r.nextInt(30)))
    }
    for (i in 0 until 6) rect(l + i, t + i, l + w - i, t + h - i, stroke = TplPainter.argb(90, 70, 40, 26), strokeW = 1f)
    c.restore()
}

/** A faint newspaper texture across the page (08's background). */
private fun TplPainter.newsprintTexture(h: Float, seed: Int) = asBackground {
    val r = java.util.Random(seed.toLong())
    val faint = TplPainter.argb(40, 36, 30, 14)
    var y = 10f
    while (y < h) {
        var x = 6f
        while (x < W - 10f) {
            val len = 30f + r.nextFloat() * 50f
            hline(x, minOf(x + len, W - 6f), y, faint, 1.2f)
            x += len + 6f
        }
        y += 6f
    }
}

private fun TplPainter.grayPhoto(bmp: Bitmap, l: Float, t: Float, w: Float, h: Float, radius: Float = 0f) {
    val c = canvas ?: return
    val gray = android.graphics.Paint().apply { colorFilter = ColorMatrixColorFilter(ColorMatrix().apply { setSaturation(0f) }) }
    c.saveLayer(null, gray); cover(bmp, l, t, w, h, radius = radius); c.restore()
}

/** A photo in a white frame with a soft shadow, optionally turned [deg] clockwise. */
private fun TplPainter.whiteFrame(bmp: Bitmap?, l: Float, t: Float, r: Float, b: Float, inset: Float, deg: Float = 0f, radius: Float = 6f) =
    rotated((l + r) / 2, (t + b) / 2, deg) {
        shadow(l, t, r, b, 7f, 4f, 55, radius)
        rect(l, t, r, b, fill = TplPainter.hex("#FDFCF8"), radius = radius)
        cover(bmp, l + inset, t + inset, r - l - 2 * inset, b - t - 2 * inset, radius = maxOf(0f, radius - inset))
    }

// ———————————————————————————————————————— 02 图文杂志 ————————————————————————————————————————

internal fun drawT02(p: TplPainter, d: TplInput): Float {
    val bg = TplPainter.hex("#F9F7F2")
    val photo = d.photo(0)
    val photoH = if (photo != null) 205f else 0f
    val titleFont = p.serif(23f, 700)
    val titleLines = p.wrap(d.mTitle(), titleFont, W - 50f).ifEmpty { listOf("") }
    val bandT = photoH; val bandB = bandT + 39f + (titleLines.size - 1) * 30f
    val leadFont = p.serif(14f, 700)
    val leadLines = p.wrap(d.orHint("lead"), leadFont, W - 50f)
    val leadY = bandB + 34f
    val colTop = leadY + leadLines.size * 14f * 1.6f + 12f
    val bodyFont = p.serif(12.5f)
    val leftW = 136f; val rightX = 183f; val rightW = W - 25f - rightX
    val text = d.doc.text
    val wrapped = p.wrap(text, bodyFont, minOf(leftW, rightW))
    val perCol = maxOf(1, ceil(wrapped.size / 2f).toInt())
    val pitch = 25f
    val colBottom = colTop + perCol * pitch
    val footerY = maxOf(492f, colBottom + 30f)
    val h = maxOf(PAGE, footerY + 22f)
    if (d.drawBackground) { p.canvas?.drawColor(bg); p.grain(p.pageH, 4) }
    if (photo != null) p.cover(photo, 0f, 0f, W, photoH)
    p.rect(0f, bandT, W, bandB, fill = TplPainter.hex("#151413"))
    titleLines.forEachIndexed { i, s -> p.text(25f, bandT + 19.5f + i * 30f, s, titleFont, TplPainter.hex("#FBF8F2"), "lm") }
    leadLines.forEachIndexed { i, s -> p.text(25f, leadY + i * 14f * 1.6f, s, leadFont, INK) }
    if (wrapped.isNotEmpty()) {
        wrapped.take(perCol).forEachIndexed { i, s -> p.text(25f, colTop + i * pitch, s, bodyFont, TplPainter.hex("#3A3530")) }
        wrapped.drop(perCol).forEachIndexed { i, s -> p.text(rightX, colTop + i * pitch, s, bodyFont, TplPainter.hex("#3A3530")) }
        p.line(171f, colTop - 2f, 171f, colBottom - 6f, TplPainter.hex("#D9D3C8"), .8f)
    }
    val sub = TplPainter.hex("#9B948A")
    p.text(25f, footerY, magazineFooter(d.orHint("issue"), d.fieldOr("column", d.name)), p.serif(9.8f), sub)
    p.text(W - 25f, footerY, d.orHint("page"), p.serif(9.8f), sub, "ra")
    return h
}

// ———————————————————————————————————————— 03 自然物语 ————————————————————————————————————————

internal fun drawT03(p: TplPainter, d: TplInput): Float {
    val photo = d.photo(0)
    val shift = if (photo != null) 0f else -290f
    val lineFont = p.serif(11f)
    val lines = d.mText().flatMap { p.wrap(it, lineFont, 218f) }
    val cardT = 331f + shift
    val cardB = maxOf(cardT + 122f, cardT + 66f + lines.size * 23f + 12f)
    val h = maxOf(PAGE, cardB + 40f)
    if (d.drawBackground) p.notebookPaper(p.pageH, 31, TplPainter.hex("#DCD9C6"), TplPainter.hex("#F2F0E6"), TplPainter.hex("#DEDBCB"))
    if (photo != null) {
        p.whiteFrame(photo, 20f, 23f, 320f, 303f, 5f)
        p.tape(W / 2, 22f, 92f, 22f, 3f, TplPainter.argb(200, 214, 180, 150))
    }
    p.shadow(42f, cardT, 298f, cardB, 6f, 3f, 30, 8f)
    p.rect(42f, cardT, 298f, cardB, fill = TplPainter.hex("#F8F6EF"), stroke = TplPainter.hex("#C8CDB8"), strokeW = 1f, radius = 8f)
    p.text(61f, cardT + 14f, d.mTitle(), p.serif(20f, 700), GREEN)
    val place = d.orHint("place")
    val meta = listOf(if (place.isEmpty()) "" else d.label("place") + (if (d.lang.startsWith("zh") || d.lang == "ja") "\uFF1A" else ": ") + place, d.shortDate())
        .filter { it.isNotEmpty() }.joinToString(" \u00B7 ")
    p.text(61f, cardT + 47f, meta, p.sans(10.5f), GREY)
    var y = cardT + 66f
    lines.forEach { s ->
        p.text(61f, y, s, lineFont, INK)
        p.hline(61f, 279f, y + 18f, TplPainter.hex("#C9CCB5"), .8f)
        y += 23f
    }
    return h
}

// ———————————————————————————————————————— 05 旅行纪念 ————————————————————————————————————————

internal fun drawT05(p: TplPainter, d: TplInput): Float {
    val photo = d.photo(0)
    val shift = if (photo != null) 0f else -240f
    val bodyFont = p.sans(11f)
    val body = d.mText().flatMap { p.wrap(it, bodyFont, 224f) }
    val bodyT = 432f + shift
    val bodyEnd = bodyT + body.size * 20f
    val h = maxOf(PAGE, maxOf(bodyEnd, bodyT + 50f) + 40f)
    if (d.drawBackground) p.notebookPaper(p.pageH, 51, TplPainter.hex("#E2D6C2"), TplPainter.hex("#F6F1E6"), TplPainter.hex("#E3DACA"))
    if (photo != null) {
        p.whiteFrame(photo, 20f, 24f, 320f, 259f, 5f, -1f)
        p.tape(48f, 28f, 64f, 18f, 35f, TplPainter.argb(226, 178, 168, 150))
        p.tape(292f, 28f, 64f, 18f, -30f, TplPainter.argb(226, 178, 168, 150))
    }
    p.text(25f, 284f + shift, d.mTitle(), p.serif(23.5f, 700), RUST)
    val status = d.orHint("status")
    p.text(25f, 321f + shift, listOf(d.format("yyyy.MM"), status).filter { it.isNotEmpty() }.joinToString(" \u00B7 "), p.sans(11f), GREY)
    val stops = routeStops(d.orHint("route"))
    if (stops.isNotEmpty()) {
        val ys = floatArrayOf(384f, 362f, 388f, 357f)
        val n = stops.size
        val pts = stops.indices.map { i -> (if (n == 1) W / 2 else 48f + (283f - 48f) * i / (n - 1)) to ys[i % ys.size] + shift }
        val labelFont = p.sans(if (n > 5) 9f else 10.5f)
        if (n > 1) p.polyline(pts, RUST, 1.3f)
        pts.forEachIndexed { i, (x, y) ->
            p.circle(x, y, 5f, fill = TplPainter.hex("#F6F1E6"), stroke = RUST, strokeW = 1.4f)
            p.text(x, y + 11f, stops[i], labelFont, INK, "ma")
        }
    }
    body.forEachIndexed { i, s -> p.text(25f, bodyT + i * 20f, s, bodyFont, INK) }
    p.ringStamp(279f, bodyT + 8f, 30f, d.fieldOr("stamp", tr(R.string.template_05_arrived)), RUST, -10f)
    return h
}

// ———————————————————————————————————————— 06 项目档案 ————————————————————————————————————————

internal fun drawT06(p: TplPainter, d: TplInput): Float {
    val progress = ArrayList<Pair<String, Int>>()
    val log = ArrayList<Pair<String, Boolean?>>()
    for (line in d.mText()) {
        val pr = progressLine(line)
        if (pr != null) { progress += pr; continue }
        val c = line.first()
        if (ChoiceMarks.isChoice(c)) log += line.drop(1).trim() to (c == ChoiceMarks.BOX_ON || c == ChoiceMarks.RADIO_ON)
        else log += line to null
    }
    val logFont = p.sans(11.3f)
    val rowsEnd = 96f + progress.size * 61f
    val logT = rowsEnd + 8f
    val logLines = log.map { (t, _) -> p.wrap(t, logFont, W - 70f).ifEmpty { listOf("") } }
    val logEnd = logT + 36f + logLines.sumOf { it.size } * 24f
    val h = maxOf(PAGE, logEnd + 30f)
    if (d.drawBackground) {
        p.warmPaper(p.pageH, TplPainter.hex("#EFE8DF"), TplPainter.hex("#E1D7C8"), 61)
        p.shadow(10f, 76f, W - 10f, p.pageH - 14f, 6f, 2f, 30)
        p.rect(10f, 76f, W - 10f, p.pageH - 14f, fill = TplPainter.hex("#FAF8F3"), radius = 2f)
        var y = 100f
        while (y < p.pageH - 20f) { p.hline(14f, W - 14f, y, TplPainter.hex("#EEE8DD"), .6f); y += 24f }
        p.grain(p.pageH, 4)
    }
    p.text(25f, 22f, d.mTitle(), p.serif(22f, 700), INK)
    val goal = d.orHint("goal")
    if (goal.isNotEmpty()) {
        val colon = if (d.lang.startsWith("zh") || d.lang == "ja") "\uFF1A" else ": "
        p.text(25f, 58f, d.label("goal") + colon + goal, p.sans(11.5f, 700), TplPainter.hex("#9A5B3A"))
    }
    var y = 96f
    for ((label, pct) in progress) {
        p.text(25f, y, label, p.sans(12f), INK)
        p.text(W - 25f, y + 1f, "$pct%", p.sans(11f), GREY, "ra")
        p.rect(25f, y + 26f, W - 25f, y + 39f, fill = TplPainter.hex("#E8E1D6"), radius = 6.5f)
        if (pct > 0) p.rect(25f, y + 26f, 25f + (W - 50f) * pct / 100f, y + 39f, fill = TplPainter.hex("#346B57"), radius = 6.5f)
        y += 61f
    }
    p.text(25f, logT + 4f, d.label("log"), p.serif(12f, 700), INK)
    var ly = logT + 36f
    var markIndex = 0
    log.forEachIndexed { i, (_, done) ->
        val mark = when (done) { true -> "\u2713"; false -> "\u25CB"; null -> "\u00B7" }
        p.text(25f, ly, mark, p.sans(11.3f, if (done == true) 700 else 400), if (done == true) TplPainter.hex("#346B57") else INK)
        if (done != null) { p.taps += RectF(18f, ly - 6f, W - 18f, ly + logLines[i].size * 24f - 6f) to markIndex; markIndex++ }
        logLines[i].forEach { s -> p.text(45f, ly, s, logFont, if (done == true) GREY else INK); ly += 24f }
    }
    return h
}

// ———————————————————————————————————————— 07 档案卡 ————————————————————————————————————————

internal fun drawT07(p: TplPainter, d: TplInput): Float {
    val valueFont = p.serif(13f)
    // 2.2.2: 名称 / 分类 / 日期 / 状态 / 备注, then 观察记录 on the ruled lines.
    val rows = listOf("name", "kind", "date", "state", "remark").map { key ->
        val v = if (key == "date") d.value("date").ifEmpty { if (d.sample) d.hint("date") else d.format("yyyy-MM-dd") } else d.orHint(key)
        d.label(key) to p.wrap(v, valueFont, 189f).ifEmpty { listOf("") }
    }
    val rowH = rows.map { 45f + (it.second.size - 1) * 19f }
    val rowsEnd = 104f + rowH.sum()
    val noteFont = p.serif(12f)
    val notes = (listOf(d.orHint("observe")) + d.mText()).filter { it.isNotBlank() }.flatMap { p.wrap(it.trim(), noteFont, 250f) }
    val logT = rowsEnd + 24f
    val ruleCount = maxOf(3, notes.size)
    val cardB = maxOf(486f, logT + 34f + ruleCount * 27f + 30f)
    val h = maxOf(PAGE, cardB + 28f)
    if (d.drawBackground) p.notebookPaper(p.pageH, 71, TplPainter.hex("#E3D9C8"), TplPainter.hex("#F4EFE6"), TplPainter.hex("#E4DCCD"))
    p.shadow(21f, 28f, 319f, cardB, 6f, 3f, 40, 6f)
    p.rect(21f, 28f, 319f, cardB, fill = TplPainter.hex("#FBF8F1"), stroke = TplPainter.hex("#CFC3AE"), strokeW = 1f, radius = 6f)
    p.text(42f, 50f, d.mTitle().ifEmpty { d.name }, p.serif(22.5f, 700), INK)
    // No. in the corner: an old letter's 编号 line, else the letter's month and day.
    val number = d.value("number").trim().ifEmpty { d.format("MMdd") }
    p.text(298f, 56f, "No. $number", p.sans(12f, 700), RUST, "ra")
    p.line(42f, 85f, 298f, 85f, RUST, 1.4f)
    var y = 104f
    rows.forEachIndexed { i, (label, lines) ->
        p.text(42f, y + 6f, label, p.sans(12f, 700), TplPainter.hex("#7C7366"))
        lines.forEachIndexed { k, s -> p.text(109f, y + 5f + k * 19f, s, valueFont, INK) }
        p.hline(42f, 298f, y + rowH[i] - 13f, TplPainter.hex("#E2D9C9"), .8f)
        y += rowH[i]
    }
    p.text(42f, logT, d.label("observe"), p.serif(14f, 700), INK)
    for (k in 0 until ruleCount) {
        val ly = logT + 34f + k * 27f
        notes.getOrNull(k)?.let { p.text(42f, ly, it, noteFont, INK) }
        p.hline(42f, 298f, ly + 22f, TplPainter.hex("#DCD3C3"), .7f)
    }
    p.ringStamp(268f, logT + 70f, 33f, tr(R.string.template_07_stamp), RUST, 12f)
    return h
}

// ———————————————————————————————————————— 08 手帐日报 ————————————————————————————————————————

internal fun drawT08(p: TplPainter, d: TplInput): Float {
    val ink = TplPainter.hex("#2A2622")
    val headFont = p.serif(25f, 700)
    val head = p.wrap(d.mTitle(), headFont, W - 42f).ifEmpty { listOf("") }
    val subT = 112f + head.size * 32f + 4f
    val imgT = subT + 36f
    val imgB = imgT + 131f
    val textFont = p.serif(11.5f)
    val text = d.doc.text
    // the text runs beside the picture, then on across the page below it
    val beside = p.wrap(text, textFont, 137f)
    val fitBeside = ((imgB - imgT) / 24.5f).toInt() + 1
    val sideLines = beside.take(fitBeside)
    val rest = beside.drop(fitBeside).joinToString("")
    val captionY = imgB + 13f
    val below = if (rest.isEmpty()) emptyList() else p.wrap(rest, textFont, W - 42f)
    val belowT = captionY + 24f
    val ruleY = maxOf(captionY + 24f, belowT + below.size * 24.5f + 4f)
    val suppFont = p.sans(10.5f)
    val supp = p.wrap(d.orHint("supplement"), suppFont, W - 42f)
    val h = maxOf(PAGE, ruleY + 54f + supp.size * 18f + 30f)
    if (d.drawBackground) {
        p.canvas?.drawColor(TplPainter.hex("#F7F4EC"))
        p.newsprintTexture(p.pageH, 81)
        p.grain(p.pageH, 6)
    }
    p.text(W / 2, 33f, d.fieldOr("masthead", tr(R.string.template_08_masthead)), p.serif(28f, 900), ink, "ma")
    p.hline(21f, W - 21f, 73f, ink, 1.8f)
    p.hline(21f, W - 21f, 77.5f, ink, .7f)
    p.text(21f, 84f, d.format(tr(R.string.template_24_date)), p.sans(9.6f), GREY)
    val issue = d.orHint("issue")
    if (issue.isNotEmpty()) p.text(W - 21f, 84f, tr(R.string.template_08_issue, issue), p.sans(9.6f), GREY, "ra")
    head.forEachIndexed { i, s -> p.text(W / 2, 112f + i * 32f, s, headFont, ink, "ma") }
    p.text(W / 2, subT, d.orHint("subtitle"), p.sans(11.5f), GREY, "ma")
    p.shadow(21f, imgT, 165f, imgB, 4f, 2f, 40, 4f)
    val photo = d.photo(0)
    if (photo != null) p.grayPhoto(photo, 21f, imgT, 144f, 131f, 4f) else p.oldNewspaper(21f, imgT, 144f, 131f, 8)
    sideLines.forEachIndexed { i, s -> p.text(183f, imgT + 2f + i * 24.5f, s, textFont, ink) }
    p.text(21f, captionY, d.orHint("caption"), p.sans(9.6f), GREY)
    below.forEachIndexed { i, s -> p.text(21f, belowT + i * 24.5f, s, textFont, ink) }
    p.hline(21f, W - 21f, ruleY, ink, .7f)
    p.text(21f, ruleY + 20f, d.label("supplement"), p.serif(11.5f, 700), ink)
    supp.forEachIndexed { i, s -> p.text(21f, ruleY + 46f + i * 18f, s, suppFont, ink) }
    return h
}

// ———————————————————————————————————————— 10 杂志内页 ————————————————————————————————————————

internal fun drawT10(p: TplPainter, d: TplInput): Float {
    val panelW = 135f
    val title = d.mTitle().replace(" ", "")
    val n = maxOf(1, title.length)
    val size = minOf(35f, 260f / (n * 1.45f)).coerceAtLeast(16f)
    val lineFont = p.sans(11f)
    val lines = d.mText().flatMap { p.wrap(it, lineFont, panelW - 40f) }
    val titleEnd = 61f + n * size * 1.45f
    val linesT = maxOf(314f, titleEnd + 30f)
    val h = maxOf(PAGE, linesT + lines.size * 24f + 70f)
    if (d.drawBackground) p.canvas?.drawColor(TplPainter.hex("#C6C6C4"))
    p.cover(d.photo(0) ?: d.art("mag_open"), panelW, 0f, W - panelW, p.pageH, .1f, .5f)
    p.rect(0f, 0f, panelW, p.pageH, fill = TplPainter.hex("#121212"))
    val white = TplPainter.hex("#F6F3EC")
    p.vtext(48f, 61f, title, p.serif(size, 700), white, 1.45f)
    lines.forEachIndexed { i, s -> p.text(30f, linesT + i * 24f, s, lineFont, TplPainter.hex("#D9D4CA")) }
    p.text(30f, p.pageH - 40f, d.orHint("page"), p.serif(16f, 700), white)
    p.text(W - 12f, p.pageH - 24f, d.fieldOr("brand", "MAGAZINE"), p.sans(7.5f, 500), white, "rs", spacing = 1.5f)
    if (d.drawBackground) p.grain(p.pageH, 4)
    return h
}

// ———————————————————————————————————————— 11 展览说明牌 ————————————————————————————————————————

internal fun drawT11(p: TplPainter, d: TplInput): Float {
    val descFont = p.sans(9.5f)
    val desc = d.mText().flatMap { p.wrap(it, descFont, 194f) }
    val cardT = 388f
    val descT = cardT + 124f
    val cardB = maxOf(564f, descT + desc.size * 16f + 22f)
    val h = maxOf(600f, cardB + 36f)
    if (d.drawBackground) { p.canvas?.drawColor(TplPainter.hex("#ECE9E2")); p.grain(p.pageH, 4) }
    // the framed picture
    p.shadow(40f, 36f, 300f, 346f, 10f, 6f, 70)
    p.rect(40f, 36f, 300f, 346f, fill = TplPainter.hex("#BFA98A"))
    p.rect(40f, 36f, 300f, 346f, stroke = TplPainter.hex("#A48D6E"), strokeW = 1f)
    p.rect(45f, 41f, 295f, 341f, fill = TplPainter.hex("#FBFAF6"))
    p.rect(45f, 41f, 295f, 45f, fill = TplPainter.argb(0, 0, 0, 26))
    p.cover(d.photo(0) ?: d.art("gallery"), 67f, 63f, 206f, 256f)
    p.rect(67f, 63f, 273f, 319f, stroke = TplPainter.argb(0, 0, 0, 40), strokeW = .6f)
    // the label
    p.shadow(54f, cardT, 286f, cardB, 6f, 3f, 45)
    p.rect(54f, cardT, 286f, cardB, fill = TplPainter.hex("#FFFFFF"))
    p.text(73f, cardT + 15f, d.mTitle(), p.sans(14f, 700), INK)
    p.text(73f, cardT + 37f, d.orHint("alt"), p.instrument(14f), TplPainter.hex("#8A8178"))
    val small = p.sans(9.5f)
    val info = listOf(
        d.orHint("artist"),
        listOf(d.orHint("year"), d.orHint("material")).filter { it.isNotEmpty() }.joinToString(" \u00B7 "),
        d.orHint("size"),
    ).filter { it.isNotEmpty() }
    info.forEachIndexed { i, s -> p.text(73f, cardT + 64f + i * 17f, s, small, INK) }
    desc.forEachIndexed { i, s -> p.text(73f, descT + i * 16f, s, descFont, TplPainter.hex("#7D756C")) }
    return h
}

// ———————————————————————————————————————— 25 月度回顾 ————————————————————————————————————————

private val INKW = TplPainter.hex("#4A4540")
private val SUBW = TplPainter.hex("#9B8F84")
private val ROSE = TplPainter.hex("#B9786E")

/** The dot colour of a mood family. */
internal fun moodToneColor(tone: MoodTone): Int = when (tone) {
    MoodTone.WARM -> TplPainter.argb(185, 120, 110, 190)
    MoodTone.CALM -> TplPainter.argb(126, 154, 134, 190)
    MoodTone.BRIGHT -> TplPainter.argb(201, 170, 110, 190)
    MoodTone.BLUE -> TplPainter.argb(140, 150, 185, 190)
    MoodTone.TIRED -> TplPainter.argb(170, 160, 150, 190)
    MoodTone.STORM -> TplPainter.argb(160, 88, 74, 200)
    MoodTone.NONE -> TplPainter.argb(222, 212, 198, 160)
}

/** Example numbers for the market (no letters are read there). */
internal fun sampleMonthStats(month: YearMonth): MonthStats {
    val r = java.util.Random(11)
    val keys = listOf("calm", "calm", "happy", "happy", "happy", "excited", "sad", "")
    return MonthStats(
        month = month, letters = 23, words = 4812, pictures = 37,
        dayMoods = List(month.lengthOfMonth()) { keys[r.nextInt(keys.size)].ifEmpty { null } },
        topMood = "calm", longestTitle = tr(R.string.template_25_sample_longest), longestWords = 1204, latestMinute = 2 * 60 + 17,
    )
}

/** 1,204 / 4,812 */
private fun grouped(n: Int): String = "%,d".format(java.util.Locale.ROOT, n)

private fun TplInput.monthName(m: YearMonth): String = when {
    lang.startsWith("zh") -> chineseNumber(m.monthValue) + "\u6708"
    lang == "ja" -> "${m.monthValue}\u6708"
    lang == "ko" -> "${m.monthValue}\uC6D4"
    else -> m.month.getDisplayName(java.time.format.TextStyle.FULL, java.util.Locale.ENGLISH)
}

internal fun drawT25(p: TplPainter, d: TplInput): Float {
    val m = 28f
    val target = MonthStats.resolveMonth(d.value("month"), d.doc.date)
    val st = d.month ?: if (d.sample) sampleMonthStats(target) else MonthStats.of(target, emptyList())
    val days = st.dayMoods.size
    val cols = ceil(days / 3f).toInt().coerceAtLeast(1)
    val pitch = minOf(29f, (W - 2 * m) / cols)
    val dot = pitch * .69f
    val rows = ceil(days / cols.toFloat()).toInt()
    val dotsEnd = 222f + rows * 30f
    val shift = dotsEnd - 312f
    val h = maxOf(600f, 520f + shift + 40f)
    if (d.drawBackground) { p.canvas?.drawColor(TplPainter.hex("#FAF7F1")); p.grain(p.pageH, 4) }
    val title = d.doc.title.ifEmpty { if (d.sample) d.hint("title").ifEmpty { d.monthName(st.month) } else d.monthName(st.month) }
    val tw = p.text(m, 34f, title, p.sans(40f, 300), INKW)
    p.text(m + maxOf(120f, tw + 10f), 54f, d.fieldOr("subtitle", "a month in letters"), p.instrument(16f), ROSE)
    p.hline(m, m + 30f, 100f, ROSE, 1f)
    listOf(st.letters to R.string.template_25_unit_letters, st.words to R.string.template_25_unit_words, st.pictures to R.string.template_25_unit_pictures)
        .forEachIndexed { i, (n, unit) ->
            val x = m + i * 96f
            p.text(x, 116f, grouped(n), p.instrument(34f), INKW)
            p.text(x, 160f, tr(unit), p.sans(10f, 300), SUBW)
        }
    p.text(m, 196f, tr(R.string.template_25_moods), p.sans(11f, 500), INKW)
    st.dayMoods.forEachIndexed { k, key ->
        val x = m + (k % cols) * pitch; val y = 222f + (k / cols) * 30f
        p.oval(x, y, x + dot, y + dot, fill = moodToneColor(MoodTone.of(key)))
    }
    val moodLabel = MoodOptions.firstOrNull { it.key == st.topMood }?.label ?: "\u2014"
    p.text(m, 326f + shift, "${tr(R.string.template_25_top_mood)}  \u00B7  $moodLabel", p.sans(10.5f, 300), INKW)
    p.text(m, 352f + shift, d.label("photo"), p.sans(11f, 500), INKW)
    val photo = d.photo(0)
    val caption = d.orHint("photo")
    p.rotated(m + 70f, 445f + shift, 3f) {
        p.shadow(m, 380f + shift, m + 140f, 510f + shift, 4f, 3f, 50)
        p.rect(m, 380f + shift, m + 140f, 510f + shift, fill = TplPainter.hex("#FFFFFF"))
        if (photo != null) p.cover(photo, m + 5f, 385f + shift, 130f, 100f)
        else p.rect(m + 5f, 385f + shift, m + 135f, 485f + shift, fill = TplPainter.hex("#EFEAE2"))
        p.text(m + 8f, 490f + shift, caption, p.sans(8f, 300), SUBW)
    }
    val x2 = m + 160f
    p.text(x2, 392f + shift, tr(R.string.template_25_longest), p.sans(10f, 300), SUBW)
    if (st.longestWords > 0) {
        val name = st.longestTitle.ifEmpty { tr(R.string.template_25_untitled) }
        val nameLines = p.wrap("\u300A$name\u300B", p.sans(12f), W - m - x2).take(2)
        nameLines.forEachIndexed { i, s -> p.text(x2, 412f + shift + i * 16f, s, p.sans(12f), INKW) }
        val dy = (nameLines.size - 1).coerceAtLeast(0) * 16f
        val nw = p.text(x2, 434f + shift + dy, grouped(st.longestWords), p.instrument(16f), ROSE)
        p.text(x2 + nw + 6f, 438f + shift + dy, tr(R.string.template_25_words), p.sans(10f, 300), ROSE)
    } else p.text(x2, 412f + shift, "\u2014", p.sans(12f), INKW)
    p.text(x2, 470f + shift, tr(R.string.template_25_latest), p.sans(10f, 300), SUBW)
    val minute = st.latestMinute
    if (minute != null) {
        val hour = minute / 60
        val part = when (hour) { in 0..5 -> tr(R.string.template_25_dawn); in 6..11 -> tr(R.string.template_25_morning); in 12..17 -> tr(R.string.template_25_afternoon); else -> tr(R.string.template_25_evening) }
        val pw = p.text(x2, 492f + shift, part, p.sans(11f, 300), INKW)
        p.text(x2 + pw + 8f, 488f + shift, "%d:%02d".format(hour, minute % 60), p.instrument(17f), INKW)
    } else p.text(x2, 492f + shift, "\u2014", p.sans(11f, 300), INKW)
    return h
}
