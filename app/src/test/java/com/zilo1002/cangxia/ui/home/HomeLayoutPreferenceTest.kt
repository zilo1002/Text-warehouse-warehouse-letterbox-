package com.zilo1002.cangxia.ui.home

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

/** 1.6.3: the remembered list-type layout and the local 署名. */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class HomeLayoutPreferenceTest {
    private lateinit var context: Context

    @Before
    fun setUp() {
        context = ApplicationProvider.getApplicationContext()
        prefs().edit().clear().commit()
    }

    private fun prefs() = context.getSharedPreferences("cangxia_preferences", Context.MODE_PRIVATE)

    @Test
    fun defaultsToTheList() {
        assertEquals(HomeViewMode.LIST, HomeLayoutPreference(prefs()).get())
    }

    @Test
    fun remembersListTypeLayoutsOnly() {
        val pref = HomeLayoutPreference(prefs())
        assertTrue(pref.remember(HomeViewMode.FEED))
        assertEquals(HomeViewMode.FEED, HomeLayoutPreference(prefs()).get())
        assertFalse(pref.remember(HomeViewMode.DRAW))
        assertFalse(pref.remember(HomeViewMode.PILE))
        assertFalse(pref.remember(HomeViewMode.MEDIA))
        assertEquals(HomeViewMode.FEED, HomeLayoutPreference(prefs()).get())
        assertTrue(pref.remember(HomeViewMode.TABLE))
        assertEquals(HomeViewMode.TABLE, HomeLayoutPreference(prefs()).get())
    }

    @Test
    fun waterfallAndCardsAreRememberedAcrossLaunches() {
        val pref = HomeLayoutPreference(prefs())
        assertTrue(pref.remember(HomeViewMode.WATERFALL))
        assertEquals(HomeViewMode.WATERFALL, HomeLayoutPreference(prefs()).get())
        assertTrue(pref.remember(HomeViewMode.CARDS))
        assertEquals(HomeViewMode.CARDS, HomeLayoutPreference(prefs()).get())
        assertEquals("cards", prefs().getString(HomeLayoutPreference.KEY, null))
        assertTrue(pref.remember(HomeViewMode.GRID))
        assertEquals(HomeViewMode.GRID, HomeLayoutPreference(prefs()).get())
    }

    @Test
    fun momentsImageGridChoiceDefaultsToNineAndPersistsFourOrNine() {
        val pref = MomentsGridPreference(prefs())
        assertEquals(9, pref.get())
        pref.set(4)
        assertEquals(4, MomentsGridPreference(prefs()).get())
        pref.set(9)
        assertEquals(9, MomentsGridPreference(prefs()).get())
        pref.set(7)
        assertEquals(9, MomentsGridPreference(prefs()).get())
    }

    @Test
    fun selectedAvatarAndCoverKeepTheirAppOwnedFilesAfterPreferenceReopen() {
        val avatarName = com.zilo1002.cangxia.data.MediaFiles.saveBytes(context, byteArrayOf(1, 2, 3), "jpg")
        val coverName = com.zilo1002.cangxia.data.MediaFiles.saveBytes(context, byteArrayOf(4, 5, 6), "mp4")
        try {
            ProfileAvatarPreference(prefs()).set(avatarName)
            MomentsCoverPreference(prefs()).set(coverName, "video")
            val reopenedAvatar = ProfileAvatarPreference(prefs()).get()
            val reopenedCover = MomentsCoverPreference(prefs()).path()
            assertEquals(avatarName, reopenedAvatar)
            assertEquals(coverName, reopenedCover)
            assertTrue(com.zilo1002.cangxia.data.MediaFiles.file(context, reopenedAvatar!!).isFile)
            assertTrue(com.zilo1002.cangxia.data.MediaFiles.file(context, reopenedCover!!).isFile)
        } finally {
            com.zilo1002.cangxia.data.MediaFiles.delete(context, avatarName)
            com.zilo1002.cangxia.data.MediaFiles.delete(context, coverName)
        }
    }

    @Test
    fun profileAvatarAndCoverMediaNamesPersistAndCanBeCleared() {
        val avatar = ProfileAvatarPreference(prefs())
        assertEquals(null, avatar.get())
        avatar.set("profile-123.jpg")
        assertEquals("profile-123.jpg", ProfileAvatarPreference(prefs()).get())
        avatar.set(null)
        assertEquals(null, ProfileAvatarPreference(prefs()).get())

        val cover = MomentsCoverPreference(prefs())
        assertEquals(null, cover.path())
        assertEquals("photo", cover.kind())
        cover.set("cover-video-456.mp4", "video")
        assertEquals("cover-video-456.mp4", MomentsCoverPreference(prefs()).path())
        assertEquals("video", MomentsCoverPreference(prefs()).kind())
        cover.clear()
        assertEquals(null, MomentsCoverPreference(prefs()).path())
        assertEquals("photo", MomentsCoverPreference(prefs()).kind())
    }

    @Test
    fun unknownStoredValueFallsBackToTheList() {
        prefs().edit().putString(HomeLayoutPreference.KEY, "pile").commit()
        assertEquals(HomeViewMode.LIST, HomeLayoutPreference(prefs()).get())
    }

    @Test
    fun signatureIsStoredLocallyAndCapped() {
        assertEquals("", SignaturePreference(prefs()).get())
        SignaturePreference(prefs()).set("慕瑾")
        assertEquals("慕瑾", SignaturePreference(prefs()).get())
        SignaturePreference(prefs()).set("x".repeat(100))
        assertEquals(SignaturePreference.MAX_LENGTH, SignaturePreference(prefs()).get().length)
    }
}
