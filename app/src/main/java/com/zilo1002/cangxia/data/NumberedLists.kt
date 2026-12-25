package com.zilo1002.cangxia.data

/**
 * 2.2.9 自动编号: a numbered paragraph's number is not typed text the writer has to fix by hand — it is worked out
 * from the paragraph's place in its list every time the body changes.
 *
 * A paragraph is an app-made list item when it starts (after leading spaces) with a numbering marker of one of the
 * [NumberedBullets] styles followed by [TAG] (a no-break space, which looks exactly like the space the editor used to
 * put after a marker).
 *
 * 2.5.5.8 用户独立开始的数字序列: a marker the writer typed with an ordinary space is also recognised — and so
 * adopted, its space becoming [TAG] with no visible change — when it continues the sequence already recognised
 * (its number is the next one), when it starts at 1, when adjacent typed lines form a consecutive run of the same
 * style (7. / 8. / 9. …), or when the app-made continuation Enter just inserted follows it (7. typed, then the
 * inserted 8.). A typed run that does not start at 1 keeps its starting number as the list's offset, so the
 * continuation is 9., not a fresh 1. head. Typed text outside any sequence — "2026. was a good year", a lone
 * "7. lonely" — is still never touched.
 *
 * Groups: every item of one style in the body belongs to one list, counted in order of appearance. Ordinary
 * paragraphs, blank lines, pictures and dividers between items do not reset the count. Removing an item, or its
 * marker, renumbers the ones after it; numbering a paragraph again shifts them back.
 */
object NumberedLists {
    /** What follows an app-made marker: U+00A0 NO-BREAK SPACE. */
    const val TAG = '\u00A0'

    private val bySymbol: Map<String, NumberedBullet> get() = NumberedBullets.associateBy { it.symbol }

    /** One recognised item: the line, where its marker starts and ends (before [TAG] / the plain space), its style
     *  and the number it displays. [plainSpace] marks a typed marker adopted under the 2.5.5.8 rules above. */
    data class Item(val line: Int, val markerStart: Int, val markerEnd: Int, val style: String, val number: Int, val plainSpace: Boolean = false)

    /** One marker read at a line start: [plain] when an ordinary space (not yet [TAG]) follows it. */
    private data class Cand(val style: NumberedBullet, val n: Int, val len: Int, val plain: Boolean)

    /** Marker + [TAG] for item [n] of [symbol]. */
    fun marker(symbol: String, n: Int): String = (bySymbol[symbol]?.format?.invoke(n) ?: symbol) + TAG

