package com.zilo1002.cangxia.ui.home

import android.content.Context
import android.graphics.Bitmap
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asAndroidBitmap
import com.zilo1002.cangxia.data.MediaFiles
import com.zilo1002.cangxia.data.Note
import com.zilo1002.cangxia.ui.photo.CARD_MAX_PX
import com.zilo1002.cangxia.ui.photo.PhotoBackdropCache
import com.zilo1002.cangxia.ui.photo.PhotoInk
import com.zilo1002.cangxia.ui.photo.PhotoLight
import com.zilo1002.cangxia.ui.photo.contrastRatio
import com.zilo1002.cangxia.ui.photo.hasPhotoBackground
import com.zilo1002.cangxia.ui.photo.relativeLuminance
import java.util.concurrent.ConcurrentHashMap
import kotlin.math.abs
import kotlin.math.roundToInt

/*
 * 1.6.6 瀑布流 card colour (Pinterest / 小红书 style colour-matched cards).
 *
 * A letter with an uploaded 背景图 gets a card body tinted with that picture's representative colour; letters
 * without one keep the normal paper colour. The picture itself is NOT shown on the card (the cover is only the first
 * picture inserted into the letter body, see WaterfallCover.kt).
 *
 * Algorithm (pure, unit-tested in WaterfallTintTest; mirrored in the PIL mock):
 *  1. The cached ≤640px card thumbnail is scaled to 48×48 and read as ARGB pixels (off the main thread).
 *  2. Pixels (alpha ≥ 128) are quantised to 3 bits per channel (512 buckets). Each bucket keeps a count and the sum
 *     of its real colours. Score = count × (1 + 0.8 × saturation of the bucket's mean colour), halved for near-white
 *     (all channels > 235) and near-black (all < 20) so a white sky or black border does not always win.
 *     The winner's MEAN colour (not the bucket corner) is the dominant colour.
 *  3. Muted for a card (HSL): saturation × 0.7, at most 0.42. Dark pictures (L < 0.40) give a deep card
 *     (L clamped to 0.14 … 0.24, S ≤ 0.30); everything else a soft light card (L clamped to 0.80 … 0.90).
 *  4. Text = ink or light, whichever has the higher WCAG contrast; preview text is the text colour at 88% and the
 *     date at 76% over the card, which still keeps ≥ 4.5:1 for every card colour step 3 can produce.
 */

/** Where a card's colour comes from: the letter's uploaded background picture. */
internal data class WaterfallTintSource(val path: String)

/** The uploaded 背景图 of a letter, or null (no picture → the card keeps the normal paper colour). */
internal fun waterfallTintSource(note: Note): WaterfallTintSource? =
    if (hasPhotoBackground(note.backgroundKey, note.envelopeBackgroundPath)) WaterfallTintSource(note.envelopeBackgroundPath) else null

private fun red(c: Int) = (c shr 16) and 0xFF
private fun green(c: Int) = (c shr 8) and 0xFF
private fun blue(c: Int) = c and 0xFF
internal fun rgb(r: Int, g: Int, b: Int): Int = (0xFF shl 24) or (r.coerceIn(0, 255) shl 16) or (g.coerceIn(0, 255) shl 8) or b.coerceIn(0, 255)

/** Most representative colour of ARGB [pixels] (see the file comment), or null when no pixel is opaque enough. */
internal fun dominantColor(pixels: IntArray): Int? {
    val count = IntArray(512)
    val sr = LongArray(512); val sg = LongArray(512); val sb = LongArray(512)
    for (p in pixels) {
        if ((p ushr 24) < 128) continue
        val r = red(p); val g = green(p); val b = blue(p)
        val k = ((r shr 5) shl 6) or ((g shr 5) shl 3) or (b shr 5)
        count[k]++; sr[k] += r.toLong(); sg[k] += g.toLong(); sb[k] += b.toLong()
    }
    var best = -1; var bestScore = -1.0
    var bestR = 0.0; var bestG = 0.0; var bestB = 0.0
    for (k in 0 until 512) {
        val n = count[k]
        if (n == 0) continue
        val r = sr[k].toDouble() / n; val g = sg[k].toDouble() / n; val b = sb[k].toDouble() / n
        val mx = maxOf(r, g, b); val mn = minOf(r, g, b)
        val sat = if (mx == 0.0) 0.0 else (mx - mn) / mx
        var score = n * (1 + 0.8 * sat)
        if (mn > 235 || mx < 20) score *= 0.5
        if (score > bestScore) { bestScore = score; best = k; bestR = r; bestG = g; bestB = b }
    }
    if (best < 0) return null
    return rgb(bestR.roundToInt(), bestG.roundToInt(), bestB.roundToInt())
}

/** HSL (h 0…360, s and l 0…1) of an RGB colour. */
internal fun toHsl(color: Int): FloatArray {
    val r = red(color) / 255f; val g = green(color) / 255f; val b = blue(color) / 255f
    val mx = maxOf(r, g, b); val mn = minOf(r, g, b)
    val l = (mx + mn) / 2
    val d = mx - mn
    if (d == 0f) return floatArrayOf(0f, 0f, l)
    val s = if (l > .5f) d / (2 - mx - mn) else d / (mx + mn)
    val h = when (mx) {
        r -> ((g - b) / d + (if (g < b) 6 else 0))
        g -> ((b - r) / d + 2)
        else -> ((r - g) / d + 4)
    } * 60f
    return floatArrayOf(h, s, l)
}

