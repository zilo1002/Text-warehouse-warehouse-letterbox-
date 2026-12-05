package com.zilo1002.cangxia

import com.zilo1002.cangxia.ui.editor.features.MoodOptions
import com.zilo1002.cangxia.ui.editor.features.moodEmoji
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class MoodOptionsTest {
    @Test fun keysAreUniqueAndOldOnesKept() {
        val keys = MoodOptions.map { it.key }
        assertEquals(keys.size, keys.toSet().size)
        assertTrue(keys.size >= 40)
        for (k in listOf("happy", "calm", "tired", "sad", "angry", "excited", "loved", "sick")) assertTrue(k in keys)
    }
    @Test fun emojiLookup() {
        assertEquals("😊", moodEmoji("happy"))
        assertEquals("😭", moodEmoji("crying"))
        assertEquals("", moodEmoji("nope"))
    }
}
