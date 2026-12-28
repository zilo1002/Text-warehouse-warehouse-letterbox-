package com.zilo1002.cangxia.ui.editor.features

import android.content.Context
import android.graphics.BitmapFactory
import android.util.LruCache
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectDragGesturesAfterLongPress
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.wrapContentSize
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Flip
import androidx.compose.material.icons.filled.OpenInFull
import androidx.compose.material.icons.filled.Transform
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.LayoutCoordinates
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.PlatformTextStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import com.zilo1002.cangxia.R
import com.zilo1002.cangxia.data.PlacedSticker
import com.zilo1002.cangxia.data.StickerLayer
import com.zilo1002.cangxia.util.tr
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlin.math.abs
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.max
import kotlin.math.roundToInt
import kotlin.math.sin

/**
 * 1.8.9 贴纸: the picture stickers shipped in assets/stickers/<category>/NN.webp, grouped by category.
 * None of them repeat an emoji: they are illustrations, so the 贴纸 and 表情 panels never overlap.
 */
object StickerArt {
    val categories: List<Pair<String, Int>> get() = StickerCategories

    @Volatile private var listing: Map<String, List<String>>? = null
    private val cache = LruCache<String, ImageBitmap>(80)

    /** Sticker values ("category/NN") per category, read from the assets once. */
    suspend fun list(context: Context): Map<String, List<String>> = listing ?: withContext(Dispatchers.IO) {
        listing ?: categories.associate { (cat, _) ->
            cat to (runCatching { context.assets.list("stickers/$cat") }.getOrNull().orEmpty())
                .filter { it.endsWith(".webp") }.sorted().map { "$cat/${it.removeSuffix(".webp")}" }
        }.also { listing = it }
    }

    fun cached(kind: String, value: String): ImageBitmap? = cache.get("$kind:$value")

    suspend fun load(context: Context, value: String): ImageBitmap? = load(context, PlacedSticker.KIND_ART, value)

    /** A picture sticker: a shipped one ("art") or a drawn one in the media folder ("drawn"). */
    suspend fun load(context: Context, kind: String, value: String): ImageBitmap? {
        val key = "$kind:$value"
        cache.get(key)?.let { return it }
        return withContext(Dispatchers.IO) {
            if (value.contains("..")) return@withContext null
            runCatching {
                if (kind == PlacedSticker.KIND_DRAWN) {
                    if (!StickerLayer.isPlainFileName(value)) null
                    else com.zilo1002.cangxia.data.MediaFiles.file(context, value).takeIf { it.isFile }?.let { f ->
                        val opts = BitmapFactory.Options().apply { inJustDecodeBounds = true }
                        BitmapFactory.decodeFile(f.path, opts)
                        var sample = 1
                        while (maxOf(opts.outWidth, opts.outHeight) / sample > 1024) sample *= 2
                        BitmapFactory.decodeFile(f.path, BitmapFactory.Options().apply { inSampleSize = sample })
                    }
                } else context.assets.open("stickers/$value.webp").use { BitmapFactory.decodeStream(it) }
            }.getOrNull()?.asImageBitmap()?.also { cache.put(key, it) }
        }
    }
}

@Composable
fun rememberStickerBitmap(kind: String, value: String): ImageBitmap? {
    val context = LocalContext.current
    val bitmap by produceState(StickerArt.cached(kind, value), kind, value) {
        if (this.value == null) this.value = StickerArt.load(context, kind, value)
    }
    return bitmap
}

