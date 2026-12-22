package com.zilo1002.cangxia.data

import org.junit.Assert.assertEquals
import org.junit.Test

class TagSelectionTest {
    @Test fun existingTagsCanBeSelectedTogetherAndToggledOff() {
        val options = TagSelection.options(listOf("读书", "旅行", "读书"), "#工作, 新标签")
        assertEquals(listOf("读书", "旅行", "工作", "新标签"), options)
        val selected = TagSelection.toggle(TagSelection.toggle(emptySet(), "读书"), "旅行")
        assertEquals(setOf("读书", "旅行"), selected)
        assertEquals(setOf("旅行"), TagSelection.toggle(selected, "读书"))
    }
}
