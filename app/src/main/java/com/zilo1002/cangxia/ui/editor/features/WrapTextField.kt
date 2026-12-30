package com.zilo1002.cangxia.ui.editor.features

import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.detectDragGesturesAfterLongPress
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.runtime.Composable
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
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.input.pointer.pointerInput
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
import androidx.compose.ui.unit.dp
import kotlin.math.ceil

/**
 * Continuous wrap editor （四周式/紧密式/表格旁写）: ONE text field holds the whole
 * following segment — one text state, cursor, selection and IME session.
 * Lines are broken with a per-line available width: while a line's top is
 * above the floating media/table bottom it is narrowed and offset to the
 * free side; below the media it returns to full width. There is no
 * beside/below split, so cursor, selection, delete and paragraphs cross
 * the media-bottom boundary seamlessly and reflow never moves the cursor
 * offset. 紧密式 uses gap 0 against the media rectangle; no alpha contour
 * profile is available for stored pictures, so contour following is
 * rectangle-tight (named in the delivery report, not faked).
 */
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
    /** Floating media/table exclusion: width incl. gap, height, side. */
    exclusionWidthPx: Int,
    exclusionHeightPx: Int,
    mediaOnRight: Boolean,
    cursorColor: Color,
    selectionColor: Color,
    placeholder: (@Composable () -> Unit)? = null,
    onToggleChoice: ((Int) -> Unit)? = null,
    modifier: Modifier = Modifier,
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
    val padPx = with(density) { 16.dp.toPx() }
    val lineHeightPx = with(density) {
        val lh = textStyle.lineHeight
        if (lh.isSp) lh.toPx() else textStyle.fontSize.toPx() * 1.5f
    }.coerceAtLeast(1f)

    BoxWithConstraints(modifier.fillMaxWidth()) {
        val fullWidthPx = with(density) { maxWidth.toPx() }.toInt().coerceAtLeast(1)
        val contentWidth = (fullWidthPx - padPx * 2).toInt().coerceAtLeast(1)
        val lines = remember(transformed, textStyle, contentWidth, exclusionWidthPx, exclusionHeightPx, mediaOnRight, lineHeightPx) {
            breakFlowLines(measurer, transformed.text, textStyle, contentWidth, exclusionWidthPx, exclusionHeightPx, mediaOnRight, padPx, lineHeightPx)
        }
        val textHeight = (lines.lastOrNull()?.let { it.top + it.height } ?: lineHeightPx)
        val totalHeightPx = maxOf(textHeight, exclusionHeightPx.toFloat()) + padPx * 2
        val mapping = transformed.offsetMapping
        fun toDrawn(original: Int) = mapping.originalToTransformed(original.coerceIn(0, value.text.length))
        fun toOriginal(drawn: Int) = mapping.transformedToOriginal(drawn.coerceIn(0, transformed.text.length))

        fun offsetAt(pos: Offset): Int {
            val y = pos.y - padPx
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
                offset = Offset(padPx, padPx + (startLine?.top ?: 0f)),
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
        fun handlePos(original: Int): Offset? {
            val drawn = toDrawn(original)
            val line = lines.lastOrNull { drawn >= it.start } ?: return null
            val layout = line.layout
            val x = if (layout == null) line.x else line.x + layout.getHorizontalPosition((drawn - line.start).coerceIn(0, line.end - line.start), true)
            return Offset(x, padPx + line.top + line.height)
        }

        val blink = rememberInfiniteTransition(label = "wrapCursor")
        val cursorAlpha by blink.animateFloat(
            initialValue = 1f, targetValue = 0f,
            animationSpec = infiniteRepeatable(tween(530), RepeatMode.Reverse), label = "wrapCursorAlpha",
        )

        Box(Modifier.fillMaxWidth().height(with(density) { totalHeightPx.toDp() })) {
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
                            val hs = handlePos(sel.start)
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
                            topLeft = Offset(line.x - 6.dp.toPx(), padPx + line.top),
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
                            drawRect(selectionColor, Offset(minOf(x1, x2), padPx + line.top), Size(kotlin.math.abs(x2 - x1), line.height))
                        }
                    }
                    line.layout?.let { layout ->
                        translate(left = line.x, top = padPx + line.top) {
                            drawText(layout)
                            paintChoiceMarks(layout, textStyle.color)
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
                            drawLine(cursorColor, Offset(x1, padPx + line.top + line.height - 2f), Offset(x2, padPx + line.top + line.height - 2f), 2f)
                        }
                    }
                }
                // Cursor.
                if (focused && value.selection.collapsed) {
                    val drawn = toDrawn(value.selection.start)
                    val line = lines.lastOrNull { drawn >= it.start } ?: lines.firstOrNull()
                    if (line != null) {
                        val x = if (line.layout == null) line.x
                        else line.x + line.layout.getHorizontalPosition((drawn - line.start).coerceIn(0, line.end - line.start), true)
                        drawLine(
                            cursorColor.copy(alpha = cursorAlpha),
                            Offset(x, padPx + line.top + 2f),
                            Offset(x, padPx + line.top + line.height - 2f),
                            2.5f,
                        )
                    }
                }
                // Selection handles.
                if (!value.selection.collapsed) {
                    for (original in listOf(value.selection.start, value.selection.end)) {
                        handlePos(original)?.let { p ->
                            drawLine(cursorColor, Offset(p.x, p.y - lineHeightPx), p, 2.5f)
                            drawCircle(cursorColor, 9.dp.toPx(), Offset(p.x, p.y + 7.dp.toPx()))
                        }
                    }
                }
            }
            if (value.text.isEmpty() && placeholder != null) {
                Box(Modifier.fillMaxWidth()) { placeholder() }
            }
        }
    }
}

