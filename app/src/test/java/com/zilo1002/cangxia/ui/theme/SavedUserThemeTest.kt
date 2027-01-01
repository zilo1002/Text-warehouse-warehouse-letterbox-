package com.zilo1002.cangxia.ui.theme

import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/**
 * 2.5.5.6 自定义主题「另存」: 整套独立副本、自动编号不撞名、可改名、进备份往返。
 * Covers the pure list/serialization helpers the editor, selector and backup share.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class SavedUserThemeTest {

    private fun fullConfig() = UserThemeConfig(
        base = "night",
        accent = 0xFF3E6FA8.toInt(),
        image = "bg_restore_u1_photo.img",
        transparency = .7f,
        fontFamily = "notoSerifSc",
        textColor = 0xFFFFFFFF.toInt(),
        glassEnabled = true,
        glassIntensity = .8f,
        cardMaterial = "glass",
        outlineColor = 0xFF123456.toInt(),
        outlineEnabled = false,
        cardColor = 0xFF203040.toInt(),
        backgroundColor = 0xFFDEBC89.toInt(),
        cardGlassIntensity = .65f,
        menuMaterial = "solid",
        menuColor = 0xFF405060.toInt(),
        menuGlassIntensity = .3f,
        toolbarMaterial = "transparent",
        toolbarColor = 0xFF607080.toInt(),
        toolbarGlassIntensity = .9f,
        toolbarStyle = "fan",
        toolbarFloatX = .25f,
        toolbarFloatY = .75f,
        selectionPosition = "bottom_left",
        selectionStyle = "bubble",
        selectionSideCorner = "bottom_left",
        selectionBgColor = 0xFF112233.toInt(),
        selectionTagColor = 0xFF223344.toInt(),
        selectionLockColor = 0xFF334455.toInt(),
        selectionMoveColor = 0xFF445566.toInt(),
        selectionDeleteColor = 0xFF556677.toInt(),
        selectionBgMaterial = "transparent",
        selectionBgOpacity = .42f,
        readerMenuStyle = "full",
    )

    private fun saved(id: String, name: String, cfg: UserThemeConfig = fullConfig()) =
        SavedUserTheme(id, name, cfg)

    @Test
    fun nextNumberStartsAtOneAndNeverCollides() {
        assertEquals(1, nextSavedUserThemeNumber(emptyList()))
        assertEquals(4, nextSavedUserThemeNumber(listOf("自定义主题1", "自定义主题3")))
        assertEquals(3, nextSavedUserThemeNumber(listOf("Custom theme 2")))
        assertEquals(3, nextSavedUserThemeNumber(listOf("Custom Theme 2")))
        assertEquals(11, nextSavedUserThemeNumber(listOf("自定义主题10")))
        assertEquals(2, nextSavedUserThemeNumber(listOf("自訂主題1")))
        assertEquals(2, nextSavedUserThemeNumber(listOf("自定义主题 1")))
    }

    @Test
    fun renamedNonPatternNamesDoNotStealNumbers() {
        assertEquals(1, nextSavedUserThemeNumber(listOf("我的主题", "自定义主题x", "自定义主题", "abc123")))
        assertEquals(2, nextSavedUserThemeNumber(listOf("我的主题", "自定义主题1")))
    }

    @Test
    fun storageRoundTripPreservesWholeSet() {
        val list = listOf(
            saved("u1", "自定义主题1"),
            saved("u2", "自定义主题2", fullConfig().copy(accent = 0xFFFF0000.toInt(), image = "")),
        )
        assertEquals(list, parseSavedUserThemes(savedUserThemesToJson(list)))
    }

    @Test
    fun parseToleratesEmptyAndGarbage() {
        assertEquals(emptyList<SavedUserTheme>(), parseSavedUserThemes(null))
        assertEquals(emptyList<SavedUserTheme>(), parseSavedUserThemes(""))
        assertEquals(emptyList<SavedUserTheme>(), parseSavedUserThemes("not json"))
        assertEquals(emptyList<SavedUserTheme>(), parseSavedUserThemes("[]"))
    }

    @Test
    fun invalidIdIsRejected() {
        val bad = saved("bad id!", "x").toJson()
        assertNull(SavedUserTheme.fromJson(bad))
        val noId = saved("u1", "x").toJson().put("id", "")
        assertNull(SavedUserTheme.fromJson(noId))
        assertNull(SavedUserTheme.fromJson(null))
    }

    @Test
    fun duplicateIdsKeepFirstOnly() {
        val first = saved("u1", "自定义主题1")
        val raw = savedUserThemesToJson(listOf(first, saved("u1", "覆盖者")))
        assertEquals(listOf(first), parseSavedUserThemes(raw))
    }

    @Test
    fun appendNeverOverwritesExistingCopy() {
        val existing = listOf(saved("u1", "自定义主题1"))
        assertEquals(existing, appendedSavedTheme(existing, saved("u1", "自定义主题2")))
        val appended = appendedSavedTheme(existing, saved("u2", "自定义主题2"))
        assertEquals(2, appended.size)
        assertEquals("u1", appended[0].id)
        assertEquals("u2", appended[1].id)
    }

    @Test
    fun savedCopyIsIndependentOfLaterWorkingEdits() {
        val working = fullConfig()
        val stored = saved("u1", "自定义主题1", working)
        val editedWorking = working.copy(accent = 0xFF000000.toInt(), textColor = null, image = "other.img")
        assertEquals(working, stored.config)
        assertTrue(stored.config != editedWorking)
    }

    @Test
    fun renameTrimsAndRejectsBlankOrUnknown() {
        val list = listOf(saved("u1", "自定义主题1"), saved("u2", "自定义主题2"))
        val renamed = renamedSavedThemes(list, "u1", "  夜里灯塔  ")
        assertEquals("夜里灯塔", renamed?.first { it.id == "u1" }?.name)
        assertEquals("自定义主题2", renamed?.first { it.id == "u2" }?.name)
        assertNull(renamedSavedThemes(list, "u1", "   "))
        assertNull(renamedSavedThemes(list, "missing", "新名字"))
    }

    @Test
    fun replaceAndRemoveTouchOnlyTarget() {
        val list = listOf(saved("u1", "一"), saved("u2", "二"))
        val replaced = replacedSavedTheme(list, saved("u2", "二改", fullConfig().copy(transparency = .1f)))
        assertEquals("二改", replaced?.first { it.id == "u2" }?.name)
        assertEquals("一", replaced?.first { it.id == "u1" }?.name)
        assertNull(replacedSavedTheme(list, saved("missing", "无")))
        val removed = withoutSavedTheme(list, "u1")
        assertEquals(listOf("u2"), removed.map { it.id })
        assertEquals(list, withoutSavedTheme(list, "missing"))
    }

    @Test
    fun jsonCarriesConfigNotJustName() {
        val entry = saved("u9", "自定义主题9")
        val json: JSONObject = entry.toJson()
        assertEquals("u9", json.optString("id"))
        assertEquals("自定义主题9", json.optString("name"))
        assertEquals(fullConfig(), UserThemeConfig.parse(json.optJSONObject("config")?.toString()))
        assertEquals(entry, SavedUserTheme.fromJson(json))
    }

    @Test
    fun layoutStylesRoundTripAndOldArchivesKeepDefaults() {
        // 2.6.0: every style word round-trips through encode/parse.
        val cfg = fullConfig()
        assertEquals(cfg, UserThemeConfig.parse(cfg.encode()))
        assertEquals(ToolbarStyle.FAN, cfg.toolbarStyleEnum)
        assertEquals(SelectionStyle.BUBBLE, cfg.selectionStyleEnum)
        assertEquals(SelectionPosition.BOTTOM_LEFT, cfg.selectionPositionEnum)
        assertEquals(SelectionSideCorner.BOTTOM_LEFT, cfg.selectionSideCornerEnum)
        assertEquals(ReaderMenuStyle.FULL, cfg.readerMenuStyleEnum)
        // All enum stored words parse back to themselves; unknown words fall back to defaults.
        ToolbarStyle.entries.forEach { assertEquals(it, ToolbarStyle.fromStored(it.stored)) }
        SelectionStyle.entries.forEach { assertEquals(it, SelectionStyle.fromStored(it.stored)) }
        SelectionPosition.entries.forEach { assertEquals(it, SelectionPosition.fromStored(it.stored)) }
        SelectionSideCorner.entries.forEach { assertEquals(it, SelectionSideCorner.fromStored(it.stored)) }
        ReaderMenuStyle.entries.forEach { assertEquals(it, ReaderMenuStyle.fromStored(it.stored)) }
        assertEquals(ToolbarStyle.NORMAL, ToolbarStyle.fromStored("nope"))
        assertEquals(SelectionStyle.NORMAL, SelectionStyle.fromStored(null))
        assertEquals(ReaderMenuStyle.SCROLL, ReaderMenuStyle.fromStored("nope"))
        // An archive saved before 2.6.0 parses to the old behaviour exactly.
        val old = UserThemeConfig.parse("""{"base":"warm","accent":-2568257}""")!!
        assertEquals(ToolbarStyle.NORMAL, old.toolbarStyleEnum)
        assertEquals(SelectionStyle.NORMAL, old.selectionStyleEnum)
        assertEquals(SelectionPosition.TOP_RIGHT, old.selectionPositionEnum)
        assertEquals(ReaderMenuStyle.SCROLL, old.readerMenuStyleEnum)
        assertNull(old.toolbarFloatX)
        assertNull(old.selectionBgColor)
        assertEquals("", old.selectionBgMaterial)
        assertNull(old.selectionBgOpacity)
        assertTrue(!UserThemeConfig().encode().contains("selectionBgMaterial"))
        // Defaults are not written, so re-saving an old theme keeps its archive clean.
        assertTrue(!UserThemeConfig().encode().contains("toolbarStyle"))
        assertTrue(!UserThemeConfig().encode().contains("readerMenuStyle"))
    }

    @Test
    fun referenceTonesAreMainDeepAndSoft() {
        // 2.5.6.7 参考色: 本色 / 深一档 / 柔一档, every tone opaque and tappable as a colour choice.
        val main = androidx.compose.ui.graphics.Color(0xFFDEBC89)
        val tones = referenceTones(main, androidx.compose.ui.graphics.Color(0xFFFBFAF6))
        assertEquals(3, tones.size)
        assertEquals(main, tones[0])
        assertTrue(tones[1].red < main.red && tones[1].green < main.green)
        assertTrue(tones[2].red > main.red)
        assertTrue(tones.all { it.alpha == 1f })
    }

    @Test
    fun selectionFourCornersAndOldSideStripKeepsItsCorner() {
        // 2.6.6.0: four corners, each round-trips.
        SelectionPosition.entries.forEach { pos ->
            val cfg = UserThemeConfig(selectionStyle = "bubble", selectionPosition = pos.stored)
            assertEquals(pos, UserThemeConfig.parse(cfg.encode())!!.selectionPositionEnum)
        }
        assertTrue(SelectionPosition.BOTTOM_RIGHT.isBottom && !SelectionPosition.BOTTOM_RIGHT.isLeft)
        assertTrue(SelectionPosition.TOP_LEFT.isLeft && !SelectionPosition.TOP_LEFT.isBottom)
        // An older 竖边收纳型 theme (no position, own corner) stays at that bottom corner.
        val oldRight = UserThemeConfig.parse("""{"base":"warm","accent":-2568257,"selectionStyle":"side"}""")!!
        assertEquals(SelectionPosition.BOTTOM_RIGHT, oldRight.selectionPositionEnum)
        val oldLeft = UserThemeConfig.parse("""{"base":"warm","accent":-2568257,"selectionStyle":"side","selectionSideCorner":"bottom_left"}""")!!
        assertEquals(SelectionPosition.BOTTOM_LEFT, oldLeft.selectionPositionEnum)
        // 气囊型 only 右上/左下, 竖边收纳型 only 左下/右下 (2.6.6.2).
        assertEquals(SelectionPosition.TOP_RIGHT, UserThemeConfig(selectionStyle = "capsule", selectionPosition = "bottom_right").selectionPositionEnum)
        assertEquals(SelectionPosition.BOTTOM_LEFT, UserThemeConfig(selectionStyle = "capsule", selectionPosition = "bottom_left").selectionPositionEnum)
        assertEquals(SelectionPosition.BOTTOM_RIGHT, UserThemeConfig(selectionStyle = "side", selectionPosition = "top_left").selectionPositionEnum)
        assertEquals(SelectionPosition.BOTTOM_LEFT, UserThemeConfig(selectionStyle = "side", selectionPosition = "bottom_left").selectionPositionEnum)
        // Other styles with no position keep 右上.
        val oldBubble = UserThemeConfig.parse("""{"base":"warm","accent":-2568257,"selectionStyle":"bubble"}""")!!
        assertEquals(SelectionPosition.TOP_RIGHT, oldBubble.selectionPositionEnum)
    }
}
