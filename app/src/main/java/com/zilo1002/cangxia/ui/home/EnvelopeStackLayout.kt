package com.zilo1002.cangxia.ui.home

import com.zilo1002.cangxia.util.tr

import com.zilo1002.cangxia.R

import com.zilo1002.cangxia.data.Note
import kotlin.random.Random

/**
 * 信封抽取 and 信封叠放 are drawn by the same bundled web page (assets/letter_stack/index.html) inside a WebView;
 * [LetterStackMode] picks how a tap on the pile behaves.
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

/**
 * The pile stops growing above this many letters (it keeps the 10-letter height instead of becoming a tower).
 * Mirrors the page's PILE_CAP / pileThickness(). Both modes use it.
 */
internal const val LETTER_STACK_PILE_CAP = 10

/** Pile height in the page's CSS px (100 per letter), capped at the 10-letter height. */
internal fun letterStackPileHeightPx(count: Int): Int = count.coerceIn(0, LETTER_STACK_PILE_CAP) * 100

/**
 * The two ways the shared page plays. The page reads it from CangxiaBridge.getMode().
 * - [DRAW] 信封抽取: a tap on the pile always spins the blind-draw reel (any count) and pulls a random note.
 * - [PILE] 信封叠放: a tap opens a reel the user scrolls freely; the centred card (or 「抽出这封」) is pulled.
 */
internal enum class LetterStackMode(val js: String) { DRAW("draw"), PILE("pile") }

/** States the page reports through onStateChanged (mirrors the page's state / STATE_CHOOSING). */
internal const val LETTER_STACK_STATE_IDLE = 0
internal const val LETTER_STACK_STATE_PULLED = 1
internal const val LETTER_STACK_STATE_FLAP_OPEN = 2
internal const val LETTER_STACK_STATE_READING = 3
internal const val LETTER_STACK_STATE_CHOOSING = 4

/** System back first closes the chooser reel / puts a pulled (or drawing) envelope back. */
internal fun letterStackBackResets(state: Int): Boolean =
    state == LETTER_STACK_STATE_PULLED || state == LETTER_STACK_STATE_FLAP_OPEN ||
        state == LETTER_STACK_STATE_CHOOSING || state == LETTER_STACK_STATE_READING

/** Longest body text sent to the page per letter; the card scrolls, and the full reader shows the rest. */
internal const val LETTER_STACK_BODY_MAX = 4000

/**
 * The letter card's text: media placeholders removed, one line per paragraph, blank lines dropped, capped at
 * [LETTER_STACK_BODY_MAX] characters ("…" marks a cut).
 */
internal fun letterStackBodyText(body: String): String {
    val text = searchableBody(body).lines().map { it.trim() }.filter { it.isNotEmpty() }.joinToString("\n")
    return if (text.length <= LETTER_STACK_BODY_MAX) text else text.take(LETTER_STACK_BODY_MAX).trimEnd() + "…"
}

/**
 * The blind draw's pick: a uniformly random pile index (0 = newest) over every note, or -1 for an empty pile.
 * The page asks for it through CangxiaBridge.drawLetterIndex(); the drawn note then reaches Kotlin by id
 * through openLetter / longPressLetter like any other pulled letter.
 */
internal fun letterStackBlindDrawIndex(count: Int, random: Random): Int =
    if (count <= 0) -1 else random.nextInt(count)

/**
 * 信封叠放 chooser: the reel position is a fractional pile index (0 = newest at the top). When it settles,
 * the centred card is the nearest whole index, clamped to the pile. Same rule as the page's centerIndex().
 */
internal fun letterStackChooserIndex(position: Float, count: Int): Int {
    if (count <= 0) return -1
    if (position.isNaN()) return 0
    return Math.round(position.coerceIn(0f, (count - 1).toFloat()))
}

/** The note the chooser pulls for a settled reel position: always the real record at that pile index. */
internal fun letterStackChooserNote(stack: List<Note>, position: Float): Note? =
    stack.getOrNull(letterStackChooserIndex(position, stack.size))

