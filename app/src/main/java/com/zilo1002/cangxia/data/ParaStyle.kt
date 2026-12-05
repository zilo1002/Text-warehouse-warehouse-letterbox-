package com.zilo1002.cangxia.data

/*
 * 1.8.6 段落格式: 首行缩进, 段落背景 and 字体高亮, kept in the note's `paraStyle` column.
 *
 * Lines are 0-based '\n' lines of the raw body (inline media / divider tokens included), exactly like LineAlign,
 * so the editor, the reader and the preview agree. Highlights are [start, end) character offsets of the raw body.
 *
 * Stored form (sections joined by ';', every section optional, "" = nothing set):
 *     i=1                      whole letter indented
 *     il=3:0,5:1               per-line indent overrides (0 = not indented, 1 = indented)
 *     bg=2:FFF3C4,3:FFF3C4     paragraph background per line (RRGGBB)
 *     hl=10-15:FFEB3B          highlight ranges (start-end:RRGGBB)
 * Anything unreadable is skipped, so a damaged value never crashes and never loses the readable parts.
 */
data class Highlight(val start: Int, val end: Int, val colorHex: String)

data class ParaStyle(
    val indentAll: Boolean = false,
    val indentLines: Map<Int, Boolean> = emptyMap(),
    val backgrounds: Map<Int, String> = emptyMap(),
    val highlights: List<Highlight> = emptyList(),
) {
    val isEmpty: Boolean get() = !indentAll && indentLines.isEmpty() && backgrounds.isEmpty() && highlights.isEmpty()

    /** True when some line is drawn indented (the text then needs one paragraph per line). */
    val hasIndent: Boolean get() = indentAll || indentLines.values.any { it }

    fun indentOf(line: Int): Boolean = indentLines[line] ?: indentAll

    fun backgroundOf(line: Int): String? = backgrounds[line]

    fun encode(): String {
        val parts = ArrayList<String>(4)
        if (indentAll) parts += "i=1"
        val overrides = indentLines.filter { (line, on) -> line >= 0 && on != indentAll }
        if (overrides.isNotEmpty()) {
            parts += "il=" + overrides.toSortedMap().entries.joinToString(",") { "${it.key}:${if (it.value) 1 else 0}" }
        }
        val bg = backgrounds.mapNotNull { (line, hex) -> normalizeHex(hex)?.takeIf { line >= 0 }?.let { line to it } }
        if (bg.isNotEmpty()) parts += "bg=" + bg.sortedBy { it.first }.joinToString(",") { "${it.first}:${it.second}" }
        val hl = highlights.mapNotNull { h -> normalizeHex(h.colorHex)?.takeIf { h.start >= 0 && h.end > h.start }?.let { h.copy(colorHex = it) } }
        if (hl.isNotEmpty()) parts += "hl=" + hl.sortedBy { it.start }.joinToString(",") { "${it.start}-${it.end}:${it.colorHex}" }
        return parts.joinToString(";")
    }

    /**
     * 首行缩进 button. With just a cursor ([selStart] == [selEnd]) the whole letter toggles (all on, unless every
     * line already is) and per-line choices are cleared. With a selection (even one character) only the lines it touches change: if they are all indented
     * they lose the indent, otherwise they all get it.
     */
    fun toggledIndent(text: String, selStart: Int, selEnd: Int): ParaStyle {
        if (selStart == selEnd) return copy(indentAll = !indentActive(text, selStart, selEnd), indentLines = emptyMap())
        val lines = touchedLines(text, selStart, selEnd)
        val target = !lines.all { indentOf(it) }
        val next = indentLines.toMutableMap()
        for (line in lines) if (target == indentAll) next.remove(line) else next[line] = target
        return copy(indentLines = next)
    }

    /** Whether the 首行缩进 button shows as on for this cursor / selection. */
    fun indentActive(text: String, selStart: Int, selEnd: Int): Boolean =
        if (selStart == selEnd) indentAll && indentLines.values.all { it }
        else touchedLines(text, selStart, selEnd).all { indentOf(it) }

    /** 段落背景: every line the selection touches (or the cursor's line) gets [colorHex]; null clears it. */
    fun withBackground(colorHex: String?, text: String, selStart: Int, selEnd: Int): ParaStyle {
        val hex = colorHex?.let { normalizeHex(it) ?: return this }
        val next = backgrounds.toMutableMap()
        for (line in touchedLines(text, selStart, selEnd)) if (hex == null) next.remove(line) else next[line] = hex
        return copy(backgrounds = next)
    }

    /** 字体高亮 on [start, end); null clears highlights there. An empty range changes nothing. */
    fun withHighlight(colorHex: String?, start: Int, end: Int): ParaStyle {
        val from = minOf(start, end).coerceAtLeast(0)
        val to = maxOf(start, end)
        if (from >= to) return this
        val hex = colorHex?.let { normalizeHex(it) ?: return this }
        val kept = ArrayList<Highlight>()
        for (h in highlights) {
            if (h.end <= from || h.start >= to) { kept += h; continue }
            if (h.start < from) kept += h.copy(end = from)
            if (h.end > to) kept += h.copy(start = to)
        }
        if (hex != null) kept += Highlight(from, to, hex)
        return copy(highlights = mergeHighlights(kept))
    }

    /** The highlight colour covering all of [start, end), or null (used to mark the current swatch). */
    fun highlightAt(start: Int, end: Int): String? {
        val from = minOf(start, end)
        val to = maxOf(start, end)
        if (from >= to) return null
        return highlights.firstOrNull { it.start <= from && it.end >= to }?.colorHex
    }

    /** Keeps line choices on their lines and highlights on their characters while the body is edited. */
    fun remapped(oldText: String, newText: String): ParaStyle {
        if (isEmpty || oldText == newText) return this
        val edit = TextEdit.between(oldText, newText)
        val lineRemap = indentLines.isNotEmpty() || backgrounds.isNotEmpty()
        val nextIndent = if (lineRemap) edit.remapLines(oldText, indentLines) else indentLines
        val nextBg = if (lineRemap) edit.remapLines(oldText, backgrounds) else backgrounds
        val nextHl = if (highlights.isEmpty()) highlights else highlights.mapNotNull { h ->
            val s = edit.mapStart(h.start)
            val e = edit.mapEnd(h.end)
            if (e > s) Highlight(s, e, h.colorHex) else null
        }
        return ParaStyle(indentAll, nextIndent, nextBg, nextHl)
    }

    companion object {
        fun parse(stored: String?): ParaStyle {
            val raw = stored.orEmpty().trim()
            if (raw.isEmpty()) return ParaStyle()
            var indentAll = false
            val indent = HashMap<Int, Boolean>()
            val bg = HashMap<Int, String>()
            val hl = ArrayList<Highlight>()
            for (section in raw.split(';')) {
                val key = section.substringBefore('=', "").trim()
                val value = section.substringAfter('=', "")
                when (key) {
                    "i" -> indentAll = value.trim() == "1"
                    "il" -> value.split(',').forEach { part ->
                        val line = part.substringBefore(':').trim().toIntOrNull() ?: return@forEach
                        val flag = when (part.substringAfter(':', "").trim()) { "1" -> true; "0" -> false; else -> return@forEach }
                        if (line >= 0) indent[line] = flag
                    }
                    "bg" -> value.split(',').forEach { part ->
                        val line = part.substringBefore(':').trim().toIntOrNull() ?: return@forEach
                        val hex = normalizeHex(part.substringAfter(':', "")) ?: return@forEach
                        if (line >= 0) bg[line] = hex
                    }
                    "hl" -> value.split(',').forEach { part ->
                        val range = part.substringBefore(':')
                        val s = range.substringBefore('-').trim().toIntOrNull() ?: return@forEach
                        val e = range.substringAfter('-', "").trim().toIntOrNull() ?: return@forEach
                        val hex = normalizeHex(part.substringAfter(':', "")) ?: return@forEach
                        if (s >= 0 && e > s) hl += Highlight(s, e, hex)
                    }
                }
            }
            val overrides = indent.filter { it.value != indentAll }
            return ParaStyle(indentAll, overrides, bg, mergeHighlights(hl))
        }

        /** "#abc" / "aabbcc" / "#AABBCC" → "AABBCC"; anything else null. */
        fun normalizeHex(input: String): String? {
            val clean = input.trim().removePrefix("#")
            val six = when (clean.length) {
                3 -> clean.map { "$it$it" }.joinToString("")
                6 -> clean
                else -> return null
            }
            return if (six.all { it in '0'..'9' || it.lowercaseChar() in 'a'..'f' }) six.uppercase() else null
        }

        /** Lines touched by a selection (same rule as LineAlign.applied); a cursor touches its own line. */
        fun touchedLines(text: String, selStart: Int, selEnd: Int): IntRange {
            val lo = minOf(selStart, selEnd).coerceIn(0, text.length)
            val hi = maxOf(selStart, selEnd).coerceIn(0, text.length)
            val from = LineAlign.lineOf(text, lo)
            if (lo == hi) return from..from
            // A selection ending right after a line break does not include the next (empty) line.
            val endOffset = if (hi > 0 && text.getOrNull(hi - 1) == '\n' && hi - 1 >= lo) hi - 1 else hi
            return from..maxOf(from, LineAlign.lineOf(text, endOffset))
        }

        /** Sorted, with overlaps resolved (a later range wins where they overlap) and same-colour neighbours joined. */
        internal fun mergeHighlights(list: List<Highlight>): List<Highlight> {
            if (list.isEmpty()) return list
            // Paint later ranges over earlier ones.
            var painted = ArrayList<Highlight>()
            for (h in list) {
                if (h.end <= h.start) continue
                val next = ArrayList<Highlight>(painted.size + 1)
                for (p in painted) {
                    if (p.end <= h.start || p.start >= h.end) { next += p; continue }
                    if (p.start < h.start) next += p.copy(end = h.start)
                    if (p.end > h.end) next += p.copy(start = h.end)
                }
                next += h
                painted = next
            }
            painted.sortBy { it.start }
            val merged = ArrayList<Highlight>(painted.size)
            for (h in painted) {
                val last = merged.lastOrNull()
                if (last != null && last.colorHex == h.colorHex && last.end >= h.start) merged[merged.lastIndex] = last.copy(end = maxOf(last.end, h.end))
                else merged += h
            }
            return merged
        }
    }
}

