package com.zilo1002.cangxia.ui.editor.features
import com.zilo1002.cangxia.ui.theme.ThemeText
import com.zilo1002.cangxia.ui.theme.OutlinedThemeIcon

import com.zilo1002.cangxia.util.tr

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas as AndroidCanvas
import android.graphics.DashPathEffect
import android.graphics.Paint as AndroidPaint
import android.graphics.PorterDuff
import android.graphics.PorterDuffXfermode
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Redo
import androidx.compose.material.icons.filled.Save
import androidx.compose.material.icons.filled.Undo
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Slider
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.Stroke as ComposeStroke
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.zilo1002.cangxia.R
import com.zilo1002.cangxia.ui.theme.CangxiaAccent
import com.zilo1002.cangxia.ui.theme.CangxiaAccentDark
import com.zilo1002.cangxia.ui.theme.CangxiaBorder
import com.zilo1002.cangxia.ui.theme.CangxiaInk
import com.zilo1002.cangxia.ui.theme.CangxiaMuted
import com.zilo1002.cangxia.ui.theme.CangxiaPaper
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream

/** Drawing tools. */
enum class DrawTool {
    MARKER,
    HIGHLIGHTER,
    PENCIL,
    ERASER,
}

/** Stroke line styles. */
enum class DashStyle {
    SOLID,
    DASHED,
    DOTTED,
}

/** One pen stroke: the points the finger travelled, in canvas pixels. */
data class Stroke(
    val points: List<Offset>,
    val color: Color,
    val widthPx: Float,
    val tool: DrawTool,
    val dashStyle: DashStyle,
)

/** Palette shown above the canvas. Terracotta here is a drawing colour, never text. */
val DrawingPalette: List<Pair<Int, Color>> = listOf(
    R.string.color_ink to Color(0xFF1F1E1D),
    R.string.color_terracotta to Color(0xFFD97757),
    R.string.color_sage to Color(0xFF5F7A61),
    R.string.color_sky to Color(0xFF6E9FAE),
    R.string.color_rose to Color(0xFFA8576B),
    R.string.color_gold to Color(0xFFC9A227),
    R.string.color_white to Color(0xFFFFFFFF),
)

/** Fluorescent colours for the highlighter (Jin, 2.5.7.5: 荧光笔没有荧光色). */
val HighlighterPalette: List<Pair<Int, Color>> = listOf(
    R.string.color_neon_yellow to Color(0xFFFFFF00),
    R.string.color_neon_green to Color(0xFF39FF14),
    R.string.color_neon_pink to Color(0xFFFF2FB3),
    R.string.color_neon_orange to Color(0xFFFF7A00),
    R.string.color_neon_cyan to Color(0xFF00E5FF),
    R.string.color_neon_purple to Color(0xFFB537F2),
)

private fun defaultBrushDp(tool: DrawTool): Float = when (tool) {
    DrawTool.MARKER -> 10f
    DrawTool.HIGHLIGHTER -> 22f
    DrawTool.PENCIL -> 3f
    DrawTool.ERASER -> 24f
}

// Intervals scale with brush width: fixed 28/16px dashes under a ~30px marker with round caps
// filled every gap and read as solid (Jin, 2.5.7.5). Dotted uses a near-zero on-interval so the
// round cap itself is the dot.
private fun strokePathEffect(dashStyle: DashStyle, widthPx: Float): PathEffect? = when (dashStyle) {
    DashStyle.SOLID -> null
    DashStyle.DASHED -> PathEffect.dashPathEffect(floatArrayOf(widthPx * 2.4f, widthPx * 1.8f), 0f)
    DashStyle.DOTTED -> PathEffect.dashPathEffect(floatArrayOf(0.1f, widthPx * 2.4f), 0f)
}

