package com.zilo1002.cangxia.ui.editor.features

import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.isSpecified
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.ParagraphStyle
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.text.input.OffsetMapping
import androidx.compose.ui.text.input.TransformedText
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.BaselineShift
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextIndent
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp
import com.zilo1002.cangxia.data.LineAlign
import com.zilo1002.cangxia.data.ParaStyle

/*
 * 1.6.8 per-line alignment, drawn without touching the stored text; 1.8.6 adds 首行缩进 and 字体高亮.
 *
 * Each line becomes its own paragraph with its own alignment / first-line indent. Line breaks inside the drawn copy
 * are swapped for an invisible zero-width space (same length, so cursor and selection offsets map 1:1): Compose
 * already starts every paragraph on a new line, and a real '\n' at a paragraph's end would draw an extra empty line.
 * Only a break that ends the whole text stays real, so the empty last line (where the cursor goes after Enter) still
 * shows. Highlights are background spans on the same offsets. 段落背景 is not part of the text: it is drawn behind the
 * text from its layout (see [ParagraphBackgroundPainter]).
 */

fun textAlignOf(align: String): TextAlign = when (align) {
    "center" -> TextAlign.Center
    "right" -> TextAlign.End
    else -> TextAlign.Start
}

private const val ZERO_WIDTH_SPACE = '\u200B'


/** "RRGGBB" (as ParaStyle / DividerToken store it) → colour; [fallback] when unreadable. */
fun colorOfHex(hex: String, fallback: Color = Color.Transparent): Color {
    val clean = hex.removePrefix("#")
    if (clean.length != 6) return fallback
    val value = clean.toLongOrNull(16) ?: return fallback
    return Color(0xFF000000L or value)
}

/*
 * 1.8.7 柔光高亮: on dark paper (light text) a solid bright highlight or paragraph block would swallow the light
 * letters, so the same colour is drawn as a soft translucent glow instead and the text keeps its own colour.
 */
private const val SOFT_HIGHLIGHT_ALPHA = 0.38f
private const val SOFT_BACKGROUND_ALPHA = 0.22f

/** 2.0.1: the grey of a finished to-do line (◉), on light or dark paper. */
fun doneTextColor(soft: Boolean): Color = if (soft) Color.White.copy(alpha = .42f) else Color(0xFFA19C93)

/** True when [textColor] is light, i.e. the letter sits on dark paper. */
fun isSoftPaper(textColor: Color): Boolean = textColor.isSpecified && textColor.luminance() > 0.5f

fun highlightColorOf(hex: String, soft: Boolean): Color =
    colorOfHex(hex).let { if (soft) it.copy(alpha = SOFT_HIGHLIGHT_ALPHA) else it }

fun paragraphColorOf(hex: String, soft: Boolean): Color =
    colorOfHex(hex).let { if (soft) it.copy(alpha = SOFT_BACKGROUND_ALPHA) else it }

/**
 * 1.9.0: maps stored offsets to drawn ones when 首行缩进 adds two ideographic spaces in front of indented lines.
 * [starts] are the stored offsets of the indented line starts, ascending. The added spaces map back to their line's
 * start, so a tap on them puts the cursor at the beginning of the line.
 */
class IndentOffsetMapping(private val starts: IntArray, private val originalLength: Int) : OffsetMapping {
    override fun originalToTransformed(offset: Int): Int {
        val o = offset.coerceIn(0, originalLength)
        var shift = 0
        for (s in starts) { if (s <= o) shift += INDENT.length else break }
        return o + shift
    }

    override fun transformedToOriginal(offset: Int): Int {
        var shift = 0
        for (s in starts) {
            val drawnStart = s + shift
            if (offset < drawnStart) break
            if (offset < drawnStart + INDENT.length) return s
            shift += INDENT.length
        }
        return (offset - shift).coerceIn(0, originalLength)
    }

    companion object {
        /** Two ideographic spaces = the 2-character first-line indent of Chinese writing. */
        const val INDENT = "\u3000\u3000"
    }
}

/**
 * [text] starts on body line [firstLine] at raw body offset [segmentStart]. Without any per-line choice, indent or
 * highlight touching it, it is returned untouched.
 *
 * 1.9.0 (cursor reaches every character): 首行缩进 is drawn as two ideographic spaces in front of the line, not as a
 * paragraph indent, so indented text stays one paragraph with real line breaks and the cursor / selection handles
 * can reach the last character of every line. Paragraphs are only made where per-line alignment changes, one per
 * run of lines with the same alignment.
 */
