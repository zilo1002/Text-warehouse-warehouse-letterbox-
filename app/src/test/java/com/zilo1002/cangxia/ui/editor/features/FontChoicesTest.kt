package com.zilo1002.cangxia.ui.editor.features

import org.junit.Assert.assertTrue
import org.junit.Test

class FontChoicesTest {
    @Test
    fun offersExpandedSystemFontStyles() {
        val keys = FontChoices.map { it.first }.toSet()
        assertTrue(keys.size >= 10)
        assertTrue(keys.containsAll(setOf("sansLight", "sansMedium", "sansCondensed", "sansBlack", "serifMono", "casual")))
    }
}
