package com.zilo1002.cangxia.ui.home

import android.content.SharedPreferences
import com.zilo1002.cangxia.data.Note
import com.zilo1002.cangxia.ui.editor.features.MoodOptions
import com.zilo1002.cangxia.util.DateStyle
import com.zilo1002.cangxia.util.formatterFor
import java.text.Collator
import java.time.Instant
import java.time.ZoneId
import java.util.Locale

/*
 * 1.6.3 home layouts: 网格 (grid), 表格 (table) and 动态 (feed), next to the list.
 * Everything here is pure (no Compose) so it is unit-tested: table sorting, the 字数 count, the
 * 「（已编辑）」 rule, the feed date label, the 署名 fallback and the remembered layout.
 */

/** The list-type layouts (1.6.4: + 瀑布流, 卡片). Only these are remembered across launches; the pile/draw/media views are not. */
internal val PersistedLayoutModes: List<String> = listOf(
    HomeViewMode.LIST, HomeViewMode.GRID, HomeViewMode.TABLE, HomeViewMode.FEED, HomeViewMode.WATERFALL, HomeViewMode.CARDS,
)

/** The last list-type layout the user chose, kept in "cangxia_preferences" under its own new key. */
/** Persisted 4/9-cell image layout for Moments; defaults to the familiar 3×3 grid. */
class MomentsGridPreference(private val prefs: SharedPreferences) {
    fun get(): Int = normalizeMomentsGridSlots(prefs.getInt(KEY, DEFAULT_SLOTS))
    fun set(slots: Int) { prefs.edit().putInt(KEY, normalizeMomentsGridSlots(slots)).apply() }

    companion object {
        const val KEY = "moments_grid_slots"
        const val DEFAULT_SLOTS = 9
    }
}

/** Video cover transform measured relative to the cover frame, so it survives size/density changes. */
data class MomentsCoverVideoTransform(
    val scale: Float = 1f,
    val offsetXFraction: Float = 0f,
    val offsetYFraction: Float = 0f,
) {
    fun normalized(): MomentsCoverVideoTransform {
        val safeScale = if (scale.isFinite()) scale.coerceIn(1f, 5f) else 1f
        val range = (safeScale - 1f) / 2f
        return copy(
            scale = safeScale,
            offsetXFraction = if (offsetXFraction.isFinite()) offsetXFraction.coerceIn(-range, range) else 0f,
            offsetYFraction = if (offsetYFraction.isFinite()) offsetYFraction.coerceIn(-range, range) else 0f,
        )
    }
}

/** Per-video zoom/position preference; each selected app-owned cover retains its own framing. */
class MomentsCoverVideoTransformPreference(private val prefs: SharedPreferences) {
    fun get(path: String?): MomentsCoverVideoTransform {
        if (path.isNullOrBlank()) return MomentsCoverVideoTransform()
        val prefix = KEY_PREFIX + path
        return MomentsCoverVideoTransform(
            scale = prefs.getFloat("$prefix.scale", 1f),
            offsetXFraction = prefs.getFloat("$prefix.x", 0f),
            offsetYFraction = prefs.getFloat("$prefix.y", 0f),
        ).normalized()
    }

    fun set(path: String, transform: MomentsCoverVideoTransform) {
        require(path.isNotBlank())
        val value = transform.normalized()
        val prefix = KEY_PREFIX + path
        prefs.edit().putFloat("$prefix.scale", value.scale)
            .putFloat("$prefix.x", value.offsetXFraction)
            .putFloat("$prefix.y", value.offsetYFraction).apply()
    }

    fun clear(path: String?) {
        if (path.isNullOrBlank()) return
        val prefix = KEY_PREFIX + path
        prefs.edit().remove("$prefix.scale").remove("$prefix.x").remove("$prefix.y").apply()
    }

    companion object { const val KEY_PREFIX = "moments_cover_video_transform_" }
}

