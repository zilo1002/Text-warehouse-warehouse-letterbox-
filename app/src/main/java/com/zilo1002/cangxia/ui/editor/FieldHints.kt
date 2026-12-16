package com.zilo1002.cangxia.ui.editor

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.input.OffsetMapping
import androidx.compose.ui.text.input.TransformedText
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.withStyle
import com.zilo1002.cangxia.data.templates.LetterTemplate
import com.zilo1002.cangxia.data.templates.emptyFieldHints

/**
 * 2.2.0 模板市集: in a template letter, a field line still without a value ("日期：") shows the field's example in
 * grey right after the colon until something is typed. The example is display only: it is never part of the text,
 * the cursor never enters it, and it wraps whatever [inner] already does (formatting, ☐ / ○ boxes).
 */
internal data class FieldHintTransformation(
    val inner: VisualTransformation,
    val template: LetterTemplate,
    val lang: String,
    val color: Color,
    /** 2.2.6: this block's first / last line shares its line with a picture or divider (so it is not empty). */
    val continuesBefore: Boolean = false,
    val continuesAfter: Boolean = false,
) : VisualTransformation {
    override fun filter(text: AnnotatedString): TransformedText {
        val base = inner.filter(text)
        val hints = emptyFieldHints(template, lang, text.text, continuesBefore, continuesAfter)
        if (hints.isEmpty()) return base
        val baseText = base.text
        // Where each example goes in the inner text, and how long it is.
        val inserts = hints.map { (offset, hint) -> base.offsetMapping.originalToTransformed(offset).coerceIn(0, baseText.length) to hint }
            .sortedBy { it.first }
        val out = AnnotatedString.Builder()
        var last = 0
        for ((at, hint) in inserts) {
            val p = at.coerceAtLeast(last)
            out.append(baseText.subSequence(last, p))
            out.withStyle(SpanStyle(color = color)) { append(hint) }
            last = p
        }
        out.append(baseText.subSequence(last, baseText.length))
        val spans = inserts.map { it.first to it.second.length }
        val mapping = object : OffsetMapping {
            override fun originalToTransformed(offset: Int): Int {
                val t = base.offsetMapping.originalToTransformed(offset)
                // The cursor at the end of an empty field sits before its example.
                return t + spans.filter { it.first < t }.sumOf { it.second }
            }

            override fun transformedToOriginal(offset: Int): Int {
                var shift = 0
                var innerOffset = -1
                for ((at, len) in spans) {
                    val start = at + shift
                    if (offset <= start) { innerOffset = offset - shift; break }
                    if (offset < start + len) { innerOffset = at; break }
                    shift += len
                }
                if (innerOffset < 0) innerOffset = offset - shift
                return base.offsetMapping.transformedToOriginal(innerOffset.coerceIn(0, baseText.length))
            }
        }
        return TransformedText(out.toAnnotatedString(), mapping)
    }
}
