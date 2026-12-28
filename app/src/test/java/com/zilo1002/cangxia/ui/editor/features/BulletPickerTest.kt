package com.zilo1002.cangxia.ui.editor.features

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import com.zilo1002.cangxia.data.NumberedLists
import com.zilo1002.cangxia.data.chineseNumber
import com.zilo1002.cangxia.data.chineseValue
import com.zilo1002.cangxia.data.CIRCLED_IDEOGRAPH_BULLET
import com.zilo1002.cangxia.data.FINANCIAL_NUMBERED_BULLET
import com.zilo1002.cangxia.data.ORDINAL_NUMBERED_BULLET
import com.zilo1002.cangxia.data.STEMS_NUMBERED_BULLET
import com.zilo1002.cangxia.data.financialNumber
import com.zilo1002.cangxia.data.financialValue
import com.zilo1002.cangxia.data.romanNumber
import com.zilo1002.cangxia.data.romanValue
import org.junit.Test

class BulletPickerTest {
    @Test
    fun numberedListHasNoCaptionAndEnterContinues() {
        assertFalse(shouldShowBulletStyleLabel("123"))
        assertEquals("2.\u00A0", nextBulletForLine("1. first item"))
        assertEquals("8.\u00A0", nextBulletForLine("7. second item"))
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
        assertEquals("c.\u00A0", nextBulletForLine("b. second"))
        assertEquals("C.\u00A0", nextBulletForLine("  B. second"))
        assertEquals("十一、\u00A0", nextBulletForLine("十、第十条"))
        assertEquals("二十、\u00A0", nextBulletForLine("十九、"+"x"))
        assertEquals("③\u00A0", nextBulletForLine("② 第二"))
        assertEquals("(4)\u00A0", nextBulletForLine("(3) third"))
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

    @Test
    fun theNewNumberingStylesCountUpAndContinueOnEnter() {
        val symbols = listOf("1)", "i.", "I.", "(a)", "(A)", "\u2474\u2475\u2476", "\u2776\u2777\u2778", CIRCLED_IDEOGRAPH_BULLET, STEMS_NUMBERED_BULLET, FINANCIAL_NUMBERED_BULLET, ORDINAL_NUMBERED_BULLET)
        assertEquals(
            listOf("1)", "i.", "I.", "(a)", "(A)", "\u2474", "\u2776", "\u3280", "\u7532\u3001", "\u58F9\u3001", "\u7B2C\u4E00\u3001"),
            symbols.map { bulletForLine(it, 0) },
        )
        symbols.forEach { assertTrue(it, isNumberedBullet(it)); assertFalse(it, shouldShowBulletStyleLabel(it)) }
        // Enter continues every one of them, and an empty item ends the list.
        for (symbol in symbols) for (n in 0 until 9) {
            assertEquals("$symbol #$n", bulletForLine(symbol, n + 1) + "\u00A0", nextBulletForLine(bulletForLine(symbol, n) + " item"))
            assertEquals("$symbol #$n empty", "", nextBulletForLine(bulletForLine(symbol, n)))
        }
        assertEquals("xiv.", bulletForLine("i.", 13))
        assertEquals("MMXXVI.", bulletForLine("I.", 2025))
        assertEquals("(aa)", bulletForLine("(a)", 26))
        assertEquals("\u2487", bulletForLine("\u2474\u2475\u2476", 19))
        assertEquals("\u24F4", bulletForLine("\u2776\u2777\u2778", 19))
        assertEquals("\u7678\u3001", bulletForLine(STEMS_NUMBERED_BULLET, 9))
        assertEquals("\u62FE\u58F9\u3001", bulletForLine(FINANCIAL_NUMBERED_BULLET, 10))
        assertEquals("\u7B2C\u5341\u4E8C\u3001", bulletForLine(ORDINAL_NUMBERED_BULLET, 11))
        for (n in 1..3999) assertEquals(n, romanValue(romanNumber(n)))
        assertEquals(null, romanValue("IIII"))
        assertEquals(null, romanValue("VX"))
        for (n in 1..99) assertEquals(n, financialValue(financialNumber(n)))
        assertEquals("6)\u00A0", nextBulletForLine("5) fifth"))
        assertEquals("(c)\u00A0", nextBulletForLine("(b) second"))
    }

    @Test
    fun romanAndLetterMarkersAreToldApart() {
        // On its own "i." starts a Roman list, "c." stays a letter.
        assertEquals("ii.\u00A0", nextBulletForLine("i. first"))
        assertEquals("d.\u00A0", nextBulletForLine("c. third"))
        assertEquals("V.\u00A0", nextBulletForLine("IV. four"))
        // The line above decides when both read it.
        assertEquals("j.\u00A0", nextBulletForLine("i. ninth", previous = "h. eighth"))
        assertEquals("ii.\u00A0", nextBulletForLine("i. first", previous = "intro"))
        assertEquals("vi.\u00A0", nextBulletForLine("v. five", previous = "iv. four"))
        assertEquals("w.\u00A0", nextBulletForLine("v. twenty-second", previous = "u. twenty-first"))
        assertEquals("ci.\u00A0", nextBulletForLine("c. hundred", previous = "xcix. ninety-nine"))
        // Plain sentences are not list items.
        assertEquals(null, nextBulletForLine("mid. not a list"))
    }

    @Test
    fun handTypedMarkerWithoutSeparatorIsFoundForTheSpaceFix() {
        // "1.22" + Enter used to give "1." again: items() does not claim a marker with no
        // separator, so the inserted "2." renumbered to 1. The editor slips a plain space
        // after such a marker; numberedLineMarker tells it where and whether one is needed.
        assertEquals(NumberedLineMarker(2, false), numberedLineMarker("1.22"))
        assertEquals(NumberedLineMarker(2, false), numberedLineMarker("7.abc"))
        assertEquals(NumberedLineMarker(4, false), numberedLineMarker("  7.abc"))
        assertEquals(NumberedLineMarker(2, true), numberedLineMarker("1. 22"))
        assertEquals(NumberedLineMarker(2, true), numberedLineMarker("1.\u00A022"))
        assertEquals(NumberedLineMarker(2, false), numberedLineMarker("十、第十条"))
        assertEquals(null, numberedLineMarker("plain text"))
        // With the space in, the typed line is adopted and the continuation keeps counting.
        assertEquals(listOf(1, 2), NumberedLists.items("1. 22\n2.\u00A0").map { it.number })
        assertEquals(listOf(7, 8), NumberedLists.items("7. abc\n8.\u00A0").map { it.number })
    }

    @Test
    fun thePickerGroupsSymbolsAndNumbering() {
        assertTrue(SymbolBulletStyles.none { isNumberedBullet(it.symbol) })
        assertTrue(NumberedBulletStyles.all { isNumberedBullet(it.symbol) })
        assertEquals(BulletStyles.size, SymbolBulletStyles.size + NumberedBulletStyles.size)
        assertEquals(18, NumberedBulletStyles.size)
        // 2.2.2 adds numbering styles only: the symbol bullets are the same as in 2.2.1.
        assertEquals(listOf("\u25CF", "\u2605", "\uD83C\uDF32", "\u2601", "\uD83C\uDF38", "\u2764", "\uD83C\uDF81", "\uD83D\uDC3E", "\uD83C\uDF08", "\uD83C\uDF40", "\uD83C\uDF80", "\u2600", "\uD83C\uDF53", "\u2713"), SymbolBulletStyles.map { it.symbol })
        assertEquals(BulletStyles.size, BulletStyles.map { it.symbol }.toSet().size)
    }
}
