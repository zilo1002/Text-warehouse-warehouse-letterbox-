package com.zilo1002.cangxia.ui.theme

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class CangxiaPalettesTest {
    @Test
    fun keepsTheOriginalPalettesAndAddsStationeryOnes() {
        val keys = CangxiaPalettes.options.map { it.key }
        // Stored in preferences: the first three ids never change.
        assertEquals(listOf("warm", "silver", "night"), keys.take(3))
        assertEquals(listOf("warm", "silver", "night", "sakura", "haze", "matcha", "kraft", "moye", "galaxy", "lemon", "mint", "airmail", "cinnabar", "newsprint", "terminal", "frosted", "hark_echo", "cat_day", "cat_night", "lighthouse_letter", "sunset_postbox", "paper_minimal", "christmas_b", "desk_cream_pink", "plush_star_blue", "neo_brutalism", "eye_amber", "eye_amber_dark"), keys)
        // 2.4.9.5 主题分类: 纯色 warm..matcha, 系列主题 kraft..hark_echo plus the two cat themes;
        // 全局主题 and 护眼主题 keep their own groups below, and no stored key changes.
        assertEquals(listOf("warm", "silver", "night", "sakura", "haze", "matcha"), CangxiaPalettes.options.filter { it.category == PaletteCategory.SOLID }.map { it.key })
        assertEquals(listOf("kraft", "moye", "galaxy", "lemon", "mint", "airmail", "cinnabar", "newsprint", "terminal", "frosted", "hark_echo", "cat_day", "cat_night"), CangxiaPalettes.options.filter { it.category == PaletteCategory.SERIES }.map { it.key })
        assertEquals(listOf("lighthouse_letter", "sunset_postbox", "paper_minimal", "christmas_b", "desk_cream_pink", "plush_star_blue", "neo_brutalism"), CangxiaPalettes.options.filter { it.category == PaletteCategory.GLOBAL }.map { it.key })
        assertEquals(listOf("lighthouse_letter", "sunset_postbox", "christmas_b", "desk_cream_pink", "plush_star_blue", "neo_brutalism"), CangxiaPalettes.options.filter { it.requiresDownload }.map { it.key })
        assertEquals(listOf("eye_amber", "eye_amber_dark"), CangxiaPalettes.options.filter { it.category == PaletteCategory.EYE }.map { it.key })
        assertTrue(CangxiaPalettes.options.first { it.key == "eye_amber_dark" }.isDark)
        // 1.9.0 主题: every theme has its own backdrop pattern.
        assertTrue(CangxiaPalettes.options.all { it.pattern != ThemePattern.NONE })
        assertTrue(CangxiaPalettes.options.first { it.key == "galaxy" }.isDark)
        assertEquals(keys.size, keys.toSet().size)
        assertEquals(keys.size, CangxiaPalettes.options.map { it.nameRes }.toSet().size)
        assertTrue(CangxiaPalettes.options.first { it.key == "night" }.isDark)
        assertTrue(CangxiaPalettes.options.first { it.key == "moye" }.isDark)
        assertTrue(!CangxiaPalettes.options.first { it.key == "cat_day" }.isDark)
        assertTrue(CangxiaPalettes.options.first { it.key == "cat_night" }.isDark)
    }

    @Test
    fun newPalettesKeepBodyTextAtLeastAaContrast() {
        CangxiaPalettes.options.drop(3).filter { it.card.onAccent == null }.forEach { p ->
            val onAccent = if (p.isDark) CangxiaDarkOnAccent else p.ink
            listOf(
                "ink/background" to contrastRatio(p.ink, p.background),
                "ink/paper" to contrastRatio(p.ink, p.paper),
                "muted/background" to contrastRatio(p.muted, p.background),
                "muted/paper" to contrastRatio(p.muted, p.paper),
                "onPrimary/accent" to contrastRatio(onAccent, p.accent),
                "accentDark/paper" to contrastRatio(p.accentDark, p.paper),
                "ink/accentSoft" to contrastRatio(p.ink, p.accentSoft),
            ).forEach { (pair, ratio) -> assertTrue("${p.key} $pair = $ratio", ratio >= 4.5) }
        }
    }

    @Test
    fun twoPointOhFiveThemesHaveCardStylesAndReadableText() {
        val fresh = CangxiaPalettes.options.filter { it.card.onAccent != null }
        // 2.4.9.5: the two cat themes carry their own on-accent ink, so the count grows 7 -> 9 on purpose.
        // 2.5.2.8: the four downloadable global themes carry their own on-accent ink too (9 -> 13 -> 15).
        assertEquals(15, fresh.size)
        fresh.forEach { p ->
            // 2.5.2.8: a two-tone theme (backdropInk set) draws backdrop text in that ink, not the card ink.
            val backdropInk = p.backdropInk ?: p.ink
            assertTrue(p.key, contrastRatio(backdropInk, p.background) >= 7.0)
            assertTrue(p.key, contrastRatio(p.ink, p.paper) >= 7.0)
            assertTrue(p.key, contrastRatio(p.muted, p.background) >= 2.5)
        }
        assertTrue(CangxiaPalettes.options.first { it.key == "frosted" }.card.glass)
        assertTrue(CangxiaPalettes.options.first { it.key == "hark_echo" }.card.let { it.echoIcon && it.stripe.isEmpty() })
        assertTrue(CangxiaPalettes.options.first { it.key == "terminal" }.isDark)
        assertTrue(CangxiaPalettes.options.first { it.key == "cat_day" }.card.stripe.size == 1)
        assertTrue(CangxiaPalettes.options.first { it.key == "cat_night" }.card.stripe.size == 1)
        // 2.4.9.6: the cat themes carry their own visible motif — CATS backdrop and the card paw — and no other theme does.
        assertEquals(ThemePattern.CATS, CangxiaPalettes.options.first { it.key == "cat_day" }.pattern)
        assertEquals(ThemePattern.CATS, CangxiaPalettes.options.first { it.key == "cat_night" }.pattern)
        assertTrue(CangxiaPalettes.options.first { it.key == "cat_day" }.card.pawMark)
        assertTrue(CangxiaPalettes.options.first { it.key == "cat_night" }.card.pawMark)
        assertTrue(CangxiaPalettes.options.none { it.key != "cat_day" && it.key != "cat_night" && it.card.pawMark })
        assertEquals(5, glassBlobs(1080f, 2400f).size)
    }

    @Test
    fun selectionChangesPaletteAndUnknownKeyFallsBackSafely() {
        try {
            CangxiaPalettes.select("silver")
            assertEquals("silver", CangxiaPalettes.current.key)
            CangxiaPalettes.select("night")
            assertEquals("night", CangxiaPalettes.current.key)
            CangxiaPalettes.select("kraft")
            assertEquals("kraft", CangxiaPalettes.current.key)
            CangxiaPalettes.select("hark_echo")
            assertEquals("hark_echo", CangxiaPalettes.current.key)
            CangxiaPalettes.select("cat_day")
            assertEquals("cat_day", CangxiaPalettes.current.key)
            CangxiaPalettes.select("cat_night")
            assertEquals("cat_night", CangxiaPalettes.current.key)
            CangxiaPalettes.select("missing")
            assertEquals("warm", CangxiaPalettes.current.key)
        } finally {
            CangxiaPalettes.select("warm")
        }
    }

    @Test
    fun downloadableGlobalThemesStayReadableAndDownloadStatesGateSelection() {
        val downloadable = CangxiaPalettes.options.filter { it.requiresDownload }
        assertEquals(listOf("lighthouse_letter", "sunset_postbox", "christmas_b", "desk_cream_pink", "plush_star_blue", "neo_brutalism"), downloadable.map { it.key })
        downloadable.forEach { p ->
            val backdropInk = p.backdropInk ?: p.ink
            assertTrue("${p.key} backdrop/background", contrastRatio(backdropInk, p.background) >= 7.0)
            assertTrue("${p.key} ink/paper", contrastRatio(p.ink, p.paper) >= 7.0)
            assertTrue("${p.key} accentDark/paper", contrastRatio(p.accentDark, p.paper) >= 4.5)
            assertTrue("${p.key} onAccent/accent", contrastRatio(p.card.onAccent!!, p.accent) >= 4.5)
        }
        assertEquals(ThemePattern.CHRISTMAS, CangxiaPalettes.options.first { it.key == "christmas_b" }.pattern)
        try {
            CangxiaPalettes.downloadedGlobalThemes = emptySet()
            // Not downloaded yet: selection falls back to the first built-in palette.
            CangxiaPalettes.select("christmas_b")
            assertEquals("warm", CangxiaPalettes.current.key)
            CangxiaPalettes.markGlobalThemesDownloaded(listOf("christmas_b", "paper_minimal", "missing"))
            assertEquals(setOf("christmas_b"), CangxiaPalettes.downloadedGlobalThemes)
            CangxiaPalettes.select("christmas_b")
            assertEquals("christmas_b", CangxiaPalettes.current.key)
            val christmas = CangxiaPalettes.options.first { it.key == "christmas_b" }
            assertTrue(christmas.canDownloadAt(CHRISTMAS_B_DOWNLOAD_DEADLINE_EPOCH_MS - 1))
            assertTrue(!christmas.canDownloadAt(CHRISTMAS_B_DOWNLOAD_DEADLINE_EPOCH_MS))
            // The deadline stops new downloads only; a downloaded copy never becomes unusable.
            assertTrue(christmas.isUsable(CangxiaPalettes.downloadedGlobalThemes))
            CangxiaPalettes.select("christmas_b")
            assertEquals("christmas_b", CangxiaPalettes.current.key)
            assertTrue(CangxiaPalettes.options.first { it.key == "desk_cream_pink" }.canDownloadAt(Long.MAX_VALUE))
            // 2.5.5.3: 深海灯塔信/落日邮筒成为可下载全局后，未下载时与其它全局主题一样被门槛拦住，
            // 下载（标记）后可选；无截止日，任何时刻都可新下载。
            val lighthouse = CangxiaPalettes.options.first { it.key == "lighthouse_letter" }
            val sunset = CangxiaPalettes.options.first { it.key == "sunset_postbox" }
            assertTrue(lighthouse.requiresDownload && sunset.requiresDownload)
            assertTrue(lighthouse.canDownloadAt(Long.MAX_VALUE) && sunset.canDownloadAt(Long.MAX_VALUE))
            CangxiaPalettes.select("lighthouse_letter")
            assertEquals("warm", CangxiaPalettes.current.key)
            CangxiaPalettes.select("sunset_postbox")
            assertEquals("warm", CangxiaPalettes.current.key)
            CangxiaPalettes.markGlobalThemesDownloaded(listOf("lighthouse_letter", "sunset_postbox"))
            CangxiaPalettes.select("lighthouse_letter")
            assertEquals("lighthouse_letter", CangxiaPalettes.current.key)
            CangxiaPalettes.select("sunset_postbox")
            assertEquals("sunset_postbox", CangxiaPalettes.current.key)
        } finally {
            CangxiaPalettes.downloadedGlobalThemes = emptySet()
            CangxiaPalettes.select("warm")
        }
    }

    @Test
    fun hexAndContrastHelpers() {
        assertEquals("#1B2127", androidx.compose.ui.graphics.Color(0xFF1B2127).toHexRgb())
        assertEquals(21.0, contrastRatio(androidx.compose.ui.graphics.Color.Black, androidx.compose.ui.graphics.Color.White), 0.01)
    }
}
