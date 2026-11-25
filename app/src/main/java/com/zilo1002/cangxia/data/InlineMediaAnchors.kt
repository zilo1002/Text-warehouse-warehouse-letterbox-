package com.zilo1002.cangxia.data

import java.util.Locale

/**
 * Stable, text-backed anchors let media travel with ordinary body edits without
 * changing the Room schema. Older notes have no anchors and remain valid.
 * The visible token is an intentional editable placeholder in the plain-text editor.
 */
data class InlineMediaSegment(
    val text: String? = null,
    val anchorId: String? = null,
    val token: String? = null,
)

object InlineMediaAnchors {
    private val tokenPattern = Regex("〔媒体:(图片|视频|语音|手绘|贴纸):([0-9a-fA-F]{12})〕")

    fun token(kind: String, id: String): String {
        val label = when (kind) {
            "photo" -> "图片"
            "video" -> "视频"
            "voice" -> "语音"
            "drawing" -> "手绘"
            "sticker" -> "贴纸"
            else -> "媒体"
        }
        return "〔媒体:$label:${id.lowercase(Locale.ROOT)}〕"
    }

    fun parse(body: String): List<InlineMediaSegment> {
        val result = mutableListOf<InlineMediaSegment>()
        var cursor = 0
        for (match in tokenPattern.findAll(body)) {
            if (match.range.first > cursor) {
                result += InlineMediaSegment(text = body.substring(cursor, match.range.first))
            }
            result += InlineMediaSegment(
                anchorId = match.groupValues[2].lowercase(Locale.ROOT),
                token = match.value,
            )
            cursor = match.range.last + 1
        }
        if (cursor < body.length) result += InlineMediaSegment(text = body.substring(cursor))
        if (result.isEmpty()) result += InlineMediaSegment(text = body)
        return result
    }

    fun remove(body: String, anchorId: String): String =
        body.replace(tokenPattern) { match ->
            if (match.groupValues[2].equals(anchorId, ignoreCase = true)) "" else match.value
        }

    /** Old attachment extras stay readable; new anchor metadata is an optional suffix. */
    fun anchorIdFromExtra(extra: String): String? =
        Regex("(?:^|\\|)anchor=([0-9a-fA-F]{12})(?=\\||$)")
            .find(extra)?.groupValues?.get(1)?.lowercase(Locale.ROOT)

    fun semanticExtra(extra: String): String =
        extra.substringBefore("|anchor=").substringBefore("|xfm=")
}
