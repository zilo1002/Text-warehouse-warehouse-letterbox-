package com.zilo1002.cangxia.ui.splash

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import com.zilo1002.cangxia.R
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

/** 2.6.6.9 默认开屏: how long the envelope stays before it fades (ms). */
internal const val DEFAULT_SPLASH_HOLD_MS = 1000L
internal const val DEFAULT_SPLASH_FADE_MS = 220

/**
 * 2.6.6.9 默认开屏: the 仓匣 envelope, full screen on black, at every cold start; then her 开屏动画
 * (waiting paused underneath) or home. A tap skips it.
 */
@Composable
fun DefaultSplashOverlay(onFinish: () -> Unit) {
    val fade = remember { Animatable(1f) }
    var done by remember { mutableStateOf(false) }
    val scope = rememberCoroutineScope()
    fun finish() {
        if (done) return
        done = true
        scope.launch { fade.animateTo(0f, tween(DEFAULT_SPLASH_FADE_MS)); onFinish() }
    }
    LaunchedEffect(Unit) { delay(DEFAULT_SPLASH_HOLD_MS); finish() }
    Box(
        Modifier
            .fillMaxSize()
            .alpha(fade.value)
            .background(Color.Black)
            .clickable(interactionSource = remember { MutableInteractionSource() }, indication = null) { finish() },
    ) {
        Image(
            painter = painterResource(R.drawable.default_splash),
            contentDescription = null,
            modifier = Modifier.fillMaxSize(),
            contentScale = ContentScale.Crop,
        )
    }
}
