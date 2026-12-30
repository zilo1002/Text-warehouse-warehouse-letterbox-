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
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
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
            .windowInsetsPadding(
                if (ImeResizeSuspension.active > 0) WindowInsets.systemBars.union(WindowInsets.displayCutout)
                else WindowInsets.systemBars.union(WindowInsets.displayCutout).union(WindowInsets.ime),
            ),
    ) { content() }
}

/**
 * 2.6.5.4: while a keyboard-free flow (备份与恢复 and its sub-dialogs) is showing, the activity is
 * switched to adjustNothing and [SystemBarsFrame] ignores the IME inset. Back from the system file
 * picker (file renamed with the keyboard) the stale IME height then no longer clips the dialog.
 */
object ImeResizeSuspension {
    var active by androidx.compose.runtime.mutableIntStateOf(0)
}

/** Call inside a dialog that has no text fields: suspends IME resizing while it is in composition. */
@Composable
fun SuspendImeResizeWhileShown() {
    val context = androidx.compose.ui.platform.LocalContext.current
    androidx.compose.runtime.DisposableEffect(Unit) {
        var c: android.content.Context? = context
        while (c is android.content.ContextWrapper && c !is android.app.Activity) c = c.baseContext
        val window = (c as? android.app.Activity)?.window
        ImeResizeSuspension.active++
        window?.setSoftInputMode(android.view.WindowManager.LayoutParams.SOFT_INPUT_ADJUST_NOTHING)
        onDispose {
            ImeResizeSuspension.active--
            if (ImeResizeSuspension.active <= 0) {
                ImeResizeSuspension.active = 0
                window?.setSoftInputMode(android.view.WindowManager.LayoutParams.SOFT_INPUT_ADJUST_RESIZE)
            }
        }
    }
}
