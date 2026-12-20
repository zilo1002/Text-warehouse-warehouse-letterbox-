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
        assertEquals(listOf("warm", "silver", "night", "sakura", "haze", "matcha", "kraft", "moye", "galaxy", "lemon", "mint", "airmail", "cinnabar", "newsprint", "terminal", "frosted", "hark_echo", "cat_day", "cat_night", "paper_minimal", "eye_amber", "eye_amber_dark"), keys)
        // 2.4.9.5 主题分类: 纯色 warm..matcha, 系列主题 kraft..hark_echo plus the two cat themes;
        // 全局主题 and 护眼主题 keep their own groups below, and no stored key changes.
        assertEquals(listOf("warm", "silver", "night", "sakura", "haze", "matcha"), CangxiaPalettes.options.filter { it.category == PaletteCategory.SOLID }.map { it.key })
        assertEquals(listOf("kraft", "moye", "galaxy", "lemon", "mint", "airmail", "cinnabar", "newsprint", "terminal", "frosted", "hark_echo", "cat_day", "cat_night"), CangxiaPalettes.options.filter { it.category == PaletteCategory.SERIES }.map { it.key })
        assertEquals(listOf("paper_minimal"), CangxiaPalettes.options.filter { it.category == PaletteCategory.GLOBAL }.map { it.key })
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
        assertEquals(9, fresh.size)
        fresh.forEach { p ->
            assertTrue(p.key, contrastRatio(p.ink, p.background) >= 7.0)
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
    fun hexAndContrastHelpers() {
        assertEquals("#1B2127", androidx.compose.ui.graphics.Color(0xFF1B2127).toHexRgb())
        assertEquals(21.0, contrastRatio(androidx.compose.ui.graphics.Color.Black, androidx.compose.ui.graphics.Color.White), 0.01)
    }
}
