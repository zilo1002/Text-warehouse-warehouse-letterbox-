package com.zilo1002.cangxia.data

/**
 * 1.6.8: pasted text keeps each line's alignment (a quote on the left, its author on the right).
 *
 * Copying from a browser, notes or document app puts HTML next to the plain text on the clipboard. This reads the
 * alignment of every block (`text-align` / `align=` / `<center>`) and lines it up with the pasted plain lines.
 * Only alignment is taken: bold, colours and sizes are dropped, the text itself is the plain clipboard text.
 */
object PastedAlignment {
    private val tag = Regex("<(/?)([a-zA-Z][a-zA-Z0-9]*)([^>]*)>")
    private val styleAlign = Regex("""text-align\s*:\s*([-a-zA-Z]+)""", RegexOption.IGNORE_CASE)
    private val attrAlign = Regex("""\balign\s*=\s*["']?([-a-zA-Z]+)""", RegexOption.IGNORE_CASE)
    private val blocks = setOf(
        "p", "div", "h1", "h2", "h3", "h4", "h5", "h6", "li", "blockquote", "center", "section", "article",
        "header", "footer", "figcaption", "pre", "td", "th", "tr", "dd", "dt", "ul", "ol", "table", "aside",
    )
    private val voidSkip = setOf("script", "style", "head", "title")

    data class Line(val text: String, val align: String?)

    fun alignValue(raw: String?): String? = when (raw?.lowercase()) {
        "right", "end", "-webkit-right", "-moz-right" -> "right"
        "center", "-webkit-center", "-moz-center", "middle" -> "center"
        "left", "start", "justify", "-webkit-left", "-moz-left" -> "left"
        else -> null
    }

    /** Non-blank lines of [html] with the alignment each one is drawn with (null = not stated). */
    fun lines(html: String): List<Line> {
        val out = ArrayList<Line>()
        val stack = ArrayList<Pair<String, String?>>()
        val current = StringBuilder()
        var skipping = 0
        fun align(): String? = stack.lastOrNull { it.second != null }?.second
        fun flush() {
            val text = collapse(decode(current.toString()))
            if (text.isNotEmpty()) out += Line(text, align())
            current.setLength(0)
        }
        var cursor = 0
        for (m in tag.findAll(html)) {
            if (skipping == 0) current.append(html, cursor, m.range.first)
            cursor = m.range.last + 1
            val closing = m.groupValues[1] == "/"
            val name = m.groupValues[2].lowercase()
            val attrs = m.groupValues[3]
            when {
                name in voidSkip -> if (closing) skipping = (skipping - 1).coerceAtLeast(0) else if (!attrs.trimEnd().endsWith("/")) skipping++
                skipping > 0 -> Unit
                name == "br" -> flush()
                name in blocks && !closing -> {
                    flush()
                    val own = alignValue(styleAlign.find(attrs)?.groupValues?.get(1)) ?: alignValue(attrAlign.find(attrs)?.groupValues?.get(1))
                        ?: if (name == "center") "center" else null
                    stack += name to own
                }
                name in blocks && closing -> {
                    flush()
                    val at = stack.indexOfLast { it.first == name }
                    if (at >= 0) while (stack.size > at) stack.removeAt(stack.lastIndex)
                }
            }
        }
        if (skipping == 0 && cursor < html.length) current.append(html, cursor, html.length)
        flush()
        return out
    }

    /**
     * Alignment for each line of [pasted] (plain clipboard text), by position; null where the HTML says nothing
     * or a line cannot be matched. Lines are matched in order on their visible text.
     */
    fun forPasted(pasted: String, html: String): List<String?> {
        val source = lines(html)
        val result = ArrayList<String?>()
        var next = 0
        for (line in pasted.replace("\r\n", "\n").split('\n')) {
            val want = collapse(line)
            if (want.isEmpty()) { result += null; continue }
            val found = (next until source.size).firstOrNull { source[it].text == want }
            if (found == null) { result += null; continue }
            result += source[found].align
            next = found + 1
        }
        return result
    }

    /**
     * The body went from [oldText] to [newText] by inserting [pasted] (with its clipboard [html]):
     * returns [spec] with the pasted lines aligned as they were where they were copied from.
     * Lines with no stated alignment, or stated as the letter's own alignment, are left as they are.
     */
    fun apply(spec: LineAlign, oldText: String, newText: String, pasted: String, html: String): LineAlign {
        val normalized = pasted.replace("\r\n", "\n")
        val at = insertionPoint(oldText, newText, normalized) ?: return spec
        val aligns = forPasted(normalized, html)
        if (aligns.all { it == null }) return spec
        val firstLine = LineAlign.lineOf(newText, at)
        val next = spec.lines.toMutableMap()
        aligns.forEachIndexed { i, align ->
            if (align == null) return@forEachIndexed
            val line = firstLine + i
            if (align == spec.base) next.remove(line) else next[line] = align
        }
        return spec.copy(lines = next)
    }

    /** Where [inserted] went into [oldText] (possibly replacing a selection) to make [newText]; null otherwise. */
    fun insertionPoint(oldText: String, newText: String, inserted: String): Int? {
        val len = inserted.length
        if (len == 0 || newText.length < len) return null
        var prefix = 0
        val max = minOf(oldText.length, newText.length)
        while (prefix < max && oldText[prefix] == newText[prefix]) prefix++
        val tail = newText.length - len
        for (start in minOf(prefix, tail) downTo maxOf(0, prefix - len)) {
            if (!newText.startsWith(inserted, start)) continue
            val before = newText.substring(0, start)
            val after = newText.substring(start + len)
            if (before.length + after.length <= oldText.length && oldText.startsWith(before) && oldText.endsWith(after)) return start
        }
        return null
    }

    /** The text that replaced the changed middle part when [oldText] became [newText]. */
    fun insertedText(oldText: String, newText: String): String {
        var prefix = 0
        val max = minOf(oldText.length, newText.length)
        while (prefix < max && oldText[prefix] == newText[prefix]) prefix++
        var suffix = 0
        while (suffix < minOf(oldText.length, newText.length) - prefix &&
            oldText[oldText.length - 1 - suffix] == newText[newText.length - 1 - suffix]) suffix++
        return newText.substring(prefix, newText.length - suffix)
    }

    private fun collapse(s: String): String = s.replace('\u00A0', ' ').replace(Regex("\\s+"), " ").trim()

    private fun decode(s: String): String = s
        .replace(Regex("&#(\\d+);")) { m -> m.groupValues[1].toIntOrNull()?.let { String(Character.toChars(it)) } ?: m.value }
        .replace(Regex("&#[xX]([0-9a-fA-F]+);")) { m -> m.groupValues[1].toIntOrNull(16)?.let { String(Character.toChars(it)) } ?: m.value }
        .replace("&nbsp;", " ").replace("&lt;", "<").replace("&gt;", ">").replace("&quot;", "\"").replace("&#39;", "'")
        .replace("&apos;", "'").replace("&mdash;", "\u2014").replace("&ndash;", "\u2013").replace("&hellip;", "\u2026")
        .replace("&ldquo;", "\u201C").replace("&rdquo;", "\u201D").replace("&lsquo;", "\u2018").replace("&rsquo;", "\u2019")
        .replace("&middot;", "\u00B7").replace("&amp;", "&")
}
