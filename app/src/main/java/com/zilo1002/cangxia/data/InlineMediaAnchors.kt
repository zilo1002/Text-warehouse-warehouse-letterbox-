package com.zilo1002.cangxia.data

import java.util.Locale

/**
 * Stable, text-backed anchors let media travel with ordinary body edits without
 * changing the Room schema. Older notes have no anchors and remain valid.
 * The token is persisted in the plain-text body while the editor renders a matching
 * attachment as a real block between editable text segments.
 */
data class InlineMediaSegment(
    val text: String? = null,
    val anchorId: String? = null,
    val token: String? = null,
    val start: Int = 0,
    val endExclusive: Int = 0,
    /** 1.8.6: set when this segment is a 分割线 (divider) block instead of media. */
    val divider: DividerToken? = null,
) {
    /** Media or a divider: drawn as its own block between text segments. */
    val isBlock: Boolean get() = anchorId != null || divider != null
}

/**
 * 1.8.6 分割线: a divider line stored in the body as its own token, e.g. 〔分割线:dashed:9C4A2E〕.
 * [style] is one of [DividerToken.STYLES]; [colorHex] is RRGGBB without '#'.
 */
data class DividerToken(val style: String, val colorHex: String) {
    fun token(): String = "〔分割线:$style:$colorHex〕"

    companion object {
        val STYLES = listOf("solid", "dashed", "dotted", "double")
        internal val pattern = Regex("〔分割线:(solid|dashed|dotted|double):([0-9a-fA-F]{6})〕")

        fun of(style: String, colorHex: String): DividerToken? {
            if (style !in STYLES) return null
            val hex = colorHex.trim().removePrefix("#")
            if (hex.length != 6 || !hex.all { it in '0'..'9' || it.lowercaseChar() in 'a'..'f' }) return null
            return DividerToken(style, hex.uppercase(Locale.ROOT))
        }

        fun parse(token: String): DividerToken? =
            pattern.matchEntire(token)?.let { DividerToken(it.groupValues[1], it.groupValues[2].uppercase(Locale.ROOT)) }

        /** The body without divider tokens; each becomes a line break so the text around it stays apart. */
        fun strip(body: String): String = if (!body.contains("〔分割线:")) body else pattern.replace(body) { "\n" }

        fun containsAny(body: String): Boolean = body.contains("〔分割线:") && pattern.containsMatchIn(body)
    }
}

object InlineMediaAnchors {
    private val tokenPattern = Regex("〔媒体:(图片|视频|语音|手绘|贴纸|GIF|表格):([0-9a-fA-F]{12})〕")
    /** Media tokens and 1.8.6 divider tokens, in one pass. */
    private val blockPattern = Regex("〔媒体:(图片|视频|语音|手绘|贴纸|GIF|表格):([0-9a-fA-F]{12})〕|〔分割线:(solid|dashed|dotted|double):([0-9a-fA-F]{6})〕")

    fun token(kind: String, id: String): String {
        val label = when (kind) {
            "photo" -> "图片"
            "video" -> "视频"
            "voice" -> "语音"
            "drawing" -> "手绘"
            "sticker" -> "贴纸"
            "gif" -> "GIF"
            "table" -> "表格"
            else -> "媒体"
        }
        return "〔媒体:$label:${id.lowercase(Locale.ROOT)}〕"
    }

    fun parse(body: String): List<InlineMediaSegment> {
        val result = mutableListOf<InlineMediaSegment>()
        var cursor = 0
        for (match in blockPattern.findAll(body)) {
            // Keep empty text segments at boundaries: they provide a place to continue
            // typing before/after a media block, including when a token is at either edge.
            if (match.range.first > cursor || result.isEmpty() || result.last().isBlock) {
                result += InlineMediaSegment(
                    text = body.substring(cursor, match.range.first),
                    start = cursor,
                    endExclusive = match.range.first,
                )
            }
            val isDivider = match.groupValues[3].isNotEmpty()
            result += if (isDivider) {
                InlineMediaSegment(
                    token = match.value,
                    start = match.range.first,
                    endExclusive = match.range.last + 1,
                    divider = DividerToken(match.groupValues[3], match.groupValues[4].uppercase(Locale.ROOT)),
                )
            } else {
                InlineMediaSegment(
                    anchorId = match.groupValues[2].lowercase(Locale.ROOT),
                    token = match.value,
                    start = match.range.first,
                    endExclusive = match.range.last + 1,
                )
            }
            cursor = match.range.last + 1
        }
        if (cursor < body.length || result.isEmpty() || result.last().isBlock) {
            result += InlineMediaSegment(text = body.substring(cursor), start = cursor, endExclusive = body.length)
        }
        return result
    }

