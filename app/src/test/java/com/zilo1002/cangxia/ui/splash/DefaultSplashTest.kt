package com.zilo1002.cangxia.ui.splash

import org.junit.Assert.assertTrue
import org.junit.Test

class DefaultSplashTest {
    @Test
    fun envelopeShowsAboutOneSecond() {
        assertTrue(DEFAULT_SPLASH_HOLD_MS in 800L..1200L)
        assertTrue(DEFAULT_SPLASH_FADE_MS in 100..400)
    }
}
