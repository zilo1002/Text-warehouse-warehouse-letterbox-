package com.zilo1002.cangxia.ui.editor.features

import java.io.File
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class FontChoicesTest {
    @Test
    fun offersExpandedSystemFontStyles() {
        val keys = FontChoiceKeys.toSet()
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
        assertEquals(legacy + v160, FontChoiceKeys.take(legacy.size + v160.size))
        legacy.forEach { assertNull("$it must stay a system family", bundledFontRes(it)) }
        assertEquals(FontChoiceKeys.size, FontChoiceKeys.toSet().size)
        // 1.6.0 labels and resources are unchanged so existing notes render identically.
        val v160Files = listOf(
            "cx_ma_shan_zheng.ttf", "cx_zhi_mang_xing.ttf", "cx_long_cang.ttf",
            "cx_liu_jian_mao_cao.ttf", "cx_zcool_kuaile.ttf", "cx_zcool_xiaowei.ttf",
        )
        assertEquals(v160Files, v160.map { bundledFont(it)!!.file })
        assertTrue(FontChoiceKeys.none { it.startsWith("user:") })
    }

    @Test
    fun manyChineseAndEnglishFontsAreBundled() {
        assertTrue(BundledFonts.count { it.group == FontGroup.Chinese } >= 19)
        assertTrue(BundledFonts.count { it.group == FontGroup.English } >= 15)
        assertEquals(BundledFontKeys, FontChoiceKeys.filter { it in BundledFontKeys }.toSet())
    }

    @Test
    fun everyBundledFontHasAResourceAndItsLicenceInTheRepo() {
        val module = listOf(File("src/main"), File("app/src/main")).first { it.isDirectory }
        assertEquals(BundledFonts.size, BundledFonts.map { it.file }.toSet().size)
        val cloudDir = listOf(File("../cloud-fonts"), File("cloud-fonts")).first { it.isDirectory }
        BundledFonts.forEach { font ->
            val spec = font.cloud
            val f = if (spec == null) {
                assertNotNull(font.key, bundledFontRes(font.key))
                File(module, "res/font/${font.file}")
            } else {
                // Downloaded on first use (1.7.1): not in the APK; the repo copy is what was published to Gitee.
                assertNull(font.key, bundledFontRes(font.key))
                assertFalse("${font.file} must not ship in the APK", File(module, "res/font/${font.file}").exists())
                assertEquals(font.file, spec.file)
                File(cloudDir, font.file).also {
                    assertEquals(font.file, spec.bytes, it.length())
                    assertEquals(font.file, spec.sha256, sha256(it))
                }
            }
            assertTrue("${font.file} missing", f.isFile && f.length() in 20_000L..18_000_000L)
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

    @Test
    fun chineseFontsAreDownloadedAndEnglishFontsStayInTheApk() {
        BundledFonts.filter { it.group == FontGroup.Chinese }.forEach { assertNotNull(it.key, it.cloud) }
        BundledFonts.filter { it.group == FontGroup.English }.forEach { assertNull(it.key, it.cloud) }
        BundledFonts.mapNotNull { it.cloud }.forEach {
            assertTrue(it.url, it.url.startsWith("https://gitee.com/zilozarael/cangxia/releases/download/fonts-1/"))
            assertTrue(it.sha256.matches(Regex("[0-9a-f]{64}")))
        }
        assertEquals("5.6 MB", formatFontSize(5_857_936L))
    }

    @Test
    fun fontsAddedIn210AppendAfterEarlierOnes() {
        val v210 = listOf("gensenRoundedHeavy", "yozai", "lxgwZhenKai", "notoSansScThin", "notoSerifScBlack", "fusionPixel", "wingSansPinyin", "nanguoHeitiPinyin")
        val chinese = BundledFonts.filter { it.group == FontGroup.Chinese }.map { it.key }
        assertEquals(v210, chinese.takeLast(v210.size))
        assertTrue(chinese.indexOf("smileySans") < chinese.indexOf("gensenRoundedHeavy"))
        v210.forEach { assertNotNull(it, cloudFontSpec(it)) }
    }

    private fun sha256(file: File): String =
        java.security.MessageDigest.getInstance("SHA-256").digest(file.readBytes()).joinToString("") { "%02x".format(it) }
}
