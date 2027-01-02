package com.zilo1002.cangxia.util

import org.junit.Assert.assertEquals
import org.junit.Test

class LaunchSplashTest {
    @Test
    fun blackSplashCanvasIsBlack() {
        assertEquals(LaunchSplashKind.BLACK, launchSplashKind(0xFF000000.toInt(), splashOn = true))
    }

    @Test
    fun lightSplashCanvasIsWhite() {
        assertEquals(LaunchSplashKind.WHITE, launchSplashKind(0xFFFFFFFF.toInt(), splashOn = true))
    }

    @Test
    fun lightPaperWithoutSplashIsPaper() {
        assertEquals(LaunchSplashKind.PAPER, launchSplashKind(0xFFF0EEE6.toInt(), splashOn = false))
    }

    @Test
    fun darkPaperWithoutSplashIsBlack() {
        assertEquals(LaunchSplashKind.BLACK, launchSplashKind(0xFF1F1E1D.toInt(), splashOn = false))
    }
}
