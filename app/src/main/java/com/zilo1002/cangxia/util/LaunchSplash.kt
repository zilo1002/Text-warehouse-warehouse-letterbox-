package com.zilo1002.cangxia.util

/**
 * 2.6.6.7: which plain starting-window colour (Android 13+, set with setSplashScreenTheme) matches
 * what her first frame will be: the 开屏动画 canvas when it is on, else the interface paper.
 * Install / update still shows the manifest's black + envelope.
 */
enum class LaunchSplashKind { BLACK, WHITE, PAPER }

fun launchSplashKind(firstFrameArgb: Int, splashOn: Boolean): LaunchSplashKind {
    val r = (firstFrameArgb shr 16 and 0xFF) / 255.0
    val g = (firstFrameArgb shr 8 and 0xFF) / 255.0
    val b = (firstFrameArgb and 0xFF) / 255.0
    val dark = 0.2126 * r + 0.7152 * g + 0.0722 * b < 0.5
    return when {
        dark -> LaunchSplashKind.BLACK
        splashOn -> LaunchSplashKind.WHITE
        else -> LaunchSplashKind.PAPER
    }
}
