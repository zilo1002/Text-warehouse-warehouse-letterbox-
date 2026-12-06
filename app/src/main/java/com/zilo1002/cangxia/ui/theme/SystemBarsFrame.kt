package com.zilo1002.cangxia.ui.theme

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.displayCutout
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.layout.systemBars
import androidx.compose.foundation.layout.union
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color

/** The status / navigation bar colour these screens have always shown (@color/cangxia_bg). */
val SystemBarsFrameColor = Color(0xFFF0EEE6)

/**
 * 1.9.2: the window always draws edge to edge, so going from home into the reader or editor never switches the
 * window mode (that switch made home jump up under the status bar). Screens that don't go under the bars sit in
 * this frame: the bars keep their old plain colour and the content keeps exactly its old place, keyboard included.
 */
@Composable
fun SystemBarsFrame(content: @Composable () -> Unit) {
    Box(
        Modifier
            .fillMaxSize()
            .background(SystemBarsFrameColor)
            .windowInsetsPadding(WindowInsets.systemBars.union(WindowInsets.displayCutout).union(WindowInsets.ime)),
    ) { content() }
}
