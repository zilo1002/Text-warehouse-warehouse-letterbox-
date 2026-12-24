package com.zilo1002.cangxia.ui.editor.features
import com.zilo1002.cangxia.ui.theme.ThemeText
import com.zilo1002.cangxia.ui.theme.OutlinedThemeIcon

import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.waitForUpOrCancellation
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ScrollableTabRow
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRowDefaults
import androidx.compose.material3.TabRowDefaults.tabIndicatorOffset
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.LayoutCoordinates
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.zilo1002.cangxia.R
import com.zilo1002.cangxia.data.PlacedSticker
import com.zilo1002.cangxia.ui.theme.CangxiaAccentDark
import com.zilo1002.cangxia.ui.theme.CangxiaBorder
import com.zilo1002.cangxia.ui.theme.CangxiaInk
import com.zilo1002.cangxia.ui.theme.CangxiaMuted
import com.zilo1002.cangxia.ui.theme.CangxiaPaper
import com.zilo1002.cangxia.util.tr
import kotlin.coroutines.cancellation.CancellationException
import kotlin.math.roundToInt

/**
 * 1.8.9: an emoji or sticker being dragged out of its panel onto the letter. Positions are window coordinates;
 * [onDrop] gets the item and where the finger was lifted.
 */
class StickerDragState {
    var kind by mutableStateOf<String?>(null)
        private set
    var value by mutableStateOf("")
        private set
    var position by mutableStateOf(Offset.Zero)
        private set
    var onDrop: (kind: String, value: String, window: Offset) -> Unit = { _, _, _ -> }

    val active: Boolean get() = kind != null

    fun start(kind: String, value: String, window: Offset) {
        this.kind = kind
        this.value = value
        position = window
    }

    fun move(window: Offset) {
        if (kind != null) position = window
    }

    fun end() {
        val k = kind ?: return
        kind = null
        onDrop(k, value, position)
    }

    fun cancel() {
        kind = null
    }
}

/**
 * Tap → [onTap]; hold, then move → drags the item ([drag]); lifting the finger drops it. A quick swipe still
 * scrolls the panel.
 */
fun Modifier.stickerDragSource(kind: String, value: String, drag: StickerDragState, onTap: () -> Unit): Modifier = composed {
    val holder = remember { arrayOfNulls<LayoutCoordinates>(1) }
    val tap by rememberUpdatedState(onTap)
    val haptics = LocalHapticFeedback.current
    onGloballyPositioned { holder[0] = it }.pointerInput(kind, value) {
        awaitEachGesture {
            val down = awaitFirstDown(requireUnconsumed = false)
            var finished = false
            val up = withTimeoutOrNull(viewConfiguration.longPressTimeoutMillis) {
                waitForUpOrCancellation().also { finished = true }
            }
            if (finished) {
                if (up != null) {
                    up.consume()
                    tap()
                }
                return@awaitEachGesture
            }
            val coords = holder[0]?.takeIf { it.isAttached } ?: return@awaitEachGesture
            haptics.performHapticFeedback(HapticFeedbackType.LongPress)
            drag.start(kind, value, coords.localToWindow(down.position))
            try {
                while (true) {
                    val event = awaitPointerEvent()
                    val change = event.changes.firstOrNull { it.id == down.id } ?: event.changes.firstOrNull()
                    if (change == null || !change.pressed) {
                        change?.consume()
                        drag.end()
                        break
                    }
                    change.consume()
                    holder[0]?.takeIf { it.isAttached }?.let { drag.move(it.localToWindow(change.position)) }
                }
            } catch (e: CancellationException) {
                drag.cancel()
                throw e
            }
        }
    }
}

/** The item under the finger while dragging, drawn above everything (place in the screen's root Box). */
@Composable
fun StickerDragGhost(drag: StickerDragState, root: () -> LayoutCoordinates?) {
    val kind = drag.kind ?: return
    val screenDensity = LocalDensity.current
    val half = with(screenDensity) { 40.dp.toPx() }
    Box(
        Modifier
            .offset {
                val local = root()?.takeIf { it.isAttached }?.windowToLocal(drag.position) ?: drag.position
                // Held a little above the finger so it stays visible.
                IntOffset((local.x - half).roundToInt(), (local.y - half * 2.1f).roundToInt())
            }
            .size(80.dp)
            .graphicsLayer { alpha = .9f; scaleX = 1.08f; scaleY = 1.08f },
    ) {
        StickerContent(kind, drag.value, false, Modifier.fillMaxSize())
    }
}

