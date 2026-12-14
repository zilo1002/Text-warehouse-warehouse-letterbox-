package com.zilo1002.cangxia.data

import kotlin.math.abs

/*
 * 1.8.9 贴纸层: stickers that float over the letter (over text, pictures, videos and voice notes), kept in the
 * note's `stickers` column. They stay editable on every later edit: move, resize, rotate, stretch, flip, delete.
 *
 * A sticker is either an emoji dragged out of the 表情 panel ("emoji") or a picture from the 贴纸 panel ("art",
 * value = "category/NN", an asset under assets/stickers/).
 *
 * Coordinates are relative to the letter's body box: [x] is the centre as a fraction of the box width (so it
 * survives a different screen width), [y] the centre in dp from the top of the box, [w]/[h] the size in dp,
 * [rotation] in degrees. Unequal w/h (relative to the picture's own shape) is the 变形 stretch.
 *
 * Stored form: one sticker per line, fields joined by '|':
 *     kind|value|x|y|w|h|rotation|flip
 * Unreadable lines are skipped, so a damaged value never crashes and never loses the readable stickers.
 */
data class PlacedSticker(
    val id: String,
    val kind: String,
    val value: String,
    val x: Float,
    val y: Float,
    val w: Float,
    val h: Float,
    val rotation: Float = 0f,
    val flip: Boolean = false,
) {
    val isEmoji: Boolean get() = kind == KIND_EMOJI

    companion object {
        const val KIND_EMOJI = "emoji"
        const val KIND_ART = "art"
        /** 1.9.0 画一张贴纸: a drawing saved in the media folder; value = its file name. */
        const val KIND_DRAWN = "drawn"
        const val MIN_SIDE = 24f
        const val MAX_SIDE = 640f
        const val DEFAULT_SIDE = 96f
    }
}

object StickerLayer {
    fun parse(raw: String?): List<PlacedSticker> {
        if (raw.isNullOrBlank()) return emptyList()
        val result = ArrayList<PlacedSticker>()
        raw.split('\n').forEachIndexed { index, line ->
            val f = line.split('|')
            if (f.size < 8) return@forEachIndexed
            val kind = f[0].takeIf { it == PlacedSticker.KIND_EMOJI || it == PlacedSticker.KIND_ART || it == PlacedSticker.KIND_DRAWN } ?: return@forEachIndexed
            val value = f[1].takeIf { it.isNotBlank() } ?: return@forEachIndexed
            if (kind == PlacedSticker.KIND_DRAWN && !isPlainFileName(value)) return@forEachIndexed
            val x = f[2].toFloatOrNull()?.takeIf { it.isFinite() } ?: return@forEachIndexed
            val y = f[3].toFloatOrNull()?.takeIf { it.isFinite() } ?: return@forEachIndexed
            val w = f[4].toFloatOrNull()?.takeIf { it.isFinite() } ?: return@forEachIndexed
            val h = f[5].toFloatOrNull()?.takeIf { it.isFinite() } ?: return@forEachIndexed
            val rotation = f[6].toFloatOrNull()?.takeIf { it.isFinite() } ?: 0f
            result += PlacedSticker(
                id = "s$index",
                kind = kind,
                value = value,
                x = x.coerceIn(-0.5f, 1.5f),
                y = y,
                w = clampSide(w),
                h = clampSide(h),
                rotation = normalizeDegrees(rotation),
                flip = f[7] == "1",
            )
        }
        return result
    }

    fun encode(stickers: List<PlacedSticker>): String = stickers.joinToString("\n") { s ->
        listOf(
            s.kind,
            s.value.replace('|', ' ').replace('\n', ' '),
            fmt(s.x), fmt(s.y), fmt(clampSide(s.w)), fmt(clampSide(s.h)), fmt(normalizeDegrees(s.rotation)),
            if (s.flip) "1" else "0",
        ).joinToString("|")
    }

    /** Media file names of the drawn stickers in [raw] (they travel with backups and are deleted with the letter). */
    fun drawnFiles(raw: String?): List<String> =
        parse(raw).filter { it.kind == PlacedSticker.KIND_DRAWN }.map { it.value }.distinct()

    /** [raw] with each drawn sticker's file renamed by [rename] (restoring a backup gives files new names). */
    fun renameDrawn(raw: String?, rename: (String) -> String): String {
        val list = parse(raw)
        if (list.none { it.kind == PlacedSticker.KIND_DRAWN }) return raw.orEmpty()
        return encode(list.map { if (it.kind == PlacedSticker.KIND_DRAWN) it.copy(value = rename(it.value)) else it })
    }

    /** 2.0.8: like [renameDrawn], but a drawn sticker whose picture is missing ([rename] gives null) is left out. */
    fun renameDrawnOrDrop(raw: String?, rename: (String) -> String?): String {
        val list = parse(raw)
        if (list.none { it.kind == PlacedSticker.KIND_DRAWN }) return raw.orEmpty()
        return encode(list.mapNotNull { if (it.kind == PlacedSticker.KIND_DRAWN) rename(it.value)?.let { name -> it.copy(value = name) } else it })
    }

    fun isPlainFileName(name: String): Boolean =
        name.isNotBlank() && !name.contains('/') && !name.contains('\\') && !name.contains("..")

    fun clampSide(v: Float): Float = v.coerceIn(PlacedSticker.MIN_SIDE, PlacedSticker.MAX_SIDE)

    /** Degrees in (-180, 180]. */
    fun normalizeDegrees(d: Float): Float {
        var r = d % 360f
        if (r <= -180f) r += 360f
        if (r > 180f) r -= 360f
        return r
    }

    /** A new id not used by [existing]. */
    fun newId(existing: List<PlacedSticker>): String {
        var n = existing.size
        while (existing.any { it.id == "s$n" }) n++
        return "s$n"
    }

    private fun fmt(v: Float): String {
        val r = Math.round(v * 1000f) / 1000f
        return if (abs(r - r.toInt()) < 0.0005f) r.toInt().toString() else r.toString()
    }
}