    /** The recognised items of [body], with the style each was read as (ambiguous markers follow the running list). */
    fun items(body: String): List<Item> {
        data class Parsed(val line: Int, val lineStart: Int, val lead: Int, val cands: List<Cand>)
        val parsed = ArrayList<Parsed>()
        var lineStart = 0
        var line = 0
        while (lineStart <= body.length) {
            val nl = body.indexOf('\n', lineStart).let { if (it < 0) body.length else it }
            val text = body.substring(lineStart, nl)
            val lead = text.length - text.trimStart(' ', '\u3000', '\t').length
            val rest = text.substring(lead)
            val cands = NumberedBullets.mapNotNull { style ->
                style.read(rest)?.let { (n, len) ->
                    if (len >= rest.length) null
                    else when (rest[len]) {
                        TAG -> Cand(style, n, len, plain = false)
                        ' ' -> Cand(style, n, len, plain = true)
                        else -> null
                    }
                }
            }
            if (cands.isNotEmpty()) parsed += Parsed(line, lineStart, lead, cands)
            if (nl >= body.length) break
            lineStart = nl + 1
            line++
        }
        val byLine = parsed.associateBy { it.line }
        // Adjacent typed lines with consecutive numbers of one style form a typed run (7. / 8. / 9.).
        val inTypedRun = HashSet<Pair<Int, String>>()
        // A typed line whose very next line is the app-made continuation Enter inserted (7. typed, 8. inserted).
        val nextAppContinues = HashSet<Pair<Int, String>>()
        for (p in parsed) {
            val q = byLine[p.line + 1] ?: continue
            for (a in p.cands.filter { it.plain }) {
                for (b in q.cands) {
                    if (a.style.symbol == b.style.symbol && b.n == a.n + 1) {
                        if (b.plain) {
                            inTypedRun += p.line to a.style.symbol
                            inTypedRun += q.line to b.style.symbol
                        } else {
                            nextAppContinues += p.line to a.style.symbol
                        }
                    }
                }
            }
        }
        val out = ArrayList<Item>()
        val count = HashMap<String, Int>()
        val offset = HashMap<String, Int>()
        for (p in parsed) {
            val tagCands = p.cands.filter { !it.plain }
            val plainCands = p.cands.filter { it.plain }
            var pick: Cand? = null
            if (tagCands.isNotEmpty()) {
                // "i." can be Roman 1 or the letter after h.: the list already running (next number) wins.
                // A list already running beats starting a new one ("e." then "i." stays a, b — not Roman i).
                val running = { s: String -> (count[s] ?: 0) > 0 }
                fun expected(c: Cand): Int = (count[c.style.symbol] ?: 0) + (offset[c.style.symbol] ?: 0) + 1
                pick = tagCands.firstOrNull { running(it.style.symbol) && expected(it) == it.n }
                    ?: tagCands.firstOrNull { running(it.style.symbol) }
                    ?: tagCands.firstOrNull { expected(it) == it.n }
                    ?: tagCands.minBy { it.n }
            } else if (plainCands.isNotEmpty()) {
                fun eligible(c: Cand): Boolean {
                    val sym = c.style.symbol
                    val cur = count[sym]
                    val continues = if (cur == null) c.n == 1 else c.n == cur + (offset[sym] ?: 0) + 1
                    return continues || inTypedRun.contains(p.line to sym) || nextAppContinues.contains(p.line to sym)
                }
                val elig = plainCands.filter { eligible(it) }
                pick = elig.firstOrNull { val sym = it.style.symbol; val cur = count[sym]; it.n == if (cur == null) 1 else cur + (offset[sym] ?: 0) + 1 }
                    ?: elig.minByOrNull { it.n }
            }
            val chosen = pick ?: continue
            val sym = chosen.style.symbol
            // A typed list keeps the number it started at as its offset (7., 8., … stays 7., 8., …);
            // an app-made first item starts its list at 1 as before.
            if (!count.containsKey(sym) && chosen.plain) offset[sym] = chosen.n - 1
            val place = (count[sym] ?: 0) + 1
            count[sym] = place
            out += Item(p.line, p.lineStart + p.lead, p.lineStart + p.lead + chosen.len, sym, place + (offset[sym] ?: 0), chosen.plain)
        }
        return out
    }

    /** One replacement of [start, end) by [text]. */
    data class Edit(val start: Int, val end: Int, val text: String)

    /** The edits (last first, so offsets stay valid when applied in order) that bring every number up to date. */
    fun edits(body: String): List<Edit> = items(body).mapNotNull { item ->
        val want = bySymbol[item.style]?.format?.invoke(item.number) ?: return@mapNotNull null
        // An adopted typed marker also has its plain space replaced by TAG (same length, invisible).
        val end = if (item.plainSpace) item.markerEnd + 1 else item.markerEnd
        val text = if (item.plainSpace) want + TAG else want
        if (body.substring(item.markerStart, end) == text) null else Edit(item.markerStart, end, text)
    }.asReversed()

    /** [body] with every recognised item numbered by its place in its list (plus a typed list's offset). */
    fun renumber(body: String): String {
        var out = body
        for (e in edits(body)) out = out.substring(0, e.start) + e.text + out.substring(e.end)
        return out
    }

    /**
     * Migration of letters written before 2.2.9 (and typed sequences in older letters): a recognised typed marker's
     * plain space becomes [TAG]. Only the space changes, so the length, the alignment and the marks stay put.
     */
    fun migrate(body: String): String {
        if (!body.contains(' ')) return body
        val typed = items(body).filter { it.plainSpace }
        if (typed.isEmpty()) return body
        val chars = body.toCharArray()
        for (item in typed) {
            if (item.markerEnd in chars.indices && chars[item.markerEnd] == ' ') chars[item.markerEnd] = TAG
        }
        return String(chars)
    }

    /** Whether [line] holds only an app-made marker (Enter on it ends the list). */
    fun isBareItem(line: String): Boolean {
        val t = line.trim(' ', '\u3000', '\t', TAG)
        return NumberedBullets.any { s -> s.read(t)?.let { (_, len) -> len == t.length } == true }
    }
}
