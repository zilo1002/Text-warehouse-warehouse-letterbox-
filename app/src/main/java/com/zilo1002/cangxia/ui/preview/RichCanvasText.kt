package com.zilo1002.cangxia.ui.preview

import android.content.Context
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Typeface
import android.text.Layout
import android.text.SpannableStringBuilder
import android.text.Spanned
import android.text.StaticLayout
import android.text.TextPaint
import android.text.style.AbsoluteSizeSpan
import android.text.style.AlignmentSpan
import android.text.style.BackgroundColorSpan
import android.text.style.ForegroundColorSpan
import android.text.style.LeadingMarginSpan
import android.text.style.LineBackgroundSpan
import android.text.style.LineHeightSpan
import android.text.style.MetricAffectingSpan
import android.text.style.RelativeSizeSpan
import android.text.style.ReplacementSpan
import android.text.style.StrikethroughSpan
import android.text.style.StyleSpan
import android.text.style.SubscriptSpan
import android.text.style.SuperscriptSpan
import android.text.style.UnderlineSpan
import androidx.compose.ui.graphics.isSpecified
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.BaselineShift
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.TextUnitType
import com.zilo1002.cangxia.data.ChoiceMarks
import com.zilo1002.cangxia.data.LineAlign
import com.zilo1002.cangxia.data.ParaStyle
import com.zilo1002.cangxia.ui.adaptive.PaneRules
import com.zilo1002.cangxia.ui.editor.features.choiceMarkOffsets
import com.zilo1002.cangxia.ui.editor.features.formattedTransformed
import com.zilo1002.cangxia.ui.editor.features.paragraphColorOf
import kotlin.math.roundToInt
import java.text.BreakIterator
import java.text.StringCharacterIterator
import java.util.Locale

/**
 * 2.0.0: the letter's text for 分享卡片 / 导出 PDF, laid out like the reader: the same formatting the app draws
 * (粗体 / 斜体 / 下划线 / 删除线 / 角标, 高亮, 字间距, 行间距, 对齐, 首行缩进, 悬挂缩进, 段落背景, ☐ / ○), built from the
 * reader's own AnnotatedString so the two never drift apart.
 *
 * Sizes are the phone's: [scale] canvas units per dp, so the text wraps where it wrapped on the phone and the
 * 贴纸层 (placed in dp) lands on the same words.
 */
internal object RichCanvasText {
    /** The editor page's width in dp (the sticker layer's box): the screen, capped like the editor, minus its side padding. */
    fun editorPageWidthDp(context: Context): Float {
        val m = context.resources.displayMetrics
        val screen = m.widthPixels / m.density
        return (minOf(screen, PaneRules.READABLE_MAX_WIDTH_DP) - 32f).coerceAtLeast(200f)
    }

    /** The text inside the page: the field's own 16 dp padding on each side. */
    fun editorTextWidthDp(context: Context): Float = editorPageWidthDp(context) - 32f

    /** Editor body line height for its font size (bodyLarge: 24 sp for 16 sp). */
    const val DEFAULT_LINE_HEIGHT_EM = 1.5f

