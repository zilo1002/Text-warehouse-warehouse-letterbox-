package com.zilo1002.cangxia.ui.about

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

class LegalDocumentTest {
    // Gradle runs unit tests with the app module as working directory.
    private fun asset(doc: LegalDoc) = File("src/main/assets/${doc.asset}").readText()
    private val repoCopies = mapOf(LegalDoc.PRIVACY to "../PRIVACY.md", LegalDoc.TERMS to "../TERMS.md")

    @Test
    fun repoRootCopiesMatchTheBundledDocuments() {
        for ((doc, path) in repoCopies) {
            assertEquals("$path must equal assets/${doc.asset}", asset(doc), File(path).readText())
        }
    }

    @Test
    fun documentsCarryVersionDateAndContact() {
        for (doc in LegalDoc.values()) {
            val text = asset(doc)
            assertTrue(text.contains("版本：1.6.2"))
            assertTrue(text.contains("生效日期：2026年12月2日"))
            assertTrue(text.contains(DEVELOPER_EMAIL))
            assertTrue(text.contains(DEVELOPER_NAME))
            val blocks = parseLegalMarkdown(text)
            assertTrue(blocks.first() is LegalBlock.Heading)
            assertTrue(blocks.count { it is LegalBlock.Heading && it.level == 2 } >= 10)
        }
    }

    @Test
    fun privacyPolicyExplainsEveryRequestedPermissionAndTheAppHasNoInternet() {
        val manifest = File("src/main/AndroidManifest.xml").readText()
        val permissions = Regex("""uses-permission\s+android:name="android\.permission\.([A-Z_]+)"""")
            .findAll(manifest).map { it.groupValues[1] }.toList()
        assertTrue(permissions.isNotEmpty())
        assertFalse("The privacy policy promises no network access", "INTERNET" in permissions)
        val privacy = asset(LegalDoc.PRIVACY)
        for (permission in permissions) assertTrue("privacy policy must explain $permission", privacy.contains(permission))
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
