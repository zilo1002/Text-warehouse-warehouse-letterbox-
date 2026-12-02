package com.zilo1002.cangxia.data

/*
 * 1.6.8: 对齐方式可以只作用在选中的行上。
 *
 * The note's `textAlign` column keeps the whole letter's alignment ("left" / "center" / "right"), exactly as before.
 * Lines aligned on their own are appended after a bar, as 0-based line numbers of the raw body:
 *     left|3=center,5=right
 * A letter without per-line alignment stores the plain value, so nothing changes for old letters, backups
 * or revisions; an older app reading the new form simply shows the whole letter left-aligned.
 * Line numbers count '\n' in the stored body (inline media tokens included), so editor, reader and preview agree.
 */
data class LineAlign(val base: String = "left", val lines: Map<Int, String> = emptyMap()) {

    fun alignOf(line: Int): String = lines[line] ?: base

    fun encode(): String {
        val kept = lines.filter { (line, align) -> line >= 0 && align in VALUES && align != base }
        if (kept.isEmpty()) return base
        return base + "|" + kept.toSortedMap().entries.joinToString(",") { "${it.key}=${it.value}" }
    }

    /**
     * The user tapped [align] in the font panel. With text selected ([selStart] != [selEnd]) only the lines the
     * selection touches change; with just a cursor the whole letter changes and per-line choices are cleared.
     */
    fun applied(align: String, text: String, selStart: Int, selEnd: Int): LineAlign {
        if (align !in VALUES) return this
        if (selStart == selEnd) return LineAlign(align)
        val from = lineOf(text, minOf(selStart, selEnd))
        // A selection ending right after a line break does not include the next (empty) line.
        val endOffset = maxOf(selStart, selEnd).let { if (it > 0 && text.getOrNull(it - 1) == '\n' && it - 1 >= minOf(selStart, selEnd)) it - 1 else it }
        val to = maxOf(from, lineOf(text, endOffset))
        val next = lines.toMutableMap()
        for (line in from..to) if (align == base) next.remove(line) else next[line] = align
        return copy(lines = next)
    }

    /** Keeps each per-line choice on its own line while the body is edited. */
    fun remapped(oldText: String, newText: String): LineAlign {
        if (lines.isEmpty() || oldText == newText) return this
        var prefix = 0
        val maxPrefix = minOf(oldText.length, newText.length)
        while (prefix < maxPrefix && oldText[prefix] == newText[prefix]) prefix++
        var suffix = 0
        while (suffix < minOf(oldText.length, newText.length) - prefix &&
            oldText[oldText.length - 1 - suffix] == newText[newText.length - 1 - suffix]) suffix++
        val oldChanged = oldText.substring(prefix, oldText.length - suffix)
        val newChanged = newText.substring(prefix, newText.length - suffix)
        val removedBreaks = oldChanged.count { it == '\n' }
        val addedBreaks = newChanged.count { it == '\n' }
        if (removedBreaks == 0 && addedBreaks == 0) return this
        val editLine = lineOf(oldText, prefix)
        val delta = addedBreaks - removedBreaks
        val next = mutableMapOf<Int, String>()
        for ((line, align) in lines) {
            when {
                line <= editLine -> next[line] = align
                line <= editLine + removedBreaks -> Unit // that line was joined into the edited one
                else -> next[line + delta] = align
            }
        }
        return copy(lines = next)
    }

    companion object {
        val VALUES = setOf("left", "center", "right")

        fun parse(stored: String?): LineAlign {
            val raw = stored.orEmpty()
            val base = raw.substringBefore("|").takeIf { it in VALUES } ?: "left"
            val lines = raw.substringAfter("|", "").split(",").mapNotNull { part ->
                val line = part.substringBefore("=").toIntOrNull() ?: return@mapNotNull null
                val align = part.substringAfter("=", "").takeIf { it in VALUES } ?: return@mapNotNull null
                if (line < 0) null else line to align
            }.toMap()
            return LineAlign(base, lines)
        }

        fun lineOf(text: String, offset: Int): Int {
            val end = offset.coerceIn(0, text.length)
            var count = 0
            for (i in 0 until end) if (text[i] == '\n') count++
            return count
        }
    }
}