    fun layout(
        text: String,
        firstLine: Int,
        segmentStart: Int,
        align: LineAlign,
        para: ParaStyle,
        width: Float,
        scale: Float,
        fontSizeSp: Float,
        textColor: Int,
        baseAlign: Layout.Alignment,
        justify: Boolean = false,
        softPaper: Boolean = false,
        /** 2.2.5: the letter's font (null = the default), its paper's line height (× text size) and letter spacing (em). */
        typeface: Typeface? = null,
        lineHeightEm: Float = DEFAULT_LINE_HEIGHT_EM,
        letterSpacingEm: Float = 0f,
    ): StaticLayout {
        val textSize = fontSizeSp * scale
        val formatted = formattedTransformed(text, firstLine, segmentStart, align, para, softPaper).text
        val drawn = formatted.text
        val sb = SpannableStringBuilder(drawn)
        val flags = Spanned.SPAN_EXCLUSIVE_EXCLUSIVE
        for (r in formatted.spanStyles) {
            val st = r.item
            val a = r.start.coerceIn(0, drawn.length)
            val b = r.end.coerceIn(a, drawn.length)
            if (b <= a) continue
            val bold = st.fontWeight != null && st.fontWeight!!.weight >= FontWeight.Bold.weight
            val italic = st.fontStyle == FontStyle.Italic
            if (bold || italic) sb.setSpan(StyleSpan(if (bold && italic) Typeface.BOLD_ITALIC else if (bold) Typeface.BOLD else Typeface.ITALIC), a, b, flags)
            st.textDecoration?.let { d ->
                if (d.contains(TextDecoration.Underline)) sb.setSpan(UnderlineSpan(), a, b, flags)
                if (d.contains(TextDecoration.LineThrough)) sb.setSpan(StrikethroughSpan(), a, b, flags)
            }
            when (st.baselineShift) {
                BaselineShift.Superscript -> sb.setSpan(SuperscriptSpan(), a, b, flags)
                BaselineShift.Subscript -> sb.setSpan(SubscriptSpan(), a, b, flags)
                else -> Unit
            }
            if (st.fontSize.type == TextUnitType.Em) sb.setSpan(RelativeSizeSpan(st.fontSize.value), a, b, flags)
            else if (st.fontSize.type == TextUnitType.Sp) sb.setSpan(AbsoluteSizeSpan((st.fontSize.value * scale).roundToInt()), a, b, flags)
            if (st.letterSpacing.type == TextUnitType.Em) sb.setSpan(LetterSpacingSpan(st.letterSpacing.value), a, b, flags)
            if (st.background.isSpecified && st.background.alpha > 0f) sb.setSpan(BackgroundColorSpan(st.background.toArgb()), a, b, flags)
            if (st.color.isSpecified && st.color.alpha > 0f) sb.setSpan(ForegroundColorSpan(st.color.toArgb()), a, b, flags)
        }
        // Paragraph layout: alignment, 行间距, 悬挂缩进 per run of lines; every line gets the editor's line height.
        val defaultLine = (textSize * lineHeightEm).roundToInt()
        sb.setSpan(FixedLineHeight(defaultLine), 0, drawn.length, Spanned.SPAN_INCLUSIVE_INCLUSIVE)
        for (r in formatted.paragraphStyles) {
            val p = r.item
            val a = r.start.coerceIn(0, drawn.length)
            val b = r.end.coerceIn(a, drawn.length)
            if (b <= a) continue
            val al = when (p.textAlign) {
                TextAlign.Center -> Layout.Alignment.ALIGN_CENTER
                TextAlign.End, TextAlign.Right -> Layout.Alignment.ALIGN_OPPOSITE
                TextAlign.Start, TextAlign.Left -> Layout.Alignment.ALIGN_NORMAL
                else -> null
            }
            // Plain (not SPAN_PARAGRAPH) flags: a paragraph span off a paragraph boundary would throw.
            if (al != null && al != baseAlign) sb.setSpan(AlignmentSpan.Standard(al), a, b, flags)
            if (p.lineHeight.type == TextUnitType.Em) sb.setSpan(FixedLineHeight((textSize * p.lineHeight.value).roundToInt()), a, b, flags)
            p.textIndent?.let { ti ->
                if (ti.restLine.type == TextUnitType.Em && ti.restLine.value > 0f) {
                    sb.setSpan(LeadingMarginSpan.Standard(0, (textSize * ti.restLine.value).roundToInt()), a, b, flags)
                }
            }
        }
        // 段落背景: full-width blocks behind the lines of a paragraph.
        if (para.backgrounds.isNotEmpty()) {
            var line = firstLine
            var start = 0
            while (start <= drawn.length) {
                val nl = drawn.indexOf('\n', start).let { if (it < 0) drawn.length else it }
                para.backgrounds[line]?.let { hex ->
                    val c = paragraphColorOf(hex, softPaper).toArgb()
                    sb.setSpan(ParagraphBlock(c), start, (nl + 1).coerceAtMost(drawn.length).coerceAtLeast(start), Spanned.SPAN_INCLUSIVE_EXCLUSIVE)
                }
                if (nl >= drawn.length) break
                start = nl + 1
                line++
            }
        }
        // ☐ / ○: drawn as real boxes and circles.
        for (i in choiceMarkOffsets(drawn)) sb.setSpan(ChoiceBox(drawn[i], textColor), i, i + 1, flags)

        val paint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = textColor
            this.textSize = textSize
            this.typeface = typeface ?: Typeface.create(Typeface.DEFAULT, Typeface.NORMAL)
            if (letterSpacingEm != 0f) this.letterSpacing = letterSpacingEm
        }
        val builder = StaticLayout.Builder.obtain(sb, 0, sb.length, paint, width.roundToInt().coerceAtLeast(1))
            .setAlignment(baseAlign)
            .setIncludePad(false)
            .setLineSpacing(0f, 1f)
        // INTER_WORD stretches word spacing, which CJK text (no word spaces) does not have: verified unchanged on
        // Chinese lines. CJK justification is done by spreading each line by character (drawSpreadLine's caller),
        // so the platform mode is only for Latin text here.
        if (justify && !isCjkDominant(drawn) && android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.O) {
            builder.setJustificationMode(Layout.JUSTIFICATION_MODE_INTER_WORD)
        }
        return builder.build()
    }

    /** Draws line [line] of [layout] with its top at ([left], [top]). */
    fun drawLine(canvas: Canvas, layout: StaticLayout, line: Int, left: Float, top: Float) {
        val lt = layout.getLineTop(line)
        val lb = layout.getLineBottom(line)
        val save = canvas.save()
        canvas.translate(left, top - lt)
        canvas.clipRect(-24f, lt.toFloat(), layout.width + 24f, lb.toFloat())
        layout.draw(canvas)
        canvas.restoreToCount(save)
    }

    fun lineHeight(layout: StaticLayout, line: Int): Float = (layout.getLineBottom(line) - layout.getLineTop(line)).toFloat()

    /** True when CJK letters outnumber other letters (Chinese justification spreads characters, not words). */
    fun isCjkDominant(text: CharSequence): Boolean {
        var cjk = 0
        var other = 0
        var i = 0
        while (i < text.length) {
            val cp = Character.codePointAt(text, i)
            i += Character.charCount(cp)
            when {
                isCjkCodePoint(cp) -> cjk++
                Character.isLetter(cp) -> other++
            }
        }
        return cjk > 0 && cjk > other
    }

    private fun isCjkCodePoint(cp: Int): Boolean =
        cp in 0x3400..0x4DBF || cp in 0x4E00..0x9FFF || cp in 0xF900..0xFAFF ||
            cp in 0x3040..0x30FF || cp in 0x31F0..0x31FF ||
            cp in 0xAC00..0xD7AF || cp in 0x1100..0x11FF ||
            cp in 0x3000..0x303F || cp in 0xFF00..0xFF60

    /** True when [line] is the last line of its paragraph (justification leaves these alone; 分散对齐 spreads them too). */
    fun isParagraphLastLine(layout: StaticLayout, line: Int): Boolean {
        if (line >= layout.lineCount - 1) return true
        val end = layout.getLineEnd(line)
        val text = layout.text
        if (end in 1..text.length && text[end - 1] == '\n') return true
        if (end < text.length && text[end] == '\n') return true
        return false
    }

    /** The leading margin (first-line / hanging indent) in front of [line], without any alignment offset. */
    fun lineLeftMargin(layout: StaticLayout, line: Int): Float {
        val start = layout.getLineStart(line)
        val end = layout.getLineEnd(line)
        if (end <= start) return 0f
        val first = line == 0 || isParagraphLastLine(layout, line - 1)
        var m = 0f
        val spanned = layout.text as? Spanned ?: return 0f
        for (span in spanned.getSpans(start, end, LeadingMarginSpan::class.java)) {
            m += span.getLeadingMargin(first).toFloat()
        }
        return m.coerceIn(0f, layout.width.toFloat())
    }

    private fun graphemeCount(text: CharSequence): Int {
        if (text.isEmpty()) return 0
        val it = BreakIterator.getCharacterInstance(Locale.getDefault())
        it.setText(StringCharacterIterator(text.toString()))
        var n = 0
        while (it.next() != BreakIterator.DONE) n++
        return n
    }

    /**
     * [line] of [layout] rebuilt as one line stretched across the column by letter spacing: 两端对齐 for CJK lines
     * INTER_WORD cannot stretch, and 分散对齐 for a paragraph's last line. Returns the layout and its left margin,
     * or null when the line already fills the column (or has fewer than two glyphs).
     */
    fun spreadLineLayout(layout: StaticLayout, line: Int): Pair<StaticLayout, Float>? {
        val start = layout.getLineStart(line)
        var end = layout.getLineEnd(line)
        val text = layout.text
        while (end > start && text[end - 1] == '\n') end--
        while (end > start && text[end - 1] == ' ') end--
        if (end <= start) return null
        val units = graphemeCount(text.subSequence(start, end))
        if (units <= 1) return null
        val margin = lineLeftMargin(layout, line)
        val avail = layout.width - margin.roundToInt()
        if (avail <= 0) return null
        // Same spans (bold, colour, backgrounds…), without the alignment / leading margin applied by hand here.
        val copy = SpannableStringBuilder(text.subSequence(start, end))
        for (span in copy.getSpans(0, copy.length, AlignmentSpan::class.java)) copy.removeSpan(span)
        for (span in copy.getSpans(0, copy.length, LeadingMarginSpan::class.java)) copy.removeSpan(span)
        // A uniform 字间距 span would override the paint's letter spacing while drawing; fold it into the paint so
        // the extra spread below is not silently ignored on those lines.
        val base = TextPaint(Paint.ANTI_ALIAS_FLAG).apply { set(layout.paint) }
        val spacingSpans = copy.getSpans(0, copy.length, LetterSpacingSpan::class.java).toList()
        val uniformEm = spacingSpans.map { it.em }.distinct().singleOrNull()
        if (uniformEm != null) spacingSpans.forEach { copy.removeSpan(it) }
        val baseEm = uniformEm ?: base.letterSpacing
        val textSize = base.textSize.coerceAtLeast(1f)
        fun build(extraEm: Float, widthPx: Int): StaticLayout {
            val paint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
                set(base)
                letterSpacing = baseEm + extraEm
            }
            return StaticLayout.Builder.obtain(copy, 0, copy.length, paint, widthPx)
                .setAlignment(Layout.Alignment.ALIGN_NORMAL)
                .setIncludePad(false)
                .setLineSpacing(0f, 1f)
                .build()
        }
        // Letter spacing is measured after every character (the last included) and drawn with half of it before
        // the first, so the glyphs on canvas end at measuredRight - spacingPx and start at spacingPx / 2.
        // drawSpreadLine shifts by -spacingPx / 2, putting the first glyph at the margin and the last at this edge.
        fun canvasRight(l: StaticLayout): Float {
            val spacingPx = l.paint.letterSpacing * l.paint.textSize
            return (l.getLineRight(0) - l.getLineLeft(0)) - spacingPx
        }
        val natural = build(0f, avail)
        if (natural.lineCount != 1) return null
        val extra = avail - canvasRight(natural)
        if (extra <= 0.5f) return null
        var em = extra / textSize / (units - 1)
        fun wideBuild(extraEm: Float): StaticLayout {
            val spacingPx = (baseEm + extraEm) * textSize
            val w = avail + (spacingPx * units).roundToInt() + 16
            return build(extraEm, w.coerceAtLeast(avail))
        }
        var spread = wideBuild(em)
        if (spread.lineCount != 1) return null
        val err = avail - canvasRight(spread)
        if (kotlin.math.abs(err) > 0.75f) {
            em += err / textSize / (units - 1)
            if (em >= 0f) spread = wideBuild(em).takeIf { it.lineCount == 1 } ?: spread
        }
        return spread to margin
    }

    /** Draws [line] spread across the column (see [spreadLineLayout]); false when it does not apply (draw normally). */
    fun drawSpreadLine(canvas: Canvas, layout: StaticLayout, line: Int, left: Float, top: Float): Boolean {
        val (spread, margin) = spreadLineLayout(layout, line) ?: return false
        val lt = spread.getLineTop(0)
        val lb = spread.getLineBottom(0)
        val spacingPx = spread.paint.letterSpacing * spread.paint.textSize
        val save = canvas.save()
        // Clip to this column (the spread layout itself is wider, so its background cannot spill into the next).
        canvas.clipRect(left + margin - 24f, top, left + layout.width + 24f, top + (lb - lt))
        canvas.translate(left + margin - spacingPx / 2f, top - lt)
        spread.draw(canvas)
        canvas.restoreToCount(save)
        return true
    }

    fun alignmentOf(align: String): Layout.Alignment = when (align) {
        "center" -> Layout.Alignment.ALIGN_CENTER
        "right" -> Layout.Alignment.ALIGN_OPPOSITE
        else -> Layout.Alignment.ALIGN_NORMAL
    }
}