/** Writes [bitmap] as a PNG into filesDir/media and returns the file name. */
/** The part of [bitmap] the strokes cover, with a little margin (the whole bitmap if nothing was drawn). */
private fun cropToStrokes(bitmap: Bitmap, strokes: List<Stroke>): Bitmap {
    if (strokes.isEmpty()) return bitmap
    var left = Float.MAX_VALUE; var top = Float.MAX_VALUE; var right = -Float.MAX_VALUE; var bottom = -Float.MAX_VALUE
    for (stroke in strokes) {
        val half = stroke.widthPx / 2f + 2f
        for (p in stroke.points) {
            left = minOf(left, p.x - half); top = minOf(top, p.y - half)
            right = maxOf(right, p.x + half); bottom = maxOf(bottom, p.y + half)
        }
    }
    val margin = 12f
    val l = (left - margin).toInt().coerceIn(0, bitmap.width - 1)
    val t = (top - margin).toInt().coerceIn(0, bitmap.height - 1)
    val r = (right + margin).toInt().coerceIn(l + 1, bitmap.width)
    val b = (bottom + margin).toInt().coerceIn(t + 1, bitmap.height)
    return Bitmap.createBitmap(bitmap, l, t, r - l, b - t)
}

private fun savePngToMedia(context: Context, bitmap: Bitmap, mode: String): String {
    val dir = File(context.filesDir, "media").apply { if (!exists()) mkdirs() }
    val name = "drawing_${mode}_${System.currentTimeMillis()}.png"
    FileOutputStream(File(dir, name)).use { out ->
        bitmap.compress(Bitmap.CompressFormat.PNG, 100, out)
    }
    return name
}

/**
 * A small drawing pad with two modes:
 * - "sticker" (画一张贴纸): transparent, cut to the drawing; placed as a floating sticker.
 * - "picture" (画一张图): strokes render on a transparent background.
 *
 * Tools: marker, highlighter (wide, semi-transparent), pencil (thin),
 * eraser. Brush size slider, solid / dashed / dotted lines, undo + redo.
 * Saving renders the strokes to a Bitmap (white for sticker, transparent
 * for picture) and writes a PNG into filesDir/media, then calls
 * [onDrawingSaved] with the file name and the mode in effect.
 */
