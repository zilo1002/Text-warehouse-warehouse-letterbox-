package com.zilo1002.cangxia.ui.editor.features

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class FontColorsTest {
    @Test
    fun threeFullRowsOfDistinctColoursIncludingLightOnes() {
        assertEquals(0, FontColors.size % FONT_COLOR_ROW)
        assertEquals(3, FontColors.size / FONT_COLOR_ROW)
        assertEquals(FontColors.size, FontColors.map { it.first.uppercase() }.toSet().size)
        // The original default ink stays first, so old notes keep matching a swatch.
        assertEquals("#1F1E1D", FontColors.first().first)
        // 1.7.3: a light row for dark paper.
        assertTrue(FontColors.any { it.first == "#FFFFFF" })
        assertTrue(FontColors.takeLast(FONT_COLOR_ROW).all { (hex, _) ->
            val v = hex.removePrefix("#").chunked(2).map { it.toInt(16) }
            v.average() > 180
        })
    }

    @Test
    fun customHexIsNormalisedAndPresetsAreRecognised() {
        org.junit.Assert.assertEquals("#AABBCC", normalizeFontHex(" #abc "))
        org.junit.Assert.assertEquals("#3E6B8A", normalizeFontHex("3e6b8a"))
        org.junit.Assert.assertNull(normalizeFontHex("#12345"))
        org.junit.Assert.assertNull(normalizeFontHex("#GGGGGG"))
        assertTrue(isPresetFontColor("#ffffff"))
        org.junit.Assert.assertFalse(isPresetFontColor("#123456"))
    }
}
