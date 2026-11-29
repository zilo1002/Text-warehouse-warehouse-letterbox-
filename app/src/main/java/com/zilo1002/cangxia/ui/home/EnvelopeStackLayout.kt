package com.zilo1002.cangxia.ui.home

import com.zilo1002.cangxia.data.Note

/**
 * 信封叠放 is drawn by the bundled web page (assets/letter_stack/index.html) inside a WebView.
 * These helpers are the Kotlin side of that bridge and stay free of Android types so they can be unit tested.
 */
internal const val LETTER_STACK_ASSET_URL = "file:///android_asset/letter_stack/index.html"

/** The physical pile is newest-first: index 0 is the top of the pile, the last index is the bottom (oldest). */
internal fun envelopeStackNotes(notes: List<Note>): List<Note> = notes.sortedByDescending { it.createdAt }

internal fun selectEnvelopeStackNote(notes: List<Note>, noteId: Long): Note? =
    notes.firstOrNull { it.id == noteId }

/** A pile index maps directly to that real record, never a random pick. */
internal fun envelopeStackNoteAtPosition(notes: List<Note>, pileIndex: Int): Note? =
    notes.getOrNull(pileIndex)

/**
 * Same mapping the page uses for a tap on the pile's front face: depth 0 is the top edge (newest),
 * depth 1 the bottom edge (oldest). Kept here so the rule is tested.
 */
internal fun letterStackIndexForDepth(count: Int, depthFromTop: Float): Int {
    if (count <= 0) return -1
    val depth = depthFromTop.coerceIn(0f, 1f)
    return (depth * count).toInt().coerceIn(0, count - 1)
}

/** Ids travel as strings so JavaScript never rounds a large Long. */
internal fun letterStackNoteIdFromJs(raw: String?): Long? = raw?.trim()?.toLongOrNull()

/**
 * JSON handed to the page through CangxiaBridge.getLetters(): newest first, each with its id, title,
 * envelope colour (derived from the note's own paper / photo) and formatted creation date.
 * The page writes these with textContent only, so titles are never parsed as HTML.
 */
internal fun letterStackPayloadJson(
    notes: List<Note>,
    envelopeColorHex: (Note) -> String,
    formatDate: (Long) -> String,
): String = envelopeStackNotes(notes).joinToString(separator = ",", prefix = "[", postfix = "]") { note ->
    buildString {
        append("{\"id\":").append(jsonString(note.id.toString()))
        append(",\"title\":").append(jsonString(note.title.trim().ifBlank { "未命名" }))
        append(",\"color\":").append(jsonString(normalizeEnvelopeHex(envelopeColorHex(note))))
        append(",\"date\":").append(jsonString(formatDate(note.createdAt)))
        append('}')
    }
}

/** Accepts #RRGGBB or #AARRGGBB; anything else becomes the page's default (white = original paper look). */
internal fun normalizeEnvelopeHex(hex: String): String {
    val digits = hex.trim().removePrefix("#")
    val rgb = when {
        digits.length == 6 -> digits
        digits.length == 8 -> digits.substring(2)
        else -> return "#FFFFFF"
    }
    return if (rgb.all { it.isDigit() || it.lowercaseChar() in 'a'..'f' }) "#" + rgb.uppercase() else "#FFFFFF"
}

internal fun jsonString(value: String): String = buildString(value.length + 2) {
    append('"')
    for (c in value) {
        when (c) {
            '"' -> append("\\\"")
            '\\' -> append("\\\\")
            '\n' -> append("\\n")
            '\r' -> append("\\r")
            '\t' -> append("\\t")
            '\u2028' -> append("\\u2028")
            '\u2029' -> append("\\u2029")
            '<' -> append("\\u003C")
            else -> if (c < ' ') append("\\u%04X".format(c.code)) else append(c)
        }
    }
    append('"')
}