@Composable
fun DrawingPad(
    initialMode: String,
    onDrawingSaved: (fileName: String, mode: String) -> Unit,
    onDismiss: () -> Unit,
    /** Doodle-on-sticker mode: [background] (the sticker itself) shows under the strokes as a
     *  preview only — it is never baked into the saved PNG, and the eraser cannot touch it.
     *  The pad keeps [fixedAspect] (width/height of the sticker) and saves the whole frame as a
     *  transparent PNG (no crop to strokes), so the doodle lines up over the sticker 1:1.
     *  Saving with no strokes is allowed (that clears an existing doodle). */
    background: (@Composable () -> Unit)? = null,
    fixedAspect: Float? = null,
    overlayMode: Boolean = false,
) {
    val context = LocalContext.current
    val density = LocalDensity.current
    val scope = rememberCoroutineScope()

    var mode by remember { mutableStateOf(if (initialMode == "picture") "picture" else "sticker") }
    val strokes = remember { mutableStateListOf<Stroke>() }
    val redoStack = remember { mutableStateListOf<Stroke>() }
    var currentStroke by remember { mutableStateOf<Stroke?>(null) }
    // 1.8.1: the stroke being drawn grows in place (no list copy per finger move) and its path is extended
    // point by point; finished strokes keep their built path, so a redraw does not rebuild every stroke.
    val currentPoints = remember { ArrayList<Offset>() }
    val currentPath = remember { Path() }
    var currentVersion by remember { mutableIntStateOf(0) }
    val strokePaths = remember { java.util.IdentityHashMap<Stroke, Path>() }
    var selectedColor by remember { mutableStateOf(Color(0xFF1F1E1D)) }
    var selectedTool by remember { mutableStateOf(DrawTool.MARKER) }
    var brushSizeDp by remember { mutableFloatStateOf(defaultBrushDp(DrawTool.MARKER)) }
    var dashStyle by remember { mutableStateOf(DashStyle.SOLID) }
    var canvasSize by remember { mutableStateOf(IntSize.Zero) }
    // 2.5.7.5 doodle pad: pinch to zoom the emoji base (and the strokes with it) for detail work.
    var padZoom by remember { mutableFloatStateOf(1f) }
    var padPan by remember { mutableStateOf(Offset.Zero) }
    var saving by remember { mutableStateOf(false) }

    val brushPx = with(density) { brushSizeDp.dp.toPx() }
    val isSticker = mode == "sticker"

    fun selectTool(tool: DrawTool) {
        selectedTool = tool
        brushSizeDp = defaultBrushDp(tool)
        // The highlighter gets fluorescent colours; switching to it picks neon yellow
        // unless a fluorescent colour is already chosen.
        if (tool == DrawTool.HIGHLIGHTER && HighlighterPalette.none { it.second == selectedColor }) {
            selectedColor = HighlighterPalette.first().second
        }
    }

    fun saveDrawing() {
        if (saving) return
        val width = canvasSize.width.takeIf { it > 0 } ?: 800
        val height = canvasSize.height.takeIf { it > 0 } ?: 600
        val snapshot = strokes.toList()
        val saveMode = mode
        saving = true
        scope.launch {
            val name = withContext(Dispatchers.IO) {
                val bitmap = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
                val androidCanvas = AndroidCanvas(bitmap)
                // 1.9.0: a drawn sticker has no background (it sits over the text like any sticker) and is cut to
                // the drawing itself; a drawn picture keeps the whole canvas.
                for (stroke in snapshot) {
                    drawStrokeOnBitmap(androidCanvas, stroke)
                }
                val output = if (!overlayMode && saveMode == "sticker") cropToStrokes(bitmap, snapshot) else bitmap
                try {
                    savePngToMedia(context, output, saveMode)
                } finally {
                    if (output !== bitmap) output.recycle()
                    bitmap.recycle()
                }
            }
            saving = false
            onDrawingSaved(name, saveMode)
        }
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .background(CangxiaPaper)
            .padding(16.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            ThemeText(
                text = if (isSticker) {
                    stringResource(R.string.m2_draw_sticker)
                } else {
                    stringResource(R.string.m2_draw_picture)
                },
                fontSize = 18.sp,
                fontFamily = com.zilo1002.cangxia.ui.theme.CangxiaPopupTitleFamily,
                color = com.zilo1002.cangxia.ui.theme.CangxiaPopupTitleInk,
                modifier = Modifier.weight(1f),
            backgroundForOutline = CangxiaPaper,)
            // Mode switch: sticker <-> picture (not in doodle-overlay mode: the frame is fixed).
            if (!overlayMode) Row(
                modifier = Modifier
                    .clip(RoundedCornerShape(8.dp))
                    .border(1.dp, CangxiaBorder, RoundedCornerShape(8.dp)),
            ) {
                for ((key, labelRes) in listOf(
                    "sticker" to R.string.m2_draw_sticker,
                    "picture" to R.string.m2_draw_picture,
                )) {
                    ThemeText(
                        text = stringResource(labelRes),
                        fontSize = 12.sp,
                        color = if (mode == key) CangxiaPaper else CangxiaInk,
                        modifier = Modifier
                            .background(
                                if (mode == key) CangxiaAccentDark else Color.Transparent,
                            )
                            .clickable { mode = key }
                            .padding(horizontal = 10.dp, vertical = 6.dp),
                    backgroundForOutline = if (mode == key) CangxiaAccentDark else CangxiaPaper,)
                }
            }
            IconButton(onClick = onDismiss) {
                Icon(Icons.Default.Close, contentDescription = stringResource(R.string.m2_cancel), tint = CangxiaInk)
            }
        }

        Spacer(modifier = Modifier.height(12.dp))

        // Canvas. Eraser strokes use BlendMode.Clear inside a saveLayer so
        // they punch through to the pad background instead of the screen. In overlay mode the
        // sticker preview sits behind the canvas (outside the eraser layer), so erasing only
        // removes doodle strokes and the saved PNG stays transparent where nothing was drawn.
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .then(
                    if (fixedAspect != null && fixedAspect > 0f) Modifier.heightIn(max = 420.dp).aspectRatio(fixedAspect)
                    else Modifier.height(320.dp)
                )
                .clip(RoundedCornerShape(12.dp))
                .background(if (overlayMode) Color.White else if (isSticker) Color.White else CangxiaPaper)
                .then(
                    if (overlayMode) Modifier.pointerInput(Unit) {
                        // Two fingers zoom/pan the base; one finger still draws (events not consumed).
                        awaitPointerEventScope {
                            var prevDistance = 0f
                            var prevCentroid = Offset.Zero
                            while (true) {
                                val event = awaitPointerEvent(androidx.compose.ui.input.pointer.PointerEventPass.Initial)
                                val pressed = event.changes.filter { it.pressed }
                                if (pressed.size >= 2) {
                                    val centroid = pressed.fold(Offset.Zero) { acc, c -> acc + c.position } / pressed.size.toFloat()
                                    val distance = pressed.maxOf { (it.position - centroid).getDistance() } * 2f
                                    if (prevDistance > 0f && distance > 0f) {
                                        padZoom = (padZoom * distance / prevDistance).coerceIn(1f, 5f)
                                        padPan += centroid - prevCentroid
                                        if (padZoom <= 1f) padPan = Offset.Zero
                                    }
                                    prevDistance = distance
                                    prevCentroid = centroid
                                    pressed.forEach { it.consume() }
                                } else {
                                    prevDistance = 0f
                                }
                            }
                        }
                    } else Modifier,
                ),
        ) {
          Box(
            modifier = Modifier.fillMaxSize().graphicsLayer {
                scaleX = padZoom; scaleY = padZoom
                translationX = padPan.x; translationY = padPan.y
            },
          ) {
            if (background != null) Box(Modifier.fillMaxSize()) { background() }
        Canvas(
            modifier = Modifier
                .fillMaxSize()
                .clip(RoundedCornerShape(12.dp))
                .background(if (overlayMode) Color.Transparent else if (isSticker) Color.White else CangxiaPaper)
                .border(1.dp, CangxiaBorder, RoundedCornerShape(12.dp))
                .onSizeChanged { canvasSize = it }
                .pointerInput(selectedColor, selectedTool, brushPx, dashStyle) {
                    detectDragGestures(
                        onDragStart = { offset ->
                            currentPoints.clear()
                            currentPoints.add(offset)
                            currentPath.reset()
                            currentPath.moveTo(offset.x, offset.y)
                            currentStroke = Stroke(
                                points = currentPoints,
                                color = selectedColor,
                                widthPx = brushPx,
                                tool = selectedTool,
                                dashStyle = dashStyle,
                            )
                            currentVersion++
                        },
                        onDrag = { change, _ ->
                            if (currentStroke == null) return@detectDragGestures
                            currentPoints.add(change.position)
                            currentPath.lineTo(change.position.x, change.position.y)
                            currentVersion++
                        },
                        onDragEnd = {
                            currentStroke?.let { strokes.add(it.copy(points = currentPoints.toList())) }
                            currentStroke = null
                            redoStack.clear()
                        },
                        onDragCancel = { currentStroke = null },
                    )
                },
        ) {
            if (!isSticker && !overlayMode) {
                // Checkerboard so the transparent background reads as transparent.
                val cell = 24.dp.toPx()
                var row = 0
                var y = 0f
                while (y < size.height) {
                    var x = 0f
                    var col = 0
                    while (x < size.width) {
                        if ((row + col) % 2 == 0) {
                            drawRect(
                                color = Color(0xFFF0EEE6),
                                topLeft = Offset(x, y),
                                size = Size(cell, cell),
                            )
                        }
                        x += cell
                        col++
                    }
                    y += cell
                    row++
                }
            }
            val drawnVersion = currentVersion // read so the pad redraws as the current stroke grows
            val active = currentStroke
            // The layer is only needed so eraser strokes clear to the pad background; without one, drawing
            // straight onto the canvas gives the same picture.
            val needsLayer = active?.tool == DrawTool.ERASER || strokes.any { it.tool == DrawTool.ERASER }
            if (needsLayer) drawContext.canvas.saveLayer(Rect(Offset.Zero, size), androidx.compose.ui.graphics.Paint())
            for (stroke in strokes) {
                drawStroke(stroke, if (stroke.points.size > 1) strokePaths.getOrPut(stroke) { strokePath(stroke) } else null)
            }
            if (active != null) drawStroke(active, if (active.points.size > 1) currentPath else null)
            if (needsLayer) drawContext.canvas.restore()
        }
          }
        }

        Spacer(modifier = Modifier.height(12.dp))

        // Colour palette.
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            for ((name, color) in if (selectedTool == DrawTool.HIGHLIGHTER) HighlighterPalette else DrawingPalette) {
                Box(
                    modifier = Modifier
                        .size(32.dp)
                        .clip(CircleShape)
                        .background(color)
                        .border(
                            width = if (selectedColor == color) 2.dp else 1.dp,
                            color = if (selectedColor == color) CangxiaAccentDark else CangxiaBorder,
                            shape = CircleShape,
                        )
                        .clickable { selectedColor = color },
                    contentAlignment = Alignment.Center,
                ) {
                    if (selectedColor == color) {
                        Icon(
                            Icons.Default.Check,
                            contentDescription = tr(name),
                            tint = if (color == Color.White) CangxiaInk else Color.White,
                            modifier = Modifier.size(18.dp),
                        )
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(12.dp))

        // Tools.
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            for ((tool, labelRes) in listOf(
                DrawTool.MARKER to R.string.m2_draw_marker,
                DrawTool.HIGHLIGHTER to R.string.m2_draw_highlighter,
                DrawTool.PENCIL to R.string.m2_draw_pencil,
                DrawTool.ERASER to R.string.m2_draw_eraser,
            )) {
                ThemeText(
                    text = stringResource(labelRes),
                    fontSize = 13.sp,
                    color = if (selectedTool == tool) CangxiaPaper else CangxiaInk,
                    modifier = Modifier
                        .clip(RoundedCornerShape(8.dp))
                        .background(
                            if (selectedTool == tool) CangxiaAccentDark else Color.Transparent,
                        )
                        .border(1.dp, CangxiaBorder, RoundedCornerShape(8.dp))
                        .clickable { selectTool(tool) }
                        .padding(horizontal = 12.dp, vertical = 8.dp),
                backgroundForOutline = if (selectedTool == tool) CangxiaAccentDark else CangxiaPaper,)
            }
        }

        Spacer(modifier = Modifier.height(8.dp))

        // Brush size.
        Row(verticalAlignment = Alignment.CenterVertically) {
            ThemeText(
                text = stringResource(R.string.m2_draw_brush_size),
                fontSize = 14.sp,
                color = CangxiaInk,
            backgroundForOutline = CangxiaPaper,)
            Slider(
                value = brushSizeDp,
                onValueChange = { brushSizeDp = it },
                valueRange = 2f..32f,
                modifier = Modifier.weight(1f),
            )
            ThemeText(
                text = "${brushSizeDp.toInt()}",
                fontSize = 14.sp,
                color = CangxiaMuted,
            backgroundForOutline = CangxiaPaper,)
        }

        // Stroke style: solid / dashed / dotted.
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            for ((style, labelRes) in listOf(
                DashStyle.SOLID to R.string.m2_draw_style_solid,
                DashStyle.DASHED to R.string.m2_draw_style_dashed,
                DashStyle.DOTTED to R.string.m2_draw_style_dotted,
            )) {
                ThemeText(
                    text = stringResource(labelRes),
                    fontSize = 13.sp,
                    color = if (dashStyle == style) CangxiaPaper else CangxiaInk,
                    modifier = Modifier
                        .clip(RoundedCornerShape(8.dp))
                        .background(
                            if (dashStyle == style) CangxiaAccentDark else Color.Transparent,
                        )
                        .border(1.dp, CangxiaBorder, RoundedCornerShape(8.dp))
                        .clickable { dashStyle = style }
                        .padding(horizontal = 12.dp, vertical = 8.dp),
                backgroundForOutline = if (dashStyle == style) CangxiaAccentDark else CangxiaPaper,)
            }
            Spacer(modifier = Modifier.weight(1f))
            IconButton(
                onClick = {
                    if (strokes.isNotEmpty()) {
                        redoStack.add(strokes.removeAt(strokes.lastIndex))
                    }
                },
                enabled = strokes.isNotEmpty(),
            ) {
                OutlinedThemeIcon(
                    Icons.Default.Undo,
                    contentDescription = stringResource(R.string.m2_draw_undo),
                    tint = if (strokes.isNotEmpty()) CangxiaInk else CangxiaMuted,
                    background = CangxiaPaper,
                )
            }
            IconButton(
                onClick = {
                    if (redoStack.isNotEmpty()) {
                        strokes.add(redoStack.removeAt(redoStack.lastIndex))
                    }
                },
                enabled = redoStack.isNotEmpty(),
            ) {
                OutlinedThemeIcon(
                    Icons.Default.Redo,
                    contentDescription = stringResource(R.string.m2_draw_redo),
                    tint = if (redoStack.isNotEmpty()) CangxiaInk else CangxiaMuted,
                    background = CangxiaPaper,
                )
            }
        }

        Spacer(modifier = Modifier.height(12.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.End,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            TextButton(onClick = onDismiss) {
                ThemeText(text = stringResource(R.string.m2_cancel), color = CangxiaAccentDark, backgroundForOutline = CangxiaPaper)
            }
            Spacer(modifier = Modifier.width(8.dp))
            // 1.9.0: the button says what it does: 插入.
            val saveLabel = stringResource(R.string.draw_insert)
            Button(
                onClick = { saveDrawing() },
                enabled = !saving && (strokes.isNotEmpty() || overlayMode),
                modifier = Modifier.widthIn(min = 144.dp),
                // 1.9.1: 「插入」 stays readable before anything is drawn (the default disabled colours hid it).
                colors = ButtonDefaults.buttonColors(
                    containerColor = CangxiaAccent,
                    contentColor = CangxiaInk,
                    disabledContainerColor = CangxiaAccent.copy(alpha = .45f),
                    disabledContentColor = CangxiaInk.copy(alpha = .55f),
                ),
            ) {
                Icon(Icons.Default.Check, contentDescription = null)
                Spacer(modifier = Modifier.width(8.dp))
                ThemeText(text = if (saving) stringResource(R.string.m2_saving) else saveLabel, backgroundForOutline = CangxiaAccent)
            }
        }
    }
}

