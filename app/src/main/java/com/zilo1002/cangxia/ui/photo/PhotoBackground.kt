package com.zilo1002.cangxia.ui.photo

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.content.SharedPreferences
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.util.LruCache
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.BiasAlignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.core.view.WindowCompat
import com.zilo1002.cangxia.data.MediaFiles
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlin.math.roundToInt

/*
 * 1.6.4: a letter's own uploaded background picture (背景图 → 自定义上传图片).
 *
 *  - Editor and reader: the picture covers the WHOLE screen (or the whole reader pane in 双栏阅读), fixed behind the
 *    scrolling text, with a light or dark scrim so the text stays readable.
 *  - Home cards (列表 / 网格 / 瀑布流 / 卡片 / 动态 …): the picture is only a cropped strip painted behind the card.
 *    It is drawn with [photoBackground], a draw-only modifier, so by construction it can never change a card's
 *    size: a card with a picture is exactly as tall as the same card without one.
 */

/** A decoded, downsampled background and the average luminance (0 = black … 1 = white) of the picture. */
class PhotoBackdrop(val bitmap: ImageBitmap, val luminance: Float)

/** Longest edge decoded for home cards; the full-screen backdrop uses [FULL_SCREEN_MAX_PX]. */
const val CARD_MAX_PX = 640
const val FULL_SCREEN_MAX_PX = 1600

/** Relative luminance of an sRGB colour given as 0–255 channels (WCAG weights on linearised values). */
fun relativeLuminance(r: Int, g: Int, b: Int): Float {
    fun lin(c: Int): Double { val s = c / 255.0; return if (s <= 0.03928) s / 12.92 else Math.pow((s + 0.055) / 1.055, 2.4) }
    return (0.2126 * lin(r) + 0.7152 * lin(g) + 0.0722 * lin(b)).toFloat()
}

/** Average relative luminance of ARGB pixels (alpha ignored). Empty input counts as mid-grey. */
fun averageLuminance(pixels: IntArray): Float {
    if (pixels.isEmpty()) return 0.5f
    var sum = 0.0
    for (p in pixels) sum += relativeLuminance((p shr 16) and 0xFF, (p shr 8) and 0xFF, p and 0xFF)
    return (sum / pixels.size).toFloat()
}

/** Light pictures get a white scrim and ink text; dark pictures a black scrim and light text. */
fun isDarkPicture(luminance: Float): Boolean = luminance < DARK_PICTURE_THRESHOLD
// Where ink and light text have equal contrast (≈0.2): darker pictures get a black scrim and light text.
internal const val DARK_PICTURE_THRESHOLD = 0.20f

/**
 * Luminance the text actually sits on: the picture blended with its scrim ([scrimAlpha] 0…1 of white for a light
 * picture, of black for a dark one). The scrim always pushes away from the middle, so contrast only improves.
 */
fun luminanceUnderScrim(luminance: Float, scrimAlpha: Float): Float {
    val a = scrimAlpha.coerceIn(0f, 1f)
    return if (isDarkPicture(luminance)) luminance * (1 - a) else luminance * (1 - a) + a
}

/** WCAG contrast ratio between two relative luminances. */
fun contrastRatio(l1: Float, l2: Float): Float {
    val hi = maxOf(l1, l2); val lo = minOf(l1, l2)
    return (hi + 0.05f) / (lo + 0.05f)
}

val PhotoInk = Color(0xFF1F1E1D)
val PhotoLight = Color(0xFFFFFCF5)
private val InkLuminance = relativeLuminance(0x1F, 0x1E, 0x1D)
private val LightLuminance = relativeLuminance(0xFF, 0xFC, 0xF5)

/** True when light text reads better than ink over a backdrop of [effectiveLuminance]. */
fun prefersLightText(effectiveLuminance: Float): Boolean =
    contrastRatio(LightLuminance, effectiveLuminance) > contrastRatio(InkLuminance, effectiveLuminance)

/** Colours to draw over a picture: text, secondary text, and the scrim laid over the picture. */
data class PhotoPalette(val text: Color, val muted: Color, val scrim: Color, val lightText: Boolean)

fun photoPalette(luminance: Float, scrimPercent: Int): PhotoPalette {
    val alpha = PhotoScrim.clamp(scrimPercent) / 100f
    val dark = isDarkPicture(luminance)
    val light = prefersLightText(luminanceUnderScrim(luminance, alpha))
    val text = if (light) PhotoLight else PhotoInk
    return PhotoPalette(
        text = text,
        muted = text.copy(alpha = .78f),
        scrim = (if (dark) Color.Black else Color.White).copy(alpha = alpha),
        lightText = light,
    )
}