fun formattedTransformed(text: String, firstLine: Int, segmentStart: Int, align: LineAlign, para: ParaStyle, soft: Boolean = false): TransformedText {
    if (text.isEmpty()) return TransformedText(AnnotatedString(text), OffsetMapping.Identity)
    // Line starts of this segment (stored offsets) and their body line numbers.
    val lineStarts = ArrayList<Int>()
    lineStarts += 0
    text.forEachIndexed { i, c -> if (c == '\n') lineStarts += i + 1 }
    val indented = if (para.hasIndent) lineStarts.indices.filter { para.indentOf(firstLine + it) } else emptyList()
    val indentStarts = IntArray(indented.size) { lineStarts[indented[it]] }
    val mapping: OffsetMapping = if (indentStarts.isEmpty()) OffsetMapping.Identity else IndentOffsetMapping(indentStarts, text.length)
    fun t(o: Int) = mapping.originalToTransformed(o)

    // Runs of lines with the same paragraph layout (alignment, 2.0.0 行间距 / 悬挂缩进); a paragraph per run only when
    // some line differs from the rest, one paragraph for all when they share a layout other than the plain one.
    val keyOfLine = lineStarts.indices.map { ParaKey(align.alignOf(firstLine + it), para.lineHeightOf(firstLine + it), para.hangOf(firstLine + it)) }
    val splitRuns = keyOfLine.distinct().size > 1
    val wholeKey = keyOfLine.first().takeIf { !splitRuns && (it.lineHeight != null || it.hang) }
    val drawn = StringBuilder(text.length + indentStarts.size * IndentOffsetMapping.INDENT.length)
    var nextIndent = 0
    for (i in text.indices) {
        if (nextIndent < indentStarts.size && indentStarts[nextIndent] == i) { drawn.append(IndentOffsetMapping.INDENT); nextIndent++ }
        drawn.append(text[i])
    }
    if (nextIndent < indentStarts.size && indentStarts[nextIndent] == text.length) drawn.append(IndentOffsetMapping.INDENT)

    val paragraphs = ArrayList<AnnotatedString.Range<ParagraphStyle>>()
    if (splitRuns) {
        var runFirst = 0
        for (line in 1..lineStarts.size) {
            if (line < lineStarts.size && keyOfLine[line] == keyOfLine[runFirst]) continue
            // Run = lines runFirst until line-1. Its drawn range starts at the line start (before any indent).
            val start = t(lineStarts[runFirst]) - (if (lineStarts[runFirst] in indentStarts) IndentOffsetMapping.INDENT.length else 0)
            val end = if (line < lineStarts.size) {
                // The break that ends a run is drawn as a zero-width space: Compose starts the next paragraph on
                // its own line, and a real line break at a paragraph's end would add an empty line.
                val breakAt = t(lineStarts[line] - 1)
                drawn.setCharAt(breakAt, ZERO_WIDTH_SPACE)
                breakAt + 1
            } else drawn.length
            if (end > start) paragraphs += AnnotatedString.Range(keyOfLine[runFirst].style(), start, end)
            runFirst = line
        }
    } else if (wholeKey != null) {
        paragraphs += AnnotatedString.Range(wholeKey.style(), 0, drawn.length)
    }

    var spans: List<AnnotatedString.Range<SpanStyle>> = emptyList()
    if (para.highlights.isNotEmpty()) {
        val segmentEnd = segmentStart + text.length
        val list = ArrayList<AnnotatedString.Range<SpanStyle>>()
        for (h in para.highlights) {
            if (h.end <= segmentStart || h.start >= segmentEnd) continue
            val s = t((h.start - segmentStart).coerceIn(0, text.length))
            val e = t((h.end - segmentStart).coerceIn(0, text.length))
            if (e > s) list += AnnotatedString.Range(SpanStyle(background = highlightColorOf(h.colorHex, soft)), s, e)
        }
        spans = list
    }
    // 2.0.0 字间距: per line (the indent spaces of a line spaced like the line).
    if (para.letterSpacingAll != null || para.letterSpacingLines.isNotEmpty()) {
        val list = ArrayList(spans)
        for (i in lineStarts.indices) {
            val em = para.letterSpacingOf(firstLine + i) ?: continue
            val lineEnd = if (i + 1 < lineStarts.size) lineStarts[i + 1] - 1 else text.length
            val s = t(lineStarts[i]) - (if (lineStarts[i] in indentStarts) IndentOffsetMapping.INDENT.length else 0)
            val e = t(lineEnd)
            if (e > s) list += AnnotatedString.Range(SpanStyle(letterSpacing = em.em), s, e)
        }
        spans = list
    }
    // 2.0.0 字体小工具: 粗体 / 斜体 / 下划线 / 删除线 / 角标, one span per stretch with the same set of marks.
    if (para.marks.isNotEmpty()) {
        val segmentEnd = segmentStart + text.length
        val inside = para.marks.filter { it.end > segmentStart && it.start < segmentEnd }
        if (inside.isNotEmpty()) {
            val cuts = sortedSetOf<Int>()
            for (m in inside) { cuts += (m.start - segmentStart).coerceIn(0, text.length); cuts += (m.end - segmentStart).coerceIn(0, text.length) }
            val list = ArrayList(spans)
            val points = cuts.toList()
            for (k in 0 until points.size - 1) {
                val a = points[k]; val b = points[k + 1]
                if (b <= a) continue
                val types = inside.filter { it.start - segmentStart <= a && it.end - segmentStart >= b }.map { it.type }.toSet()
                markStyle(types)?.let { list += AnnotatedString.Range(it, t(a), t(b)) }
            }
            spans = list
        }
    }
    // 2.0.0 多选 / 单选: the mark's glyph is hidden; a real box / circle is painted in its place (paintChoiceMarks).
    if (lineStarts.any { it < text.length && com.zilo1002.cangxia.data.ChoiceMarks.isChoice(text[it]) }) {
        val list = ArrayList(spans)
        for (st in lineStarts) {
            if (st < text.length && com.zilo1002.cangxia.data.ChoiceMarks.isChoice(text[st])) {
                list += AnnotatedString.Range(SpanStyle(color = androidx.compose.ui.graphics.Color.Transparent), t(st), t(st) + 1)
                // 2.0.1: a done to-do (◉) greys out the rest of its line.
                if (text[st] == com.zilo1002.cangxia.data.ChoiceMarks.RADIO_ON) {
                    val nl = text.indexOf('\n', st).let { if (it < 0) text.length else it }
                    if (nl > st + 1) list += AnnotatedString.Range(SpanStyle(color = doneTextColor(soft)), t(st + 1), t(nl))
                }
            }
        }
        spans = list
    }
    if (indentStarts.isEmpty() && paragraphs.isEmpty() && spans.isEmpty()) return TransformedText(AnnotatedString(text), OffsetMapping.Identity)
    return TransformedText(AnnotatedString(drawn.toString(), spanStyles = spans, paragraphStyles = paragraphs), mapping)
}

