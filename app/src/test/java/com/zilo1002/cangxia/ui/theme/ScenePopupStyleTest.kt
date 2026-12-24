package com.zilo1002.cangxia.ui.theme

import com.zilo1002.cangxia.ui.editor.SceneToolGlyph
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/** 2.5.5.9: 三套场景主题的编辑页弹窗统一外观与底栏扩展字形。 */
class ScenePopupStyleTest {
    private fun palette(key: String) = CangxiaPalettes.options.first { it.key == key }

    @Test
    fun onlyTheThreeSceneThemesGetThemedPopups() {
        for (key in listOf("lighthouse_letter", "sunset_postbox", "christmas_b")) {
            assertNotNull(key, scenePopupStyle(palette(key)))
        }
        for (option in CangxiaPalettes.options) {
            if (option.key !in setOf("lighthouse_letter", "sunset_postbox", "christmas_b")) {
                assertNull(option.key, scenePopupStyle(option))
            }
        }
    }

    @Test
    fun popupTextStaysReadableOnItsPanel() {
        for (key in listOf("lighthouse_letter", "sunset_postbox", "christmas_b")) {
            val style = scenePopupStyle(palette(key))!!
            assertTrue("$key ink", contrastRatio(style.ink, style.panel) >= 4.5)
            assertTrue("$key title", contrastRatio(style.title, style.panel) >= 4.5)
        }
        // 灯塔深海军蓝面，落日 / 圣诞奶油纸面。
        assertTrue(scenePopupStyle(palette("lighthouse_letter"))!!.isDark)
        assertEquals(palette("christmas_b").paper, scenePopupStyle(palette("christmas_b"))!!.panel)
        assertEquals(palette("christmas_b").accent, scenePopupStyle(palette("christmas_b"))!!.border)
    }

    @Test
    fun sceneToolbarHasAGlyphForEveryToolAfterTheDesignedOnes() {
        val glyphs = SceneToolGlyph.values()
        assertEquals(25, glyphs.size)
        assertEquals(glyphs.size, glyphs.toSet().size)
        for (name in listOf("UNDO", "REDO", "MIC", "PEN", "LAYOUT", "DROP", "SHEET", "FOLD", "DIVIDER", "TAG", "PILCROW", "SPARKLE", "TREE", "WREATH", "GARLAND")) {
            assertTrue(name, glyphs.any { it.name == name })
        }
    }
}