/**
 * Source rectangle for a centre-crop of a [srcW]×[srcH] picture into a [dstW]×[dstH] box, shifted towards the
 * focus point ([focusX], [focusY] in 0…1, 0.5 = centre). Same result as ContentScale.Crop with a bias alignment.
 */
fun cropSourceRect(srcW: Int, srcH: Int, dstW: Float, dstH: Float, focusX: Float = .5f, focusY: Float = .5f): Pair<IntOffset, IntSize> {
    if (srcW <= 0 || srcH <= 0 || dstW <= 0f || dstH <= 0f) return IntOffset.Zero to IntSize(maxOf(srcW, 1), maxOf(srcH, 1))
    val scale = maxOf(dstW / srcW, dstH / srcH)
    val w = (dstW / scale).roundToInt().coerceIn(1, srcW)
    val h = (dstH / scale).roundToInt().coerceIn(1, srcH)
    val x = ((srcW - w) * focusX.coerceIn(0f, 1f)).roundToInt()
    val y = ((srcH - h) * focusY.coerceIn(0f, 1f)).roundToInt()
    return IntOffset(x, y) to IntSize(w, h)
}

/** Smallest power-of-two sample size that brings the longest edge to at most [maxPx]. */
fun sampleSizeFor(width: Int, height: Int, maxPx: Int): Int {
    var sample = 1
    while (maxOf(width, height) / sample > maxPx) sample *= 2
    return sample
}

/** Decoded backgrounds, keyed by file and size, shared by every screen (a long list decodes each picture once). */
object PhotoBackdropCache {
    private val cache = object : LruCache<String, PhotoBackdrop>(48 * 1024 * 1024) {
        override fun sizeOf(key: String, value: PhotoBackdrop): Int = value.bitmap.width * value.bitmap.height * 4
    }

    fun peek(path: String, maxPx: Int): PhotoBackdrop? = cache.get("$path@$maxPx")

    fun load(context: Context, path: String, maxPx: Int): PhotoBackdrop? {
        if (path.isBlank()) return null
        val key = "$path@$maxPx"
        cache.get(key)?.let { return it }
        val decoded = runCatching {
            val file = MediaFiles.file(context, path)
            if (!file.isFile) return@runCatching null
            val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            BitmapFactory.decodeFile(file.absolutePath, bounds)
            val options = BitmapFactory.Options().apply { inSampleSize = sampleSizeFor(bounds.outWidth, bounds.outHeight, maxPx) }
            val bitmap = BitmapFactory.decodeFile(file.absolutePath, options) ?: return@runCatching null
            PhotoBackdrop(bitmap.asImageBitmap(), averageLuminanceOf(bitmap))
        }.getOrNull() ?: return null
        cache.put(key, decoded)
        return decoded
    }

    private fun averageLuminanceOf(bitmap: Bitmap): Float {
        val small = Bitmap.createScaledBitmap(bitmap, 24, 24, true)
        val pixels = IntArray(24 * 24)
        small.getPixels(pixels, 0, 24, 0, 0, 24, 24)
        if (small !== bitmap) small.recycle()
        return averageLuminance(pixels)
    }
}

/** True when this letter shows an uploaded picture as its background. */
fun hasPhotoBackground(backgroundKey: String, path: String): Boolean = backgroundKey == "photo" && path.isNotBlank()

/** Loads (off the main thread, cached) the backdrop for [path]; null while loading or when there is none. */
@Composable
fun rememberPhotoBackdrop(path: String, maxPx: Int = CARD_MAX_PX): PhotoBackdrop? {
    val context = LocalContext.current
    val backdrop by produceState(initialValue = PhotoBackdropCache.peek(path, maxPx), path, maxPx) {
        value = if (path.isBlank()) null else withContext(Dispatchers.IO) { PhotoBackdropCache.load(context, path, maxPx) }
    }
    return backdrop
}

/**
 * Paints [backdrop] behind the content, cropped to the element's own bounds, then the [scrim]. Draw-only: it does
 * not take part in measuring, so the element is sized by its content exactly as without a picture.
 */
fun Modifier.photoBackground(backdrop: PhotoBackdrop?, scrim: Color, focusX: Float = .5f, focusY: Float = .5f): Modifier =
    if (backdrop == null) this else drawBehind {
        val (offset, size) = cropSourceRect(backdrop.bitmap.width, backdrop.bitmap.height, this.size.width, this.size.height, focusX, focusY)
        drawImage(
            image = backdrop.bitmap,
            srcOffset = offset,
            srcSize = size,
            dstSize = IntSize(this.size.width.roundToInt().coerceAtLeast(1), this.size.height.roundToInt().coerceAtLeast(1)),
        )
        drawRect(scrim)
    }