internal fun fromHsl(h: Float, s: Float, l: Float): Int {
    val c = (1 - abs(2 * l - 1)) * s
    val hp = (h % 360f + 360f) % 360f / 60f
    val x = c * (1 - abs(hp % 2 - 1))
    val (r1, g1, b1) = when {
        hp < 1 -> Triple(c, x, 0f)
        hp < 2 -> Triple(x, c, 0f)
        hp < 3 -> Triple(0f, c, x)
        hp < 4 -> Triple(0f, x, c)
        hp < 5 -> Triple(x, 0f, c)
        else -> Triple(c, 0f, x)
    }
    val m = l - c / 2
    return rgb(((r1 + m) * 255).roundToInt(), ((g1 + m) * 255).roundToInt(), ((b1 + m) * 255).roundToInt())
}

internal const val TINT_DARK_BELOW = 0.40f

/** A muted, darkened-or-lightened card colour from a dominant colour (never garish, always readable). */
internal fun cardTint(dominant: Int): Int {
    val (h, s0, l0) = toHsl(dominant).let { Triple(it[0], it[1], it[2]) }
    var s = minOf(s0 * 0.7f, 0.42f)
    val l: Float
    if (l0 < TINT_DARK_BELOW) {
        l = l0.coerceIn(0.14f, 0.24f); s = minOf(s, 0.30f)
    } else {
        l = l0.coerceIn(0.80f, 0.90f)
    }
    return fromHsl(h, s, l)
}

/** [fg] at [alpha] over the opaque [bg]. */
internal fun blendOver(fg: Int, alpha: Float, bg: Int): Int = rgb(
    (red(fg) * alpha + red(bg) * (1 - alpha)).roundToInt(),
    (green(fg) * alpha + green(bg) * (1 - alpha)).roundToInt(),
    (blue(fg) * alpha + blue(bg) * (1 - alpha)).roundToInt(),
)

internal fun luminanceOf(c: Int): Float = relativeLuminance(red(c), green(c), blue(c))
internal fun contrastOf(a: Int, b: Int): Float = contrastRatio(luminanceOf(a), luminanceOf(b))

internal const val TINT_BODY_ALPHA = 0.88f
internal const val TINT_MUTED_ALPHA = 0.76f

/** Opaque colours for one tinted card: background, title, preview, date; [lightText] when the text is light. */
internal data class WaterfallCardColors(val background: Int, val text: Int, val body: Int, val muted: Int, val lightText: Boolean)

internal fun waterfallCardColors(tint: Int): WaterfallCardColors {
    val ink = PhotoInk.toArgbInt(); val light = PhotoLight.toArgbInt()
    val useLight = contrastOf(light, tint) > contrastOf(ink, tint)
    val text = if (useLight) light else ink
    return WaterfallCardColors(tint, text, blendOver(text, TINT_BODY_ALPHA, tint), blendOver(text, TINT_MUTED_ALPHA, tint), useLight)
}

private fun Color.toArgbInt(): Int = rgb((red * 255).roundToInt(), (green * 255).roundToInt(), (blue * 255).roundToInt())

/** Card colour straight from thumbnail pixels: dominant → muted card tint (null for an empty / transparent picture). */
internal fun waterfallTintFromPixels(pixels: IntArray): Int? = dominantColor(pixels)?.let(::cardTint)

/**
 * Card colours per background picture, keyed by path and checked against the file's modification time, so
 * scrolling never recomputes and a replaced picture is picked up. In memory only (cheap to rebuild: one 48×48 pass).
 */
internal object WaterfallTintCache {
    private class Entry(val modified: Long, val tint: Int?)
    private val cache = ConcurrentHashMap<String, Entry>()
    private const val SAMPLE_PX = 48
    private const val MAX_ENTRIES = 512

    /** Last known colour for [path] (may be one frame stale if the file just changed; [load] corrects it). */
    fun peek(path: String): Int? = cache[path]?.tint

    /** Off the main thread (Dispatchers.IO): reads the cached thumbnail and computes the colour once per file version. */
    fun load(context: Context, path: String): Int? {
        if (path.isBlank()) return null
        val modified = runCatching { MediaFiles.file(context, path).lastModified() }.getOrDefault(0L)
        cache[path]?.let { if (it.modified == modified) return it.tint }
        val tint = runCatching {
            val backdrop = PhotoBackdropCache.load(context, path, CARD_MAX_PX) ?: return@runCatching null
            val source = backdrop.bitmap.asAndroidBitmap()
            val small = Bitmap.createScaledBitmap(source, SAMPLE_PX, SAMPLE_PX, true)
            val pixels = IntArray(SAMPLE_PX * SAMPLE_PX)
            small.getPixels(pixels, 0, SAMPLE_PX, 0, 0, SAMPLE_PX, SAMPLE_PX)
            if (small !== source) small.recycle()
            waterfallTintFromPixels(pixels)
        }.getOrNull()
        if (cache.size > MAX_ENTRIES) cache.clear()
        cache[path] = Entry(modified, tint)
        return tint
    }
}
