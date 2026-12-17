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
 *     mk=10-15:b,20-22:sup     2.0.0 字体小工具 marks on ranges (b 粗体, i 斜体, u 下划线, s 删除线, sup / sub 角标)
 *     ls=0.1 / lsl=3:0.2       2.0.0 字间距 (em) for the whole letter / per line
 *     lh=1.8 / lhl=3:2         2.0.0 行间距 (line height, × text size) for the whole letter / per line
 *     h=1 / hgl=3:1            2.0.0 悬挂缩进 for the whole letter / per line
 *     vs=l / vs=r              2.2.5 竖排信笺: which side of the page the vertical columns sit on (none = right)
 *     rc=4A7FB0 / rw=1.5       2.2.6 版面适配纸: the ruling's colour (RRGGBB) and thickness (× the paper's own); none = the paper's
 * Anything unreadable is skipped, so a damaged value never crashes and never loses the readable parts.
 */
data class Highlight(val start: Int, val end: Int, val colorHex: String)

/** 2.0.0 字体小工具: one text mark on the raw body range [start, end). */
data class Mark(val start: Int, val end: Int, val type: String) {
    companion object {
        const val BOLD = "b"
        const val ITALIC = "i"
        const val UNDERLINE = "u"
        const val STRIKE = "s"
        const val SUPER = "sup"
        const val SUB = "sub"
        val TYPES = listOf(BOLD, ITALIC, UNDERLINE, STRIKE, SUPER, SUB)
    }
}

