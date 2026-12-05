package com.zilo1002.cangxia.ui.editor.features

import androidx.compose.ui.graphics.Color
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class SoftHighlightTest {
    @Test fun lightTextMeansSoftPaper() {
        assertTrue(isSoftPaper(Color(0xFFF5F0E6)))
        assertFalse(isSoftPaper(Color(0xFF1F1E1D)))
        assertFalse(isSoftPaper(Color.Unspecified))
    }

    @Test fun softColoursAreTranslucentSameHue() {
        val solid = highlightColorOf("FFE66D", soft = false)
        val soft = highlightColorOf("FFE66D", soft = true)
        assertEquals(1f, solid.alpha, 0.001f)
        assertTrue(soft.alpha < 0.5f)
        assertEquals(solid.red, soft.red, 0.001f)
        assertTrue(paragraphColorOf("FFE66D", soft = true).alpha < soft.alpha)
    }
}
