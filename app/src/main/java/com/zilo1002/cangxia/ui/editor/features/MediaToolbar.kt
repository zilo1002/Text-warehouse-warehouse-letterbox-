package com.zilo1002.cangxia.ui.editor.features
import com.zilo1002.cangxia.ui.theme.ThemeText
import com.zilo1002.cangxia.ui.theme.OutlinedThemeIcon

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.calculateZoom
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.FitScreen
import androidx.compose.material.icons.filled.MoreHoriz
import androidx.compose.material.icons.filled.RotateRight
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.ZoomIn
import androidx.compose.material.icons.filled.ZoomOut
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.LayoutCoordinates
import androidx.compose.ui.layout.boundsInWindow
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntRect
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Popup
import androidx.compose.ui.window.PopupPositionProvider
import androidx.compose.ui.window.PopupProperties
import com.zilo1002.cangxia.R
import com.zilo1002.cangxia.data.MediaLayout
import com.zilo1002.cangxia.data.MediaTools
import com.zilo1002.cangxia.data.MediaWrap
import com.zilo1002.cangxia.util.tr
import com.zilo1002.cangxia.ui.theme.CangxiaPalettes

/*
 * 1.6.7: tap a picture / video in the editor and a toolbar floats right next to it:
 *   适应 · 放大 · 缩小 · 旋转 · 删除 · 左 · 右 · 更多 (相框、说明), ✕ in its top-right corner closes it.
 * A tap anywhere else in the editor closes it too. The 🔍 in the picture's corner opens it full screen.
 */

/*
 * 1.6.7: the toolbar follows the interface palette (设置 → 界面颜色) and changes with it:
 * light palettes = deep accent bar with paper-coloured icons; dark palettes = light accent bar with dark ink.
 * These read snapshot state, so switching the palette recolours an open toolbar at once.
 */
internal val MediaToolbarColor: Color
    get() = CangxiaPalettes.current.let { if (it.isDark) it.accent else it.accentDark }
internal val MediaToolbarOnColor: Color
    get() = CangxiaPalettes.current.let { if (it.isDark) CangxiaDarkOnAccentInk else it.paper }
private val CangxiaDarkOnAccentInk = Color(0xFF211C12)

/** One editable picture / video, with the selection outline, the corner magnifier and the floating toolbar. */
@Composable
fun EditableMedia(
    isVideo: Boolean,
    fileName: String,
    /** 2.5.1.1: a GIF plays animated (and can wrap); pictures and videos keep their blocks. */
    isGif: Boolean = false,
    layout: MediaLayout,
    rotation: Float,
    selected: Boolean,
    captionColor: Color,
    onSelect: () -> Unit,
    onClose: () -> Unit,
    /** The picture's layout coordinates (taps inside the selected picture don't close the toolbar). */
    onPositioned: (LayoutCoordinates) -> Unit,
    onLayoutChange: (MediaLayout) -> Unit,
    onRotationChange: (Float) -> Unit,
    onDelete: () -> Unit,
    /** 2.5.1.2: fill the caller's wrap-pairing cell instead of shrinking by width again. */
    fillWidth: Boolean = false,
) {
    var showMore by remember { mutableStateOf(false) }
    var showFull by remember { mutableStateOf(false) }
    var mediaSize by remember { mutableStateOf(IntSize.Zero) }
    val shape = mediaShape(layout)
    Box(Modifier.fillMaxWidth().padding(vertical = 6.dp)) {
        LaidOutMedia(
            spec = layout,
            captionColor = captionColor,
            onTap = onSelect,
            rotation = rotation,
            fillWidth = fillWidth,
            overlay = {
                Box(
                    Modifier.matchParentSize()
                        .onSizeChanged { mediaSize = it }
                        .onGloballyPositioned { onPositioned(it) }
                        .then(if (selected) Modifier.border(2.dp, MediaToolbarColor, shape) else Modifier)
                        // 2.5.1.1: while selected, this picture / GIF can be sized with the fingers
                        // directly (two-finger pinch, or a one-finger drag: down-right bigger,
                        // up-left smaller) through the same width ladder as the toolbar buttons.
                        // Unselected it never intercepts a touch: taps still select, text and page
                        // scrolling are untouched.
                        .then(if (selected) Modifier.mediaResizeGestures(layout, onLayoutChange) else Modifier),
                )
                MagnifierBadge(Modifier.align(Alignment.TopEnd)) { showFull = true }
                if (selected) {
                    MediaToolbarPopup(
                        // Toolbar sits BELOW the picture and its width follows the
                        // picture's rendered width in every mode (Jin 2026-12-30:
                        // 图片下方悬浮工具栏不随着图片的大小而改变) — in wrap modes
                        // that also keeps it inside the picture column, never over
                        // the picture or the beside text.
                        imageWidthPx = mediaSize.width,
                        layout = layout,
                        onFit = { onLayoutChange(MediaTools.fit(layout)); onRotationChange(0f) },
                        onZoomIn = { onLayoutChange(MediaTools.zoomIn(layout)) },
                        onZoomOut = { onLayoutChange(MediaTools.zoomOut(layout)) },
                        onRotate = { onRotationChange(MediaTools.rotate(rotation)) },
                        onDelete = { onClose(); onDelete() },
                        onLeft = { onLayoutChange(MediaTools.moveLeft(layout)) },
                        onRight = { onLayoutChange(MediaTools.moveRight(layout)) },
                        onMore = { showMore = true },
                        onClose = onClose,
                    )
                }
            },
        ) {
            // 2.5.1.1 置底式 in the editor: the media itself sits dimmed under where the text will
            // flow over it in the reader; its selection outline and toolbar stay full strength.
            Box(Modifier.graphicsLayer(alpha = if (!isVideo && layout.wrap == MediaWrap.BEHIND) .45f else 1f)) {
                if (isVideo) VideoBlock(fileName = fileName, onDelete = null, shape = shape,
                    fixedHeight = layout.isDefault || layout.widthFraction == 1f, onSurfaceTap = onSelect)
                else if (isGif) GifBlock(fileName = fileName, onDelete = null, shape = shape)
                else PhotoBlock(fileName = fileName, onDelete = null, shape = shape)
            }
        }
    }
    if (showMore) {
        MediaLayoutSheet(layout = layout, isVideo = isVideo, isGif = isGif, showWrap = !isVideo, onChange = onLayoutChange, onDismiss = { showMore = false })
    }
    if (showFull) {
        if (isVideo) FullscreenVideoPlayer(fileName) { showFull = false }
        else if (isGif) FullscreenGifViewer(fileName) { showFull = false }
        else FullscreenPhotoViewer(fileName) { showFull = false }
    }
}

