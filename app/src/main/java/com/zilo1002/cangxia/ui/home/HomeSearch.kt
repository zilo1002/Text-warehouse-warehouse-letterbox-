package com.zilo1002.cangxia.ui.home

import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import com.zilo1002.cangxia.data.Note
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.withStyle
import com.zilo1002.cangxia.data.InlineMediaAnchors

/**
 * 搜索: home search matches every whitespace-separated keyword (case-insensitive) in the
 * title, body or tags. Input is debounced and filtering runs off the main thread in
 * HomeScreen, so typing stays smooth with many letters.
 */
internal const val SEARCH_DEBOUNCE_MS = 250L

internal fun searchTerms(query: String): List<String> =
    query.trim().split(Regex("\\s+")).filter { it.isNotEmpty() }.distinct()

internal fun noteMatchesSearch(note: Note, terms: List<String>): Boolean =
    terms.all { term ->
        note.title.contains(term, ignoreCase = true) ||
            searchableBody(note.body).contains(term, ignoreCase = true) ||
            note.tags.contains(term, ignoreCase = true)
    }

/** Order, tag filter and keyword filter for the home list; pure so it can run on any thread. */
internal fun filterHomeNotes(notes: List<Note>, query: String, selectedTag: String?, oldestFirst: Boolean): List<Note> {
    val terms = searchTerms(query)
    return notes
        .let { list -> if (oldestFirst) list.sortedBy { it.createdAt } else list }
        .let(::pinnedFirst)
        .filter { note -> selectedTag == null || selectedTag in tagsOf(note) }
        .filter { note -> terms.isEmpty() || noteMatchesSearch(note, terms) }
}

/** 2.2.4 排序: the home list in the chosen [sort] (pinned letters still first), then the tag filter and keywords. */
internal fun filterHomeNotes(notes: List<Note>, query: String, selectedTag: String?, sort: HomeSort, locale: java.util.Locale = java.util.Locale.getDefault()): List<Note> {
    val terms = searchTerms(query)
    return pinnedFirst(HomeSorting.sort(notes, sort, locale))
        .filter { note -> selectedTag == null || selectedTag in tagsOf(note) }
        .filter { note -> terms.isEmpty() || noteMatchesSearch(note, terms) }
}

/** 1.8.6 置顶: pinned letters first (most recently pinned on top); everything else keeps its order. */
internal fun pinnedFirst(notes: List<Note>): List<Note> =
    if (notes.none { it.pinnedAt > 0 }) notes else notes.sortedByDescending { it.pinnedAt }

/** Sorted, merged ranges of every keyword occurrence in [text]. */
internal fun searchMatchRanges(text: String, terms: List<String>): List<IntRange> {
    val ranges = mutableListOf<IntRange>()
    for (term in terms) {
        if (term.isEmpty()) continue
        var from = 0
        while (from <= text.length - term.length) {
            val index = text.indexOf(term, from, ignoreCase = true)
            if (index < 0) break
            ranges += index until index + term.length
            from = index + term.length
        }
    }
    if (ranges.isEmpty()) return emptyList()
    ranges.sortBy { it.first }
    val merged = mutableListOf(ranges.first())
    for (range in ranges.drop(1)) {
        val last = merged.last()
        if (range.first <= last.last + 1) merged[merged.lastIndex] = last.first..maxOf(last.last, range.last)
        else merged += range
    }
    return merged
}

/** Body text for display: inline media tokens become a short placeholder; 1.8.6 dividers become a line break. */
internal fun searchableBody(body: String): String =
    InlineMediaAnchors.parse(body).joinToString("") { segment -> segment.text ?: if (segment.divider != null) "\n" else " " }

/**
 * A one-paragraph excerpt around the first keyword so the match is visible in a
 * two-line card. Whitespace is collapsed; "…" marks trimmed ends.
 */
internal fun searchSnippet(text: String, terms: List<String>, lead: Int = 24, maxChars: Int = 140): String {
    val flat = text.replace(Regex("\\s+"), " ").trim()
    val first = searchMatchRanges(flat, terms).firstOrNull()?.first ?: return flat.take(maxChars) + if (flat.length > maxChars) "…" else ""
    val start = (first - lead).coerceAtLeast(0)
    val end = (start + maxChars).coerceAtMost(flat.length)
    return (if (start > 0) "…" else "") + flat.substring(start, end) + (if (end < flat.length) "…" else "")
}

internal fun highlightSearchMatches(text: String, terms: List<String>, style: SpanStyle): AnnotatedString {
    if (terms.isEmpty()) return AnnotatedString(text)
    val ranges = searchMatchRanges(text, terms)
    if (ranges.isEmpty()) return AnnotatedString(text)
    return buildAnnotatedString {
        var cursor = 0
        for (range in ranges) {
            append(text.substring(cursor, range.first))
            withStyle(style) { append(text.substring(range.first, range.last + 1)) }
            cursor = range.last + 1
        }
        append(text.substring(cursor))
    }
}
