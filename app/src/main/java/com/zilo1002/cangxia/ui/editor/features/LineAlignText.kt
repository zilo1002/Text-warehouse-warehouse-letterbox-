package com.zilo1002.cangxia.ui.editor.features

import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.ParagraphStyle
import androidx.compose.ui.text.input.OffsetMapping
import androidx.compose.ui.text.input.TransformedText
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextAlign
import com.zilo1002.cangxia.data.LineAlign

/*
 * 1.6.8 per-line alignment, drawn without touching the stored text.
 *
 * Each line becomes its own paragraph with its own alignment. Line breaks inside the drawn copy are swapped for an
 * invisible zero-width space (same length, so cursor and selection offsets map 1:1): Compose already starts every
 * paragraph on a new line, and a real '\n' at a paragraph's end would draw an extra empty line. Only a break that
 * ends the whole text stays real, so the empty last line (where the cursor goes after Enter) still shows.
 */

fun textAlignOf(align: String): TextAlign = when (align) {
    "center" -> TextAlign.Center
    "right" -> TextAlign.End
    else -> TextAlign.Start
}

private const val ZERO_WIDTH_SPACE = '\u200B'

/** [text] starts on body line [firstLine]; without per-line choices it is returned untouched. */
fun lineAlignedText(text: String, firstLine: Int, spec: LineAlign): AnnotatedString {
    if (spec.lines.isEmpty() || text.isEmpty()) return AnnotatedString(text)
    val starts = ArrayList<Int>()
    starts += 0
    text.forEachIndexed { i, c -> if (c == '\n') starts += i + 1 }
    val drawn = CharArray(text.length) { i ->
        val c = text[i]
        if (c == '\n' && i != text.lastIndex) ZERO_WIDTH_SPACE else c
    }
    val paragraphs = ArrayList<AnnotatedString.Range<ParagraphStyle>>()
    for (i in starts.indices) {
        val start = starts[i]
        val end = if (i < starts.lastIndex) starts[i + 1] else text.length
        if (start >= end) continue
        paragraphs += AnnotatedString.Range(ParagraphStyle(textAlign = textAlignOf(spec.alignOf(firstLine + i))), start, end)
    }
    return AnnotatedString(String(drawn), spanStyles = emptyList(), paragraphStyles = paragraphs)
}

/** Editor text fields: draws the lines with their own alignment, offsets unchanged. */
class LineAlignTransformation(private val firstLine: Int, private val spec: LineAlign) : VisualTransformation {
    override fun filter(text: AnnotatedString): TransformedText =
        TransformedText(lineAlignedText(text.text, firstLine, spec), OffsetMapping.Identity)

    override fun equals(other: Any?): Boolean =
        other is LineAlignTransformation && other.firstLine == firstLine && other.spec == spec

    override fun hashCode(): Int = 31 * firstLine + spec.hashCode()
}

fun lineAlignTransformation(firstLine: Int, spec: LineAlign): VisualTransformation =
    if (spec.lines.isEmpty()) VisualTransformation.None else LineAlignTransformation(firstLine, spec)
