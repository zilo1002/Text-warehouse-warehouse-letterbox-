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

    // Runs of lines with the same alignment; a paragraph per run only when some line differs from the rest.
    val alignOfLine = lineStarts.indices.map { align.alignOf(firstLine + it) }
    val splitRuns = alignOfLine.distinct().size > 1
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
            if (line < lineStarts.size && alignOfLine[line] == alignOfLine[runFirst]) continue
            // Run = lines runFirst until line-1. Its drawn range starts at the line start (before any indent).
            val start = t(lineStarts[runFirst]) - (if (lineStarts[runFirst] in indentStarts) IndentOffsetMapping.INDENT.length else 0)
            val end = if (line < lineStarts.size) {
                // The break that ends a run is drawn as a zero-width space: Compose starts the next paragraph on
                // its own line, and a real line break at a paragraph's end would add an empty line.
                val breakAt = t(lineStarts[line] - 1)
                drawn.setCharAt(breakAt, ZERO_WIDTH_SPACE)
                breakAt + 1
            } else drawn.length
            if (end > start) paragraphs += AnnotatedString.Range(ParagraphStyle(textAlign = textAlignOf(alignOfLine[runFirst])), start, end)
            runFirst = line
        }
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
    if (indentStarts.isEmpty() && paragraphs.isEmpty() && spans.isEmpty()) return TransformedText(AnnotatedString(text), OffsetMapping.Identity)
    return TransformedText(AnnotatedString(drawn.toString(), spanStyles = spans, paragraphStyles = paragraphs), mapping)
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
    val textPart = if (para.highlights.isEmpty() && para.indentLines.isEmpty() && !para.indentAll) ParaStyle()
    else ParaStyle(para.indentAll, para.indentLines, emptyMap(), para.highlights)
    return if (align.lines.isEmpty() && textPart.isEmpty) VisualTransformation.None
    else FormattedTextTransformation(firstLine, segmentStart, align, textPart, soft)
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
