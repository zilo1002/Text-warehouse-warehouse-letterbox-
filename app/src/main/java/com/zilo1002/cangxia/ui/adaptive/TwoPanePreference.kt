package com.zilo1002.cangxia.ui.adaptive

import android.content.SharedPreferences

/**
 * The 「双栏阅读」 choice for wide windows, kept in the app's existing "cangxia_preferences" file under its own
 * new key (no existing key changes). Default: two panes, so a tablet or an unfolded phone opens split.
 * It only matters where [PaneLayout.toggleVisible] is true; phones ignore it.
 */
class TwoPanePreference(private val prefs: SharedPreferences) {
    fun get(): Boolean = prefs.getBoolean(KEY, DEFAULT)

    fun set(enabled: Boolean) {
        prefs.edit().putBoolean(KEY, enabled).apply()
    }

    companion object {
        const val KEY = "home_two_pane"
        const val DEFAULT = true
    }
}
