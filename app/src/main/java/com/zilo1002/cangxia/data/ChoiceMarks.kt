package com.zilo1002.cangxia.data

/*
 * 2.0.0 多选 / 单选: a line starting with "☐ " is a checkbox (☑ when ticked), "○ " a single-choice option (◉ when
 * chosen). Ticking swaps one character for another, so every stored offset (alignment, marks, highlights) stays put.
 * Neighbouring single-choice lines form one group: choosing one clears the others.
 */
object ChoiceMarks {
    const val BOX_OFF = '☐'
    const val BOX_ON = '☑'
    const val RADIO_OFF = '○'
    const val RADIO_ON = '◉'
    const val CHECKBOX = "checkbox"
    const val RADIO = "radio"

    fun isBox(c: Char) = c == BOX_OFF || c == BOX_ON
    fun isRadio(c: Char) = c == RADIO_OFF || c == RADIO_ON
    fun isChoice(c: Char) = isBox(c) || isRadio(c)

    fun containsChoice(text: String): Boolean = text.any { isChoice(it) }

    /** The offset of a choice mark that starts its line at [offset] or just before it, or -1. */
    fun markNear(text: String, offset: Int): Int {
        for (at in intArrayOf(offset, offset - 1)) {
            if (at < 0 || at >= text.length || !isChoice(text[at])) continue
            if (at == 0 || text[at - 1] == '\n') return at
        }
        return -1
    }

    /** [text] with the choice mark at [at] ticked / unticked; null when there is no mark there. */
    fun toggleAt(text: String, at: Int): String? {
        if (at !in text.indices) return null
        val c = text[at]
        val chars = text.toCharArray()
        when {
            isBox(c) -> chars[at] = if (c == BOX_ON) BOX_OFF else BOX_ON
            isRadio(c) -> {
                // The group: neighbouring lines that start with a single-choice mark.
                val starts = ArrayList<Int>()
                var s = 0
                while (true) { starts += s; val nl = text.indexOf('\n', s); if (nl < 0) break; s = nl + 1 }
                val me = starts.indexOf(at).takeIf { it >= 0 } ?: return null
                var lo = me; while (lo > 0 && starts[lo - 1] < text.length && isRadio(text[starts[lo - 1]])) lo--
                var hi = me; while (hi + 1 < starts.size && starts[hi + 1] < text.length && isRadio(text[starts[hi + 1]])) hi++
                val choose = c == RADIO_OFF
                for (k in lo..hi) chars[starts[k]] = RADIO_OFF
                if (choose) chars[at] = RADIO_ON
            }
            else -> return null
        }
        return String(chars)
    }

    /**
     * The 多选 / 单选 buttons: the lines the selection touches (or the cursor's line) get "☐ " / "○ " in front; if
     * they all have this kind already, it is taken off. Returns the new text and the moved selection.
     */
    fun toggledLines(text: String, selStart: Int, selEnd: Int, kind: String): Triple<String, Int, Int> {
        val lines = ParaStyle.touchedLines(text, selStart, selEnd)
        val starts = ArrayList<Int>()
        var s = 0
        while (true) { starts += s; val nl = text.indexOf('\n', s); if (nl < 0) break; s = nl + 1 }
        val mine: (Char) -> Boolean = if (kind == RADIO) ::isRadio else ::isBox
        val remove = lines.all { starts.getOrNull(it)?.let { st -> st < text.length && mine(text[st]) } == true }
        val prefix = (if (kind == RADIO) RADIO_OFF else BOX_OFF) + " "
        val out = StringBuilder()
        // (line start, old prefix length, new prefix length) of every changed line, in order.
        val changes = ArrayList<Triple<Int, Int, Int>>()
        var copied = 0
        for (line in lines) {
            val st = starts.getOrNull(line) ?: continue
            out.append(text, copied, st)
            val has = st < text.length && isChoice(text[st])
            val oldLen = if (has) (if (st + 1 < text.length && text[st + 1] == ' ') 2 else 1) else 0
            if (!remove) out.append(prefix)
            copied = st + oldLen
            changes += Triple(st, oldLen, if (remove) 0 else prefix.length)
        }
        out.append(text, copied, text.length)
        val result = out.toString()
        fun map(o: Int): Int {
            var shift = 0
            for ((st, oldLen, newLen) in changes) {
                if (o < st) break
                if (o <= st + oldLen) return st + shift + newLen
                shift += newLen - oldLen
            }
            return o + shift
        }
        return Triple(result, map(selStart).coerceIn(0, result.length), map(selEnd).coerceIn(0, result.length))
    }

    /** Enter after a choice line starts the next one with an empty mark of the same kind ("" ends the list). */
    fun nextForLine(line: String): String? {
        val first = line.firstOrNull() ?: return null
        if (!isChoice(first)) return null
        if (line.trim().length <= 1) return ""
        return (if (isRadio(first)) RADIO_OFF else BOX_OFF) + " "
    }
}
