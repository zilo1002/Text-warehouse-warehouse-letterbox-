package com.zilo1002.cangxia.ui.editor.features

import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.animateScrollBy
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.detectDragGesturesAfterLongPress
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.LayoutCoordinates
import androidx.compose.ui.layout.boundsInWindow
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.platform.LocalTextToolbar
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.zilo1002.cangxia.ui.editor.LocalEditorScroll
import kotlin.math.ceil

/**
 * Continuous wrap editor （四周式/紧密式/表格旁写）: ONE text field holds the
 * whole flow — text before each floating picture/table, beside it and
 * below it is a single text state, cursor, selection and IME session (no
 * above/beside/below partition). Each float is an exclusion anchored at
 * its insertion offset: lines above the insertion line stay full width,
 * lines from that line down narrow beside the float, and below the float
 * the same flow returns to full width. Several floats in one run share
 * the field; same-side floats stack. 紧密式 uses gap 0 against the media
 * rectangle; no alpha contour profile is available for stored pictures,
 * so contour following is rectangle-tight (named in the delivery report,
 * not faked).
 */
/** One floating picture/table inside the flow, anchored at [insertionOffset]
 *  in the field text. [widthPx] includes the beside gap. */
data class WrapExclusion(
    val insertionOffset: Int,
    val widthPx: Int,
    val heightPx: Int,
    val mediaOnRight: Boolean,
    /** BESIDE narrows lines; BLOCK reserves a full band （上下/嵌入）;
     *  BEHIND lets the same flow run over the picture （置底）. */
    val kind: com.zilo1002.cangxia.data.MediaWrapLayout.FlowKind =
        com.zilo1002.cangxia.data.MediaWrapLayout.FlowKind.BESIDE,
)

/**
 * Process-wide measured geometry for wrap media, shared by editor and
 * reader. Each screen used to start with height 0, so the first frame
 * after switching editor <-> reader laid the text out with no band /
 * exclusion and the picture painted OVER the text, then the measured
 * height landed and everything jumped — the switch flash, worst with
 * pictures. Recording the measured aspect (height / width, caption
 * included) and the run row width lets the other screen reserve the
 * right band on its very first frame.
 */
object WrapMediaGeometryCache {
    private val aspects = HashMap<String, Float>()
    private val rowWidths = HashMap<String, Int>()
    @Synchronized fun recordMedia(key: String, widthPx: Int, heightPx: Int) {
        if (key.isNotEmpty() && widthPx > 0 && heightPx > 0) {
            aspects[key] = heightPx.toFloat() / widthPx.toFloat()
        }
    }
    @Synchronized fun recordAspect(key: String, aspect: Float) {
        if (key.isNotEmpty() && aspect > 0f && aspect.isFinite()) aspects[key] = aspect
    }
    @Synchronized fun aspect(key: String): Float? = aspects[key]
    @Synchronized fun recordRowWidth(runKey: String, widthPx: Int) {
        if (runKey.isNotEmpty() && widthPx > 0) rowWidths[runKey] = widthPx
    }
    @Synchronized fun rowWidth(runKey: String): Int? = rowWidths[runKey]
}

/** First-frame media height from a cached aspect; 0 when unknown. Pure. */
fun wrapEstimatedMediaHeightPx(aspect: Float?, mediaWidthPx: Int): Int =
    if (aspect == null || !aspect.isFinite() || aspect <= 0f || mediaWidthPx <= 0) 0
    else (aspect * mediaWidthPx).toInt().coerceAtLeast(1)

/**
 * Which visual line the cursor sits on. At a BLOCK （上下/嵌入） insertion
 * point the line above the band ENDS at the offset and the line below
 * STARTS at it; picking the later line (lastOrNull start <= drawn) drew
 * the cursor below the picture while deleting the text above it, and
 * follow-scroll then jumped the page down there — deleting around a
 * block picture bounced. Affinity follows the direction of travel:
 * moving left / deleting prefers the line ending at the offset, moving
 * right / typing prefers the line starting there. A plain wrap boundary
 * (no band gap) always shows the cursor at the next line's start.
 * Pure helper for tests: parallel lists of line starts/ends/tops/bottoms.
 */
fun wrapCursorLineIndex(
    starts: List<Int>, ends: List<Int>, tops: List<Float>, bottoms: List<Float>,
    drawn: Int, upstream: Boolean,
): Int {
    if (starts.isEmpty()) return -1
    var idx = 0
    for (i in starts.indices) if (drawn >= starts[i]) idx = i
    if (upstream && idx > 0 && drawn == starts[idx] && ends[idx - 1] == drawn &&
        tops[idx] > bottoms[idx - 1] + 1f
    ) return idx - 1
    return idx
}

private class FlowLine(
    val start: Int, // transformed offsets
    val end: Int,
    val top: Float,
    val x: Float,
    val width: Int,
    val layout: TextLayoutResult?,
    val height: Float,
)