data class ParaStyle(
    val indentAll: Boolean = false,
    val indentLines: Map<Int, Boolean> = emptyMap(),
    val backgrounds: Map<Int, String> = emptyMap(),
    val highlights: List<Highlight> = emptyList(),
    val marks: List<Mark> = emptyList(),
    /** 2.0.0 字间距 in em: the whole letter (null = normal) and per-line overrides. */
    val letterSpacingAll: Float? = null,
    val letterSpacingLines: Map<Int, Float> = emptyMap(),
    /** 2.0.0 行间距 as a multiple of the text size: the whole letter (null = normal) and per-line overrides. */
    val lineHeightAll: Float? = null,
    val lineHeightLines: Map<Int, Float> = emptyMap(),
    /** 2.0.0 悬挂缩进: the whole letter and per-line overrides. */
    val hangAll: Boolean = false,
    val hangLines: Map<Int, Boolean> = emptyMap(),
    /** 2.2.5 竖排信笺 左对齐 / 右对齐: [SIDE_LEFT], [SIDE_RIGHT] or null (the template's own right side). */
    val verticalSide: String? = null,
    /** 2.2.6 版面适配纸: the colour of the paper's lines / grid (RRGGBB) or null for the paper's own. */
    val ruleColor: String? = null,
    /** 2.2.6 版面适配纸: line thickness as a multiple of the paper's own (null = 1). */
    val ruleWidth: Float? = null,
    /** 2.3.2 模板颜色: a template letter's text / accent / line colour (RRGGBB) or null for the template's own. */
    val tplInk: String? = null,
    val tplAccent: String? = null,
    val tplLine: String? = null,
) {
    val isEmpty: Boolean get() = !indentAll && indentLines.isEmpty() && backgrounds.isEmpty() && highlights.isEmpty() &&
        marks.isEmpty() && letterSpacingAll == null && letterSpacingLines.isEmpty() && lineHeightAll == null &&
        lineHeightLines.isEmpty() && !hangAll && hangLines.isEmpty()

    fun letterSpacingOf(line: Int): Float? = letterSpacingLines[line] ?: letterSpacingAll
    fun lineHeightOf(line: Int): Float? = lineHeightLines[line] ?: lineHeightAll
    fun hangOf(line: Int): Boolean = hangLines[line] ?: hangAll

    /** True when some line has its own 行间距 / 悬挂缩进 (the text then needs paragraphs). */
    val hasParagraphLayout: Boolean get() = lineHeightAll != null || lineHeightLines.isNotEmpty() || hangAll || hangLines.values.any { it }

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
        val mk = marks.filter { it.start >= 0 && it.end > it.start && it.type in Mark.TYPES }
        if (mk.isNotEmpty()) parts += "mk=" + mk.sortedWith(compareBy({ it.start }, { it.type })).joinToString(",") { "${it.start}-${it.end}:${it.type}" }
        letterSpacingAll?.let { parts += "ls=" + num(it) }
        if (letterSpacingLines.isNotEmpty()) parts += "lsl=" + letterSpacingLines.toSortedMap().entries.filter { it.key >= 0 }.joinToString(",") { "${it.key}:${num(it.value)}" }
        lineHeightAll?.let { parts += "lh=" + num(it) }
        if (lineHeightLines.isNotEmpty()) parts += "lhl=" + lineHeightLines.toSortedMap().entries.filter { it.key >= 0 }.joinToString(",") { "${it.key}:${num(it.value)}" }
        if (hangAll) parts += "h=1"
        val hangOverrides = hangLines.filter { (line, on) -> line >= 0 && on != hangAll }
        if (hangOverrides.isNotEmpty()) parts += "hgl=" + hangOverrides.toSortedMap().entries.joinToString(",") { "${it.key}:${if (it.value) 1 else 0}" }
        when (verticalSide) { SIDE_LEFT -> parts += "vs=l"; SIDE_RIGHT -> parts += "vs=r" }
        normalizeHex(ruleColor.orEmpty())?.let { parts += "rc=$it" }
        ruleWidth?.takeIf { it.isFinite() }?.let { parts += "rw=" + num(it.coerceIn(RULE_WIDTH_RANGE)) }
        normalizeHex(tplInk.orEmpty())?.let { parts += "ti=$it" }
        normalizeHex(tplAccent.orEmpty())?.let { parts += "ta=$it" }
        normalizeHex(tplLine.orEmpty())?.let { parts += "tl=$it" }
        return parts.joinToString(";")
    }

    /** 2.0.0: whether every character of [start, end) carries [type] (a cursor: the whole letter). */
    fun markActive(type: String, start: Int, end: Int, textLength: Int): Boolean {
        val (from, to) = markRange(start, end, textLength)
        if (from >= to) return false
        var at = from
        for (m in marks.filter { it.type == type }.sortedBy { it.start }) {
            if (m.end <= at) continue
            if (m.start > at) return false
            at = m.end
            if (at >= to) return true
        }
        return at >= to
    }

    /**
     * 2.0.0 字体小工具: turns [type] on for [start, end) unless all of it already has it (then off). A cursor means the
     * whole letter. 上标 and 下标 exclude each other.
     */
    fun toggledMark(type: String, start: Int, end: Int, textLength: Int): ParaStyle {
        val (from, to) = markRange(start, end, textLength)
        if (from >= to || type !in Mark.TYPES) return this
        val on = !markActive(type, from, to, textLength)
        val clear = if (on && type == Mark.SUPER) setOf(type, Mark.SUB) else if (on && type == Mark.SUB) setOf(type, Mark.SUPER) else setOf(type)
        val kept = ArrayList<Mark>()
        for (m in marks) {
            if (m.type !in clear || m.end <= from || m.start >= to) { kept += m; continue }
            if (m.start < from) kept += m.copy(end = from)
            if (m.end > to) kept += m.copy(start = to)
        }
        if (on) kept += Mark(from, to, type)
        return copy(marks = mergeMarks(kept))
    }

    /** 2.0.0 字间距: a cursor sets the whole letter (and drops per-line values); a selection sets its lines. null = normal. */
    fun withLetterSpacing(em: Float?, text: String, selStart: Int, selEnd: Int): ParaStyle {
        if (selStart == selEnd) return copy(letterSpacingAll = em, letterSpacingLines = emptyMap())
        val next = letterSpacingLines.toMutableMap()
        for (line in touchedLines(text, selStart, selEnd)) if (em == null) next.remove(line) else next[line] = em
        return copy(letterSpacingLines = next)
    }

    /** 2.0.0 行间距: same rule as [withLetterSpacing]. */
    fun withLineHeight(multiple: Float?, text: String, selStart: Int, selEnd: Int): ParaStyle {
        if (selStart == selEnd) return copy(lineHeightAll = multiple, lineHeightLines = emptyMap())
        val next = lineHeightLines.toMutableMap()
        for (line in touchedLines(text, selStart, selEnd)) if (multiple == null) next.remove(line) else next[line] = multiple
        return copy(lineHeightLines = next)
    }

    /** 2.0.0 悬挂缩进: same rule as 首行缩进 ([toggledIndent]). */
    fun toggledHang(text: String, selStart: Int, selEnd: Int): ParaStyle {
        if (selStart == selEnd) return copy(hangAll = !hangActive(text, selStart, selEnd), hangLines = emptyMap())
        val lines = touchedLines(text, selStart, selEnd)
        val target = !lines.all { hangOf(it) }
        val next = hangLines.toMutableMap()
        for (line in lines) if (target == hangAll) next.remove(line) else next[line] = target
        return copy(hangLines = next)
    }

    fun hangActive(text: String, selStart: Int, selEnd: Int): Boolean =
        if (selStart == selEnd) hangAll && hangLines.values.all { it }
        else touchedLines(text, selStart, selEnd).all { hangOf(it) }

    /** The 字间距 / 行间距 shown for this cursor (whole letter) or selection (its first line). */
    fun letterSpacingAt(text: String, selStart: Int, selEnd: Int): Float? =
        if (selStart == selEnd) letterSpacingAll else letterSpacingOf(touchedLines(text, selStart, selEnd).first)

    fun lineHeightAt(text: String, selStart: Int, selEnd: Int): Float? =
        if (selStart == selEnd) lineHeightAll else lineHeightOf(touchedLines(text, selStart, selEnd).first)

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

    /** 段落背景: every line the selection touches gets [colorHex] (2.0.0: a cursor = every line); null clears it. */
    fun withBackground(colorHex: String?, text: String, selStart: Int, selEnd: Int): ParaStyle {
        val hex = colorHex?.let { normalizeHex(it) ?: return this }
        if (selStart == selEnd) {
            if (hex == null) return copy(backgrounds = emptyMap())
            return copy(backgrounds = (0..text.count { it == '\n' }).associateWith { hex })
        }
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
        val nextHl = if (highlights.isEmpty()) highlights else highlights.mapNotNull { h ->
            val s = edit.mapStart(h.start)
            val e = edit.mapEnd(h.end)
            if (e > s) Highlight(s, e, h.colorHex) else null
        }
        val nextMarks = if (marks.isEmpty()) marks else marks.mapNotNull { m ->
            val s = edit.mapStart(m.start)
            val e = edit.mapEnd(m.end)
            if (e > s) Mark(s, e, m.type) else null
        }
        return copy(
            indentLines = edit.remapLines(oldText, indentLines),
            backgrounds = edit.remapLines(oldText, backgrounds),
            highlights = nextHl,
            marks = nextMarks,
            letterSpacingLines = edit.remapLines(oldText, letterSpacingLines),
            lineHeightLines = edit.remapLines(oldText, lineHeightLines),
            hangLines = edit.remapLines(oldText, hangLines),
        )
    }

    companion object {
        fun parse(stored: String?): ParaStyle {
            val raw = stored.orEmpty().trim()
            if (raw.isEmpty()) return ParaStyle()
            var indentAll = false
            val indent = HashMap<Int, Boolean>()
            val bg = HashMap<Int, String>()
            val hl = ArrayList<Highlight>()
            val mk = ArrayList<Mark>()
            var lsAll: Float? = null
            val lsl = HashMap<Int, Float>()
            var lhAll: Float? = null
            val lhl = HashMap<Int, Float>()
            var hangAll = false
            val hang = HashMap<Int, Boolean>()
            var side: String? = null
            var ruleColor: String? = null
            var ruleWidth: Float? = null
            var tplInk: String? = null
            var tplAccent: String? = null
            var tplLine: String? = null
            fun lineNumbers(value: String, into: HashMap<Int, Float>, range: ClosedFloatingPointRange<Float>) = value.split(',').forEach { part ->
                val line = part.substringBefore(':').trim().toIntOrNull() ?: return@forEach
                val v = part.substringAfter(':', "").trim().toFloatOrNull()?.takeIf { it.isFinite() } ?: return@forEach
                if (line >= 0) into[line] = v.coerceIn(range)
            }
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
                    "mk" -> value.split(',').forEach { part ->
                        val range = part.substringBefore(':')
                        val s = range.substringBefore('-').trim().toIntOrNull() ?: return@forEach
                        val e = range.substringAfter('-', "").trim().toIntOrNull() ?: return@forEach
                        val type = part.substringAfter(':', "").trim()
                        if (s >= 0 && e > s && type in Mark.TYPES) mk += Mark(s, e, type)
                    }
                    "ls" -> lsAll = value.trim().toFloatOrNull()?.takeIf { it.isFinite() }?.coerceIn(LETTER_SPACING_RANGE)
                    "lsl" -> lineNumbers(value, lsl, LETTER_SPACING_RANGE)
                    "lh" -> lhAll = value.trim().toFloatOrNull()?.takeIf { it.isFinite() }?.coerceIn(LINE_HEIGHT_RANGE)
                    "lhl" -> lineNumbers(value, lhl, LINE_HEIGHT_RANGE)
                    "h" -> hangAll = value.trim() == "1"
                    "vs" -> side = when (value.trim()) { "l" -> SIDE_LEFT; "r" -> SIDE_RIGHT; else -> null }
                    "rc" -> ruleColor = normalizeHex(value)
                    "ti" -> tplInk = normalizeHex(value)
                    "ta" -> tplAccent = normalizeHex(value)
                    "tl" -> tplLine = normalizeHex(value)
                    "rw" -> ruleWidth = value.trim().toFloatOrNull()?.takeIf { it.isFinite() }?.coerceIn(RULE_WIDTH_RANGE)
                    "hgl" -> value.split(',').forEach { part ->
                        val line = part.substringBefore(':').trim().toIntOrNull() ?: return@forEach
                        val flag = when (part.substringAfter(':', "").trim()) { "1" -> true; "0" -> false; else -> return@forEach }
                        if (line >= 0) hang[line] = flag
                    }
                }
            }
            val overrides = indent.filter { it.value != indentAll }
            return ParaStyle(
                indentAll, overrides, bg, mergeHighlights(hl), mergeMarks(mk),
                lsAll, lsl, lhAll, lhl, hangAll, hang.filter { it.value != hangAll }, side, ruleColor, ruleWidth,
                tplInk, tplAccent, tplLine,
            )
        }

        /** 2.2.5 竖排信笺: the columns sit on the left / right of the page. */
        const val SIDE_LEFT = "left"
        const val SIDE_RIGHT = "right"

        /** 字间距 range in em, 行间距 range as a multiple of the text size. */
        val LETTER_SPACING_RANGE = -0.05f..0.5f
        val LINE_HEIGHT_RANGE = 1f..3f

        /** 2.2.6 版面适配纸: line thickness range (× the paper's own). */
        val RULE_WIDTH_RANGE = .5f..3f

        private fun num(v: Float): String {
            val r = Math.round(v * 100f) / 100f
            return if (r == r.toInt().toFloat()) r.toInt().toString() else r.toString()
        }

        /** A cursor ([start] == [end]) means the whole letter. */
        internal fun markRange(start: Int, end: Int, textLength: Int): Pair<Int, Int> {
            val from = minOf(start, end).coerceIn(0, textLength)
            val to = maxOf(start, end).coerceIn(0, textLength)
            return if (from == to) 0 to textLength else from to to
        }

        /** Per type: sorted, overlapping or touching ranges joined. */
        internal fun mergeMarks(list: List<Mark>): List<Mark> {
            if (list.isEmpty()) return list
            val out = ArrayList<Mark>()
            for ((type, group) in list.filter { it.end > it.start }.groupBy { it.type }) {
                var cur: Mark? = null
                for (m in group.sortedBy { it.start }) {
                    val c = cur
                    cur = if (c != null && m.start <= c.end) c.copy(end = maxOf(c.end, m.end)) else { if (c != null) out += c; m }
                }
                cur?.let { out += it }
            }
            out.sortWith(compareBy({ it.start }, { it.type }))
            return out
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