/**
 * Finger sizing for the selected picture / GIF / video (2.5.1.1): a two-finger pinch scales by the
 * fingers' spread, a one-finger drag scales by how far it travels down-right (bigger) or up-left
 * (smaller) from where it landed. Both turn into whole [MediaTools.zoomSteps] from the layout the
 * gesture started on, so the size saved is exactly a toolbar size and reopening the letter keeps
 * it. Only attached while selected, so an unselected block still taps-to-select and the page
 * scrolls normally.
 */
private fun Modifier.mediaResizeGestures(
    layout: MediaLayout,
    onLayoutChange: (MediaLayout) -> Unit,
): Modifier = composed {
    val currentLayout by rememberUpdatedState(layout)
    val change by rememberUpdatedState(onLayoutChange)
    pointerInput(Unit) {
        val slop = viewConfiguration.touchSlop
        awaitEachGesture {
            // Do NOT consume the down: a vertical drag starting on the selected
            // picture must scroll the editor page (consuming in Initial made
            // scrolling stiff/stuck after inserting a picture, Jin 2026-12-30).
            // Decide after touch slop: vertical-dominant = page scroll (release,
            // consume nothing); pinch or diagonal/horizontal = resize.
            val down = awaitFirstDown(requireUnconsumed = false, pass = PointerEventPass.Initial)
            val startLayout = currentLayout
            var cumulative = 1f
            var multi = false
            var decided = false
            var pressedNow = true
            while (pressedNow) {
                val event = awaitPointerEvent(PointerEventPass.Initial)
                val pressed = event.changes.count { it.pressed }
                if (pressed >= 2) {
                    multi = true
                    decided = true
                    cumulative = MediaTools.pinchCumulative(cumulative, event.calculateZoom())
                    change(MediaTools.zoomSteps(startLayout, cumulative))
                    event.changes.forEach { if (it.pressed) it.consume() }
                } else if (!multi && pressed == 1) {
                    val ch = event.changes.firstOrNull { it.id == down.id }
                    if (ch != null) {
                        val d = ch.position - down.position
                        if (!decided && d.getDistance() > slop) {
                            if (kotlin.math.abs(d.y) > kotlin.math.abs(d.x) * 1.5f) {
                                // Vertical scroll intent: hands off entirely.
                                return@awaitEachGesture
                            }
                            decided = true
                        }
                        if (decided) {
                            ch.consume()
                            change(MediaTools.zoomSteps(startLayout, MediaTools.dragFactor(d.x, d.y)))
                        }
                    }
                }
                pressedNow = event.changes.any { it.pressed }
            }
        }
    }
}