/** Persistent autoplay preference for the 朋友圈封面; defaults off and never controls sound. */
class MomentsDynamicBackgroundPreference(private val prefs: SharedPreferences) {
    fun get(): Boolean = prefs.getBoolean(KEY, DEFAULT_ENABLED)
    fun set(enabled: Boolean) { prefs.edit().putBoolean(KEY, enabled).apply() }

    companion object {
        const val KEY = "moments_dynamic_background_enabled"
        const val DEFAULT_ENABLED = false
    }
}

internal data class MomentsGridPlan(val columns: Int, val visibleCount: Int, val overflowCount: Int)

/** Pure layout calculation shared by the 4-cell/9-cell Moments grid and regression tests. */
internal fun momentsGridPlan(totalItems: Int, requestedSlots: Int): MomentsGridPlan {
    val slots = normalizeMomentsGridSlots(requestedSlots)
    return MomentsGridPlan(
        columns = if (slots == 4) 2 else 3,
        visibleCount = totalItems.coerceAtLeast(0).coerceAtMost(slots),
        overflowCount = (totalItems - slots).coerceAtLeast(0),
    )
}

/** 2.6.6.8: tile side (dp) so [columns] tiles plus gaps fit [availableDp]; capped at [maxTileDp]. */
internal fun momentsTileSizeDp(availableDp: Float, columns: Int, gapDp: Float, maxTileDp: Float): Float {
    val cols = columns.coerceAtLeast(1)
    val fit = (availableDp - gapDp * (cols - 1)) / cols - 0.5f // rounding slack so FlowRow never wraps
    return fit.coerceIn(1f, maxTileDp)
}

internal fun normalizeMomentsGridSlots(slots: Int): Int = if (slots == 4) 4 else 9

/** Images, GIFs and drawings participate in the selectable 4/9 image grid; videos retain their player path. */
internal fun isMomentsImageKind(kind: String): Boolean = kind in setOf("photo", "gif", "drawing")

internal fun momentsImageGridPlan(mediaKinds: List<String>, requestedSlots: Int): MomentsGridPlan =
    momentsGridPlan(mediaKinds.count(::isMomentsImageKind), requestedSlots)

/** Index into the image-only viewer for a tapped tile; videos keep their existing external player path. */
internal fun momentsImageIndex(mediaKinds: List<String>, tappedIndex: Int): Int? {
    if (tappedIndex !in mediaKinds.indices || !isMomentsImageKind(mediaKinds[tappedIndex])) return null
    return mediaKinds.take(tappedIndex).count(::isMomentsImageKind)
}

/** The security label is deliberately green regardless of the red remove-action/theme accent. */
@Suppress("UNUSED_PARAMETER")
internal fun appLockSettingsTitleColor(palette: com.zilo1002.cangxia.ui.theme.CangxiaPaletteOption) = androidx.compose.ui.graphics.Color(0xFF4A6833)

class HomeLayoutPreference(private val prefs: SharedPreferences) {
    fun get(): String {
        val saved = prefs.getString(KEY, null) ?: return HomeViewMode.LIST
        return if (saved in PersistedLayoutModes) saved else HomeViewMode.LIST
    }

    /** Remembers [mode] only when it is a list-type layout; returns whether it was stored. */
    fun remember(mode: String): Boolean {
        if (mode !in PersistedLayoutModes) return false
        prefs.edit().putString(KEY, mode).apply()
        return true
    }

    companion object { const val KEY = "home_layout_mode" }
}

/** 「署名」: the optional display name shown in the feed. Local only, never leaves the device. */
class SignaturePreference(private val prefs: SharedPreferences) {
    fun get(): String = prefs.getString(KEY, "") ?: ""
    fun set(value: String) { prefs.edit().putString(KEY, value.take(MAX_LENGTH)).apply() }

    companion object {
        const val KEY = "author_signature"
        const val MAX_LENGTH = 24
    }
}

