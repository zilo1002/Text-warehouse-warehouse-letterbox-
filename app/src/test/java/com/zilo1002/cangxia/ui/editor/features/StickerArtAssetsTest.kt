package com.zilo1002.cangxia.ui.editor.features

import java.io.File
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class StickerArtAssetsTest {
    @Test
    fun everyStickerCategoryHasItsPicturesAndOldCategoriesKeepTheirOrder() {
        val keys = StickerCategories.map { it.first }
        assertEquals(listOf("stationery", "cat", "sky", "sweets", "plants"), keys.take(5))
        assertEquals(listOf("post", "animals", "holiday", "cyber"), keys.drop(5).take(4))
        assertEquals(keys.size, keys.toSet().size)
        val assets = listOf(File("src/main/assets/stickers"), File("app/src/main/assets/stickers")).first { it.isDirectory }
        keys.forEach { cat ->
            val files = File(assets, cat).listFiles { f -> f.name.endsWith(".webp") }.orEmpty()
            assertTrue("$cat has no stickers", files.size >= 5)
            files.forEach { assertTrue(it.name, it.length() in 1_000L..200_000L) }
        }
    }
}
