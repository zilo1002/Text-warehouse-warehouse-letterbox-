package com.zilo1002.cangxia

import com.zilo1002.cangxia.data.EmojiCatalog
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class EmojiCatalogTest {
    @Test fun tabsAreFullAndNothingRepeats() {
        assertEquals(10, EmojiCatalog.size)
        EmojiCatalog.forEach { assertTrue(it.emoji.isNotEmpty()) }
        val all = EmojiCatalog.flatMap { it.emoji }
        assertTrue(all.size >= 1500)
        val normalized = all.map { it.replace("\uFE0F", "") }
        assertEquals(normalized.size, normalized.toSet().size)
    }

    @Test fun oldEmojiStillThere() {
        val all = EmojiCatalog.flatMap { it.emoji }.map { it.replace("\uFE0F", "") }.toSet()
        for (e in listOf("😊", "🐶", "🍎", "❤", "🌸", "🌈", "🫥", "😶‍🌫", "🧸", "🍀", "🎄")) assertTrue(e, e in all)
    }
}
