package com.zilo1002.cangxia.ui.editor

import androidx.compose.ui.graphics.Color
import com.zilo1002.cangxia.ui.theme.CangxiaPalettes
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class EditorActionIconsTest {
    @Test
    fun bottomToolbarUsesTheSixteenCEGlyphs() {
        val glyphs = EditorToolGlyph.values()
        // 2.4.9.6: the daytime C+E composite landed — 16 distinct glyphs, fold is the three-part
        // page (not the old star), and the image glyph is the E mountain-and-sun.
        assertEquals(16, glyphs.size)
        assertEquals(16, glyphs.toSet().size)
        assertTrue(EditorToolGlyph.FOLD in glyphs)
        assertTrue(EditorToolGlyph.IMAGE in glyphs)
        assertTrue(EditorToolGlyph.DRAW in glyphs)
        assertTrue(EditorToolGlyph.STICKER in glyphs)
    }

    @Test
    fun detailTintFollowsTheCatThemesAndThePhoto() {
        val byKey = CangxiaPalettes.options.associateBy { it.key }
        // Cat themes: the bright yellow-green eye colour itself.
        assertEquals(byKey.getValue("cat_day").accent, editorToolbarDetailTint(byKey.getValue("cat_day"), null))
        assertEquals(byKey.getValue("cat_night").accent, editorToolbarDetailTint(byKey.getValue("cat_night"), null))
        // Other themes: their accentDark.
        assertEquals(byKey.getValue("warm").accentDark, editorToolbarDetailTint(byKey.getValue("warm"), null))
        // Over a photo the photo's own tint wins, cats included.
        val photoTint = Color(0xFF123456)
        assertEquals(photoTint, editorToolbarDetailTint(byKey.getValue("cat_day"), photoTint))
        assertEquals(photoTint, editorToolbarDetailTint(byKey.getValue("warm"), photoTint))
    }

    @Test
    fun topBarMaterialIconsStayDistinctInEitherEyeProtectionState() {
        val enabled = EditorActionIcons.all(eyeProtectionEnabled = true)
        val disabled = EditorActionIcons.all(eyeProtectionEnabled = false)
        assertEquals(enabled.size, enabled.distinct().size)
        assertEquals(disabled.size, disabled.distinct().size)
        assertFalse(EditorActionIcons.preview == EditorActionIcons.eyeProtection(true))
        assertFalse(EditorActionIcons.preview == EditorActionIcons.eyeProtection(false))
    }
}