@Composable
fun WrapTextField(
    value: TextFieldValue,
    onValueChange: (TextFieldValue) -> Unit,
    textStyle: TextStyle,
    firstLine: Int,
    segmentStart: Int,
    align: com.zilo1002.cangxia.data.LineAlign,
    para: com.zilo1002.cangxia.data.ParaStyle,
    /** Floating media/table exclusions anchored in this one flow. */
    exclusions: List<WrapExclusion>,
    /** Draws float [index] inside the field box; [topPx] is its top edge
     *  (the insertion line's top, field coordinates incl. padding). */
    mediaSlot: @Composable BoxScope.(Int, Float) -> Unit,
    cursorColor: Color,
    selectionColor: Color,
    placeholder: (@Composable () -> Unit)? = null,
    onToggleChoice: ((Int) -> Unit)? = null,
    modifier: Modifier = Modifier,
    /**
     * Inset of the flow text inside its box. MUST match the inset of the
     * plain text around it (editor ParaTextField: 16 dp; reader ParaText:
     * 0, text spans the paper width) — otherwise inserting a picture
     * switches the run to this flow and the text column (and with it the
     * apparent paper size/scale, whatever the paper) narrows by the
     * difference. Media must never change the paper or the text width.
     */
    horizontalPadDp: Dp = 16.dp,
    verticalPadDp: Dp = 16.dp,
) {
    val density = LocalDensity.current
    val measurer = rememberTextMeasurer()
    val focusRequester = remember { FocusRequester() }
    val keyboard = LocalSoftwareKeyboardController.current
    val clipboard = LocalClipboardManager.current
    val textToolbar = LocalTextToolbar.current
    var focused by remember { mutableStateOf(false) }
    val soft = isSoftPaper(textStyle.color)
    val transformed = remember(value.text, firstLine, segmentStart, align, para, soft) {
        formattedTransformed(value.text, firstLine, segmentStart, align, para, soft)
    }
    val padXPx = with(density) { horizontalPadDp.toPx() }
    val padYPx = with(density) { verticalPadDp.toPx() }
    val lineHeightPx = with(density) {
        val lh = textStyle.lineHeight
        if (lh.isSp) lh.toPx() else textStyle.fontSize.toPx() * 1.5f
    }.coerceAtLeast(1f)

    BoxWithConstraints(modifier.fillMaxWidth()) {
        val fullWidthPx = with(density) { maxWidth.toPx() }.toInt().coerceAtLeast(1)
        val contentWidth = wrapFlowContentWidthPx(fullWidthPx, padXPx)
        val mapping = transformed.offsetMapping
        val drawnExclusions = exclusions.map {
            WrapExclusion(
                mapping.originalToTransformed(it.insertionOffset.coerceIn(0, value.text.length)),
                it.widthPx, it.heightPx, it.mediaOnRight, it.kind,
            )
        }
        val flow = remember(transformed, textStyle, contentWidth, drawnExclusions, lineHeightPx) {
            breakFlowLines(measurer, transformed.text, textStyle, contentWidth, drawnExclusions, padXPx, lineHeightPx)
        }
        val lines = flow.lines
        val totalHeightPx = flow.heightPx + padYPx * 2
        fun toDrawn(original: Int) = mapping.originalToTransformed(original.coerceIn(0, value.text.length))
        fun toOriginal(drawn: Int) = mapping.transformedToOriginal(drawn.coerceIn(0, transformed.text.length))

        fun offsetAt(pos: Offset): Int {
            val y = pos.y - padYPx
            val line = lines.minByOrNull { kotlin.math.abs((it.top + it.height / 2) - y) } ?: return 0
            val layout = line.layout ?: return toOriginal(line.start)
            val localX = (pos.x - line.x).coerceIn(0f, line.width.toFloat())
            val drawn = line.start + layout.getOffsetForPosition(Offset(localX, line.height / 2))
            return toOriginal(drawn.coerceIn(line.start, line.end))
        }
        fun wordRangeAt(offset: Int): TextRange {
            val t = value.text
            if (t.isEmpty()) return TextRange(0)
            var s = offset.coerceIn(0, t.length - 1)
            var e = s
            while (s > 0 && !t[s - 1].isWhitespace()) s--
            while (e < t.length && !t[e].isWhitespace()) e++
            return TextRange(s, maxOf(e, s + 1).coerceAtMost(t.length))
        }
        fun showToolbar() {
            val sel = value.selection
            if (sel.collapsed) return
            val startLine = lines.firstOrNull { toDrawn(sel.start) in it.start..it.end } ?: lines.firstOrNull()
            val rect = Rect(
                offset = Offset(padXPx, padYPx + (startLine?.top ?: 0f)),
                size = Size(contentWidth.toFloat(), lineHeightPx),
            )
            textToolbar.showMenu(
                rect = rect,
                onCopyRequested = {
                    clipboard.setText(AnnotatedString(value.text.substring(sel.start, sel.end)))
                    textToolbar.hide()
                },
                onCutRequested = {
                    clipboard.setText(AnnotatedString(value.text.substring(sel.start, sel.end)))
                    onValueChange(TextFieldValue(value.text.removeRange(sel.start, sel.end), TextRange(sel.start)))
                    textToolbar.hide()
                },
                onPasteRequested = {
                    val clip = clipboard.getText()?.text.orEmpty()
                    if (clip.isNotEmpty()) {
                        val newText = value.text.replaceRange(sel.start, sel.end, clip)
                        onValueChange(TextFieldValue(newText, TextRange(sel.start + clip.length)))
                    }
                    textToolbar.hide()
                },
                onSelectAllRequested = {
                    onValueChange(value.copy(selection = TextRange(0, value.text.length)))
                },
            )
        }
        // Selection handle positions (drawn coords -> field coords).
        fun handlePos(original: Int, upstream: Boolean = false): Offset? {
            val drawn = toDrawn(original)
            val line = lines.getOrNull(
                wrapCursorLineIndex(
                    lines.map { it.start }, lines.map { it.end },
                    lines.map { it.top }, lines.map { it.top + it.height },
                    drawn, upstream,
                ),
            ) ?: return null
            val layout = line.layout
            val x = if (layout == null) line.x else line.x + layout.getHorizontalPosition((drawn - line.start).coerceIn(0, line.end - line.start), true)
            return Offset(x, padYPx + line.top + line.height)
        }

        // Follow the cursor like the plain field (followCursor): typing,
        // deleting or tapping moves the page so the cursor line stays in
        // the visible area above keyboard + toolbar. The wrap field never
        // had this, so deleting beside a picture walked the cursor off
        // screen while the page stayed put.
        val page = LocalEditorScroll.current
        var fieldCoords by remember { mutableStateOf<LayoutCoordinates?>(null) }
        val prevCursorState = remember { arrayOfNulls<Any>(1) }
        // Cursor affinity at a BLOCK insertion point (see wrapCursorLineIndex):
        // deleting / moving left keeps the cursor on the line above the
        // picture instead of teleporting it (and the page) below it.
        val prevSelection = (prevCursorState[0] as? Pair<*, *>)?.second as? TextRange
        val cursorUpstream = prevSelection != null && value.selection.end < prevSelection.end
        fun lineForCursor(drawn: Int, upstream: Boolean): FlowLine? {
            if (lines.isEmpty()) return null
            val idx = wrapCursorLineIndex(
                lines.map { it.start }, lines.map { it.end },
                lines.map { it.top }, lines.map { it.top + it.height },
                drawn, upstream,
            )
            return lines.getOrNull(idx) ?: lines.firstOrNull()
        }
        val cursorLine = lineForCursor(toDrawn(value.selection.end), cursorUpstream)
        LaunchedEffect(value.text, value.selection, focused) {
            val state = value.text to value.selection
            if (!focused) {
                // A tap places the cursor before focus lands; keep the old
                // state so the focus gain still counts as a cursor move.
                if (prevCursorState[0] == null) prevCursorState[0] = state
                return@LaunchedEffect
            }
            val previous = prevCursorState[0]
            prevCursorState[0] = state
            if (previous == null || previous == state) return@LaunchedEffect
            // Debounce like the plain field: holding backspace fires an
            // edit per character, and restarting the scroll animation on
            // each one made the page bounce around the picture.
            kotlinx.coroutines.delay(48)
            val line = cursorLine ?: return@LaunchedEffect
            val field = fieldCoords?.takeIf { it.isAttached } ?: return@LaunchedEffect
            val view = page?.viewport?.invoke() ?: return@LaunchedEffect
            val margin = with(density) { 28.dp.toPx() }
            val top = field.localToWindow(Offset(0f, padYPx + line.top)).y
            val bottom = field.localToWindow(Offset(0f, padYPx + line.top + line.height)).y
            val area = view.boundsInWindow()
            val delta = wrapCursorScrollDelta(top, bottom, area.top, area.bottom, margin)
            if (delta != 0f) runCatching { page.scroll.animateScrollBy(delta) }
        }

        val blink = rememberInfiniteTransition(label = "wrapCursor")
        val cursorAlpha by blink.animateFloat(
            initialValue = 1f, targetValue = 0f,
            animationSpec = infiniteRepeatable(tween(530), RepeatMode.Reverse), label = "wrapCursorAlpha",
        )

        Box(Modifier.fillMaxWidth().height(with(density) { totalHeightPx.toDp() })
            .onGloballyPositioned { fieldCoords = it }) {
            // The real field: owns IME/composition/paste for the WHOLE segment.
            // Its own glyphs/cursor are transparent; the canvas below draws the
            // same text with wrap line breaking. Gestures are handled by the
            // overlay so taps map through the wrap layout, not the field's.
            BasicTextField(
                value = value,
                onValueChange = onValueChange,
                textStyle = textStyle.copy(color = Color.Transparent),
                cursorBrush = SolidColor(Color.Transparent),
                modifier = Modifier.size(1.dp).alpha(0f)
                    .focusRequester(focusRequester)
                    .onFocusChanged { focused = it.isFocused },
            )
            Canvas(
                Modifier.fillMaxWidth().height(with(density) { totalHeightPx.toDp() })
                    .pointerInput(lines, value.text) {
                        detectTapGestures(
                            onTap = { pos ->
                                val off = offsetAt(pos)
                                // Choice mark tap ticks without moving cursor.
                                if (onToggleChoice != null && off < value.text.length &&
                                    com.zilo1002.cangxia.data.ChoiceMarks.isChoice(value.text[off]) &&
                                    (off == 0 || value.text[off - 1] == '\n')
                                ) {
                                    onToggleChoice(off)
                                } else {
                                    onValueChange(value.copy(selection = TextRange(off)))
                                    focusRequester.requestFocus()
                                    keyboard?.show()
                                }
                            },
                            onDoubleTap = { pos ->
                                onValueChange(value.copy(selection = wordRangeAt(offsetAt(pos))))
                                focusRequester.requestFocus()
                                showToolbar()
                            },
                            onLongPress = { pos ->
                                onValueChange(value.copy(selection = wordRangeAt(offsetAt(pos))))
                                focusRequester.requestFocus()
                                showToolbar()
                            },
                        )
                    }
                    .pointerInput(lines, value.selection) {
                        // Drag a selection handle (start or end) across the boundary.
                        // ONLY engage when the finger lands on a handle; every other
                        // drag is left completely unconsumed so the editor page
                        // scrolls naturally (detectDragGestures here claimed every
                        // vertical drag past slop = stiff/stuck scrolling, 2.5.8.9).
                        awaitEachGesture {
                            val down = awaitFirstDown(requireUnconsumed = false)
                            val sel = value.selection
                            if (sel.collapsed) return@awaitEachGesture
                            val hs = handlePos(sel.start, upstream = true)
                            val he = handlePos(sel.end)
                            val ds = if (hs == null) Float.MAX_VALUE else (down.position - hs).getDistance()
                            val de = if (he == null) Float.MAX_VALUE else (down.position - he).getDistance()
                            val touch = 44.dp.toPx()
                            val draggingStart = when {
                                ds < touch && ds <= de -> true
                                de < touch -> false
                                else -> return@awaitEachGesture
                            }
                            down.consume()
                            var pressed = true
                            while (pressed) {
                                val event = awaitPointerEvent()
                                val change = event.changes.firstOrNull { it.id == down.id } ?: break
                                if (change.pressed) {
                                    change.consume()
                                    val off = offsetAt(change.position)
                                    val cur = value.selection
                                    val next = if (draggingStart) TextRange(minOf(off, cur.end), cur.end)
                                    else TextRange(cur.start, maxOf(off, cur.start))
                                    onValueChange(value.copy(selection = next))
                                }
                                pressed = change.pressed
                            }
                            showToolbar()
                        }
                    }
                    .pointerInput(lines, value.text) {
                        // Long-press then drag extends the selection continuously.
                        var anchor = 0
                        detectDragGesturesAfterLongPress(
                            onDragStart = { pos ->
                                anchor = offsetAt(pos)
                                onValueChange(value.copy(selection = wordRangeAt(anchor)))
                                focusRequester.requestFocus()
                            },
                            onDrag = { change, _ ->
                                change.consume()
                                val off = offsetAt(change.position)
                                onValueChange(value.copy(selection = TextRange(minOf(anchor, off), maxOf(anchor, off))))
                            },
                            onDragEnd = { showToolbar() },
                        )
                    },
            ) {
                val selDrawnStart = toDrawn(value.selection.start)
                val selDrawnEnd = toDrawn(value.selection.end)
                // Paragraph backgrounds + selection + text, line by line.
                var bodyLine = firstLine
                var countedTo = 0
                for (line in lines) {
                    val originalStart = toOriginal(line.start)
                    while (countedTo < originalStart) {
                        if (countedTo < value.text.length && value.text[countedTo] == '\n') bodyLine++
                        countedTo++
                    }
                    para.backgrounds[bodyLine]?.let { hex ->
                        drawRoundRect(
                            color = paragraphColorOf(hex, soft),
                            topLeft = Offset(line.x - 6.dp.toPx(), padYPx + line.top),
                            size = Size(line.width + 12.dp.toPx(), line.height),
                            cornerRadius = androidx.compose.ui.geometry.CornerRadius(8.dp.toPx()),
                        )
                    }
                    if (selDrawnEnd > selDrawnStart && line.layout != null) {
                        val s = maxOf(selDrawnStart, line.start)
                        val e = minOf(selDrawnEnd, line.end)
                        if (e > s) {
                            val x1 = line.x + line.layout.getHorizontalPosition(s - line.start, true)
                            val x2 = line.x + line.layout.getHorizontalPosition(e - line.start, true)
                            drawRect(selectionColor, Offset(minOf(x1, x2), padYPx + line.top), Size(kotlin.math.abs(x2 - x1), line.height))
                        }
                    }
                    line.layout?.let { layout ->
                        // The layout was measured over the WHOLE remaining
                        // text (maxLines = 1 only caps its reported size);
                        // painting it unclipped spills the following lines
                        // below this one. Where the next line has a
                        // different width (beside -> below the picture,
                        // full -> beside) that spill no longer coincides
                        // with the real next line and shows as ghost /
                        // doubled text while deleting reflows. Clip every
                        // line to its own rect: only current lines draw.
                        val clip = wrapLineClipRect(line.x, padYPx + line.top, line.width, line.height)
                        clipRect(clip.left, clip.top, clip.right, clip.bottom) {
                            translate(left = line.x, top = padYPx + line.top) {
                                drawText(layout)
                                paintChoiceMarks(layout, textStyle.color)
                            }
                        }
                    }
                }
                // Composition underline.
                value.composition?.let { comp ->
                    val cs = toDrawn(comp.start)
                    val ce = toDrawn(comp.end)
                    for (line in lines) {
                        val layout = line.layout ?: continue
                        val s = maxOf(cs, line.start)
                        val e = minOf(ce, line.end)
                        if (e > s) {
                            val x1 = line.x + layout.getHorizontalPosition(s - line.start, true)
                            val x2 = line.x + layout.getHorizontalPosition(e - line.start, true)
                            drawLine(cursorColor, Offset(x1, padYPx + line.top + line.height - 2f), Offset(x2, padYPx + line.top + line.height - 2f), 2f)
                        }
                    }
                }
                // Cursor.
                if (focused && value.selection.collapsed) {
                    val drawn = toDrawn(value.selection.start)
                    val line = lineForCursor(drawn, cursorUpstream)
                    if (line != null) {
                        val x = if (line.layout == null) line.x
                        else line.x + line.layout.getHorizontalPosition((drawn - line.start).coerceIn(0, line.end - line.start), true)
                        drawLine(
                            cursorColor.copy(alpha = cursorAlpha),
                            Offset(x, padYPx + line.top + 2f),
                            Offset(x, padYPx + line.top + line.height - 2f),
                            2.5f,
                        )
                    }
                }
                // Selection handles.
                if (!value.selection.collapsed) {
                    for ((hi, original) in listOf(value.selection.start, value.selection.end).withIndex()) {
                        handlePos(original, upstream = hi == 0)?.let { p ->
                            drawLine(cursorColor, Offset(p.x, p.y - lineHeightPx), p, 2.5f)
                            drawCircle(cursorColor, 9.dp.toPx(), Offset(p.x, p.y + 7.dp.toPx()))
                        }
                    }
                }
            }
            // Floats sit over the canvas at their insertion line; they take
            // their own touches, the text beside/above/below stays tappable.
            exclusions.indices.forEach { index ->
                mediaSlot(index, padYPx + (flow.exclusionTops.getOrNull(index) ?: 0f))
            }
            if (value.text.isEmpty() && placeholder != null) {
                Box(Modifier.fillMaxWidth()) { placeholder() }
            }
        }
    }
}

