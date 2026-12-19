package com.zilo1002.cangxia.data.templates

import com.zilo1002.cangxia.data.DividerToken
import com.zilo1002.cangxia.data.InlineMediaAnchors

/** 2.2.4 收集册: the built-in template number. */
const val COLLECTION_TEMPLATE = "26"

/**
 * One page of a 收集册: a picture (its media anchor, null while none is chosen) and the words on its back.
 * 2.2.7: up to [CollectionBook.MAX_PHOTOS] pictures — [anchorId] is the first, [more] the rest.
 */
data class CollectionEntry(val anchorId: String? = null, val text: String = "", val more: List<String> = emptyList(), val videos: Set<String> = emptySet()) {
    fun isVideo(anchor: String): Boolean = anchor in videos
    /** Every picture of the page, in order. */
    val anchors: List<String> get() = listOfNotNull(anchorId) + more

    fun withAnchors(list: List<String>): CollectionEntry =
        copy(anchorId = list.firstOrNull(), more = list.drop(1).take(CollectionBook.MAX_PHOTOS - 1), videos = videos.filter { it in list }.toSet())
}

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
    /** 2.2.7: pictures one page holds at most. */
    const val MAX_PHOTOS = 9

    /** 2.2.7: the grid [n] pictures are laid out in (columns, rows): 1, 2 side by side, 3 in a row, 4 = 2×2, up to 9 = 3×3. */
    fun gridOf(n: Int): Pair<Int, Int> {
        val c = when { n <= 1 -> 1; n == 2 || n == 4 -> 2; else -> 3 }
        return c to ((n.coerceIn(1, MAX_PHOTOS) + c - 1) / c)
    }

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
        entries.joinToString(separator) { e -> e.anchors.joinToString("") { InlineMediaAnchors.token(if (e.isVideo(it)) "video" else "photo", it) + "\n" } + e.text }

    /** Pages worth showing in the album: a picture or some words. */
    fun shown(entries: List<CollectionEntry>): List<CollectionEntry> = entries.filter { it.anchorId != null || it.text.isNotBlank() }

    /** A page as [serialise] writes it: picture tokens at the very start (each on its own line), then the description. */
    private fun mediaKind(token: String?, anchor: String): String? = when (token) {
        InlineMediaAnchors.token("photo", anchor) -> "photo"
        InlineMediaAnchors.token("video", anchor) -> "video"
        else -> null
    }

    private fun exactPage(part: String): CollectionEntry {
        val anchors = ArrayList<String>()
        val videos = HashSet<String>()
        var rest = part
        while (anchors.size < MAX_PHOTOS) {
            val segs = InlineMediaAnchors.parse(rest)
            val first = segs.getOrNull(1) ?: break
            if (segs[0].text != "") break
            val anchor = first.anchorId ?: break
            val kind = mediaKind(first.token, anchor) ?: break
            val after = rest.substring(first.endExclusive)
            // Only the first picture may end the page (its line break is optional when nothing follows).
            if (anchors.isNotEmpty() && !after.startsWith("\n")) break
            anchors += anchor
            if (kind == "video") videos += anchor
            rest = after.removePrefix("\n")
        }
        return CollectionEntry(null, rest, videos = videos).withAnchors(anchors)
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
            val medias = segs.mapNotNull { s -> s.anchorId?.takeIf { a -> mediaKind(s.token, a) != null }?.let { it to mediaKind(s.token, it) } }
            val text = InlineMediaAnchors.withoutTokens(part).trim('\n', ' ', '\t')
            if (medias.isNotEmpty() || text.isNotEmpty()) pages += CollectionEntry(medias.firstOrNull()?.first, text, videos = medias.filter { it.second == "video" }.map { it.first }.toSet())
        }
        for (seg in InlineMediaAnchors.parse(body)) {
            when {
                seg.divider != null -> flush()
                seg.anchorId != null -> {
                    val anchor = seg.anchorId.orEmpty()
                    // A second picture before any divider starts its own page.
                    val already = InlineMediaAnchors.parse(current.toString()).any { it.anchorId != null }
                    if (already && mediaKind(seg.token, anchor) != null) flush()
                    current.append(seg.token.orEmpty())
                }
                else -> current.append(seg.text.orEmpty())
            }
        }
        flush()
        return pages
    }
}
