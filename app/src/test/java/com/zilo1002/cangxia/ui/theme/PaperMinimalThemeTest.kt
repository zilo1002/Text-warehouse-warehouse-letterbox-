package com.zilo1002.cangxia.ui.theme

import androidx.compose.ui.graphics.Color
import com.zilo1002.cangxia.ui.editor.features.paperMinimalPaperColors
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/** 2.4.9.7 方案 A · 纸笺极简: palette values, the gate, and default-paper follow colours. */
class PaperMinimalThemeTest {
    private fun palette(key: String) = CangxiaPalettes.options.first { it.key == key }

    @Test
    fun schemeAValuesAreThePdfOnes() {
        val pm = palette("paper_minimal")
        assertEquals(Color(0xFFFBF8F1), pm.background)
        assertEquals(Color(0xFFFBF8F1), pm.paper)
        assertEquals(Color(0xFF2E2723), pm.ink)
        assertEquals(Color(0xFF7A7266), pm.muted)
        assertEquals(Color(0xFF9C6B3E), pm.accent)
        assertEquals(Color(0xFFE6DFD2), pm.border)
        assertEquals("#F3EEE4", PaperMinimalEnvelopeBackground.toHexRgb())
        assertEquals("#9C4A2E", PaperMinimalWaxSeal.toHexRgb())
        assertEquals("#A79F92", PaperMinimalDate.toHexRgb())
    }

    @Test
    fun gateMatchesOnlyPaperMinimal() {
        assertTrue(palette("paper_minimal").isPaperMinimal)
        assertTrue(CangxiaPalettes.options.filter { it.key != "paper_minimal" }.none { it.isPaperMinimal })
    }

    @Test
    fun defaultPaperFollowsPaperMinimalColours() {
        val pm = palette("paper_minimal")
        assertEquals(pm.paper to pm.ink, paperMinimalPaperColors("paper", pm, panel = true))
        assertEquals(pm.background to pm.ink, paperMinimalPaperColors("paper", pm, panel = false))
        assertEquals(pm.paper to pm.ink, paperMinimalPaperColors("", pm, panel = true))
    }

    @Test
    fun chosenPapersPhotosAndOtherThemesDoNotFollow() {
        val pm = palette("paper_minimal")
        assertNull(paperMinimalPaperColors("lined", pm, panel = true))
        assertNull(paperMinimalPaperColors("kraft", pm, panel = false))
        assertNull(paperMinimalPaperColors("custom:112233", pm, panel = true))
        assertNull(paperMinimalPaperColors("photo", pm, panel = false))
        assertNull(paperMinimalPaperColors("paper", palette("warm"), panel = true))
        assertNull(paperMinimalPaperColors("paper", palette("cat_day"), panel = false))
    }
}
