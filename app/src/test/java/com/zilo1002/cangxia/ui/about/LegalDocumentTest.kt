package com.zilo1002.cangxia.ui.about

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

class LegalDocumentTest {
    // Gradle runs unit tests with the app module as working directory.
    private fun asset(doc: LegalDoc) = File("src/main/assets/${doc.chineseAsset}").readText()
    private val languages = listOf("", ".en", ".ja", ".ko", ".zh-TW", ".zh-HK")
    private fun variants(doc: LegalDoc) = languages.map { File("src/main/assets/" + doc.chineseAsset.removeSuffix(".md") + it + ".md") }

    @Test
    fun repoRootCopiesMatchTheBundledDocuments() {
        val copies = mapOf(
            "../PRIVACY.md" to "legal/privacy.md", "../TERMS.md" to "legal/terms.md",
            "../PRIVACY.en.md" to "legal/privacy.en.md", "../TERMS.en.md" to "legal/terms.en.md",
        )
        for ((path, assetPath) in copies) {
            assertEquals("$path must equal assets/$assetPath", File("src/main/assets/$assetPath").readText(), File(path).readText())
        }
    }

    @Test
    fun everyLanguageVersionExistsWithVersionContactAndStructure() {
        for (doc in LegalDoc.values()) {
            val zhSections = parseLegalMarkdown(asset(doc)).count { it is LegalBlock.Heading && it.level == 2 }
            assertTrue(zhSections >= 10)
            for (file in variants(doc)) {
                assertTrue("${file.name} missing", file.isFile)
                val text = file.readText()
                assertTrue(file.name, text.contains("1.6.2"))
                assertTrue(file.name, text.contains("2026"))
                assertTrue(file.name, text.contains(DEVELOPER_EMAIL))
                assertTrue(file.name, text.contains(DEVELOPER_NAME))
                val blocks = parseLegalMarkdown(text)
                assertTrue(file.name, blocks.first() is LegalBlock.Heading)
                // Translations keep the same sections as the Simplified Chinese original, which prevails.
                assertEquals(file.name, zhSections, blocks.count { it is LegalBlock.Heading && it.level == 2 })
            }
        }
        assertTrue(asset(LegalDoc.PRIVACY).contains("版本：1.6.2"))
        assertTrue(asset(LegalDoc.PRIVACY).contains("生效日期：2026年12月2日"))
    }

    @Test
    fun eachStringsFilePointsAtItsOwnLanguageVersion() {
        val expected = mapOf(
            "values" to ".en", "values-zh" to "", "values-zh-rTW" to ".zh-TW",
            "values-zh-rHK" to ".zh-HK", "values-ja" to ".ja", "values-ko" to ".ko",
        )
        for ((folder, suffix) in expected) {
            val xml = File("src/main/res/$folder/strings.xml").readText()
            assertTrue(folder, xml.contains("<string name=\"legal_privacy_asset\">legal/privacy$suffix.md</string>"))
            assertTrue(folder, xml.contains("<string name=\"legal_terms_asset\">legal/terms$suffix.md</string>"))
        }
    }

    @Test
    fun privacyPolicyExplainsEveryRequestedPermissionIncludingInternetForCheckUpdate() {
        val manifest = File("src/main/AndroidManifest.xml").readText()
        val permissions = Regex("""uses-permission\s+android:name="android\.permission\.([A-Z_]+)"""")
            .findAll(manifest).map { it.groupValues[1] }.toList()
        assertTrue(permissions.isNotEmpty())
        // 1.6.9: INTERNET exists only for 检查更新; the policy must say so (checked by the loop below).
        assertTrue("INTERNET" in permissions)
        for (file in variants(LegalDoc.PRIVACY)) {
            val privacy = file.readText()
            for (permission in permissions) assertTrue("${file.name} must explain $permission", privacy.contains(permission))
        }
    }

    @Test
    fun parserHandlesHeadingsItemsParagraphsAndBold() {
        val blocks = parseLegalMarkdown(
            """
            # 标题
            第一行
            第二行

            ## 一、小节
            1. 第一条 **重要**
               - 子项
            - 圆点
            """.trimIndent(),
        )
        assertEquals(
            listOf(
                LegalBlock.Heading(1, "标题"),
                LegalBlock.Paragraph("第一行\n第二行"),
                LegalBlock.Heading(2, "一、小节"),
                LegalBlock.Item("1.", "第一条 **重要**", 0),
                LegalBlock.Item("•", "子项", 1),
                LegalBlock.Item("•", "圆点", 0),
            ),
            blocks,
        )
        assertEquals(listOf("第一条 " to false, "重要" to true), splitBold("第一条 **重要**"))
        assertEquals(listOf("a **b" to false), splitBold("a **b"))
        assertEquals(LegalDoc.TERMS, LegalDoc.fromRoute("terms"))
    }
}
