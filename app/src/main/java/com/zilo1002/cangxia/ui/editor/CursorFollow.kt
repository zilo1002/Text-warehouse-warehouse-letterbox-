package com.zilo1002.cangxia.ui.editor

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.relocation.BringIntoViewRequester
import androidx.compose.foundation.relocation.bringIntoViewRequester
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.foundation.ScrollState
import androidx.compose.foundation.gestures.animateScrollBy
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.layout.LayoutCoordinates
import androidx.compose.ui.layout.boundsInWindow
import androidx.compose.ui.layout.onGloballyPositioned
import kotlinx.coroutines.delay

/** 2.3.2: the editor's page scroll and its visible area (above the keyboard + toolbar), for [followCursor]. */
class EditorScrollRef(val scroll: ScrollState, val viewport: () -> LayoutCoordinates?)

val LocalEditorScroll = staticCompositionLocalOf<EditorScrollRef?> { null }

/**
 * 2.2.9: while the writer types or deletes, the line with the cursor is scrolled into view (above the keyboard and
 * the toolbar), so the cursor never hides below them. Only edits move the page — a tap that just places the cursor
 * does not. [layout] gives the field's own text layout when it has one; otherwise the cursor's line is measured.
 */
@OptIn(ExperimentalFoundationApi::class)
@Composable
fun Modifier.followCursor(
    value: TextFieldValue,
    style: TextStyle,
    transformation: VisualTransformation = VisualTransformation.None,
    padH: Dp = 16.dp,
    padV: Dp = 16.dp,
    layout: (() -> TextLayoutResult?)? = null,
): Modifier {
    val requester = remember { BringIntoViewRequester() }
    var focused by remember { mutableStateOf(false) }
    var widthPx by remember { mutableIntStateOf(0) }
    val measurer = rememberTextMeasurer()
    val density = LocalDensity.current
    val last = remember { arrayOf<String?>(null) }
    val fieldCoords = remember { arrayOfNulls<LayoutCoordinates>(1) }
    val page = LocalEditorScroll.current
    LaunchedEffect(value.text) {
        val previous = last[0]
        last[0] = value.text
        if (previous == null || previous == value.text || !focused) return@LaunchedEffect
        delay(32) // the new layout lands first
        val h = with(density) { padH.toPx() }
        val v = with(density) { padV.toPx() }
        val margin = with(density) { 28.dp.toPx() }
        val transformed = runCatching { transformation.filter(AnnotatedString(value.text)) }.getOrNull() ?: return@LaunchedEffect
        val at = runCatching { transformed.offsetMapping.originalToTransformed(value.selection.end) }.getOrDefault(value.selection.end)
        val cursor: Rect = layout?.invoke()?.let { l ->
            runCatching { l.getCursorRect(at.coerceIn(0, l.layoutInput.text.length)) }.getOrNull()
        } ?: run {
            val maxW = (widthPx - 2 * h).toInt()
            if (maxW <= 0) return@LaunchedEffect
            val upTo = transformed.text.subSequence(0, at.coerceIn(0, transformed.text.length))
            val r = runCatching { measurer.measure(upTo, style, constraints = Constraints(maxWidth = maxW)) }.getOrNull() ?: return@LaunchedEffect
            val line = (r.lineCount - 1).coerceAtLeast(0)
            Rect(0f, r.getLineTop(line), 1f, r.getLineBottom(line))
        }
        // 2.3.2: measure the cursor against the page's visible area and scroll the page itself — the generic
        // bring-into-view did not move the page on her phone. Falls back to it outside the editor page.
        val field = fieldCoords[0]?.takeIf { it.isAttached }
        val view = page?.viewport?.invoke()
        if (page != null && field != null && view != null) {
            val top = field.localToWindow(Offset(0f, cursor.top + v)).y
            val bottom = field.localToWindow(Offset(0f, cursor.bottom + v)).y
            val area = view.boundsInWindow()
            val delta = when {
                bottom + margin > area.bottom -> bottom + margin - area.bottom
                top - margin / 2 < area.top -> top - margin / 2 - area.top
                else -> 0f
            }
            if (delta != 0f) runCatching { page.scroll.animateScrollBy(delta) }
        } else {
            runCatching { requester.bringIntoView(Rect(cursor.left + h, cursor.top + v - margin / 2, cursor.right + h + 1f, cursor.bottom + v + margin)) }
        }
    }
    return this
        .bringIntoViewRequester(requester)
        .onFocusChanged { focused = it.isFocused || it.hasFocus }
        .onSizeChanged { widthPx = it.width }
        .onGloballyPositioned { fieldCoords[0] = it }
}