private class FlowLayout(
    val lines: List<FlowLine>,
    /** Top of each exclusion (same order as input), text coordinates. */
    val exclusionTops: List<Float>,
    /** Height of the flow: max of text bottom and float bottoms. */
    val heightPx: Float,
)

private class ActiveExclusion(val top: Float, val bottom: Float, val widthPx: Int, val mediaOnRight: Boolean)

/**
 * Break [text] into visual lines around floating exclusions. A float
 * activates on the line containing its insertion offset (that line and
 * the ones beside the float narrow; its top aligns to that line), lines
 * before it stay full width, and below its bottom the flow is full width
 * again. Same-side floats stack instead of overlapping.
 */
private fun breakFlowLines(
    measurer: androidx.compose.ui.text.TextMeasurer,
    text: AnnotatedString,
    style: TextStyle,
    contentWidth: Int,
    exclusions: List<WrapExclusion>,
    padXPx: Float,
    lineHeightPx: Float,
): FlowLayout {
    val lines = ArrayList<FlowLine>()
    val tops = FloatArray(exclusions.size) { Float.NaN }
    val pending = exclusions.indices.sortedBy { exclusions[it].insertionOffset }.toMutableList()
    val active = ArrayList<ActiveExclusion>()
    var leftStackBottom = 0f
    var rightStackBottom = 0f
    val kindBeside = com.zilo1002.cangxia.data.MediaWrapLayout.FlowKind.BESIDE
    val kindBlock = com.zilo1002.cangxia.data.MediaWrapLayout.FlowKind.BLOCK
    val kindBehind = com.zilo1002.cangxia.data.MediaWrapLayout.FlowKind.BEHIND

    fun geometry(): Pair<Float, Int> {
        var leftW = 0
        var rightW = 0
        for (a in active) {
            if (a.mediaOnRight) rightW = maxOf(rightW, a.widthPx) else leftW = maxOf(leftW, a.widthPx)
        }
        val avail = (contentWidth - leftW - rightW).coerceAtLeast(48)
        return (padXPx + leftW) to avail
    }

    // Measure one visual line at [pos] with [avail] width, never past
    // [maxEnd] (a BLOCK float's insertion cuts the line there): end offset
    // (exclusive, before any hard break), height, layout (null if empty).
    fun measureLine(pos: Int, avail: Int, maxEnd: Int = text.length): Triple<Int, Float, TextLayoutResult?> {
        if (pos >= text.length || pos >= maxEnd || text.text[pos] == '\n') return Triple(pos, lineHeightPx, null)
        val layout = measurer.measure(
            text = text.subSequence(pos, maxEnd),
            style = style,
            constraints = Constraints(maxWidth = avail),
            maxLines = 1,
        )
        var end = pos + layout.getLineEnd(0)
        val nl = text.text.indexOf('\n', pos)
        if (nl in pos until end) end = nl
        if (end <= pos) end = pos + 1
        return Triple(end.coerceAtMost(maxEnd), maxOf(layout.size.height.toFloat(), lineHeightPx * 0.9f), layout)
    }

    var pos = 0
    var y = 0f
    while (true) {
        active.removeAll { it.bottom <= y }
        // Floats anchored at (or before) the current position activate
        // before the next line: BEHIND records its top and the flow runs
        // over it; BLOCK reserves its band — text above, picture, then
        // the SAME flow resumes below; BESIDE narrows from here down.
        var consumedBand = false
        val due = pending.filter { exclusions[it].insertionOffset <= pos }
        for (index in due) {
            val ex = exclusions[index]
            pending.remove(index)
            when (ex.kind) {
                kindBehind -> tops[index] = y
                kindBlock -> {
                    val top = maxOf(y, leftStackBottom, rightStackBottom)
                    tops[index] = top
                    y = top + ex.heightPx
                    leftStackBottom = maxOf(leftStackBottom, y)
                    rightStackBottom = maxOf(rightStackBottom, y)
                    consumedBand = true
                }
                else -> {
                    val top = maxOf(y, if (ex.mediaOnRight) rightStackBottom else leftStackBottom)
                    tops[index] = top
                    if (ex.mediaOnRight) rightStackBottom = top + ex.heightPx else leftStackBottom = top + ex.heightPx
                    if (ex.widthPx > 0 && ex.heightPx > 0) {
                        active += ActiveExclusion(top, top + ex.heightPx, ex.widthPx, ex.mediaOnRight)
                    }
                }
            }
        }
        if (consumedBand) continue
        if (pos >= text.length) {
            // Trailing empty line after a final hard break (or empty text):
            // it is a real line the cursor can sit on.
            if (text.text.endsWith("\n") || text.length == 0) {
                val (x2, avail2) = geometry()
                lines += FlowLine(pos, pos, y, x2, avail2, null, lineHeightPx)
                y += lineHeightPx
            }
            break
        }
        // Candidate line with only the already-active floats: a pending
        // BESIDE/BEHIND float whose insertion falls in this line activates
        // here; a pending BLOCK float inside the line cuts it at the
        // insertion point (text before it, band, text after — one flow).
        val (_, candidateAvail) = geometry()
        val blockCut = pending
            .filter { exclusions[it].kind == kindBlock && exclusions[it].insertionOffset > pos }
            .minOfOrNull { exclusions[it].insertionOffset }
        val candidate = measureLine(pos, candidateAvail, blockCut ?: text.length)
        val candidateEnd = candidate.first
        var activated = false
        val it = pending.iterator()
        while (it.hasNext()) {
            val index = it.next()
            val ex = exclusions[index]
            if (ex.kind == kindBlock) continue // handled at its cut, next pass
            val ins = ex.insertionOffset
            val inLine = ins in pos until candidateEnd ||
                ins == pos ||
                (ins == candidateEnd && (candidateEnd >= text.length || text.text[candidateEnd] == '\n'))
            if (!inLine) continue
            if (ex.kind == kindBehind) {
                tops[index] = y
            } else {
                val top = maxOf(y, if (ex.mediaOnRight) rightStackBottom else leftStackBottom)
                tops[index] = top
                if (ex.mediaOnRight) rightStackBottom = top + ex.heightPx else leftStackBottom = top + ex.heightPx
                if (ex.widthPx > 0 && ex.heightPx > 0) {
                    active += ActiveExclusion(top, top + ex.heightPx, ex.widthPx, ex.mediaOnRight)
                }
            }
            it.remove()
            activated = true
        }
        val (x, avail) = geometry()
        val (end, height, layout) = if (activated) measureLine(pos, avail, blockCut ?: text.length) else candidate
        lines += FlowLine(pos, end, y, x, avail, layout, height)
        y += height
        // Advance past the line and its hard break, if any. A block cut
        // landing exactly at the line end activates on the next pass.
        pos = if (end < text.length && text.text[end] == '\n' && (blockCut == null || end < blockCut)) end + 1 else end
        if (pos > text.length) break
    }
    // Any float never reached (insertion past the end after an edit) sits
    // at the flow bottom rather than vanishing.
    for (index in pending) tops[index] = y
    val floatBottom = exclusions.indices.maxOfOrNull { (tops[it]) + exclusions[it].heightPx } ?: 0f
    return FlowLayout(lines, tops.toList(), maxOf(y, floatBottom))
}

