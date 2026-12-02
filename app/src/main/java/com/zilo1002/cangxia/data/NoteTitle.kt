package com.zilo1002.cangxia.data

/**
 * 1.6.7: a letter may have no title (取消标题). Lists then show its first line of text instead of a
 * placeholder; the placeholder is only for a letter with neither a title nor any text.
 */
object NoteTitle {
    const val MAX_CHARS = 40

    fun shown(title: String, body: String): String? {
        val own = title.trim()
        if (own.isNotEmpty()) return own
        val first = InlineMediaAnchors.withoutTokens(body).lineSequence().map { it.trim() }.firstOrNull { it.isNotEmpty() }
            ?: return null
        return if (first.length > MAX_CHARS) first.take(MAX_CHARS) + "…" else first
    }
}
