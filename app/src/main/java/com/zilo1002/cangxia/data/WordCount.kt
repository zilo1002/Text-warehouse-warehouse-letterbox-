package com.zilo1002.cangxia.data

/**
 * 2.2.7 字数: the common Chinese editor convention — every character that is not white space counts as one.
 *
 * - Counted: the letter's body text as written, including a template letter's field lines (what the writer sees and
 *   types in the editor). The title is not counted.
 * - One Chinese / Japanese / Korean character = 1; a Latin letter or a digit = 1 each ("Kotlin" = 6); punctuation and
 *   an emoji (one code point) = 1 each.
 * - Not counted: spaces, tabs, line breaks, full-width spaces, invisible format characters (zero-width joiners,
 *   variation selectors) and the stored tokens of pictures, videos, voice notes, drawings, stickers and dividers.
 */
object WordCount {
    /** Non-white-space characters of plain [text], counted as code points. */
    fun count(text: CharSequence): Int {
        var n = 0
        var i = 0
        val s = text.toString()
        while (i < s.length) {
            val cp = s.codePointAt(i)
            i += Character.charCount(cp)
            if (counts(cp)) n++
        }
        return n
    }

    internal fun counts(cp: Int): Boolean {
        if (Character.isWhitespace(cp) || Character.isSpaceChar(cp)) return false
        if (cp == 0xFFFC || cp == 0xFFFD) return false // object replacement (inline media in a text field)
        if (cp in 0xFE00..0xFE0F || cp in 0xE0100..0xE01EF) return false // variation selectors
        val type = Character.getType(cp)
        return type != Character.FORMAT.toInt() && type != Character.CONTROL.toInt() &&
            type != Character.ENCLOSING_MARK.toInt()
    }

    /** 字数 of a stored body: media and divider tokens are not text. */
    fun ofBody(body: String): Int = count(InlineMediaAnchors.withoutTokens(body))

    /** 字数 of a letter (its body; see the rules above). */
    fun of(note: Note): Int = ofBody(note.body)
}
