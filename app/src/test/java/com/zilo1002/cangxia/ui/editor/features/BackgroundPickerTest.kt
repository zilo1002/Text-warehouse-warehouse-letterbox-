package com.zilo1002.cangxia.ui.editor.features

import androidx.compose.ui.graphics.Color
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class BackgroundPickerTest {
    @Test
    fun prdPaperStylesAreSelectable() {
        val keys = BackgroundOptions.map { it.key }
        assertTrue(keys.containsAll(listOf("blackgold", "silver", "vintagePaper", "code", "plantBorder")))
    }

    @Test
    fun plantBorderPaperIsLightEnoughForDarkText() {
        assertEquals(Color(0xFFF4F7EE), backgroundColors("plantBorder").first)
        assertEquals(Color(0xFF1F1E1D), backgroundColors("plantBorder").second)
    }

    @Test
    fun darkPaperStylesUseReadableAccentInk() {
        assertEquals(Color(0xFFE3C980), backgroundColors("blackgold").second)
        assertEquals(Color(0xFFB5E6C8), backgroundColors("code").second)
    }

    @Test
    fun arbitraryBackgroundHexUsesItsExactColorAndReadableInk() {
        val (surface, ink) = backgroundColors("custom:#19A78B")
        assertEquals(Color(0xFF19A78B), surface)
        assertEquals(Color(0xFF1F1E1D), ink)
        val (_, lightInk) = backgroundColors("custom:#17304A")
        assertEquals(Color(0xFFFFFCF5), lightInk)
    }

    @Test
    fun silverPaperUsesDarkInk() {
        assertEquals(Color(0xFFE2E4E6), backgroundColors("silver").first)
        assertEquals(Color(0xFF1F1E1D), backgroundColors("silver").second)
    }
}