/** Shared frame of the docked 表情 / 贴纸 panels: close button and tabs, a hint line, then the grid. */
@Composable
fun InlinePanelFrame(
    tabs: List<String>,
    selected: Int,
    onTab: (Int) -> Unit,
    hint: String,
    onClose: () -> Unit,
    content: @Composable () -> Unit,
) {
    // 2.5.5.9 三套场景主题：表情 / 贴纸面板落弹窗统一面板色、顶线与强调色。
    val scene = com.zilo1002.cangxia.ui.theme.scenePopupStyle(com.zilo1002.cangxia.ui.theme.CangxiaPalettes.current)
    val panelBg = scene?.panel ?: CangxiaPaper
    val panelInk = scene?.ink ?: CangxiaInk
    val panelMuted = scene?.muted ?: CangxiaMuted
    val panelAccent = scene?.accent ?: CangxiaAccentDark
    com.zilo1002.cangxia.ui.theme.ScenePopupTheme {
    Column(
        Modifier
            .fillMaxWidth()
            .background(panelBg)
            .navigationBarsPadding(),
    ) {
        Box(Modifier.fillMaxWidth().height(if (scene != null) scene.borderWidthDp.dp else 1.dp).background(scene?.border ?: CangxiaBorder))
        Row(verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = onClose) {
                OutlinedThemeIcon(Icons.Default.KeyboardArrowDown, contentDescription = tr(R.string.sticker_panel_close), tint = panelInk, background = panelBg)
            }
            ScrollableTabRow(
                selectedTabIndex = selected.coerceIn(0, (tabs.size - 1).coerceAtLeast(0)),
                edgePadding = 4.dp,
                containerColor = Color.Transparent,
                divider = {},
                indicator = { positions ->
                    positions.getOrNull(selected)?.let {
                        TabRowDefaults.SecondaryIndicator(Modifier.tabIndicatorOffset(it), color = panelAccent)
                    }
                },
                modifier = Modifier.weight(1f),
            ) {
                tabs.forEachIndexed { index, label ->
                    Tab(
                        selected = index == selected,
                        onClick = { onTab(index) },
                        text = { ThemeText(label, fontSize = 14.sp, color = if (index == selected) panelAccent else panelMuted, backgroundForOutline = panelBg) },
                    )
                }
            }
        }
        ThemeText(hint, fontSize = 11.sp, color = panelMuted, modifier = Modifier.padding(horizontal = 16.dp, vertical = 2.dp), backgroundForOutline = panelBg)
        Box(Modifier.fillMaxWidth().height(260.dp)) { content() }
    }
    }
}

/**
 * 1.8.9 贴纸 panel (a new set of picture stickers). Tap one to put it in the middle of what is on screen; hold
 * and drag to drop it exactly where it should go. Placed stickers stay editable on every later edit.
 */
@Composable
fun StickerPanel(
    onPlace: (value: String) -> Unit,
    drag: StickerDragState,
    onClose: () -> Unit,
) {
    val context = LocalContext.current
    var tab by remember { mutableIntStateOf(0) }
    val listing by produceState<Map<String, List<String>>>(emptyMap()) { value = StickerArt.list(context) }
    val category = StickerArt.categories.getOrNull(tab)?.first
    InlinePanelFrame(
        tabs = StickerArt.categories.map { tr(it.second) },
        selected = tab,
        onTab = { tab = it },
        hint = tr(R.string.sticker_tap_or_drag),
        onClose = onClose,
    ) {
        LazyVerticalGrid(
            columns = GridCells.Fixed(4),
            modifier = Modifier.fillMaxSize().padding(horizontal = 8.dp),
        ) {
            items(listing[category].orEmpty(), key = { it }) { value ->
                Box(
                    Modifier
                        .fillMaxWidth()
                        .aspectRatio(1f)
                        .stickerDragSource(PlacedSticker.KIND_ART, value, drag) { onPlace(value) }
                        .padding(10.dp),
                ) {
                    StickerContent(PlacedSticker.KIND_ART, value, false, Modifier.fillMaxSize())
                }
            }
        }
    }
}
