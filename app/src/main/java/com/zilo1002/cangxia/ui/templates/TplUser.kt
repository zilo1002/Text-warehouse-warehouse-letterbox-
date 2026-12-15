package com.zilo1002.cangxia.ui.templates

/*
 * 2.2.2 新建模板: the drawing every template the writer makes shares — a labelled card in the house style
 * (warm paper, serif, rust rule): the template's name, the letter's title and date, one row per field, then the
 * letter's other lines on ruled paper. Numbers are dp of the 340 dp design; content that grows pushes down.
 */

private const val W = 340f

internal fun drawUserTemplate(p: TplPainter, d: TplInput): Float {
    val m = 24f
    val cardL = m; val cardR = W - m
    val labelFont = p.sans(11f, 700)
    val valueFont = p.serif(13f)
    val fields = d.template.fields.filter { it.inSkeleton }
    val labelW = (fields.maxOfOrNull { p.textWidth(it.label(d.lang), labelFont) } ?: 0f).coerceIn(48f, 112f)
    val valueX = cardL + 18f + labelW + 14f
    val valueW = cardR - 18f - valueX
    // 2.2.4 图片框: an image field's row holds a picture frame (3 : 2) instead of a value.
    val imageH = minOf(valueW * 2f / 3f, 150f)
    val rows = fields.map { f ->
        val labelLines = p.wrap(f.label(d.lang), labelFont, labelW).ifEmpty { listOf("") }
        val valueLines = if (f.image) emptyList<String>() else p.wrap(d.orHint(f.key), valueFont, valueW).ifEmpty { listOf("") }
        val rowH = if (f.image) maxOf(labelLines.size * 15f + 22f, imageH + 20f)
            else maxOf(40f, 22f + maxOf(labelLines.size * 15f, valueLines.size * 19f))
        Triple(labelLines, valueLines, rowH)
    }
    val cardT = 120f
    val rowsEnd = cardT + 14f + rows.sumOf { it.third.toDouble() }.toFloat()
    val noteFont = p.serif(11.5f)
    val notes = d.doc.lines.filter { it.isNotBlank() }.flatMap { p.wrap(it.trim(), noteFont, cardR - cardL - 36f) }
    val notesT = rowsEnd + 22f
    val ruleCount = maxOf(3, notes.size)
    val cardB = maxOf(rowsEnd + 20f, notesT + ruleCount * 26f + 18f)
    val footerY = maxOf(566f, cardB + 20f)
    val h = maxOf(600f, footerY + 28f)

    if (d.drawBackground) p.warmPaper(p.pageH, Tv.PAPER, Tv.FIBRE, 47)
    p.text(m, 30f, d.name, p.serif(28f, 700), Tv.INK)
    p.line(m, 78f, W - m, 78f, Tv.RUST, 1.6f)
    val title = d.doc.title.ifEmpty { if (d.sample) d.hint("title") else "" }
    p.text(m, 88f, listOf(title, d.dotDate()).filter { it.isNotEmpty() }.joinToString(" \u00B7 "), p.serif(11f), Tv.SUB)

    p.shadow(cardL, cardT, cardR, cardB, 5f, 2f, 28, 8f)
    p.rect(cardL, cardT, cardR, cardB, fill = Tv.CARD, stroke = Tv.LINE, strokeW = 1f, radius = 8f)
    var y = cardT + 14f
    rows.forEachIndexed { i, (labelLines, valueLines, rowH) ->
        labelLines.forEachIndexed { k, s -> p.text(cardL + 18f, y + 9f + k * 15f, s, labelFont, Tv.SUB) }
        valueLines.forEachIndexed { k, s -> p.text(valueX, y + 7f + k * 19f, s, valueFont, Tv.INK) }
        val field = fields[i]
        if (field.image) {
            val photo = d.doc.fieldPhotos[field.key]?.let { d.photo(it) }
            if (photo != null) p.cover(photo, valueX, y + 4f, valueW, imageH, radius = 3f)
            else drawPicturePlaceholder(p, valueX, y + 4f, valueW, imageH)
        }
        if (i != rows.size - 1 || notes.isNotEmpty()) p.hline(cardL + 18f, cardR - 18f, y + rowH - 6f, Tv.LINE, .8f)
        y += rowH
    }
    for (k in 0 until ruleCount) {
        val ly = notesT + k * 26f
        notes.getOrNull(k)?.let { p.text(cardL + 18f, ly, it, noteFont, Tv.INK) }
        p.hline(cardL + 18f, cardR - 18f, ly + 21f, TplPainter.hex("#E6DDCF"), .7f)
    }
    p.text(W - m, footerY, d.name, p.serif(10.5f), Tv.SUB, "ra")
    return h
}