/** 字间距 in em. */
private class LetterSpacingSpan(val em: Float) : MetricAffectingSpan() {
    override fun updateDrawState(tp: TextPaint) { tp.letterSpacing = em }
    override fun updateMeasureState(tp: TextPaint) { tp.letterSpacing = em }
}

/** Every line of the range is [px] tall, the extra split above and below the glyphs (like Compose's lineHeight). */
private class FixedLineHeight(private val px: Int) : LineHeightSpan {
    override fun chooseHeight(text: CharSequence?, start: Int, end: Int, spanstartv: Int, lineHeight: Int, fm: Paint.FontMetricsInt) {
        val h = fm.descent - fm.ascent
        if (h <= 0 || px <= 0) return
        val diff = px - h
        val up = diff / 2
        fm.ascent -= up
        fm.descent += diff - up
        fm.top = fm.ascent
        fm.bottom = fm.descent
    }
}

/** 段落背景 across the whole width of each line. */
private class ParagraphBlock(private val color: Int) : LineBackgroundSpan {
    override fun drawBackground(
        canvas: Canvas, paint: Paint, left: Int, right: Int, top: Int, baseline: Int, bottom: Int,
        text: CharSequence, start: Int, end: Int, lineNumber: Int,
    ) {
        val old = paint.color
        paint.color = color
        canvas.drawRect(left.toFloat(), top.toFloat(), right.toFloat(), bottom.toFloat(), paint)
        paint.color = old
    }
}