@Composable
private fun MagnifierBadge(modifier: Modifier, onClick: () -> Unit) {
    val label = tr(R.string.media_view_large)
    Box(
        modifier
            .padding(6.dp)
            .size(30.dp)
            .background(Color(0x66000000), CircleShape)
            .clickable(onClick = onClick)
            .semantics { contentDescription = label },
        contentAlignment = Alignment.Center,
    ) {
        Icon(Icons.Filled.Search, contentDescription = null, tint = Color.White, modifier = Modifier.size(18.dp))
    }
}

/**
 * Toolbar container width for a picture rendered [imageWidthPx] wide: exactly
 * the picture's width (wider picture = wider bar, narrower = narrower, icons
 * scroll horizontally inside it), clamped only so the bar keeps [marginPx]
 * clear of both screen edges. No minimum floor: a floor would spill over the
 * beside text in wrap modes, and the smallest picture (25% column) still
 * leaves a scrollable bar. 0 = not measured yet.
 */
internal fun mediaToolbarWidthPx(imageWidthPx: Int, windowWidthPx: Int, marginPx: Int): Int =
    imageWidthPx.coerceIn(0, (windowWidthPx - 2 * marginPx).coerceAtLeast(0))

/**
 * Toolbar BELOW the picture (Jin 2026-12-30: 不压在图片上), as wide as the
 * picture itself, so it covers neither the picture nor the beside text.
 * Only when there is no room below does it go above the picture — still
 * never on it. [marginPx] keeps it clear of the screen edges when a
 * full-bleed picture is wider than the screen minus margins.
 */
internal class BelowAnchor(private val gapPx: Int, private val marginPx: Int = 0) : PopupPositionProvider {
    override fun calculatePosition(anchorBounds: IntRect, windowSize: IntSize, layoutDirection: LayoutDirection, popupContentSize: IntSize): IntOffset {
        val maxX = (windowSize.width - popupContentSize.width).coerceAtLeast(0)
        val loX = marginPx.coerceAtMost(maxX)
        val hiX = (windowSize.width - marginPx - popupContentSize.width).coerceIn(loX, maxX)
        // Same width as the picture: edges line up with it. Narrower only
        // when screen-clamped: centre on the picture, inside the margins.
        val x = if (popupContentSize.width <= anchorBounds.width) {
            (anchorBounds.left + (anchorBounds.width - popupContentSize.width) / 2).coerceIn(loX, hiX)
        } else anchorBounds.left.coerceIn(loX, hiX)
        val below = anchorBounds.bottom + gapPx
        val above = anchorBounds.top - gapPx - popupContentSize.height
        val y = when {
            below + popupContentSize.height <= windowSize.height -> below
            above >= 0 -> above
            else -> below.coerceAtMost((windowSize.height - popupContentSize.height).coerceAtLeast(0))
        }
        return IntOffset(x, y)
    }
}

@Composable
private fun MediaToolbarPopup(
    /** The picture's rendered width (px); the toolbar takes exactly this width. 0 = not measured yet. */
    imageWidthPx: Int = 0,
    layout: MediaLayout,
    onFit: () -> Unit,
    onZoomIn: () -> Unit,
    onZoomOut: () -> Unit,
    onRotate: () -> Unit,
    onDelete: () -> Unit,
    onLeft: () -> Unit,
    onRight: () -> Unit,
    onMore: () -> Unit,
    onClose: () -> Unit,
) {
    val density = LocalDensity.current
    val gap = with(density) { 6.dp.roundToPx() }
    val margin = with(density) { 8.dp.roundToPx() }
    val provider = remember(gap, margin) { BelowAnchor(gap, margin) }
    // Exact width, not a cap: widthIn(max=…) left the bar at its intrinsic
    // ~8-icon width whenever the picture was wider than that, and the
    // non-wrap modes passed no width at all, so the bar never followed the
    // picture size. Clamped to the window (screenWidthDp tracks the app
    // window, incl. split screen) minus margins for full-bleed pictures.
    val windowWidthPx = with(density) { LocalConfiguration.current.screenWidthDp.dp.roundToPx() }
    val toolbarWidthPx = mediaToolbarWidthPx(imageWidthPx, windowWidthPx, margin)
    val toolbarWidth = with(density) { toolbarWidthPx.toDp() }
    // Not focusable: the keyboard and the text field under it keep working; outside taps are handled by the editor.
    Popup(popupPositionProvider = provider, onDismissRequest = onClose, properties = PopupProperties(focusable = false)) {
        MediaToolbar(layout, onFit, onZoomIn, onZoomOut, onRotate, onDelete, onLeft, onRight, onMore, onClose,
            // Unmeasured (0) keeps the intrinsic width for that one frame;
            // selection happens after layout, so the real width is in by then.
            modifier = if (toolbarWidthPx > 0) Modifier.width(toolbarWidth) else Modifier)
    }
}

