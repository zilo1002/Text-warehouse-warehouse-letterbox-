package com.zilo1002.cangxia.ui.theme

import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import com.zilo1002.cangxia.ui.editor.features.backgroundColors
import com.zilo1002.cangxia.ui.editor.features.sceneThemePaperColors
import com.zilo1002.cangxia.ui.editor.editorToolbarDetailTint
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotSame
import org.junit.Assert.assertNull
import org.junit.Assert.assertSame
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * 2.5.5.2 回归:
 * - 深海灯塔信 / 落日邮筒 注册为可下载全局主题（2.5.5.3 起，2.5.5.2 曾是内置系列），默认纸跟随只对默认纸生效。
 * - 夜里咪信 / 终端绿等深色主题: 卡面实际是主题深卡面时, 内容字回退到卡片时间同色的主题墨,
 *   不再深字压深底; 浅卡面保留原黑色, 笔记自选且能看清的字色保留, 非主题化路径不变。
 */
class SceneAndDarkCardInkTest {
    private fun palette(key: String) = CangxiaPalettes.options.first { it.key == key }

    @Test
    fun sceneThemesRegisteredAsDownloadableGlobals() {
        val lighthouse = palette("lighthouse_letter")
        val sunset = palette("sunset_postbox")
        assertEquals(PaletteCategory.GLOBAL, lighthouse.category)
        assertEquals(PaletteCategory.GLOBAL, sunset.category)
        assertTrue(lighthouse.requiresDownload)
        assertTrue(sunset.requiresDownload)
        assertEquals(ThemePattern.LIGHTHOUSE, lighthouse.pattern)
        assertEquals(ThemePattern.SUNSET, sunset.pattern)
        assertTrue(lighthouse.isDark)
        assertFalse(sunset.isDark)
        assertTrue(lighthouse.card.onAccent != null)
        assertTrue(sunset.card.onAccent != null)
        assertTrue(contrastRatio(lighthouse.ink, lighthouse.background) >= 7.0)
        assertTrue(contrastRatio(lighthouse.ink, lighthouse.paper) >= 7.0)
        assertTrue(contrastRatio(sunset.ink, sunset.background) >= 7.0)
        assertTrue(contrastRatio(sunset.ink, sunset.paper) >= 7.0)
        assertTrue(contrastRatio(sunset.muted, sunset.background) >= 2.5)
        assertTrue(lighthouse.isLighthouseLetter)
        assertTrue(sunset.isSunsetPostbox)
        assertFalse(palette("cat_night").isSunsetPostbox)
    }

    @Test
    fun scenePaperFollowsOnlyTheDefaultPaper() {
        val lighthouse = palette("lighthouse_letter")
        val sunset = palette("sunset_postbox")
        assertEquals(lighthouse.background to lighthouse.ink, sceneThemePaperColors("paper", lighthouse, panel = false))
        assertEquals(lighthouse.background to lighthouse.ink, sceneThemePaperColors("paper", lighthouse, panel = true))
        assertEquals(sunset.paper to sunset.ink, sceneThemePaperColors("paper", sunset, panel = false))
        assertEquals(sunset.paper to sunset.ink, sceneThemePaperColors("", sunset, panel = true))
        assertNull(sceneThemePaperColors("lined", sunset, panel = false))
        assertNull(sceneThemePaperColors("kraft", lighthouse, panel = true))
        assertNull(sceneThemePaperColors("custom:112233", sunset, panel = false))
        assertNull(sceneThemePaperColors("photo", lighthouse, panel = false))
        assertNull(sceneThemePaperColors("paper", palette("warm"), panel = false))
        assertNull(sceneThemePaperColors("paper", palette("cat_night"), panel = true))
    }

    @Test
    fun darkThemesContentInkFallsBackToTheTimeColourOnTheirDarkCardFace() {
        val (lightSurface, paperText) = backgroundColors("paper")
        for (key in listOf("cat_night", "terminal")) {
            val palette = palette(key)
            val colors = homeCardColors(palette, "paper", lightSurface, paperText, "#1F1E1D", photoText = null)
            // 内容字与 meta（时间）同色同源，实际卡面上达标可读。
            assertEquals(palette.ink, colors.metaInk)
            assertEquals(palette.ink, colors.contentInk)
            assertTrue("$key content on card", contrastRatio(colors.contentInk, opaqueOver(colors.surface, palette.background)) >= 4.5)

            val direct = cardContentInkOnGround(
                "#1F1E1D", paperText,
                opaqueOver(themeCardSurfaceColor(palette), palette.background),
                palette.ink,
            )
            assertEquals(palette.ink, direct)
        }
        // 同根因审计: night / moye / galaxy / eye_amber_dark 在实际用主题深卡面的路径上同样受益。
        for (key in listOf("night", "moye", "galaxy", "eye_amber_dark")) {
            val palette = palette(key)
            val ink = cardContentInkOnGround(
                "#1F1E1D", paperText,
                opaqueOver(themeCardSurfaceColor(palette), palette.background),
                palette.ink,
            )
            assertEquals(key, palette.ink, ink)
            assertTrue(key, contrastRatio(ink, themeCardSurfaceColor(palette).copy(alpha = 1f)) >= 3.0)
        }
    }