/** A ☐ / ☑ / ○ / ◉ drawn as a real checkbox or radio button, about one character wide. */
private class ChoiceBox(private val mark: Char, private val ink: Int) : ReplacementSpan() {
    override fun getSize(paint: Paint, text: CharSequence?, start: Int, end: Int, fm: Paint.FontMetricsInt?): Int {
        if (fm != null) paint.getFontMetricsInt(fm)
        return (paint.textSize * 1.05f).roundToInt()
    }

    override fun draw(canvas: Canvas, text: CharSequence?, start: Int, end: Int, x: Float, top: Int, y: Int, bottom: Int, paint: Paint) {
        val side = paint.textSize * .78f
        val fm = paint.fontMetrics
        val cy = y + (fm.ascent + fm.descent) / 2f
        val cx = x + paint.textSize * 1.05f / 2f
        val box = RectF(cx - side / 2f, cy - side / 2f, cx + side / 2f, cy + side / 2f)
        val stroke = (side * .1f).coerceAtLeast(1f)
        val accent = android.graphics.Color.rgb(156, 74, 46)
        val p = Paint(Paint.ANTI_ALIAS_FLAG)
        val on = mark == ChoiceMarks.BOX_ON || mark == ChoiceMarks.RADIO_ON
        if (ChoiceMarks.isBox(mark)) {
            val r = side * .2f
            if (on) {
                p.color = accent
                canvas.drawRoundRect(box, r, r, p)
                p.color = android.graphics.Color.WHITE
                p.style = Paint.Style.STROKE
                p.strokeWidth = stroke * 1.3f
                p.strokeCap = Paint.Cap.ROUND
                p.strokeJoin = Paint.Join.ROUND
                val path = android.graphics.Path().apply {
                    moveTo(cx - side * .27f, cy + side * .02f)
                    lineTo(cx - side * .07f, cy + side * .22f)
                    lineTo(cx + side * .29f, cy - side * .2f)
                }
                canvas.drawPath(path, p)
            } else {
                p.color = ink
                p.alpha = 190
                p.style = Paint.Style.STROKE
                p.strokeWidth = stroke
                box.inset(stroke / 2f, stroke / 2f)
                canvas.drawRoundRect(box, r, r, p)
            }
        } else {
            p.style = Paint.Style.STROKE
            p.strokeWidth = stroke
            p.color = if (on) accent else ink
            if (!on) p.alpha = 190
            canvas.drawCircle(cx, cy, side / 2f - stroke / 2f, p)
            if (on) {
                p.style = Paint.Style.FILL
                canvas.drawCircle(cx, cy, side * .24f, p)
            }
        }
    }
}