/** The sticker itself, filling its box (stretched when the box is stretched, mirrored when flipped). */
@Composable
fun StickerContent(kind: String, value: String, flip: Boolean, modifier: Modifier = Modifier) {
    val screenDensity = LocalDensity.current
    BoxWithConstraints(modifier, contentAlignment = Alignment.Center) {
        val wPx = constraints.maxWidth.toFloat().coerceAtLeast(1f)
        val hPx = constraints.maxHeight.toFloat().coerceAtLeast(1f)
        if (kind == PlacedSticker.KIND_EMOJI) {
            val fontSize = with(screenDensity) { (hPx * .78f).toSp() }
            Text(
                text = value,
                textAlign = TextAlign.Center,
                style = TextStyle(fontSize = fontSize, lineHeight = fontSize, platformStyle = PlatformTextStyle(includeFontPadding = false)),
                softWrap = false,
                modifier = Modifier
                    .wrapContentSize(unbounded = true)
                    .graphicsLayer { scaleX = (wPx / hPx) * (if (flip) -1f else 1f) },
            )
        } else {
            val bitmap = rememberStickerBitmap(kind, value)
            if (bitmap != null) Image(
                bitmap = bitmap,
                contentDescription = null,
                contentScale = ContentScale.FillBounds,
                modifier = Modifier.fillMaxSize().graphicsLayer { scaleX = if (flip) -1f else 1f },
            )
        }
    }
}

/** Where the selected sticker and its handles are, so a touch anywhere else can deselect it. */
class StickerHitArea {
    var coordinates: LayoutCoordinates? = null
    var localBounds: Rect? = null

    fun windowBounds(): Rect? {
        val c = coordinates?.takeIf { it.isAttached } ?: return null
        val b = localBounds ?: return null
        val tl = c.localToWindow(b.topLeft)
        val br = c.localToWindow(b.bottomRight)
        return Rect(minOf(tl.x, br.x), minOf(tl.y, br.y), maxOf(tl.x, br.x), maxOf(tl.y, br.y))
    }
}

private fun rotate(v: Offset, degrees: Float): Offset {
    val r = Math.toRadians(degrees.toDouble())
    val c = cos(r).toFloat()
    val s = sin(r).toFloat()
    return Offset(v.x * c - v.y * s, v.x * s + v.y * c)
}

/**
 * The 贴纸层 over the letter's body box (use with Modifier.matchParentSize()). Read-only unless [editable]:
 * then a tap selects a sticker; the selected one moves with one finger, pinches / turns with two, and shows
 * handles: × delete, flip, rotate + resize, and 变形 (stretch freely). The box itself takes no touches, so the
 * text and media underneath stay usable.
 */