    @Test
    fun lightFaceAndChosenReadableColoursStayUntouched() {
        val (lightSurface, paperText) = backgroundColors("paper")
        // 浅色主题（白日咪信）卡面是浅纸: 原来的深色阅读字保留，不翻成主题绿/奶油。
        val day = palette("cat_day")
        val dayColors = homeCardColors(day, "paper", lightSurface, paperText, "#1F1E1D", photoText = null)
        assertEquals(Color(0xFF1F1E1D), dayColors.contentInk)
        assertEquals(Color(0xFF1F1E1D), cardContentInkOnGround("#1F1E1D", paperText, lightSurface, palette("terminal").ink))

        // 笔记自选白色在深卡面上看得清: 保留白色，不强制改成主题墨。
        val night = palette("cat_night")
        val ground = opaqueOver(themeCardSurfaceColor(night), night.background)
        assertEquals(Color.White, cardContentInkOnGround("#FFFFFF", paperText, ground, night.ink))

        // 非主题化路径: 内置 warm 的自有深纸篇仍用自己的纸色与阅读色。
        val warm = palette("warm")
        val (darkSurface, darkText) = backgroundColors("dark")
        val ownDark = homeCardColors(warm, "dark", darkSurface, darkText, "#1F1E1D", photoText = null)
        assertEquals(darkSurface, ownDark.surface)
        assertEquals(darkText, ownDark.contentInk)

        // readingCardTextColor 原行为不变（阅读页镜像判定仍按笔记自己的纸面）。
        assertEquals(paperText, readingCardTextColor("#1F1E1D", paperText, lightSurface))
        assertEquals(Color(0xFF1F1E1D), readingCardTextColor("#FFFFFF", paperText, lightSurface))
    }

    @Test
    fun sunsetTapeAppliesOnlyToSunsetPostbox() {
        val base = Modifier
        assertSame(base, base.sceneCardTape(palette("warm")))
        assertSame(base, base.sceneCardTape(palette("lighthouse_letter")))
        assertNotSame(base, base.sceneCardTape(palette("sunset_postbox")))
    }
    private fun contrastRatio(a: Color, b: Color): Double {
        fun lum(c: Color): Double {
            fun f(v: Float): Double { val x = v.toDouble(); return if (x <= 0.03928) x / 12.92 else Math.pow((x + 0.055) / 1.055, 2.4) }
            return 0.2126 * f(c.red) + 0.7152 * f(c.green) + 0.0722 * f(c.blue)
        }
        val l1 = lum(a); val l2 = lum(b)
        val hi = maxOf(l1, l2); val lo = minOf(l1, l2)
        return (hi + 0.05) / (lo + 0.05)
    }

    @Test
    fun sceneDrawerColorsFollowGlobalThemes() {
        val lighthouse = palette("lighthouse_letter")
        val sunset = palette("sunset_postbox")
        val lb = sceneDrawerColors(lighthouse)!!
        assertEquals(lighthouse.paper, lb.selectedContainer)
        assertEquals(lighthouse.ink, lb.selectedText)
        assertEquals(lighthouse.ink, lb.unselectedText)
        assertTrue(contrastRatio(lb.selectedText, lb.selectedContainer) >= 4.5)
        assertTrue(contrastRatio(lb.unselectedText, lighthouse.background) >= 4.5)
        val sb = sceneDrawerColors(sunset)!!
        assertEquals(sunset.accent, sb.selectedContainer)
        assertEquals(sunset.card.onAccent, sb.selectedText)
        assertEquals(sunset.ink, sb.unselectedText)
        assertTrue(contrastRatio(sb.selectedText, sb.selectedContainer) >= 4.5)
        assertTrue(contrastRatio(sb.unselectedText, sunset.background) >= 4.5)
        // 2.5.5.5 圣诞最终版：未选奶油字落深松绿 menuSurface，选中金胶囊配深字（此前圣诞走默认菜单色没换）。
        val christmas = palette("christmas_b")
        val xb = sceneDrawerColors(christmas)!!
        assertEquals(christmas.accent, xb.selectedContainer)
        assertEquals(christmas.card.onAccent, xb.selectedText)
        assertEquals(christmas.effectiveBackdropInk, xb.unselectedText)
        assertTrue(contrastRatio(xb.selectedText, xb.selectedContainer) >= 4.5)
        assertTrue(contrastRatio(xb.unselectedText, christmas.background) >= 4.5)
        // 2.5.5.6 圣诞卡片补暖色柔影（此前 christmas_b 无 warmShadow，卡片平贴无投影）。
        assertTrue(christmas.card.warmShadow)
    }

    @Test
    fun sceneEditorDetailTintsFollowArtwork() {
        val lighthouse = palette("lighthouse_letter")
        val sunset = palette("sunset_postbox")
        assertEquals(LighthouseMint, editorToolbarDetailTint(lighthouse, null))
        assertEquals(SunsetOlive, editorToolbarDetailTint(sunset, null))
        assertEquals(Color(0xFF123456), editorToolbarDetailTint(lighthouse, Color(0xFF123456)))
        assertEquals(palette("christmas_b").accent, editorToolbarDetailTint(palette("christmas_b"), null))
    }
}
