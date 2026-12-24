package com.zilo1002.cangxia.ui.theme

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/**
 * 2.5.5.3 migration: 深海灯塔信 / 落日邮筒在 2.5.5.2 是无需下载的内置系列主题，现改为
 * 可下载全局主题。升级时正选着其中一套的用户必须保住当前主题（补下载态并落盘 pack，
 * 从而也进备份）；未在用的按普通下载门槛走，不自动下载。
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class GlobalThemeMigrationTest {
    private lateinit var context: Context

    @Before
    fun setUp() {
        context = ApplicationProvider.getApplicationContext()
        cleanState()
    }

    @After
    fun tearDown() {
        cleanState()
        CangxiaPalettes.downloadedGlobalThemes = emptySet()
        CangxiaPalettes.select("warm")
    }

    private fun cleanState() {
        GlobalThemeStore.dir(context).deleteRecursively()
        context.getSharedPreferences("cangxia_preferences", Context.MODE_PRIVATE)
            .edit()
            .remove("global_theme_downloaded")
            .remove("interface_palette")
            .commit()
        CangxiaPalettes.downloadedGlobalThemes = emptySet()
        CangxiaPalettes.select("warm")
    }

    private fun savedPalette(key: String) {
        context.getSharedPreferences("cangxia_preferences", Context.MODE_PRIVATE)
            .edit()
            .putString("interface_palette", key)
            .commit()
    }

    @Test
    fun writerAlreadyOnLighthouseKeepsItWithoutAFreshDownload() {
        savedPalette("lighthouse_letter")
        GlobalThemeStore.init(context)
        assertTrue("lighthouse_letter" in CangxiaPalettes.downloadedGlobalThemes)
        assertTrue(GlobalThemeStore.packFile(context, "lighthouse_letter").isFile)
        CangxiaPalettes.select("lighthouse_letter")
        assertEquals("lighthouse_letter", CangxiaPalettes.current.key)
    }

    @Test
    fun writerAlreadyOnSunsetKeepsItWithoutAFreshDownload() {
        savedPalette("sunset_postbox")
        GlobalThemeStore.init(context)
        assertTrue("sunset_postbox" in CangxiaPalettes.downloadedGlobalThemes)
        assertFalse("lighthouse_letter" in CangxiaPalettes.downloadedGlobalThemes)
        assertTrue(GlobalThemeStore.packFile(context, "sunset_postbox").isFile)
        CangxiaPalettes.select("sunset_postbox")
        assertEquals("sunset_postbox", CangxiaPalettes.current.key)
    }

    @Test
    fun otherSavedPaletteDoesNotAutoDownloadEitherTheme() {
        savedPalette("warm")
        GlobalThemeStore.init(context)
        assertFalse("lighthouse_letter" in CangxiaPalettes.downloadedGlobalThemes)
        assertFalse("sunset_postbox" in CangxiaPalettes.downloadedGlobalThemes)
        CangxiaPalettes.select("lighthouse_letter")
        assertEquals("warm", CangxiaPalettes.current.key)
        CangxiaPalettes.select("sunset_postbox")
        assertEquals("warm", CangxiaPalettes.current.key)
    }
}
