package com.zilo1002.cangxia.data

import org.junit.Assert.assertEquals
import org.junit.Test

class TagTextTest {
    @Test fun commasSplitIntoSeparateTags() {
        assertEquals(listOf("旅行", "摄影"), TagText.split("旅行,摄影"))
        assertEquals(listOf("旅行", "摄影", "猫"), TagText.split(" #旅行，摄影、猫 ,, 旅行"))
        assertEquals(emptyList<String>(), TagText.split(" , ，"))
    }

    @Test fun renameStaysOneTag() {
        assertEquals("旅行 摄影", TagText.single("#旅行,摄影"))
        assertEquals("a b", TagText.single("  a ，  b "))
    }

    @Test fun countsAreLettersPerTag() {
        val counts = TagText.counts(listOf(listOf("a", "b", "c"), listOf("a"), listOf("a", "b"), listOf("a", "a")))
        assertEquals(mapOf("a" to 4, "b" to 2, "c" to 1), counts)
    }
}
