package com.zilo1002.cangxia.ui.editor.features

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import com.zilo1002.cangxia.data.chineseNumber
import com.zilo1002.cangxia.data.chineseValue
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

    @Test
    fun moreNumberedStylesCountUpAndContinueOnEnter() {
        assertEquals(listOf("1.", "a.", "A.", "一、", "①", "(1)"), listOf("123", "abc", "ABC", "一二三", "①②③", "(1)").map { bulletForLine(it, 0) })
        assertEquals("aa.", bulletForLine("abc", 26))
        assertEquals("二十一、", bulletForLine("一二三", 20))
        assertEquals("⑳", bulletForLine("①②③", 19))
        assertEquals("㉑", bulletForLine("①②③", 20))
        assertEquals("㊿", bulletForLine("①②③", 49))
        assertEquals("c. ", nextBulletForLine("b. second"))
        assertEquals("C. ", nextBulletForLine("  B. second"))
        assertEquals("十一、 ", nextBulletForLine("十、第十条"))
        assertEquals("二十、 ", nextBulletForLine("十九、"+"x"))
        assertEquals("③ ", nextBulletForLine("② 第二"))
        assertEquals("(4) ", nextBulletForLine("(3) third"))
        assertEquals("", nextBulletForLine("b."))
        assertEquals("", nextBulletForLine("三、"))
        assertEquals("", nextBulletForLine("④"))
        assertEquals(null, nextBulletForLine("e.g. not a list"))
        assertEquals(null, nextBulletForLine("Hello. world"))
        assertTrue(shouldShowBulletStyleLabel("★"))
        assertFalse(shouldShowBulletStyleLabel("abc"))
        assertEquals(2, numberedItemCount("a. one\nb. two\nplain", "abc"))
        assertEquals(0, numberedItemCount("a. one", "★"))
        for (n in 1..99) assertEquals(n, chineseValue(chineseNumber(n)))
    }
}
