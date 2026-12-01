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
        val v160 = listOf("maShanZheng", "zhiMangXing", "longCang", "liuJianMaoCao", "zcoolKuaiLe", "zcoolXiaoWei")
        assertEquals(legacy + v160, FontChoices.take(legacy.size + v160.size).map { it.first })
        legacy.forEach { assertNull("$it must stay a system family", bundledFontRes(it)) }
        assertEquals(FontChoices.size, FontChoices.map { it.first }.toSet().size)
        // 1.6.0 labels and resources are unchanged so existing notes render identically.
        val v160Files = listOf(
            "cx_ma_shan_zheng.ttf", "cx_zhi_mang_xing.ttf", "cx_long_cang.ttf",
            "cx_liu_jian_mao_cao.ttf", "cx_zcool_kuaile.ttf", "cx_zcool_xiaowei.ttf",
        )
        assertEquals(v160Files, v160.map { bundledFont(it)!!.file })
        assertTrue(FontChoices.none { it.first.startsWith("user:") })
    }

    @Test
    fun manyChineseAndEnglishFontsAreBundled() {
        assertTrue(BundledFonts.count { it.group == FontGroup.Chinese } >= 11)
        assertTrue(BundledFonts.count { it.group == FontGroup.English } >= 15)
        assertEquals(BundledFontKeys, FontChoices.map { it.first }.filter { it in BundledFontKeys }.toSet())
    }

    @Test
    fun everyBundledFontHasAResourceAndItsLicenceInTheRepo() {
        val module = listOf(File("src/main"), File("app/src/main")).first { it.isDirectory }
        assertEquals(BundledFonts.size, BundledFonts.map { it.file }.toSet().size)
        BundledFonts.forEach { font ->
            assertNotNull(font.key, bundledFontRes(font.key))
            val f = File(module, "res/font/${font.file}")
            assertTrue("${font.file} missing", f.isFile && f.length() in 20_000L..15_000_000L)
            // Upstream licence files wrap lines differently; compare with whitespace and commas normalised.
            val text = File(module, "assets/licenses/fonts/${font.licence}").readText()
                .replace(",", "").replace(Regex("\\s+"), " ").lowercase()
            assertTrue(
                "${font.licence} must be SIL OFL 1.1 or Apache 2.0",
                text.contains("sil open font license version 1.1") || text.contains("apache license") && text.contains("version 2.0"),
            )
        }
    }

    @Test
    fun pickerOpensOnTheTabOfTheCurrentFont() {
        assertEquals(0, fontPickerTabFor("default"))
        assertEquals(0, fontPickerTabFor("maShanZheng"))
        assertEquals(0, fontPickerTabFor("lxgwWenKai"))
        assertEquals(1, fontPickerTabFor("enDancingScript"))
        assertEquals(2, fontPickerTabFor("user:123e4567-e89b-12d3-a456-426614174000"))
        assertEquals(0, fontPickerTabFor("somethingUnknown"))
    }
}
