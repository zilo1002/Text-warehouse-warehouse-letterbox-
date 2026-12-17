package com.zilo1002.cangxia.data

/**
 * 2.2.9 自动编号: a numbered paragraph's number is not typed text the writer has to fix by hand — it is worked out
 * from the paragraph's place in its list every time the body changes.
 *
 * A paragraph is an app-made list item when it starts (after leading spaces) with a numbering marker of one of the
 * [NumberedBullets] styles followed by [TAG] (a no-break space, which looks exactly like the space the editor used to
 * put after a marker). Typed text such as "2026. " or "1." with a plain space is never touched.
 *
 * Groups: every item of one style in the body belongs to one list, counted in order of appearance. Ordinary
 * paragraphs, blank lines, pictures and dividers between items do not reset the count. Removing an item, or its
 * marker, renumbers the ones after it; numbering a paragraph again shifts them back.
 */
object NumberedLists {
    /** What follows an app-made marker: U+00A0 NO-BREAK SPACE. */
    const val TAG = '\u00A0'

    private val bySymbol: Map<String, NumberedBullet> get() = NumberedBullets.associateBy { it.symbol }

    /** One app-made item: the line, where its marker starts and ends (before [TAG]), its style and number. */
    data class Item(val line: Int, val markerStart: Int, val markerEnd: Int, val style: String, val number: Int)

    /** Marker + [TAG] for item [n] of [symbol]. */
    fun marker(symbol: String, n: Int): String = (bySymbol[symbol]?.format?.invoke(n) ?: symbol) + TAG

    /** The app-made items of [body], with the style each was read as (ambiguous markers follow the running list). */
    fun items(body: String): List<Item> {
        val out = ArrayList<Item>()
        val count = HashMap<String, Int>()
        var lineStart = 0
        var line = 0
        while (lineStart <= body.length) {
            val nl = body.indexOf('\n', lineStart).let { if (it < 0) body.length else it }
            val text = body.substring(lineStart, nl)
            val lead = text.length - text.trimStart(' ', '\u3000', '\t').length
            val rest = text.substring(lead)
            val candidates = NumberedBullets.mapNotNull { style ->
                style.read(rest)?.let { (n, len) -> if (len < rest.length && rest[len] == TAG) Triple(style, n, len) else null }
            }
            if (candidates.isNotEmpty()) {
                // "i." can be Roman 1 or the letter after h.: the list already running (next number) wins.
                // A list already running beats starting a new one ("e." then "i." stays a, b — not Roman i).
                val running = { s: NumberedBullet -> (count[s.symbol] ?: 0) > 0 }
                val pick = candidates.firstOrNull { (s, n, _) -> running(s) && (count[s.symbol] ?: 0) + 1 == n }
                    ?: candidates.firstOrNull { (s, _, _) -> running(s) }
                    ?: candidates.firstOrNull { (s, n, _) -> (count[s.symbol] ?: 0) + 1 == n }
                    ?: candidates.minBy { it.second }
                val (style, _, len) = pick
                val n = (count[style.symbol] ?: 0) + 1
                count[style.symbol] = n
                out += Item(line, lineStart + lead, lineStart + lead + len, style.symbol, n)
            }
            if (nl >= body.length) break
            lineStart = nl + 1
            line++
        }
        return out
    }

    /** One replacement of [start, end) by [text]. */
    data class Edit(val start: Int, val end: Int, val text: String)

    /** The edits (last first, so offsets stay valid when applied in order) that bring every number up to date. */
    fun edits(body: String): List<Edit> = items(body).mapNotNull { item ->
        val want = bySymbol[item.style]?.format?.invoke(item.number) ?: return@mapNotNull null
        if (body.substring(item.markerStart, item.markerEnd) == want) null else Edit(item.markerStart, item.markerEnd, want)
    }.asReversed()

    /** [body] with every app-made item numbered by its place in its list. */
    fun renumber(body: String): String {
        var out = body
        for (e in edits(body)) out = out.substring(0, e.start) + e.text + out.substring(e.end)
        return out
    }

    /**
     * Migration of letters written before 2.2.9: a marker the old numbering wrote ("2. ", "第三、 ", "（四） " with a plain
     * space) becomes an app-made item — only when at least two lines of the same style form a list, or the single
     * one is item 1. Only the space changes (to [TAG]), so the length, the alignment and the marks stay put.
     */
    fun migrate(body: String): String {
        if (!body.contains(' ')) return body
        data class Old(val at: Int, val style: String, val n: Int)
        val found = ArrayList<Old>()
        var lineStart = 0
        while (lineStart <= body.length) {
            val nl = body.indexOf('\n', lineStart).let { if (it < 0) body.length else it }
            val text = body.substring(lineStart, nl)
            val lead = text.length - text.trimStart(' ', '\u3000', '\t').length
            val rest = text.substring(lead)
            val hit = NumberedBullets.firstNotNullOfOrNull { style ->
                style.read(rest)?.let { (n, len) -> if (len < rest.length && rest[len] == ' ') Old(lineStart + lead + len, style.symbol, n) else null }
            }
            if (hit != null) found += hit
            if (nl >= body.length) break
            lineStart = nl + 1
        }
        if (found.isEmpty()) return body
        val perStyle = found.groupBy { it.style }
        val chars = body.toCharArray()
        for ((_, list) in perStyle) {
            // Only the run 1, 2, 3… of a style is a list; "2026. " or a lone "7. " is typed text and stays as it is.
            var next = 1
            for (o in list) if (o.n == next) { chars[o.at] = TAG; next++ }
        }
        return String(chars)
    }

    /** Whether [line] holds only an app-made marker (Enter on it ends the list). */
    fun isBareItem(line: String): Boolean {
        val t = line.trim(' ', '\u3000', '\t', TAG)
        return NumberedBullets.any { s -> s.read(t)?.let { (_, len) -> len == t.length } == true }
    }
}
