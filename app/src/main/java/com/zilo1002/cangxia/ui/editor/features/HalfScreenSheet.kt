package com.zilo1002.cangxia.ui.editor.features

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.unit.Velocity
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.unit.dp

/**
 * 1.9.0: a sheet that never grows past half the screen (纸张 / 字体 / 分割线), so the letter above stays in view
 * while choosing and the effect shows at once. Its content scrolls inside; the letter is only lightly dimmed.
 * Pass [scroll] = false when the content scrolls by itself.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HalfScreenSheet(
    onDismissRequest: () -> Unit,
    scroll: Boolean = true,
    /**
     * 2.2.5: how tall the sheet may be dragged, as a share of the screen. Above one half the sheet opens at half
     * the screen and drags up to this height (纸张背景: two thirds); the content then has this full height.
     */
    maxFraction: Float = 0.5f,
    content: @Composable () -> Unit,
) {
    val screenDp = LocalConfiguration.current.screenHeightDp
    val maxHeight = (screenDp * maxFraction.coerceIn(.2f, .95f)).dp
    val tall = maxFraction > 0.5f
    com.zilo1002.cangxia.ui.theme.ThemedModalBottomSheet(
        onDismissRequest = onDismissRequest,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = !tall),
        scrimColor = Color.Black.copy(alpha = .06f),
    ) {
        Box(
            Modifier
                .fillMaxWidth()
                .then(if (tall) Modifier.height(maxHeight) else Modifier.heightIn(max = maxHeight))
                .nestedScroll(KeepSheetOpen)
                .then(if (scroll) Modifier.verticalScroll(rememberScrollState()) else Modifier),
        ) { content() }
    }
}

/**
 * 2.1.0: scrolling the content back to its top no longer drags the sheet down and closes it: whatever the
 * content does not use of a swipe or fling stops here. The sheet still closes from its handle or a tap outside.
 */
private val KeepSheetOpen = object : NestedScrollConnection {
    override fun onPostScroll(consumed: Offset, available: Offset, source: NestedScrollSource): Offset = Offset(0f, available.y)
    override suspend fun onPostFling(consumed: Velocity, available: Velocity): Velocity = Velocity(0f, available.y)
}