@Composable
fun StickerLayerView(
    stickers: List<PlacedSticker>,
    modifier: Modifier = Modifier,
    editable: Boolean = false,
    selectedId: String? = null,
    onSelect: (String) -> Unit = {},
    onChange: (PlacedSticker) -> Unit = {},
    onDelete: (String) -> Unit = {},
    /** Double-tap a sticker to draw on it （表情/贴纸双击画画）; the caller opens the doodle pad. */
    onDoubleTapSticker: (PlacedSticker) -> Unit = {},
    hitArea: StickerHitArea? = null,
) {
    if (stickers.isEmpty()) return
    val screenDensity = LocalDensity.current
    BoxWithConstraints(modifier.onGloballyPositioned { hitArea?.coordinates = it }) {
        val widthPx = constraints.maxWidth.toFloat().coerceAtLeast(1f)
        // The selected sticker is drawn last, on top.
        val ordered = if (selectedId == null) stickers else stickers.filter { it.id != selectedId } + stickers.filter { it.id == selectedId }
        if (selectedId == null || stickers.none { it.id == selectedId }) hitArea?.localBounds = null
        for (sticker in ordered) key(sticker.id) {
            val current by rememberUpdatedState(sticker)
            val change by rememberUpdatedState(onChange)
            val select by rememberUpdatedState(onSelect)
            val delete by rememberUpdatedState(onDelete)
            val doubleTap by rememberUpdatedState(onDoubleTapSticker)
            val selected = editable && sticker.id == selectedId
            val wPx = with(screenDensity) { sticker.w.dp.toPx() }
            val hPx = with(screenDensity) { sticker.h.dp.toPx() }
            val cx = sticker.x * widthPx
            val cy = with(screenDensity) { sticker.y.dp.toPx() }
            Box(
                Modifier
                    .offset { IntOffset((cx - wPx / 2).roundToInt(), (cy - hPx / 2).roundToInt()) }
                    .size(sticker.w.dp, sticker.h.dp)
                    .then(
                        if (!editable) Modifier
                        else Modifier
                            .pointerInput(sticker.id) {
                                detectTapGestures(
                                    onTap = { select(current.id) },
                                    onDoubleTap = { select(current.id); doubleTap(current) },
                                )
                            }
                            // 2.5.7.5: long-press and drag to place it anywhere, no need to select first.
                            .pointerInput(sticker.id, widthPx) {
                                detectDragGesturesAfterLongPress(
                                    onDragStart = { select(current.id) },
                                ) { input, drag ->
                                    input.consume()
                                    val s = current
                                    change(
                                        s.copy(
                                            x = s.x + drag.x / widthPx,
                                            y = s.y + drag.y / screenDensity.density,
                                        ),
                                    )
                                }
                            }
                            .then(
                                if (!selected) Modifier
                                else Modifier.pointerInput(sticker.id, widthPx) {
                                    detectTransformGestures { _, pan, zoom, turn ->
                                        val s = current
                                        val k = zoom.coerceIn(.5f, 2f)
                                        val w = StickerLayer.clampSide(s.w * k)
                                        val h = StickerLayer.clampSide(s.h * k)
                                        change(
                                            s.copy(
                                                x = s.x + pan.x / widthPx,
                                                y = s.y + pan.y / screenDensity.density,
                                                w = w, h = h,
                                                rotation = StickerLayer.normalizeDegrees(s.rotation + turn),
                                            ),
                                        )
                                    }
                                },
                            ),
                    )
                    .graphicsLayer { rotationZ = sticker.rotation },
            ) {
                StickerContent(sticker.kind, sticker.value, sticker.flip, Modifier.fillMaxSize())
                // Doodle overlay （双击画的）: transparent PNG over the sticker, mirrored with it.
                sticker.doodle?.let { doodle ->
                    val doodleBitmap = rememberStickerBitmap(PlacedSticker.KIND_DRAWN, doodle)
                    if (doodleBitmap != null) Image(
                        bitmap = doodleBitmap,
                        contentDescription = null,
                        contentScale = ContentScale.FillBounds,
                        modifier = Modifier.fillMaxSize().graphicsLayer { scaleX = if (sticker.flip) -1f else 1f },
                    )
                }
                if (selected) Box(
                    Modifier
                        .fillMaxSize()
                        .border(1.5.dp, Color.White.copy(alpha = .95f))
                        .border(0.5.dp, Color(0x99000000)),
                )
            }
            if (selected) {
                val center = Offset(cx, cy)
                val handlePx = with(screenDensity) { 28.dp.toPx() }
                fun corner(sx: Float, sy: Float) = center + rotate(Offset(sx * wPx / 2, sy * hPx / 2), sticker.rotation)
                val corners = listOf(corner(-1f, -1f), corner(1f, -1f), corner(1f, 1f), corner(-1f, 1f))
                hitArea?.localBounds = Rect(
                    corners.minOf { it.x } - handlePx, corners.minOf { it.y } - handlePx,
                    corners.maxOf { it.x } + handlePx, corners.maxOf { it.y } + handlePx,
                )
                // × delete
                StickerHandle(corners[0], Icons.Default.Close, tr(R.string.sticker_delete), Color(0xFFE53935),
                    Modifier.pointerInput(sticker.id) { detectTapGestures { delete(current.id) } })
                // flip
                StickerHandle(corners[1], Icons.Default.Flip, tr(R.string.sticker_flip), Color(0xFF424242),
                    Modifier.pointerInput(sticker.id) { detectTapGestures { change(current.copy(flip = !current.flip)) } })
                // rotate + resize (keeps the shape)
                StickerHandle(corners[2], Icons.Default.OpenInFull, tr(R.string.sticker_rotate), Color(0xFF424242),
                    Modifier.pointerInput(sticker.id, widthPx) {
                        var pointer = Offset.Zero
                        var startVector = Offset.Zero
                        var start = current
                        detectDragGestures(
                            onDragStart = {
                                start = current
                                val c = Offset(start.x * widthPx, start.y * screenDensity.density)
                                pointer = c + rotate(Offset(start.w * screenDensity.density / 2, start.h * screenDensity.density / 2), start.rotation)
                                startVector = pointer - c
                            },
                        ) { input, drag ->
                            input.consume()
                            pointer += drag
                            val c = Offset(start.x * widthPx, start.y * screenDensity.density)
                            val v = pointer - c
                            val base = hypot(startVector.x, startVector.y).coerceAtLeast(1f)
                            var k = hypot(v.x, v.y) / base
                            val smallest = minOf(start.w, start.h)
                            val largest = max(start.w, start.h)
                            val lo = PlacedSticker.MIN_SIDE / smallest
                            val hi = PlacedSticker.MAX_SIDE / largest
                            k = if (lo <= hi) k.coerceIn(lo, hi) else 1f
                            val turn = Math.toDegrees((atan2(v.y, v.x) - atan2(startVector.y, startVector.x)).toDouble()).toFloat()
                            change(
                                current.copy(
                                    w = StickerLayer.clampSide(start.w * k),
                                    h = StickerLayer.clampSide(start.h * k),
                                    rotation = StickerLayer.normalizeDegrees(start.rotation + turn),
                                ),
                            )
                        }
                    })
                // 变形: stretch width and height on their own
                StickerHandle(corners[3], Icons.Default.Transform, tr(R.string.sticker_stretch), Color(0xFF424242),
                    Modifier.pointerInput(sticker.id, widthPx) {
                        var pointer = Offset.Zero
                        detectDragGestures(
                            onDragStart = {
                                val s = current
                                val c = Offset(s.x * widthPx, s.y * screenDensity.density)
                                pointer = c + rotate(Offset(-s.w * screenDensity.density / 2, s.h * screenDensity.density / 2), s.rotation)
                            },
                        ) { input, drag ->
                            input.consume()
                            pointer += drag
                            val s = current
                            val c = Offset(s.x * widthPx, s.y * screenDensity.density)
                            val local = rotate(pointer - c, -s.rotation)
                            change(
                                s.copy(
                                    w = StickerLayer.clampSide(abs(local.x) * 2 / screenDensity.density),
                                    h = StickerLayer.clampSide(abs(local.y) * 2 / screenDensity.density),
                                ),
                            )
                        }
                    })
            }
        }
    }
}

