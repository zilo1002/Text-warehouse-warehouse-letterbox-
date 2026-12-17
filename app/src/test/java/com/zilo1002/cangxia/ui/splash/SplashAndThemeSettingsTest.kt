package com.zilo1002.cangxia.ui.splash

import android.content.Context
import androidx.compose.ui.graphics.Color
import androidx.test.core.app.ApplicationProvider
import com.zilo1002.cangxia.ui.theme.CangxiaPalettes
import com.zilo1002.cangxia.ui.theme.UserTheme
import com.zilo1002.cangxia.ui.theme.UserThemeConfig
import com.zilo1002.cangxia.ui.theme.contrastRatio
import com.zilo1002.cangxia.ui.theme.readableInk
import com.zilo1002.cangxia.util.CacheCleaner
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.io.File

/** 2.2.9: 开屏动画 settings, 自定义主题, 清理缓存 and the light-on-dark text rule. */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class SplashAndThemeSettingsTest {
    private val context: Context get() = ApplicationProvider.getApplicationContext()

    @Test
    fun splashIsOffByDefaultAndRoundTrips() {
        val none = SplashConfig.parse(null)
        assertFalse(none.enabled)
        val cfg = SplashConfig(enabled = true, type = "video", file = "a.mp4", sound = true, durationSec = 5, text = "hello")
        assertEquals(cfg, SplashConfig.parse(cfg.encode()))
        assertEquals(SplashConfig.MAX_SEC, SplashConfig.parse("{\"duration\":99}").durationSec)
        assertFalse(SplashStore.shouldShow(context))
    }

    @Test
    fun videosOver80MbAreRefused() {
        assertTrue(SplashStore.accepts(80L * 1024 * 1024, video = true))
        assertFalse(SplashStore.accepts(80L * 1024 * 1024 + 1, video = true))
        assertFalse(SplashStore.accepts(null, video = true))
        assertTrue(SplashStore.accepts(500L * 1024 * 1024, video = false))
    }

    @Test
    fun theUserThemeKeepsBuiltInIdsAndGroupsButtonColours() {
        val cfg = UserThemeConfig(base = "night", accent = 0xFF3E6FA8.toInt(), transparency = .3f)
        assertEquals(cfg, UserThemeConfig.parse(cfg.encode()))
        val palette = UserTheme.palette(cfg)
        assertEquals(UserTheme.KEY, palette.key)
        assertTrue(palette.isDark)
        assertEquals(Color(0xFF3E6FA8), palette.accent)
        assertTrue(CangxiaPalettes.options.none { it.key == UserTheme.KEY })
        val on = palette.card.onAccent!!
        assertTrue(contrastRatio(on, palette.accent) >= 3.0)
        UserTheme.save(context, cfg)
        CangxiaPalettes.select(UserTheme.KEY)
        assertEquals(UserTheme.KEY, CangxiaPalettes.current.key)
        CangxiaPalettes.select("warm")
    }

    @Test
    fun darkBackgroundsGetLightText() {
        val ink = Color(0xFF1F1E1D)
        assertTrue(readableInk(ink, Color(0xFF1B1B1B)).red > .9f)
        assertEquals(ink, readableInk(ink, Color(0xFFFBFAF6)))
        assertTrue(readableInk(Color(0xFFFFFFFF), Color(0xFFFFFFF0)).red < .2f)
    }

    @Test
    fun clearingTheCacheLeavesLettersFontsAndBackups() {
        val media = File(context.filesDir, "media").apply { mkdirs() }.resolve("keep.jpg").apply { writeText("x") }
        val pdf = File(context.cacheDir, "pdf").apply { mkdirs() }.resolve("a.pdf").apply { writeText("12345") }
        val restoring = File(context.cacheDir, "restore-1").apply { mkdirs() }.resolve("x").apply { writeText("1") }
        val freed = CacheCleaner.clear(context)
        assertTrue(freed >= 5)
        assertFalse(pdf.exists())
        assertTrue(media.exists())
        assertTrue(restoring.exists())
    }
}