/** The polyline through a stroke's points. */
private fun strokePath(stroke: Stroke): Path = Path().apply {
    moveTo(stroke.points.first().x, stroke.points.first().y)
    for (index in 1 until stroke.points.size) {
        val point = stroke.points[index]
        lineTo(point.x, point.y)
    }
}

/** Draws one stroke in the Compose canvas; [cachedPath] is its already-built path when it has one. */
private fun androidx.compose.ui.graphics.drawscope.DrawScope.drawStroke(stroke: Stroke, cachedPath: Path? = null) {
    if (stroke.points.isEmpty()) return
    if (stroke.points.size == 1) {
        drawCircle(
            color = stroke.color,
            radius = stroke.widthPx / 2f,
            center = stroke.points.first(),
            alpha = if (stroke.tool == DrawTool.HIGHLIGHTER) 0.4f else 1f,
            blendMode = if (stroke.tool == DrawTool.ERASER) BlendMode.Clear else BlendMode.SrcOver,
        )
        return
    }
    val path = cachedPath ?: strokePath(stroke)
    drawPath(
        path = path,
        color = stroke.color,
        style = ComposeStroke(
            width = stroke.widthPx,
            cap = androidx.compose.ui.graphics.StrokeCap.Round,
            join = androidx.compose.ui.graphics.StrokeJoin.Round,
            pathEffect = strokePathEffect(stroke.dashStyle, stroke.widthPx),
        ),
        alpha = if (stroke.tool == DrawTool.HIGHLIGHTER) 0.4f else 1f,
        blendMode = if (stroke.tool == DrawTool.ERASER) BlendMode.Clear else BlendMode.SrcOver,
    )
}