    /**
     * 2.5.4 editor variant of [parse]: every text segment longer than [maxChars] is cut into a
     * contiguous partition of bounded sub-segments (no character consumed or added, so joining the
     * sub-segment texts reproduces the segment exactly), so the editor never hands one giant text
     * layout to a single text field. An ~83k imported note cropped on open in the reader (2.5.3) and
     * again on entering the editor (2.5.4): with no media tokens the whole body was one segment, so
     * one field laid out the entire body at once. Prefer a cut just after a newline near the cap,
     * then just after sentence punctuation / space, then a hard cut that never splits a surrogate
     * pair. Media and divider segments pass through unchanged with their original offsets.
     */
    fun parseForEditor(body: String, maxChars: Int = ReaderTextSplit.MAX_CHARS): List<InlineMediaSegment> {
        require(maxChars >= 2) { "maxChars must be >= 2" }
        val base = parse(body)
        val out = ArrayList<InlineMediaSegment>(base.size)
        val breakAfter = setOf(' ', '\t', '\u3000', '\n', '\u3002', '\uFF01', '\uFF1F', '\uFF1B', '\uFF1A', '\u3001', '\uFF0C', '.', '!', '?', ';', ':', ',')
        for (segment in base) {
            val text = segment.text
            if (text == null || segment.isBlock || text.length <= maxChars) {
                out += segment
                continue
            }
            var relStart = 0
            val len = text.length
            while (relStart < len) {
                val remaining = len - relStart
                if (remaining <= maxChars) {
                    out += InlineMediaSegment(text = text.substring(relStart), start = segment.start + relStart, endExclusive = segment.start + len)
                    break
                }
                val ideal = relStart + maxChars // exclusive end candidate
                val windowStart = relStart + maxChars / 2
                var end = -1
                // Prefer cutting just after a newline in [windowStart, ideal): the newline stays
                // at the end of this chunk, so concatenation is exact and line order is kept.
                var q = ideal - 1
                while (q >= windowStart && q > relStart) {
                    if (text[q] == '\n') { end = q + 1; break }
                    q--
                }
                // Otherwise cut just after the last breakable character in the trailing window.
                if (end < 0) {
                    var i = ideal
                    while (i > windowStart && i > relStart) {
                        if (text[i - 1] in breakAfter) { end = i; break }
                        i--
                    }
                }
                // Hard cut, never splitting a surrogate pair.
                if (end < 0) {
                    var e = ideal
                    if (e > relStart + 1 && text[e - 1].isHighSurrogate()) e--
                    end = e
                }
                if (end <= relStart) end = relStart + 1
                out += InlineMediaSegment(
                    text = text.substring(relStart, end),
                    start = segment.start + relStart,
                    endExclusive = segment.start + end,
                )
                relStart = end
            }
        }
        return out
    }

    /** 1.6.7: the body without media tokens (for a title taken from the first line). */
    fun withoutTokens(body: String): String = DividerToken.strip(tokenPattern.replace(body, ""))

    fun remove(body: String, anchorId: String): String =
        body.replace(tokenPattern) { match ->
            if (match.groupValues[2].equals(anchorId, ignoreCase = true)) "" else match.value
        }

    /** Old attachment extras stay readable; new anchor metadata is an optional suffix. */
    fun anchorIdFromExtra(extra: String): String? =
        Regex("(?:^|\\|)anchor=([0-9a-fA-F]{12})(?=\\||$)")
            .find(extra)?.groupValues?.get(1)?.lowercase(Locale.ROOT)

    fun semanticExtra(extra: String): String =
        extra.substringBefore("|anchor=").substringBefore("|xfm=").substringBefore("|lay=").substringBefore("|cap=")
}