/** Rect one flow line may paint in — its layout holds the whole remaining
 *  text, so painting must be clipped to this or following lines spill out
 *  as ghost text where the line width changes. Pure helper for tests. */
fun wrapLineClipRect(x: Float, top: Float, widthPx: Int, heightPx: Float): Rect =
    Rect(x, top, x + widthPx, top + heightPx)

/** Page scroll delta that brings a cursor line (window coords) back into
 *  the visible area with [marginPx] to spare; 0 when already visible.
 *  Same rule as the plain field's followCursor. Pure helper for tests. */
fun wrapCursorScrollDelta(
    cursorTop: Float,
    cursorBottom: Float,
    areaTop: Float,
    areaBottom: Float,
    marginPx: Float,
): Float = when {
    cursorBottom + marginPx > areaBottom -> cursorBottom + marginPx - areaBottom
    cursorTop - marginPx / 2 < areaTop -> cursorTop - marginPx / 2 - areaTop
    else -> 0f
}

/** Lines needed beside an exclusion — pure helper for tests/reporting. */
fun wrapBesideLineCount(exclusionHeightPx: Int, lineHeightPx: Float): Int =
    if (exclusionHeightPx <= 0 || lineHeightPx <= 0f) 0 else ceil(exclusionHeightPx / lineHeightPx).toInt()

