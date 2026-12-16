package com.zilo1002.cangxia.data

/**
 * 2.2.6 占位提示: a grey hint (「写点什么…」, a template field's example) shows only on a line or field that is truly
 * empty — no text and no picture, video, voice, drawing, sticker or divider on it. Hints are display only and are
 * never saved into the letter.
 */
object PlaceholderRules {
    // The stored tokens 〔媒体:kind:id〕 and 〔分割线:style:colour〕 (escaped: they are data, not UI text).
    private val objectToken = Regex("\u3014\u5A92\u4F53:[^:\u3015]{1,4}:[0-9a-fA-F]{12}\u3015|\u3014\u5206\u5272\u7EBF:[a-z]{3,7}:[0-9a-fA-F]{6}\u3015")

    /** Whether [line] holds an inserted object (media or divider token). */
    fun hasObject(line: String): Boolean = line.contains('\u3014') && objectToken.containsMatchIn(line)

    /** Line [index] (0-based, split on '\n') of [body]: "" when the body has no such line. */
    fun line(body: String, index: Int): String {
        if (index < 0) return ""
        var start = 0
        repeat(index) {
            val nl = body.indexOf('\n', start)
            if (nl < 0) return ""
            start = nl + 1
        }
        val end = body.indexOf('\n', start).let { if (it < 0) body.length else it }
        return body.substring(start, end)
    }

    /** True when line [index] of [body] has neither text nor an object. */
    fun lineIsEmpty(body: String, index: Int): Boolean = line(body, index).isEmpty()

    /**
     * The body's 「写点什么…」 on its first line: only while that line is empty. A picture (or any object) put on line 1
     * fills it, so the hint goes — in every template and in plain letters alike.
     */
    fun showsBodyHint(body: String): Boolean = lineIsEmpty(body, 0)

    /** A form field (template field, collection page text): the hint shows only with no text and no object in it. */
    fun showsFieldHint(text: String, hasObject: Boolean = false): Boolean = text.isEmpty() && !hasObject && !hasObject(text)
}
