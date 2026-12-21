package com.zilo1002.cangxia.data

/**
 * 2.5.1.7 夜间模式：主题区下的全局开关，开启后整屏走暖暗色调（助眠）。
 * 与护眼模式共用 MainActivity 同一个整屏覆盖层——这里只决定这一层画什么，
 * 两者同时开也只画一层、绝不双层叠加发暗。
 */
object NightOverlay {
    /** ARGB of the single shared overlay, or null when neither mode is on. */
    fun colorArgb(eyeOn: Boolean, nightOn: Boolean): Int? = when {
        nightOn && eyeOn -> 0x662A1808
        nightOn -> 0x5C2A1808
        eyeOn -> 0x26FF9E2C
        else -> null
    }
}
