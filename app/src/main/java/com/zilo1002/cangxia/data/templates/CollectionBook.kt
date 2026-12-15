package com.zilo1002.cangxia.data.templates

import com.zilo1002.cangxia.data.DividerToken
import com.zilo1002.cangxia.data.InlineMediaAnchors

/** 2.2.4 收集册: the built-in template number. */
const val COLLECTION_TEMPLATE = "26"

/** One page of a 收集册: a picture (its media anchor, null while none is chosen) and the words on its back. */
data class CollectionEntry(val anchorId: String? = null, val text: String = "")

/**
 * 2.2.4 收集册: the pages live in the letter's ordinary body, so backups, history, search and other templates keep
 * working. Each page is the picture's media token on its own line, then its description; pages are parted by a
 * dotted 分割线 line, which a plain reader also shows as a divider:
 *
 *     〔媒体:图片:a1b2c3d4e5f6〕
 *     description…
 *     〔分割线:dotted:C9BBA8〕
 *     〔媒体:图片:…〕
 *     …
 *
 * Pictures are app media like any inserted photo (attachments with an anchor), so they are in backups too.
 */
object CollectionBook {
    /** The divider between two pages, a line of its own. */
    val divider: String = DividerToken("dotted", "C9BBA8").token()
    private val separator: String = "\n" + divider + "\n"

    /** The pages of [body] in order. A body written as this template writes it reads back exactly. */
    fun parse(body: String): List<CollectionEntry> {
        if (body.isBlank()) return emptyList()
        val exact = body.split(separator).map(::exactPage)
        // Exact only when no description hides another picture or divider (those are read leniently).
        if (serialise(exact) == body && exact.none { e -> InlineMediaAnchors.parse(e.text).any { it.isBlock } }) return exact
        return lenient(body)
    }

    /** The body for [entries]: the inverse of [parse]. */
    fun serialise(entries: List<CollectionEntry>): String =
        entries.joinToString(separator) { e -> (e.anchorId?.let { InlineMediaAnchors.token("photo", it) + "\n" } ?: "") + e.text }

    /** Pages worth showing in the album: a picture or some words. */
    fun shown(entries: List<CollectionEntry>): List<CollectionEntry> = entries.filter { it.anchorId != null || it.text.isNotBlank() }

    /** A page as [serialise] writes it: an optional picture token at the very start, then the description. */
    private fun exactPage(part: String): CollectionEntry {
        val segs = InlineMediaAnchors.parse(part)
        val first = segs.getOrNull(1)
        if (first != null && segs[0].text == "") {
            val anchor = first.anchorId
            if (anchor != null && first.token == InlineMediaAnchors.token("photo", anchor)) {
                return CollectionEntry(anchor, part.substring(first.endExclusive).removePrefix("\n"))
            }
        }
        return CollectionEntry(null, part)
    }

    /**
     * Any other body (a letter switched to 收集册, or one edited by hand): every divider starts a new page, and a page
     * takes the first picture in it; the rest of its text, without media tokens, is its description.
     */
    private fun lenient(body: String): List<CollectionEntry> {
        val pages = ArrayList<CollectionEntry>()
        var current = StringBuilder()
        fun flush() {
            val part = current.toString()
            current = StringBuilder()
            val segs = InlineMediaAnchors.parse(part)
            val photo = segs.firstNotNullOfOrNull { s -> s.anchorId?.takeIf { a -> s.token == InlineMediaAnchors.token("photo", a) } }
            val text = InlineMediaAnchors.withoutTokens(part).trim('\n', ' ', '\t')
            if (photo != null || text.isNotEmpty()) pages += CollectionEntry(photo, text)
        }
        for (seg in InlineMediaAnchors.parse(body)) {
            when {
                seg.divider != null -> flush()
                seg.anchorId != null -> {
                    val anchor = seg.anchorId.orEmpty()
                    // A second picture before any divider starts its own page.
                    val already = InlineMediaAnchors.parse(current.toString()).any { it.anchorId != null }
                    if (already && seg.token == InlineMediaAnchors.token("photo", anchor)) flush()
                    current.append(seg.token.orEmpty())
                }
                else -> current.append(seg.text.orEmpty())
            }
        }
        flush()
        return pages
    }
}