/** App-local, optional profile avatar copied into MediaFiles; null means initials from SignaturePreference. */
class ProfileAvatarPreference(private val prefs: SharedPreferences) {
    fun get(): String? = prefs.getString(KEY, null)?.takeIf { it.isNotBlank() }
    fun set(fileName: String?) { prefs.edit().putString(KEY, fileName?.takeIf { it.isNotBlank() }).apply() }
    companion object { const val KEY = "profile_avatar_media" }
}

/** App-local profile cover; media bytes live in MediaFiles so picker URI grants never expire. */
class MomentsCoverPreference(private val prefs: SharedPreferences) {
    fun path(): String? = prefs.getString(PATH_KEY, null)?.takeIf { it.isNotBlank() }
    fun kind(): String = prefs.getString(KIND_KEY, "photo")?.takeIf { it == "photo" || it == "video" } ?: "photo"
    fun framePath(): String? = prefs.getString(FRAME_KEY, null)?.takeIf { it.isNotBlank() }
    fun set(path: String, kind: String, framePath: String? = null) {
        require(path.isNotBlank())
        require(kind == "photo" || kind == "video")
        prefs.edit().putString(PATH_KEY, path).putString(KIND_KEY, kind)
            .putString(FRAME_KEY, framePath?.takeIf { kind == "video" && it.isNotBlank() }).apply()
    }
    fun clear() { prefs.edit().remove(PATH_KEY).remove(KIND_KEY).remove(FRAME_KEY).apply() }
    companion object {
        const val PATH_KEY = "moments_profile_cover_path"
        const val KIND_KEY = "moments_profile_cover_kind"
        const val FRAME_KEY = "moments_profile_cover_frame_path"
    }
}

/** The name the feed shows: the 署名 if set, otherwise the localised default (「我」 / "Me"). */
internal fun displayAuthor(signature: String, fallback: String): String = signature.trim().ifEmpty { fallback.trim() }

/** First character of the name for the round avatar (a whole code point, so emoji and rare CJK stay intact). */
internal fun avatarInitial(name: String): String {
    val trimmed = name.trim()
    if (trimmed.isEmpty()) return ""
    val first = String(Character.toChars(trimmed.codePointAt(0)))
    return first.uppercase(Locale.ROOT).takeIf { it.length == first.length } ?: first
}

/** An edit at least this long after creation counts as 「已编辑」; autosave right after writing does not. */
internal const val EDITED_THRESHOLD_MS: Long = 2 * 60 * 1000L

/** True when the letter was changed meaningfully after it was written (updatedAt clearly after createdAt). */
internal fun isMeaningfullyEdited(note: Note, thresholdMs: Long = EDITED_THRESHOLD_MS): Boolean =
    note.updatedAt - note.createdAt >= thresholdMs

/**
 * Feed date: "8月23日" / "Aug 23" within the current year, the full date otherwise. Locale-aware.
 */
internal fun feedDateLabel(millis: Long, nowMillis: Long, locale: Locale = Locale.getDefault(), zone: ZoneId = ZoneId.systemDefault()): String {
    val date = Instant.ofEpochMilli(millis).atZone(zone).toLocalDate()
    val today = Instant.ofEpochMilli(nowMillis).atZone(zone).toLocalDate()
    val style = if (date.year == today.year) DateStyle.MONTH_DAY else DateStyle.DATE
    return date.format(formatterFor(style, locale))
}

private fun isCjk(codePoint: Int): Boolean {
    val block = Character.UnicodeScript.of(codePoint)
    return block == Character.UnicodeScript.HAN || block == Character.UnicodeScript.HIRAGANA ||
        block == Character.UnicodeScript.KATAKANA || block == Character.UnicodeScript.HANGUL
}

/**
 * 字数 of plain text: every Chinese / Japanese / Korean character counts as one, every run of other letters or
 * digits (an English word, a number) counts as one. Punctuation, spaces and emoji do not count.
 */
