package com.zilo1002.cangxia.ui.about

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

/** 1.9.0 更新日志: the in-app changelog is CHANGELOG.md version sections, and it starts with this version. */
class ChangelogTest {
    private val asset = File("src/main/assets/changelog.md").readText()

    @Test
    fun assetMatchesReadme() {
        val out = ArrayList<String>()
        var keep = false
        for (line in File("../CHANGELOG.md").readText().lines()) {
            if (line.startsWith("## ")) keep = Regex("^## \\d+\\.\\d+\\.\\d+ ").containsMatchIn(line)
            if (keep) out += line
        }
        assertEquals("run tools/changelog.py", out.joinToString("\n").trim() + "\n", asset)
    }

    @Test
    fun newestIsThisVersion() {
        val version = Regex("versionName = \"([0-9.]+)\"").find(File("build.gradle.kts").readText())!!.groupValues[1]
        val entries = Changelog.parse(asset)
        assertEquals(version, entries.first().version)
        assertTrue(entries.all { it.points.isNotEmpty() })
        assertEquals(entries.size, entries.map { it.version }.toSet().size)
    }
}
