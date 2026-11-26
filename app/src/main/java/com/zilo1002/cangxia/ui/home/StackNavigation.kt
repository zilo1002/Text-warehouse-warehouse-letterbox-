package com.zilo1002.cangxia.ui.home

/** Resolve the fixed screen to restore after saving an edit opened from that screen. */
internal fun editorSaveReturnDestination(originView: String): String? = when (originView) {
    "home" -> "home"
    "calendar" -> "calendar"
    else -> "home"
}