@Composable
private fun StickerHandle(at: Offset, icon: ImageVector, label: String, color: Color, gesture: Modifier) {
    val screenDensity = LocalDensity.current
    val half = with(screenDensity) { 14.dp.toPx() }
    Box(
        Modifier
            .offset { IntOffset((at.x - half).roundToInt(), (at.y - half).roundToInt()) }
            .size(28.dp)
            .shadow(2.dp, CircleShape)
            .background(Color.White, CircleShape)
            .then(gesture),
        contentAlignment = Alignment.Center,
    ) {
        Icon(icon, contentDescription = label, tint = color, modifier = Modifier.size(17.dp))
    }
}

/** A sticker of [kind]/[value] placed with its centre at ([x] fraction of width, [y] dp), sized for its picture. */
fun newSticker(existing: List<PlacedSticker>, kind: String, value: String, x: Float, y: Float, aspect: Float = 1f): PlacedSticker {
    val side = when (kind) { PlacedSticker.KIND_EMOJI -> 72f; PlacedSticker.KIND_DRAWN -> 140f; else -> PlacedSticker.DEFAULT_SIDE }
    val a = aspect.takeIf { it.isFinite() && it > 0f } ?: 1f
    val w = if (a >= 1f) side else side * a
    val h = if (a >= 1f) side / a else side
    return PlacedSticker(StickerLayer.newId(existing), kind, value, x, y, StickerLayer.clampSide(w), StickerLayer.clampSide(h))
}