/** 2.0.0: a line's paragraph layout. */
private data class ParaKey(val align: String, val lineHeight: Float?, val hang: Boolean) {
    fun style() = ParagraphStyle(
        textAlign = textAlignOf(align),
        lineHeight = lineHeight?.em ?: TextUnit.Unspecified,
        textIndent = if (hang) TextIndent(firstLine = 0.sp, restLine = HANG_INDENT_EM.em) else null,
    )
}

/** 悬挂缩进: wrapped lines of a paragraph start this many characters in. */
const val HANG_INDENT_EM = 2f

/** 2.0.0: the span for a set of marks, or null for none. */
fun markStyle(types: Set<String>): SpanStyle? {
    if (types.isEmpty()) return null
    val decorations = buildList {
        if (com.zilo1002.cangxia.data.Mark.UNDERLINE in types) add(TextDecoration.Underline)
        if (com.zilo1002.cangxia.data.Mark.STRIKE in types) add(TextDecoration.LineThrough)
    }
    val sup = com.zilo1002.cangxia.data.Mark.SUPER in types
    val sub = !sup && com.zilo1002.cangxia.data.Mark.SUB in types
    return SpanStyle(
        fontWeight = if (com.zilo1002.cangxia.data.Mark.BOLD in types) FontWeight.Bold else null,
        fontStyle = if (com.zilo1002.cangxia.data.Mark.ITALIC in types) FontStyle.Italic else null,
        textDecoration = if (decorations.isEmpty()) null else TextDecoration.combine(decorations),
        baselineShift = if (sup) BaselineShift.Superscript else if (sub) BaselineShift.Subscript else null,
        fontSize = if (sup || sub) 0.7.em else TextUnit.Unspecified,
    )
}

/** The drawn text only (read-only views). */
fun formattedText(text: String, firstLine: Int, segmentStart: Int, align: LineAlign, para: ParaStyle, soft: Boolean = false): AnnotatedString =
    formattedTransformed(text, firstLine, segmentStart, align, para, soft).text

/** Kept for callers that only need per-line alignment. */
fun lineAlignedText(text: String, firstLine: Int, spec: LineAlign): AnnotatedString =
    formattedText(text, firstLine, 0, spec, ParaStyle())