internal fun letterLength(text: String): Int {
    var count = 0
    var inWord = false
    var i = 0
    while (i < text.length) {
        val cp = text.codePointAt(i)
        when {
            isCjk(cp) -> { count++; inWord = false }
            Character.isLetterOrDigit(cp) -> { if (!inWord) count++; inWord = true }
            cp == '\''.code || cp == '’'.code -> Unit // "don't" stays one word
            else -> inWord = false
        }
        i += Character.charCount(cp)
    }
    return count
}

/** 字数 of a letter — 2.2.7: one rule everywhere, see [com.zilo1002.cangxia.data.WordCount]. */
internal fun noteLength(note: Note): Int = com.zilo1002.cangxia.data.WordCount.of(note)

/** 2.2.7: a card's 字数, recounted only when the body changes. */
@androidx.compose.runtime.Composable
internal fun rememberWordCount(note: Note): Int = androidx.compose.runtime.remember(note.body) { noteLength(note) }

/** Body preview that keeps the letter's line breaks (poems read line by line) but drops blank runs. */
internal fun previewBody(body: String, maxChars: Int = 400): String =
    searchableBody(body)
        .lines().map { it.trimEnd() }.filter { it.isNotBlank() }
        .joinToString("\n").take(maxChars)

/** The table's sortable columns. */
enum class LetterTableColumn { TITLE, DATE, MOOD, LENGTH }

/** Position of a mood in the picker (happy first); no mood sorts after every mood. */
internal fun moodRank(key: String): Int = MoodOptions.indexOfFirst { it.key == key }.let { if (it < 0) Int.MAX_VALUE else it }

/**
 * Sorts table rows by [column]. Ties fall back to newest first, then id, so the order is stable.
 * Untitled letters sort after titled ones in both directions; no-mood letters likewise.
 */
internal fun sortLetterRows(
    notes: List<Note>,
    column: LetterTableColumn,
    ascending: Boolean,
    locale: Locale = Locale.getDefault(),
    lengthOf: (Note) -> Int = ::noteLength,
): List<Note> {
    val tieBreak = compareByDescending<Note> { it.createdAt }.thenBy { it.id }
    return when (column) {
        LetterTableColumn.DATE -> notes.sortedWith(
            (if (ascending) compareBy<Note> { it.createdAt } else compareByDescending { it.createdAt }).thenBy { it.id },
        )
        LetterTableColumn.TITLE -> {
            val collator = Collator.getInstance(locale).apply { strength = Collator.SECONDARY }
            val (titled, untitled) = notes.partition { it.title.isNotBlank() }
            val byTitle = Comparator<Note> { a, b -> collator.compare(a.title.trim(), b.title.trim()) }
            titled.sortedWith((if (ascending) byTitle else byTitle.reversed()).then(tieBreak)) + untitled.sortedWith(tieBreak)
        }
        LetterTableColumn.MOOD -> {
            val (withMood, without) = notes.partition { moodRank(it.mood) != Int.MAX_VALUE }
            val byMood = compareBy<Note> { moodRank(it.mood) }
            withMood.sortedWith((if (ascending) byMood else byMood.reversed()).then(tieBreak)) + without.sortedWith(tieBreak)
        }
        LetterTableColumn.LENGTH -> {
            val lengths = notes.associate { it.id to lengthOf(it) }
            val byLength = compareBy<Note> { lengths.getValue(it.id) }
            notes.sortedWith((if (ascending) byLength else byLength.reversed()).then(tieBreak))
        }
    }
}

/** Header tap: the same column flips direction; a new column starts descending for date/length, ascending otherwise. */
internal fun nextTableSort(current: LetterTableColumn?, currentAscending: Boolean, tapped: LetterTableColumn): Pair<LetterTableColumn, Boolean> =
    if (current == tapped) tapped to !currentAscending
    else tapped to (tapped == LetterTableColumn.TITLE || tapped == LetterTableColumn.MOOD)