@Composable
fun MediaToolbar(
    layout: MediaLayout,
    onFit: () -> Unit,
    onZoomIn: () -> Unit,
    onZoomOut: () -> Unit,
    onRotate: () -> Unit,
    onDelete: () -> Unit,
    onLeft: () -> Unit,
    onRight: () -> Unit,
    onMore: () -> Unit,
    onClose: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Box(modifier.padding(horizontal = 8.dp)) {
        Row(
            Modifier
                // Stretch to the container (= picture width) like the table
                // bar's fillMaxWidth; without it the row stays at its
                // intrinsic icon width. Icons scroll inside when narrower.
                .fillMaxWidth()
                .padding(top = 10.dp, end = 10.dp)
                .shadow(6.dp, RoundedCornerShape(10.dp))
                .background(MediaToolbarColor, RoundedCornerShape(10.dp))
                .horizontalScroll(rememberScrollState())
                .padding(horizontal = 4.dp, vertical = 2.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            ToolItem(Icons.Filled.FitScreen, tr(R.string.media_tool_fit), true, onFit)
            ToolItem(Icons.Filled.ZoomIn, tr(R.string.zoom_in), MediaTools.canZoomIn(layout), onZoomIn)
            ToolItem(Icons.Filled.ZoomOut, tr(R.string.zoom_out), MediaTools.canZoomOut(layout), onZoomOut)
            ToolItem(Icons.Filled.RotateRight, tr(R.string.media_tool_rotate), true, onRotate)
            ToolItem(Icons.Filled.Delete, tr(R.string.m2_media_delete), true, onDelete)
            ToolItem(Icons.AutoMirrored.Filled.ArrowBack, tr(R.string.media_tool_left), MediaTools.canMoveLeft(layout), onLeft)
            ToolItem(Icons.AutoMirrored.Filled.ArrowForward, tr(R.string.media_tool_right), MediaTools.canMoveRight(layout), onRight)
            ToolItem(Icons.Filled.MoreHoriz, tr(R.string.media_tool_more), true, onMore)
        }
        val closeLabel = tr(R.string.media_tool_close)
        Box(
            Modifier
                .align(Alignment.TopEnd)
                .size(24.dp)
                .background(CangxiaPalettes.current.paper, CircleShape)
                .border(1.dp, MediaToolbarColor, CircleShape)
                .clickable(onClick = onClose)
                .semantics { contentDescription = closeLabel },
            contentAlignment = Alignment.Center,
        ) {
            OutlinedThemeIcon(Icons.Filled.Close, contentDescription = null, tint = CangxiaPalettes.current.ink, background = CangxiaPalettes.current.paper, modifier = Modifier.size(16.dp))
        }
    }
}

@Composable
private fun ToolItem(icon: ImageVector, label: String, enabled: Boolean, onClick: () -> Unit) {
    val on = MediaToolbarOnColor
    val tint = if (enabled) on else on.copy(alpha = .38f)
    Column(
        Modifier
            .widthIn(min = 52.dp)
            .clickable(enabled = enabled, onClick = onClick)
            .padding(horizontal = 6.dp, vertical = 6.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        OutlinedThemeIcon(icon, contentDescription = null, tint = tint, background = MediaToolbarColor, modifier = Modifier.size(22.dp))
        ThemeText(label, color = tint, fontSize = 11.sp, textAlign = TextAlign.Center, maxLines = 1, backgroundForOutline = MediaToolbarColor)
    }
}

/**
 * Closes the media toolbar on any touch that starts outside the selected picture ([inside], window px).
 * Watches the initial pass, so the text field / button under the finger still gets its tap. The toolbar
 * itself is a popup window, so its own taps never reach here.
 */
/** Window bounds of a picture reported through [EditableMedia]'s onPositioned, or null once it left the screen tree. */
fun LayoutCoordinates.windowBoundsOrNull(): Rect? = if (isAttached) boundsInWindow() else null

fun Modifier.closeMediaToolbarOnOutsideTouch(active: Boolean, inside: () -> Rect?, onClose: () -> Unit): Modifier =
    if (!active) this else composed {
        var coordinates by remember { mutableStateOf<LayoutCoordinates?>(null) }
        val currentInside by rememberUpdatedState(inside)
        val currentClose by rememberUpdatedState(onClose)
        onGloballyPositioned { coordinates = it }.pointerInput(Unit) {
            awaitEachGesture {
                val down = awaitFirstDown(requireUnconsumed = false, pass = PointerEventPass.Initial)
                val where = coordinates?.takeIf { it.isAttached }?.localToWindow(down.position) ?: return@awaitEachGesture
                val bounds = currentInside()
                if (bounds == null || !bounds.contains(where)) currentClose()
            }
        }
    }