private fun breakFlowLines(
    measurer: androidx.compose.ui.text.TextMeasurer,
    text: AnnotatedString,
    style: TextStyle,
    contentWidth: Int,
    exclusionWidthPx: Int,
    exclusionHeightPx: Int,
    mediaOnRight: Boolean,
    padPx: Float,
    lineHeightPx: Float,
): List<FlowLine> {
    val lines = ArrayList<FlowLine>()
    var pos = 0
    var y = 0f
    while (true) {
        val beside = y < exclusionHeightPx && exclusionWidthPx > 0
        val avail = com.zilo1002.cangxia.data.MediaWrapLayout.flowLineWidth(contentWidth, exclusionWidthPx, y, exclusionHeightPx)
        val x = if (beside && !mediaOnRight) padPx + exclusionWidthPx else padPx
        if (pos >= text.length) {
            lines += FlowLine(pos, pos, y, x, avail, null, lineHeightPx)
            break
        }
        if (text.text[pos] == '\n') {
            lines += FlowLine(pos, pos, y, x, avail, null, lineHeightPx)
            pos++
            y += lineHeightPx
            if (pos > text.length) break
            continue
        }
        val slice = text.subSequence(pos, text.length)
        val layout = measurer.measure(
            text = slice,
            style = style,
            constraints = Constraints(maxWidth = avail),
            maxLines = 1,
        )
        var end = pos + layout.getLineEnd(0)
        // A hard break inside the measured line ends the visual line there.
        val nl = text.text.indexOf('\n', pos)
        if (nl in pos until end) end = nl
        if (end <= pos) end = pos + 1
        val height = maxOf(layout.size.height.toFloat(), lineHeightPx * 0.9f)
        lines += FlowLine(pos, end, y, x, avail, layout, height)
        pos = end
        y += height
        if (pos >= text.length) {
            if (text.text.endsWith("\n")) {
                val b2 = y < exclusionHeightPx && exclusionWidthPx > 0
                val a2 = com.zilo1002.cangxia.data.MediaWrapLayout.flowLineWidth(contentWidth, exclusionWidthPx, y, exclusionHeightPx)
                val x2 = if (b2 && !mediaOnRight) padPx + exclusionWidthPx else padPx
                lines += FlowLine(pos, pos, y, x2, a2, null, lineHeightPx)
            }
            break
        }
        if (text.text[pos] == '\n') {
            // The break belongs to the line just laid out; consume it here so
            // the next visual line starts after it (no phantom empty line).
            pos++
            if (pos >= text.length) {
                val b2 = y < exclusionHeightPx && exclusionWidthPx > 0
                val a2 = com.zilo1002.cangxia.data.MediaWrapLayout.flowLineWidth(contentWidth, exclusionWidthPx, y, exclusionHeightPx)
                val x2 = if (b2 && !mediaOnRight) padPx + exclusionWidthPx else padPx
                lines += FlowLine(pos, pos, y, x2, a2, null, lineHeightPx)
                break
            }
        }
    }
    return lines
}

/** Lines needed beside an exclusion — pure helper for tests/reporting. */
fun wrapBesideLineCount(exclusionHeightPx: Int, lineHeightPx: Float): Int =
    if (exclusionHeightPx <= 0 || lineHeightPx <= 0f) 0 else ceil(exclusionHeightPx / lineHeightPx).toInt()