/** Draws one stroke onto the export bitmap's android canvas. */
private fun drawStrokeOnBitmap(canvas: AndroidCanvas, stroke: Stroke) {
    if (stroke.points.isEmpty()) return
    val paint = AndroidPaint().apply {
        isAntiAlias = true
        style = AndroidPaint.Style.STROKE
        strokeWidth = stroke.widthPx
        strokeCap = AndroidPaint.Cap.ROUND
        strokeJoin = AndroidPaint.Join.ROUND
        color = stroke.color.toArgb()
        alpha = if (stroke.tool == DrawTool.HIGHLIGHTER) 110 else 255
        pathEffect = when (stroke.dashStyle) {
            DashStyle.SOLID -> null
            DashStyle.DASHED -> DashPathEffect(floatArrayOf(stroke.widthPx * 2.4f, stroke.widthPx * 1.8f), 0f)
            DashStyle.DOTTED -> DashPathEffect(floatArrayOf(0.1f, stroke.widthPx * 2.4f), 0f)
        }
        if (stroke.tool == DrawTool.ERASER) {
            xfermode = PorterDuffXfermode(PorterDuff.Mode.CLEAR)
        }
    }
    if (stroke.points.size == 1) {
        val point = stroke.points.first()
        canvas.drawCircle(point.x, point.y, stroke.widthPx / 2f, paint)
        return
    }
    val path = android.graphics.Path().apply {
        moveTo(stroke.points.first().x, stroke.points.first().y)
        for (point in stroke.points.drop(1)) {
            lineTo(point.x, point.y)
        }
    }
    canvas.drawPath(path, paint)
}
