package com.zilo1002.cangxia.ui.editor.features

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class BulletPickerTest {
    @Test
    fun numberedListHasNoCaptionAndEnterContinues() {
        assertFalse(shouldShowBulletStyleLabel("123"))
        assertEquals("2. ", nextBulletForLine("1. first item"))
        assertEquals("8. ", nextBulletForLine("7. second item"))
    }

    @Test
    fun enterOnEmptyNumberedItemExitsTheList() {
        assertEquals("", nextBulletForLine("4."))
        assertEquals(null, nextBulletForLine("plain text"))
    }
}