/** Editor text fields: draws alignment, indent and highlights, offsets unchanged. */
class FormattedTextTransformation(
    private val firstLine: Int,
    private val segmentStart: Int,
    private val align: LineAlign,
    private val para: ParaStyle,
    private val soft: Boolean = false,
) : VisualTransformation {
    override fun filter(text: AnnotatedString): TransformedText =
        formattedTransformed(text.text, firstLine, segmentStart, align, para, soft)

    override fun equals(other: Any?): Boolean =
        other is FormattedTextTransformation && other.firstLine == firstLine && other.segmentStart == segmentStart &&
            other.align == align && other.para == para && other.soft == soft

    override fun hashCode(): Int {
        var h = firstLine
        h = 31 * h + segmentStart
        h = 31 * h + align.hashCode()
        h = 31 * h + para.hashCode()
        return 31 * h + soft.hashCode()
    }
}

/** Only the parts that change the drawn text matter here (paragraph backgrounds are drawn separately). */
fun formattedTransformation(firstLine: Int, segmentStart: Int, align: LineAlign, para: ParaStyle, soft: Boolean = false): VisualTransformation {
    // 2.0.3: always the formatted transformation: with nothing formatted it still hides the ☐ / ○ glyphs behind
    // their painted boxes (and is the plain text otherwise).
    val textPart = para.copy(backgrounds = emptyMap())
    return FormattedTextTransformation(firstLine, segmentStart, align, textPart, soft)
}

fun lineAlignTransformation(firstLine: Int, spec: LineAlign): VisualTransformation =
    formattedTransformation(firstLine, 0, spec, ParaStyle())

/**
 * 1.8.6 段落背景: full-width rounded blocks behind the lines that have a background, worked out from the text's
 * layout. The blocks are cached until the layout, the raw text or the choices change, so redraws (cursor blink,
 * scrolling) cost nothing.
 */
class ParagraphBackgroundPainter {
    private var cachedLayout: TextLayoutResult? = null
    private var cachedText: String? = null
    private var cachedFirstLine = -1
    private var cachedBackgrounds: Map<Int, String>? = null
    private var cachedSoft = false
    private var blocks: List<Triple<Float, Float, Color>> = emptyList()

    fun draw(scope: DrawScope, layout: TextLayoutResult, rawText: String, firstLine: Int, backgrounds: Map<Int, String>, bleed: Float, radius: Float, soft: Boolean = false, mapping: OffsetMapping = OffsetMapping.Identity) {
        if (backgrounds.isEmpty()) return
        if (layout !== cachedLayout || rawText != cachedText || firstLine != cachedFirstLine || backgrounds != cachedBackgrounds || soft != cachedSoft) {
            blocks = computeBlocks(layout, rawText, firstLine, backgrounds, soft, mapping)
            cachedSoft = soft
            cachedLayout = layout
            cachedText = rawText
            cachedFirstLine = firstLine
            cachedBackgrounds = backgrounds
        }
        for ((top, bottom, color) in blocks) {
            scope.drawRoundRect(
                color = color,
                topLeft = Offset(-bleed, top),
                size = Size(scope.size.width + bleed * 2, bottom - top),
                cornerRadius = CornerRadius(radius, radius),
            )
        }
    }

    private fun computeBlocks(layout: TextLayoutResult, text: String, firstLine: Int, backgrounds: Map<Int, String>, soft: Boolean, mapping: OffsetMapping): List<Triple<Float, Float, Color>> {
        if (layout.layoutInput.text.length != mapping.originalToTransformed(text.length)) return emptyList()
        val lastLine = firstLine + text.count { it == '\n' }
        if (backgrounds.keys.none { it in firstLine..lastLine }) return emptyList()
        val result = ArrayList<Triple<Float, Float, Color>>()
        var blockHex: String? = null
        var blockTop = 0f
        var blockBottom = 0f
        fun flush() {
            val hex = blockHex ?: return
            result += Triple(blockTop, blockBottom, paragraphColorOf(hex, soft))
            blockHex = null
        }
        var lineStart = 0
        var line = firstLine
        while (true) {
            val nl = text.indexOf('\n', lineStart)
            val lineEnd = if (nl < 0) text.length else nl
            val hex = backgrounds[line]
            if (hex != null) {
                val top = layout.getLineTop(layout.getLineForOffset(mapping.originalToTransformed(lineStart)))
                val last = if (lineEnd > lineStart) lineEnd - 1 else lineStart
                val bottom = layout.getLineBottom(layout.getLineForOffset(mapping.originalToTransformed(last)))
                if (hex == blockHex && top <= blockBottom + 1f) blockBottom = maxOf(blockBottom, bottom)
                else { flush(); blockHex = hex; blockTop = top; blockBottom = bottom }
            } else flush()
            if (nl < 0) break
            lineStart = nl + 1
            line++
        }
        flush()
        return result
    }
}
