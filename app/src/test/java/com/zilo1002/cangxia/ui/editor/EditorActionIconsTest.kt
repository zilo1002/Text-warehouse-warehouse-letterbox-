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
    fun toolbarOutlineFollowsTheThemeMasterSwitchAndChosenColor() {
        val ground = Color.White
        val green = Color(0xFF3F7D5C)
        assertEquals(null, editorToolbarOutlineColor(enabled = false, background = ground, chosen = green))
        assertEquals(green, editorToolbarOutlineColor(enabled = true, background = ground, chosen = green))
        assertEquals(Color.Black, editorToolbarOutlineColor(enabled = true, background = ground, chosen = null))
        assertEquals(Color.White, editorToolbarOutlineColor(enabled = true, background = Color.Black, chosen = null))
        assertEquals(null, editorToolbarOutlineColor(enabled = true, background = null, chosen = green))
        // Custom theme: automatic outline contrasts with dark glyph ink AND light ground,
        // instead of invisible black around dark ink.
        assertEquals(green, editorToolbarOutlineColor(
            enabled = true, background = ground, chosen = null,
            fill = Color(0xFF232323), always = true, autoCandidates = listOf(green),
        ))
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
