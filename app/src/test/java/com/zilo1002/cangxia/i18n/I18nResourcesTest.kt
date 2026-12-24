package com.zilo1002.cangxia.i18n

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

/**
 * 1.6.2 i18n guard: every language has every string with the same format arguments, the locale config
 * matches the shipped languages, and no user-visible Chinese text is hard-coded in Kotlin any more.
 */
class I18nResourcesTest {
    private val res = File("src/main/res")
    private val folders = listOf("values", "values-zh", "values-zh-rTW", "values-zh-rHK", "values-ja", "values-ko")

    private fun strings(folder: String): Map<String, String> =
        Regex("""<string name="(\w+)">(.*?)</string>""").findAll(File(res, "$folder/strings.xml").readText())
            .associate { it.groupValues[1] to it.groupValues[2] }

    private fun plurals(folder: String): Set<String> =
        Regex("""<plurals name="(\w+)">""").findAll(File(res, "$folder/strings.xml").readText()).map { it.groupValues[1] }.toSet()

    private fun formatArgs(s: String) = Regex("""%\d+\$[sd]""").findAll(s).map { it.value }.sorted().toList()

    @Test
    fun everyLanguageHasEveryStringWithTheSameFormatArguments() {
        val english = strings("values")
        assertTrue(english.size > 400)
        for (folder in folders) {
            val other = strings(folder)
            assertEquals("$folder keys", english.keys, other.keys)
            assertEquals("$folder plurals", plurals("values"), plurals(folder))
            for ((key, value) in english) {
                assertEquals("$folder/$key format arguments", formatArgs(value), formatArgs(other.getValue(key)))
            }
        }
        // The default (fallback) language is English, the Chinese original lives in values-zh.
        assertEquals("Cangxia", english["app_name"])
        assertEquals("仓匣", strings("values-zh")["app_name"])
        assertEquals("倉匣", strings("values-zh-rTW")["app_name"])
    }

    @Test
    fun localeConfigListsTheShippedLanguages() {
        val config = File(res, "xml/locales_config.xml").readText()
        listOf("en", "zh-CN", "zh-TW", "zh-HK", "ja", "ko").forEach { assertTrue(it, config.contains("android:name=\"$it\"")) }
        val manifest = File("src/main/AndroidManifest.xml").readText()
        assertTrue(manifest.contains("android:localeConfig=\"@xml/locales_config\""))
        // A language change must recreate the activity (fresh strings); state is restored from saved state.
        assertTrue(!manifest.contains("android:configChanges"))
    }

    @Test
    fun noHardCodedChineseUiTextInKotlin() {
        // Allowed: data formats and sample glyphs that are not UI copy.
        val allowed = mapOf(
            "InlineMediaAnchors.kt" to "stored anchor tokens 〔媒体:…〕 are data, not UI",
            "FontCatalog.kt" to "canonical Chinese font names (display names come from resources)",
            "FontPicker.kt" to "font preview sample glyphs",
            "TimeFormat.kt" to "date patterns for zh / ja / ko",
            "NumberedBullets.kt" to "Chinese numerals written as 一、二、 list markers",
            "NoteWeather.kt" to "WMO weather words stored on notes and carried by backup/history (data, not static UI copy)",
            "TimelineGrouping.kt" to "locale relative date labels (今天/昨天/今年/去年), same class as TimeFormat date patterns",
            "UserTheme.kt" to "2.5.5.6 saved custom-theme auto-name prefixes matched across locales (data matching; displayed names come from resources)",
        )
        val cjkLiteral = Regex("\"[^\"\\n]*[\\u4e00-\\u9fff][^\"\\n]*\"")
        val offenders = File("src/main/java").walkTopDown().filter { it.extension == "kt" && it.name !in allowed }.flatMap { file ->
            file.readLines().withIndex().filter { (_, line) ->
                val code = line.trim()
                !code.startsWith("//") && !code.startsWith("*") && !code.startsWith("/*") && cjkLiteral.containsMatchIn(code.substringBefore(" // "))
            }.map { "${file.name}:${it.index + 1}: ${it.value.trim()}" }
        }.toList()
        assertTrue("Hard-coded Chinese UI text:\n" + offenders.joinToString("\n"), offenders.isEmpty())
    }
}