/** The full-screen (or full-pane) backdrop: picture cropped to the whole area, fixed, with the scrim on top. */
@Composable
fun FullPhotoBackdrop(backdrop: PhotoBackdrop?, scrim: Color, focusX: Float, focusY: Float, fallback: Color, modifier: Modifier = Modifier) {
    Box(modifier.fillMaxSize().background(fallback)) {
        if (backdrop != null) {
            Image(
                bitmap = backdrop.bitmap,
                contentDescription = null,
                contentScale = ContentScale.Crop,
                alignment = BiasAlignment(focusX.coerceIn(0f, 1f) * 2 - 1, focusY.coerceIn(0f, 1f) * 2 - 1),
                modifier = Modifier.fillMaxSize(),
            )
            Box(Modifier.fillMaxSize().background(scrim))
        }
    }
}

/**
 * While [enabled], the window draws edge to edge (the picture goes behind the status and navigation bars) with
 * bar icons matching the picture; the screen pads its own bars with the window insets. Restored on leave.
 */
@Composable
fun EdgeToEdgeWhile(enabled: Boolean, lightIcons: Boolean) {
    val view = LocalView.current
    if (view.isInEditMode) return
    DisposableEffect(enabled, lightIcons) {
        val activity = view.context.findActivity()
        val window = activity?.window
        if (!enabled || window == null) return@DisposableEffect onDispose { }
        val oldStatus = window.statusBarColor
        val oldNav = window.navigationBarColor
        val controller = WindowCompat.getInsetsController(window, view)
        val oldLightStatus = controller.isAppearanceLightStatusBars
        val oldLightNav = controller.isAppearanceLightNavigationBars
        WindowCompat.setDecorFitsSystemWindows(window, false)
        window.statusBarColor = android.graphics.Color.TRANSPARENT
        window.navigationBarColor = android.graphics.Color.TRANSPARENT
        controller.isAppearanceLightStatusBars = !lightIcons
        controller.isAppearanceLightNavigationBars = !lightIcons
        onDispose {
            WindowCompat.setDecorFitsSystemWindows(window, true)
            window.statusBarColor = oldStatus
            window.navigationBarColor = oldNav
            controller.isAppearanceLightStatusBars = oldLightStatus
            controller.isAppearanceLightNavigationBars = oldLightNav
        }
    }
}

private tailrec fun Context.findActivity(): Activity? = when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.findActivity()
    else -> null
}

/** 图片遮罩: how strongly the scrim covers an uploaded background (0–60 %, default 20 %). Kept on this device. */
object PhotoScrim {
    const val KEY = "photo_scrim_percent"
    const val DEFAULT = 20
    const val MAX = 60
    private const val PREFS = "cangxia_preferences"

    fun clamp(percent: Int): Int = percent.coerceIn(0, MAX)

    private var loaded = false
    var percent by mutableIntStateOf(DEFAULT)
        private set

    fun read(prefs: SharedPreferences): Int = clamp(prefs.getInt(KEY, DEFAULT))

    fun write(prefs: SharedPreferences, value: Int) {
        val clamped = clamp(value)
        prefs.edit().putInt(KEY, clamped).apply()
        percent = clamped
        loaded = true
    }

    fun ensureLoaded(context: Context) {
        if (loaded) return
        percent = read(context.getSharedPreferences(PREFS, Context.MODE_PRIVATE))
        loaded = true
    }

    fun set(context: Context, value: Int) = write(context.getSharedPreferences(PREFS, Context.MODE_PRIVATE), value)
}

/** The current scrim percentage, loaded from preferences on first use; recomposes when the slider moves. */
@Composable
fun rememberPhotoScrimPercent(): Int {
    val context = LocalContext.current
    remember(context) { PhotoScrim.ensureLoaded(context.applicationContext) }
    return PhotoScrim.percent
}

/** Backdrop + palette for one letter's card, or null when the letter has no uploaded picture (or it is loading). */
class CardPhoto(val backdrop: PhotoBackdrop, val palette: PhotoPalette, val focusX: Float, val focusY: Float)

@Composable
fun rememberCardPhoto(backgroundKey: String, path: String, focusX: Float, focusY: Float, maxPx: Int = CARD_MAX_PX): CardPhoto? {
    if (!hasPhotoBackground(backgroundKey, path)) return null
    val backdrop = rememberPhotoBackdrop(path, maxPx) ?: return null
    val scrim = rememberPhotoScrimPercent()
    // Cards are small and busy: never less than a 25 % scrim behind their text.
    val palette = remember(backdrop, scrim) { photoPalette(backdrop.luminance, maxOf(scrim, CARD_MIN_SCRIM)) }
    return CardPhoto(backdrop, palette, focusX, focusY)
}

internal const val CARD_MIN_SCRIM = 25

fun Modifier.cardPhoto(photo: CardPhoto?): Modifier =
    if (photo == null) this else photoBackground(photo.backdrop, photo.palette.scrim, photo.focusX, photo.focusY)