/** Page colours for the current interface palette: background / hint text follow the theme, the pile stays paper. */
internal fun letterStackThemeJson(
    background: String, paper: String, ink: String, muted: String, dark: Boolean,
    paperMinimal: Boolean = false,
    waxSeal: String? = null,
): String =
    "{\"background\":" + jsonString(normalizeEnvelopeHex(background)) +
        ",\"paper\":" + jsonString(normalizeEnvelopeHex(paper)) +
        ",\"ink\":" + jsonString(normalizeEnvelopeHex(ink)) +
        ",\"muted\":" + jsonString(normalizeEnvelopeHex(muted)) +
        ",\"dark\":" + dark +
        if (paperMinimal) ",\"paperMinimal\":true,\"waxSeal\":" + jsonString(normalizeEnvelopeHex(waxSeal ?: "#9C4A2E")) else "" +
        "}"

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
    /** 1.8.0: the opened letter card wears the letter's own paper: (background, text) as #RRGGBB, or null for the default paper. */
    paperColors: (Note) -> Pair<String, String>? = { null },
): String = envelopeStackNotes(notes).joinToString(separator = ",", prefix = "[", postfix = "]") { note ->
    buildString {
        append("{\"id\":").append(jsonString(note.id.toString()))
        append(",\"title\":").append(jsonString(note.title.trim()))
        append(",\"color\":").append(jsonString(normalizeEnvelopeHex(envelopeColorHex(note))))
        append(",\"date\":").append(jsonString(formatDate(note.createdAt)))
        val mood = com.zilo1002.cangxia.ui.editor.features.moodEmoji(note.mood)
        if (mood.isNotEmpty()) append(",\"mood\":").append(jsonString(mood))
        // 2.5.2.7: importance rides along only when set, so unset envelopes keep their exact look.
        val importance = note.importance.coerceIn(0, 5)
        if (importance > 0) append(",\"importance\":").append(importance)
        // 1.6.6: the pulled letter shows real fold creases ("none" | "bi" | "tri").
        append(",\"fold\":").append(jsonString(letterStackFold(note.fold)))
        // 1.7.3: the opened letter shows on a paper card inside the page (not full screen); tapping the card
        // opens the full reader with media. Plain text only, written with textContent.
        append(",\"body\":").append(jsonString(letterStackBodyText(note.body)))
        // 1.8.0: paper colour / uploaded picture of the letter, shown on the opened card. The picture itself is
        // fetched lazily through CangxiaBridge.getPhoto(id) when the card opens.
        val colors = paperColors(note)
        if (colors != null) {
            append(",\"paper\":").append(jsonString(normalizeEnvelopeHex(colors.first)))
            append(",\"ink\":").append(jsonString(normalizeEnvelopeHex(colors.second)))
        }
        // 2.3.1: a locked letter — any tap on the pulled card opens the reader, which asks for its pattern.
        if (note.lockHash.isNotEmpty()) append(",\"locked\":true")
        if (com.zilo1002.cangxia.ui.photo.hasPhotoBackground(note.backgroundKey, note.envelopeBackgroundPath)) {
            append(",\"photo\":true")
        }
        // 2.0.0: the 贴纸层 on the opened card (x = share of the width, y / w / h in dp of the editor page).
        val placed = com.zilo1002.cangxia.data.StickerLayer.parse(note.stickers)
        if (placed.isNotEmpty()) append(",\"stickers\":").append(letterStackStickersJson(placed))
        append('}')
    }
}

/** Fold sent to the page: only the values it knows, anything else is unfolded. */
internal fun letterStackFold(fold: String): String = if (fold == "bi" || fold == "tri") fold else "none"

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

/** 2.0.0: stickers for the page; picture values are only ever "category/NN" asset names or plain media file names. */
internal fun letterStackStickersJson(stickers: List<com.zilo1002.cangxia.data.PlacedSticker>): String =
    stickers.filter {
        when (it.kind) {
            com.zilo1002.cangxia.data.PlacedSticker.KIND_EMOJI -> it.value.isNotBlank()
            com.zilo1002.cangxia.data.PlacedSticker.KIND_DRAWN -> com.zilo1002.cangxia.data.StickerLayer.isPlainFileName(it.value)
            else -> Regex("[a-z]+/[0-9A-Za-z_-]+").matches(it.value)
        }
    }.joinToString(",", "[", "]") {
        "{\"k\":" + jsonString(it.kind) + ",\"v\":" + jsonString(it.value) +
            ",\"x\":" + it.x + ",\"y\":" + it.y + ",\"w\":" + it.w + ",\"h\":" + it.h +
            ",\"r\":" + it.rotation + ",\"f\":" + it.flip + "}"
    }