/**
 * One body edit seen as "the text between a common prefix and a common suffix changed".
 * [prefix] characters are unchanged at the start; [oldEnd] / [newEnd] end the changed part in the old / new text.
 */
data class TextEdit(val prefix: Int, val oldEnd: Int, val newEnd: Int, val removedBreaks: Int, val addedBreaks: Int) {
    val delta: Int get() = newEnd - oldEnd

    /** Where a range start moves: text typed right at the start stays outside the range. */
    fun mapStart(offset: Int): Int = when {
        offset < prefix -> offset
        offset >= oldEnd -> offset + delta
        else -> newEnd
    }

    /** Where a range end moves: text typed right at the end stays outside; an end inside removed text is cut. */
    fun mapEnd(offset: Int): Int = when {
        offset <= prefix -> offset
        offset > oldEnd -> offset + delta
        else -> prefix
    }

    /** Same rule as LineAlign.remapped: lines after the edit shift, lines joined into the edited one are dropped. */
    fun <V> remapLines(oldText: String, lines: Map<Int, V>): Map<Int, V> {
        if (lines.isEmpty() || (removedBreaks == 0 && addedBreaks == 0)) return lines
        val editLine = LineAlign.lineOf(oldText, prefix)
        val shift = addedBreaks - removedBreaks
        val next = HashMap<Int, V>()
        for ((line, value) in lines) {
            when {
                line <= editLine -> next[line] = value
                line <= editLine + removedBreaks -> Unit
                else -> next[line + shift] = value
            }
        }
        return next
    }

    companion object {
        fun between(oldText: String, newText: String): TextEdit {
            val maxPrefix = minOf(oldText.length, newText.length)
            var prefix = 0
            while (prefix < maxPrefix && oldText[prefix] == newText[prefix]) prefix++
            var suffix = 0
            val maxSuffix = minOf(oldText.length, newText.length) - prefix
            while (suffix < maxSuffix && oldText[oldText.length - 1 - suffix] == newText[newText.length - 1 - suffix]) suffix++
            val oldEnd = oldText.length - suffix
            val newEnd = newText.length - suffix
            var removed = 0
            for (i in prefix until oldEnd) if (oldText[i] == '\n') removed++
            var added = 0
            for (i in prefix until newEnd) if (newText[i] == '\n') added++
            return TextEdit(prefix, oldEnd, newEnd, removed, added)
        }
    }
}
