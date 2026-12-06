package com.zilo1002.cangxia.data

/** 1.9.4 阅读页搜索: every place [query] appears in [text], ignoring case, left to right, never overlapping. */
object TextSearch {
    fun find(text: String, query: String): List<IntRange> {
        if (query.isEmpty() || text.length < query.length) return emptyList()
        val out = ArrayList<IntRange>()
        var from = 0
        while (from <= text.length - query.length) {
            val at = text.indexOf(query, from, ignoreCase = true)
            if (at < 0) break
            out += at until at + query.length
            from = at + query.length
        }
        return out
    }

    /** Next (+1) / previous (-1) match index, wrapping around; -1 when there are no matches. */
    fun step(current: Int, count: Int, delta: Int): Int =
        if (count <= 0) -1 else ((current + delta) % count + count) % count
}
