package com.zilo1002.cangxia.ui.theme

import androidx.compose.animation.AnimatedVisibilityScope
import androidx.compose.animation.EnterExitState
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.ExperimentalAnimationApi
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput

/**
 * 2.0.4 (首页点笔记要点两下): navigation-compose cross-fades screens for 700 ms by default, and a screen that is
 * leaving stays on top for that whole time, so a tap on home right after coming back from a letter landed on the
 * fading reader and did nothing. Screens now fade for [NAV_FADE_MS] only.
 */
const val NAV_FADE_MS = 120

val navEnter: EnterTransition = fadeIn(tween(NAV_FADE_MS))
val navExit: ExitTransition = fadeOut(tween(NAV_FADE_MS))

/** A screen on its way out ignores touches, so a quick tap never acts on the page that is disappearing. */
@OptIn(ExperimentalAnimationApi::class)
@Composable
fun AnimatedVisibilityScope.LeavingScreenGuard(content: @Composable () -> Unit) {
    val leaving = transition.targetState == EnterExitState.PostExit
    Box(
        Modifier.fillMaxSize().then(
            if (!leaving) Modifier else Modifier.pointerInput(Unit) {
                awaitPointerEventScope {
                    while (true) awaitPointerEvent(PointerEventPass.Initial).changes.forEach { it.consume() }
                }
            },
        ),
    ) { content() }
}