/**
 * Text width of a wrap flow inside a box [fullWidthPx] wide. The reader
 * passes a 0 inset (its plain text spans the whole paper width), so a
 * picture joining the flow leaves the text width — and the paper size
 * it sits on, A3/A4/A5/原版输出 alike — exactly as it was without one.
 */
fun wrapFlowContentWidthPx(fullWidthPx: Int, horizontalPadPx: Float): Int =
    (fullWidthPx - horizontalPadPx * 2).toInt().coerceAtLeast(1)

/**
 * Read-only twin of [WrapTextField] for the reader: the same one-flow
 * line breaking (before / beside / below each float), drawn on canvas.
 * Search matches highlight in merged-text coordinates; a tap on a ☐ / ○
 * ticks it (merged offset). Canvas text is not selectable — the reader's
 * copy-full-text still works; long-press selection inside a wrap run is
 * the named limit of this rendering.
 */
@Composable
fun WrapFlowText(
    text: String,
    textStyle: TextStyle,
    firstLine: Int,
    align: com.zilo1002.cangxia.data.LineAlign,
    para: com.zilo1002.cangxia.data.ParaStyle,
    exclusions: List<WrapExclusion>,
    matches: List<IntRange> = emptyList(),
    currentMatch: Int = -1,
    onCurrentMatchTop: ((Float) -> Unit)? = null,
    onToggleChoice: ((Int) -> Unit)? = null,
    mediaSlot: @Composable BoxScope.(Int, Float) -> Unit,
    modifier: Modifier = Modifier,
    /** See [WrapTextField]: match the surrounding plain text inset (reader ParaText: 0). */
    horizontalPadDp: Dp = 16.dp,
    verticalPadDp: Dp = 16.dp,
) {
    val density = LocalDensity.current
    val measurer = rememberTextMeasurer()
    val soft = isSoftPaper(textStyle.color)
    val transformed = remember(text, firstLine, align, para, soft) {
        formattedTransformed(text, firstLine, 0, align, para, soft)
    }
    val padXPx = with(density) { horizontalPadDp.toPx() }
    val padYPx = with(density) { verticalPadDp.toPx() }
    val lineHeightPx = with(density) {
        val lh = textStyle.lineHeight
        if (lh.isSp) lh.toPx() else textStyle.fontSize.toPx() * 1.5f
    }.coerceAtLeast(1f)
    BoxWithConstraints(modifier.fillMaxWidth()) {
        val fullWidthPx = with(density) { maxWidth.toPx() }.toInt().coerceAtLeast(1)
        val contentWidth = wrapFlowContentWidthPx(fullWidthPx, padXPx)
        val mapping = transformed.offsetMapping
        val drawnExclusions = exclusions.map {
            WrapExclusion(
                mapping.originalToTransformed(it.insertionOffset.coerceIn(0, text.length)),
                it.widthPx, it.heightPx, it.mediaOnRight, it.kind,
            )
        }
        val flow = remember(transformed, textStyle, contentWidth, drawnExclusions, lineHeightPx) {
            breakFlowLines(measurer, transformed.text, textStyle, contentWidth, drawnExclusions, padXPx, lineHeightPx)
        }
        val lines = flow.lines
        val totalHeightPx = flow.heightPx + padYPx * 2
        var coords by remember { mutableStateOf<androidx.compose.ui.layout.LayoutCoordinates?>(null) }
        if (currentMatch in matches.indices && onCurrentMatchTop != null) {
            val at = mapping.originalToTransformed(matches[currentMatch].first.coerceIn(0, text.length))
            val line = lines.lastOrNull { at >= it.start } ?: lines.firstOrNull()
            val c = coords
            androidx.compose.runtime.LaunchedEffect(currentMatch, matches, line?.top, c != null) {
                if (line != null && c != null && c.isAttached) {
                    onCurrentMatchTop(c.localToRoot(Offset(0f, padYPx + line.top)).y)
                }
            }
        }
        Box(
            Modifier.fillMaxWidth().height(with(density) { totalHeightPx.toDp() })
                .then(if (onCurrentMatchTop != null) Modifier.onGloballyPositioned { coords = it } else Modifier),
        ) {
            // 置底式： picture under the text, full opacity, same flow.
            exclusions.indices
                .filter { exclusions[it].kind == com.zilo1002.cangxia.data.MediaWrapLayout.FlowKind.BEHIND }
                .forEach { index ->
                    mediaSlot(index, padYPx + (flow.exclusionTops.getOrNull(index) ?: 0f))
                }
            Canvas(
                Modifier.fillMaxWidth().height(with(density) { totalHeightPx.toDp() })
                    .then(if (onToggleChoice == null) Modifier else Modifier.pointerInput(lines, text) {
                        detectTapGestures { pos ->
                            val y = pos.y - padYPx
                            val line = lines.minByOrNull { kotlin.math.abs((it.top + it.height / 2) - y) }
                                ?: return@detectTapGestures
                            val layout = line.layout ?: return@detectTapGestures
                            val localX = (pos.x - line.x).coerceIn(0f, line.width.toFloat())
                            val drawn = line.start + layout.getOffsetForPosition(Offset(localX, line.height / 2))
                            val original = mapping.transformedToOriginal(drawn.coerceIn(line.start, line.end))
                            if (original < text.length &&
                                com.zilo1002.cangxia.data.ChoiceMarks.isChoice(text[original]) &&
                                (original == 0 || text[original - 1] == '\n')
                            ) onToggleChoice(original)
                        }
                    }),
            ) {
                var bodyLine = firstLine
                var countedTo = 0
                for (line in lines) {
                    val originalStart = mapping.transformedToOriginal(line.start)
                    while (countedTo < originalStart) {
                        if (countedTo < text.length && text[countedTo] == '\n') bodyLine++
                        countedTo++
                    }
                    para.backgrounds[bodyLine]?.let { hex ->
                        drawRoundRect(
                            color = paragraphColorOf(hex, soft),
                            topLeft = Offset(line.x - 6.dp.toPx(), padYPx + line.top),
                            size = Size(line.width + 12.dp.toPx(), line.height),
                            cornerRadius = androidx.compose.ui.geometry.CornerRadius(8.dp.toPx()),
                        )
                    }
                    if (line.layout != null && matches.isNotEmpty()) {
                        matches.forEachIndexed { i, range ->
                            val s = maxOf(mapping.originalToTransformed(range.first.coerceIn(0, text.length)), line.start)
                            val e = minOf(mapping.originalToTransformed((range.last + 1).coerceIn(0, text.length)), line.end)
                            if (e > s) {
                                val x1 = line.x + line.layout.getHorizontalPosition(s - line.start, true)
                                val x2 = line.x + line.layout.getHorizontalPosition(e - line.start, true)
                                drawRect(
                                    if (i == currentMatch) SearchCurrentColor else SearchMatchColor,
                                    Offset(minOf(x1, x2), padYPx + line.top),
                                    Size(kotlin.math.abs(x2 - x1), line.height),
                                )
                            }
                        }
                    }
                    line.layout?.let { layout ->
                        // Same spill guard as the editor: clip to the line.
                        val clip = wrapLineClipRect(line.x, padYPx + line.top, line.width, line.height)
                        clipRect(clip.left, clip.top, clip.right, clip.bottom) {
                            translate(left = line.x, top = padYPx + line.top) {
                                drawText(layout)
                                paintChoiceMarks(layout, textStyle.color)
                            }
                        }
                    }
                }
            }
            exclusions.indices
                .filter { exclusions[it].kind != com.zilo1002.cangxia.data.MediaWrapLayout.FlowKind.BEHIND }
                .forEach { index ->
                    mediaSlot(index, padYPx + (flow.exclusionTops.getOrNull(index) ?: 0f))
                }
        }
    }
}
