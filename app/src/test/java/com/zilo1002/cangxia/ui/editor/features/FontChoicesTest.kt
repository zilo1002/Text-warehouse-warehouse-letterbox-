package com.zilo1002.cangxia.ui.editor.features

import java.io.File
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class FontChoicesTest {
    @Test
    fun offersExpandedSystemFontStyles() {
        val keys = FontChoices.map { it.first }.toSet()
        assertTrue(keys.size >= 10)
        assertTrue(keys.containsAll(setOf("sansLight", "sansMedium", "sansCondensed", "sansBlack", "serifMono", "casual")))
    }

    @Test
    fun storedFontIdsFromEarlierVersionsAreUnchangedAndNewFontsOnlyAppend() {
        val legacy = listOf(
            "default", "sans", "sansLight", "sansMedium", "sansCondensed", "sansBlack",
            "serif", "serifMono", "cursive", "casual", "monospace", "bold",
        )
        assertEquals(legacy, FontChoices.take(legacy.size).map { it.first })
        legacy.forEach { assertNull("$it must stay a system family", bundledFontRes(it)) }
        assertEquals(FontChoices.size, FontChoices.map { it.first }.toSet().size)
    }

    @Test
    fun bundledChineseFontsHaveAResourceAndTheirLicenceInTheRepo() {
        val bundled = FontChoices.map { it.first }.filter { it in BundledFontKeys }
        assertEquals(BundledFontKeys, bundled.toSet())
        assertTrue(bundled.size >= 5)
        bundled.forEach { assertNotNull(it, bundledFontRes(it)) }
        val files = mapOf(
            "maShanZheng" to ("cx_ma_shan_zheng.ttf" to "MaShanZheng-OFL.txt"),
            "zhiMangXing" to ("cx_zhi_mang_xing.ttf" to "ZhiMangXing-OFL.txt"),
            "longCang" to ("cx_long_cang.ttf" to "LongCang-OFL.txt"),
            "liuJianMaoCao" to ("cx_liu_jian_mao_cao.ttf" to "LiuJianMaoCao-OFL.txt"),
            "zcoolKuaiLe" to ("cx_zcool_kuaile.ttf" to "ZCOOLKuaiLe-OFL.txt"),
            "zcoolXiaoWei" to ("cx_zcool_xiaowei.ttf" to "ZCOOLXiaoWei-OFL.txt"),
        )
        assertEquals(BundledFontKeys, files.keys)
        val module = listOf(File("src/main"), File("app/src/main")).first { it.isDirectory }
        files.values.forEach { (font, licence) ->
            val f = File(module, "res/font/$font")
            assertTrue("$font missing", f.isFile && f.length() in 1_000_000L..9_000_000L)
            val text = File(module, "assets/licenses/fonts/$licence").readText()
            assertTrue("$licence must be SIL OFL", text.contains("SIL Open Font License, Version 1.1"))
        }
    }
}
