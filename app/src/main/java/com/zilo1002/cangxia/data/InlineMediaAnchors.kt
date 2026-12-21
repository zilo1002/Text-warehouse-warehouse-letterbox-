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
    private val tokenPattern = Regex("〔媒体:(图片|视频|语音|手绘|贴纸|GIF):([0-9a-fA-F]{12})〕")
    /** Media tokens and 1.8.6 divider tokens, in one pass. */
    private val blockPattern = Regex("〔媒体:(图片|视频|语音|手绘|贴纸|GIF):([0-9a-fA-F]{12})〕|〔分割线:(solid|dashed|dotted|double):([0-9a-fA-F]{6})〕")

    fun token(kind: String, id: String): String {
        val label = when (kind) {
            "photo" -> "图片"
            "video" -> "视频"
            "voice" -> "语音"
            "drawing" -> "手绘"
            "sticker" -> "贴纸"
            "gif" -> "GIF"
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
