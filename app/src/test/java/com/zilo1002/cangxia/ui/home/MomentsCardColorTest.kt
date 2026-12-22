package com.zilo1002.cangxia.ui.home

import androidx.compose.ui.graphics.Color
import com.zilo1002.cangxia.ui.editor.features.backgroundColors
import com.zilo1002.cangxia.ui.theme.CangxiaPalettes
import com.zilo1002.cangxia.ui.theme.UserTheme
import com.zilo1002.cangxia.ui.theme.UserThemeConfig
import com.zilo1002.cangxia.ui.theme.contrastRatio
import com.zilo1002.cangxia.ui.theme.glassFillAlpha
import com.zilo1002.cangxia.ui.theme.homeCardColors
import com.zilo1002.cangxia.ui.theme.readableInk
import com.zilo1002.cangxia.ui.theme.readingCardFontKey
import com.zilo1002.cangxia.ui.theme.readingCardTextColor
import com.zilo1002.cangxia.ui.theme.themeCardSurfaceColor
import com.zilo1002.cangxia.ui.theme.themeTextNeedsOutline
import com.zilo1002.cangxia.ui.theme.themeTextNeedsOutlineMulti
import com.zilo1002.cangxia.ui.theme.themeTextOutlineColorMulti
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/**
 * 2.5.1.8 回归: 朋友圈卡片与首页卡共用 [homeCardColors] 同一解析 (真机截图样本:
 * 自定义主题白字 + 近白实色卡面 -> 标题/正文/头像“我”白压白看不见、日期深字可见的分裂)。
 * 首页卡与朋友圈卡都只调用这一个函数, 因此断言同一函数在同一设置下的解析值,
 * 即断言两视图一致; 内容色另与阅读页有效色 (readableInk 按该篇纸面判定) 对齐。
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class MomentsCardColorTest {


    @Test
    fun cardsMenusAndEditorToolbarShareOneSurfaceChoiceAndGlassLayerOrder() {
        val base = CangxiaPalettes.options.first { it.key == "matcha" }
        val chosen = Color(0xFF386B52)
        for (material in com.zilo1002.cangxia.ui.theme.ThemeCardMaterial.values()) {
            val palette = base.copy(
                cardColor = chosen,
                glassIntensity = .73f,
                card = base.card.copy(material = material),
            )
            val card = com.zilo1002.cangxia.ui.theme.sharedThemeSurfaceStyle(palette)
            val menu = com.zilo1002.cangxia.ui.theme.themeMenuSurfaceStyle(palette)
            val toolbar = com.zilo1002.cangxia.ui.theme.themeEditorToolbarSurfaceStyle(palette)
            assertEquals(card, menu)
            assertEquals(card, toolbar)
            assertEquals(themeCardSurfaceColor(palette), com.zilo1002.cangxia.ui.theme.themeMenuSurfaceColor(palette))
            assertEquals(themeCardSurfaceColor(palette), com.zilo1002.cangxia.ui.theme.themeEditorToolbarSurfaceColor(palette))
            assertEquals(material, card.material)
            assertEquals(.73f, card.glassIntensity, .001f)
            assertTrue(card.glassLayerBelowContent)
            if (material == com.zilo1002.cangxia.ui.theme.ThemeCardMaterial.GLASS) assertEquals(glassFillAlpha(.73f), card.color.alpha, .002f)
            if (material == com.zilo1002.cangxia.ui.theme.ThemeCardMaterial.SOLID) assertEquals(chosen, card.color)
            if (material == com.zilo1002.cangxia.ui.theme.ThemeCardMaterial.TRANSPARENT) assertEquals(Color.Transparent, card.color)
        }
    }

    @Test
    fun menuAndToolbarSurfaceOverridesAreIndependentFromCardsAndPersist() {
        val config = UserThemeConfig(
            base = "warm", cardMaterial = "solid", cardColor = 0xFFEEEEEE.toInt(),
            menuMaterial = "glass", menuColor = 0xFF24334A.toInt(), menuGlassIntensity = .81f,
            toolbarMaterial = "transparent", toolbarColor = 0xFF7A3D55.toInt(), toolbarGlassIntensity = .23f,
        )
        assertEquals(config, UserThemeConfig.parse(config.encode()))
        val palette = UserTheme.palette(config)
        val card = com.zilo1002.cangxia.ui.theme.sharedThemeSurfaceStyle(palette)
        val menu = com.zilo1002.cangxia.ui.theme.themeMenuSurfaceStyle(palette)
        val toolbar = com.zilo1002.cangxia.ui.theme.themeEditorToolbarSurfaceStyle(palette)
        assertEquals(com.zilo1002.cangxia.ui.theme.ThemeCardMaterial.SOLID, card.material)
        assertEquals(Color(0xFFEEEEEE), card.color)
        assertEquals(com.zilo1002.cangxia.ui.theme.ThemeCardMaterial.GLASS, menu.material)
        assertEquals(.81f, menu.glassIntensity, .001f)
        assertEquals(Color(0xFF24334A), menu.color.copy(alpha = 1f))
        assertEquals(com.zilo1002.cangxia.ui.theme.ThemeCardMaterial.TRANSPARENT, toolbar.material)
        assertEquals(.23f, toolbar.glassIntensity, .001f)
        assertEquals(Color.Transparent, toolbar.color)
        assertTrue(menu.glassLayerBelowContent && toolbar.glassLayerBelowContent)
        assertFalse(menu == card || toolbar == card || menu == toolbar)
    }

    @Test
    fun drawerLabelsUseThemeInkAndSignatureFieldIsFixedDarkOnLightGround() {
        val drawer = java.io.File("src/main/java/com/zilo1002/cangxia/ui/home/HomeDrawer.kt").readText()
        assertTrue(drawer.contains("color: androidx.compose.ui.graphics.Color = CangxiaInk"))
        assertFalse(drawer.contains("color = if (selected) CangxiaInk else CangxiaMuted"))
        val settings = java.io.File("src/main/java/com/zilo1002/cangxia/ui/home/HomeDialogs.kt").readText()
        val field = settings.substringAfter("OutlinedTextField(\n                        value = signature").substringBefore("Spacer(Modifier.height(10.dp))")
        assertTrue(field.contains("focusedTextColor = Color(0xFF1F1E1D)"))
        assertTrue(field.contains("unfocusedTextColor = Color(0xFF1F1E1D)"))
        assertTrue(field.contains("focusedContainerColor = Color(0xFFFBFAF6)"))
        assertFalse(field.contains("CangxiaInk") || field.contains("palette.ink"))
    }

    @Test
    fun screenshotCaseContentInkMirrorsReadingNeverWhiteOnNearWhite() {
        // 截图设置: 自定义主题选了白字 (themeTextColor 白)、卡片材质实色, 笔记是默认浅纸 + 未自选字色哨兵。
        val palette = UserTheme.palette(
            UserThemeConfig(base = "warm", textColor = 0xFFFFFFFF.toInt(), cardMaterial = "solid")
        )
        assertEquals(Color.White, palette.ink)
        assertEquals(Color.White, palette.themeTextColor)
        val (noteSurface, paperText) = backgroundColors("paper")
        assertEquals(Color(0xFFFBFAF6), noteSurface)
        assertEquals(Color(0xFF1F1E1D), paperText)

        // 首页卡与朋友圈卡同走 homeCardColors (NoteCard / MomentsItem 同一调用)。
        val colors = homeCardColors(palette, "paper", noteSurface, paperText, "#1F1E1D", photoText = null)

        // 卡面: 实色取主题纸面 (近白) —— 与截图一致, 这不是错位本身。
        assertEquals(palette.paper, colors.surface)
        assertEquals(Color(0xFFFBFAF6), colors.surface)
        // 内容色: 镜像阅读模式 —— 哨兵字色取该篇纸自带字色, 绝不是主题白字。
        assertEquals(Color(0xFF1F1E1D), colors.contentInk)
        assertEquals(readingCardTextColor("#1F1E1D", paperText, noteSurface), colors.contentInk)
        // 阅读页同条件下: 哨兵先落到主题白字, 再按阅读纸面 readableInk 翻深 —— 三方最终同为深色。
        assertEquals(colors.contentInk, readableInk(palette.themeTextColor!!, noteSurface))
        // 不再白压白: 内容色对实际卡面达标可读。
        assertTrue(contrastRatio(colors.contentInk, colors.surface) >= 3.0)
        assertEquals("default", readingCardFontKey(""))
        assertEquals("serif", readingCardFontKey("serif"))

        // 界面元素 (头像“我”/作者/日期) 仍走主题墨 (白) —— 但必须按实际卡面判定描边, 不裸奔。
        assertEquals(palette.ink, colors.metaInk)
        assertTrue(themeTextNeedsOutline(colors.metaInk, colors.surface))
        assertEquals(Color(0xFF1F1E1D), themeTextOutlineColorMulti(colors.metaInk, listOf(colors.surface)))
    }

    @Test
    fun customCardColourRoundTripsAndResolvesOneFaceForEveryCardView() {
        // 自定义主题新增「卡片颜色」全局字段: 存档往返不丢, 未设置过的旧存档仍为 null (跟随基础纸色)。
        val cfg = UserThemeConfig(base = "warm", cardMaterial = "glass", cardColor = 0xFF3F7D5C.toInt())
        val parsed = UserThemeConfig.parse(cfg.encode())
        assertEquals(cfg.cardColor, parsed?.cardColor)
        assertEquals("glass", parsed?.cardMaterial)
        assertEquals(null, UserThemeConfig.parse("{\"base\":\"warm\"}")?.cardColor)

        val palette = UserTheme.palette(parsed!!)
        assertEquals(Color(0xFF3F7D5C), palette.cardColor)
        // 毛玻璃: 卡面 RGB 即所选卡片颜色、alpha 为共用毛玻璃填充浓度 —— themeCardSurfaceColor 是唯一卡面解析。
        val glassFace = themeCardSurfaceColor(palette)
        assertEquals(Color(0xFF3F7D5C).copy(alpha = 1f), glassFace.copy(alpha = 1f))
        assertEquals(glassFillAlpha(0.5f), glassFace.alpha, .001f)
        // 实色: 直接用所选卡片颜色。
        val solidPalette = UserTheme.palette(cfg.copy(cardMaterial = "solid"))
        assertEquals(Color(0xFF3F7D5C), themeCardSurfaceColor(solidPalette))

        // 首页卡与朋友圈卡同一解析: 普通纸篇与显式材质下任意纸篇, 卡面都等于唯一卡面解析结果。
        val (lightSurface, lightText) = backgroundColors("paper")
        val plain = homeCardColors(palette, "paper", lightSurface, lightText, "#1F1E1D", photoText = null)
        assertEquals(glassFace, plain.surface)
        val (darkSurface, darkText) = backgroundColors("dark")
        val ownDark = homeCardColors(palette, "dark", darkSurface, darkText, "#1F1E1D", photoText = null)
        assertEquals(glassFace, ownDark.surface)
    }

    @Test
    fun ownDarkPaperKeepsItsFaceAndReadingColourOnUnthemedPaletteAndTransparentStaysClear() {
        // 内置 warm 无 onAccent、无显式材质: 深色自有纸篇的卡面就是自己的纸色, 内容色为该篇阅读色 (浅字)。
        val warm = CangxiaPalettes.options.first { it.key == "warm" }
        val (darkSurface, darkText) = backgroundColors("dark")
        val colors = homeCardColors(warm, "dark", darkSurface, darkText, "#1F1E1D", photoText = null)
        assertEquals(darkSurface, colors.surface)
        assertEquals(Color(0xFFFBFAF6), colors.contentInk)
        assertTrue(contrastRatio(colors.contentInk, colors.surface) >= 3.0)
        // 可读的自选阅读色原样通过 (镜像阅读模式, 不被卡面材质改写)。
        val (lightSurface, lightText) = backgroundColors("paper")
        val chosen = homeCardColors(warm, "paper", lightSurface, lightText, "#3F7D5C", photoText = null)
        assertEquals(Color(0xFF3F7D5C), chosen.contentInk)

        // 透明材质: 卡面全透明 (浮在主题底上), 内容色仍是同一条阅读色解析, 不随材质另造取色。
        val clearPalette = UserTheme.palette(UserThemeConfig(base = "warm", cardMaterial = "transparent"))
        val clear = homeCardColors(clearPalette, "paper", lightSurface, lightText, "#1F1E1D", photoText = null)
        assertEquals(Color.Transparent, clear.surface)
        assertEquals(Color(0xFF1F1E1D), clear.contentInk)
    }

    @Test
    fun drawerSecondaryWindowTitlesOutlineOnlyByActualGround() {
        // 2.5.1.8 左侧菜单次窗口标题: 描边只在标题色压实际底色看不清时触发 (底色为弹窗 surface),
        // 对比足够时不描边; 这是 ThemeText 的 backgroundForOutline 判定, 色值本身不翻转。
        val surface = Color(0xFFFBFAF6)
        val darkSurface = Color(0xFF171A20)
        // 浅底 + 白字: 触发, 自动描边取深色。
        assertTrue(themeTextNeedsOutline(Color.White, surface))
        assertTrue(themeTextNeedsOutlineMulti(Color.White, listOf(surface)))
        assertEquals(Color(0xFF1F1E1D), themeTextOutlineColorMulti(Color.White, listOf(surface)))
        // 深底 + 深字: 对称触发, 自动描边取浅色。
        assertTrue(themeTextNeedsOutline(Color(0xFF232323), darkSurface))
        assertEquals(Color(0xFFFBFAF6), themeTextOutlineColorMulti(Color(0xFF232323), listOf(darkSurface)))
        // 对比足够: 不触发 (白字在深底上、深字在浅底上)。
        assertFalse(themeTextNeedsOutlineMulti(Color.White, listOf(darkSurface)))
        assertEquals(null, themeTextOutlineColorMulti(Color(0xFF232323), listOf(surface)))
        // 用户自选描边色在需要时优先 (与既有规则一致)。
        assertEquals(
            Color(0xFFD64541),
            themeTextOutlineColorMulti(Color.White, listOf(surface), Color(0xFFD64541)),
        )
    }
}
