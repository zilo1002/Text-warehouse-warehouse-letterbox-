package com.zilo1002.cangxia.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/** 2.2.6 占位提示: a grey hint only on a truly empty line / field (no text and no picture or other object). */
class PlaceholderRulesTest {
    private val photo = InlineMediaAnchors.token("photo", "0123456789ab")
    private val divider = DividerToken.of("solid", "C9BFB2")!!.token()

    @Test
    fun anEmptyLetterShowsTheHint() {
        assertTrue(PlaceholderRules.showsBodyHint(""))
    }

    @Test
    fun aPictureOnLineOneFillsIt() {
        assertFalse(PlaceholderRules.showsBodyHint(photo))
        assertFalse(PlaceholderRules.showsBodyHint(photo + "\n"))
        assertFalse(PlaceholderRules.showsBodyHint(photo + "\n后来的文字"))
        assertFalse(PlaceholderRules.showsBodyHint(divider))
        assertFalse(PlaceholderRules.showsBodyHint(InlineMediaAnchors.token("voice", "aaaaaaaaaaaa")))
        assertFalse(PlaceholderRules.showsBodyHint("字"))
    }

    @Test
    fun objectsAreFoundInALine() {
        assertTrue(PlaceholderRules.hasObject("照片：$photo"))
        assertTrue(PlaceholderRules.hasObject(divider))
        assertFalse(PlaceholderRules.hasObject("照片："))
        assertFalse(PlaceholderRules.hasObject("〔不是媒体〕"))
    }

    @Test
    fun linesAreReadByIndex() {
        assertEquals("b", PlaceholderRules.line("a\nb\nc", 1))
        assertEquals("", PlaceholderRules.line("a\n\nc", 1))
        assertEquals("", PlaceholderRules.line("a", 3))
        assertTrue(PlaceholderRules.lineIsEmpty("a\n\nc", 1))
        assertFalse(PlaceholderRules.lineIsEmpty("a\n${photo}\nc", 1))
    }

    @Test
    fun aFieldShowsItsHintOnlyWhenEmpty() {
        assertTrue(PlaceholderRules.showsFieldHint(""))
        assertFalse(PlaceholderRules.showsFieldHint("", hasObject = true))
        assertFalse(PlaceholderRules.showsFieldHint("x"))
    }
}
