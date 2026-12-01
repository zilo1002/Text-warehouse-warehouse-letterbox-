package com.zilo1002.cangxia.ui.adaptive

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class TwoPanePreferenceTest {
    private lateinit var context: Context

    @Before
    fun setUp() {
        context = ApplicationProvider.getApplicationContext()
        prefs().edit().clear().commit()
    }

    private fun prefs() = context.getSharedPreferences("cangxia_preferences", Context.MODE_PRIVATE)

    @Test
    fun defaultsToTwoPanes() {
        assertTrue(TwoPanePreference(prefs()).get())
    }

    @Test
    fun choiceIsPersistedAcrossInstances() {
        TwoPanePreference(prefs()).set(false)
        assertFalse(TwoPanePreference(prefs()).get())
        TwoPanePreference(prefs()).set(true)
        assertTrue(TwoPanePreference(prefs()).get())
    }

    @Test
    fun usesItsOwnKeyAndLeavesExistingPreferencesAlone() {
        prefs().edit().putString("interface_palette", "ink").putBoolean("diary_lock_enabled", true).commit()
        TwoPanePreference(prefs()).set(false)
        assertEquals("home_two_pane", TwoPanePreference.KEY)
        assertEquals("ink", prefs().getString("interface_palette", null))
        assertTrue(prefs().getBoolean("diary_lock_enabled", false))
        assertFalse(prefs().getBoolean("home_two_pane", true))
    }
}
