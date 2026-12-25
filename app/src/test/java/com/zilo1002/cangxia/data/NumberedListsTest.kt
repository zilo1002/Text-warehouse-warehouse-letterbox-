package com.zilo1002.cangxia.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/** 2.2.9 自动编号: numbers follow each item's place in its list; typed text is never renumbered. */
class NumberedListsTest {
    private val t = NumberedLists.TAG

    private fun item(marker: String, text: String) = "$marker$t$text"

    @Test
    fun deletingTheMiddleItemRenumbersTheNext() {
        val body = listOf(item("1.", "a"), item("3.", "c")).joinToString("\n")
        assertEquals(listOf(item("1.", "a"), item("2.", "c")).joinToString("\n"), NumberedLists.renumber(body))
    }

    @Test
    fun aPlainParagraphInBetweenDoesNotResetTheCount() {
        val body = listOf(item("1.", "a"), "plain text", "", item("1.", "b")).joinToString("\n")
        assertEquals(listOf(item("1.", "a"), "plain text", "", item("2.", "b")).joinToString("\n"), NumberedLists.renumber(body))
    }

    @Test
    fun unNumberingAndNumberingAgainShiftTheRest() {
        val three = listOf(item("1.", "a"), item("2.", "b"), item("3.", "c")).joinToString("\n")
        // Paragraph 2 loses its number: the third becomes 2.
        val unNumbered = listOf(item("1.", "a"), "b", item("3.", "c")).joinToString("\n")
        assertEquals(listOf(item("1.", "a"), "b", item("2.", "c")).joinToString("\n"), NumberedLists.renumber(unNumbered))
        // Numbered again (any number): the following one shows 3 again.
        val again = listOf(item("1.", "a"), item("1.", "b"), item("2.", "c")).joinToString("\n")
        assertEquals(three, NumberedLists.renumber(again))
    }

    @Test
    fun everyStyleCountsLive() {
        for (style in NumberedBullets) {
            val body = listOf(NumberedLists.marker(style.symbol, 5) + "x", NumberedLists.marker(style.symbol, 9) + "y").joinToString("\n")
            val want = listOf(NumberedLists.marker(style.symbol, 1) + "x", NumberedLists.marker(style.symbol, 2) + "y").joinToString("\n")
            assertEquals(style.symbol, want, NumberedLists.renumber(body))
        }
    }

    @Test
    fun theOrdinalAndParenthesisedChineseStylesShowTheirNumbers() {
        // 2.2.9 fix: 第一、 shows its number; （一） is a style of its own.
        assertEquals("\u7B2C\u4E00\u3001$t", NumberedLists.marker(ORDINAL_NUMBERED_BULLET, 1))
        assertEquals("\uFF08\u4E09\uFF09$t", NumberedLists.marker(PAREN_CHINESE_BULLET, 3))
        assertTrue(NumberedBullets.any { it.symbol == PAREN_CHINESE_BULLET })
    }

    @Test
    fun typedNumbersAreLeftAlone() {
        // 2.5.5.8: a year is not a list, but a typed "1." is the writer starting the sequence herself —
        // it is adopted (its space becomes the no-break tag, invisible) and the app item after it
        // continues as 2. instead of starting another 1. head.
        val body = "2026. was a good year\n1. typed by hand\n" + item("4.", "app item")
        assertEquals("2026. was a good year\n" + item("1.", "typed by hand") + "\n" + item("2.", "app item"), NumberedLists.renumber(body))
    }

    @Test
    fun aTypedSequenceTheWriterStartedHimselfContinues() {
        // She typed 1. 2. 3. by hand; the continuation Enter inserts must be 4., not a fresh 1.
        val typed = "1. first\n2. second\n3. third"
        val body = typed + "\n" + item("1.", "fourth")
        val want = listOf(item("1.", "first"), item("2.", "second"), item("3.", "third"), item("4.", "fourth")).joinToString("\n")
        assertEquals(want, NumberedLists.renumber(body))
    }

    @Test
    fun aTypedSequenceNotStartingAtOneKeepsItsNumbers() {
        // Picking up a sequence at 7.: the typed start is kept as the offset, the continuation is 9.
        val body = "7. seventh\n8. eighth\n" + item("1.", "ninth")
        val want = item("7.", "seventh") + "\n" + item("8.", "eighth") + "\n" + item("9.", "ninth")
        assertEquals(want, NumberedLists.renumber(body))
    }

    @Test
    fun aLoneTypedNumberAdoptsWhenTheInsertedContinuationFollowsIt() {
        // One typed line, then Enter: nextBulletForLine inserts the app-made 8., and the typed 7. is
        // adopted with it instead of the inserted item being renumbered to a fresh 1.
        val body = "7. seventh\n" + item("8.", "eighth")
        assertEquals(item("7.", "seventh") + "\n" + item("8.", "eighth"), NumberedLists.renumber(body))
    }

    @Test
    fun typedContinuationAfterAppItemsAdoptsAndCounts() {
        // App-made 1. 2., then she types 3. herself: it joins the list, the next inserted item is 4.
        val body = item("1.", "a") + "\n" + item("2.", "b") + "\n3. typed\n" + item("9.", "d")
        val want = item("1.", "a") + "\n" + item("2.", "b") + "\n" + item("3.", "typed") + "\n" + item("4.", "d")
        assertEquals(want, NumberedLists.renumber(body))
    }

    @Test
    fun aYearAndALoneTypedNumberStayTypedText() {
        assertEquals("2026. was a good year", NumberedLists.renumber("2026. was a good year"))
        assertEquals("7. lonely", NumberedLists.renumber("7. lonely"))
        assertEquals("7. lonely", NumberedLists.migrate("7. lonely"))
    }

    @Test
    fun migrationAdoptsATypedSequenceAtAnyStartWithoutChangingLengths() {
        val old = "7. seventh\n8. eighth"
        val migrated = NumberedLists.migrate(old)
        assertEquals(old.length, migrated.length)
        assertEquals(item("7.", "seventh") + "\n" + item("8.", "eighth"), migrated)
    }

    @Test
    fun separateStylesAreSeparateLists() {
        val body = listOf(item("1.", "a"), item("\u2460", "b"), item("5.", "c"), item("\u2462", "d")).joinToString("\n")
        assertEquals(listOf(item("1.", "a"), item("\u2460", "b"), item("2.", "c"), item("\u2461", "d")).joinToString("\n"), NumberedLists.renumber(body))
    }

    @Test
    fun editsAreSmallAndLastFirst() {
        val body = listOf(item("9.", "a"), item("9.", "b")).joinToString("\n")
        val edits = NumberedLists.edits(body)
        assertEquals(2, edits.size)
        assertTrue(edits[0].start > edits[1].start)
    }

    @Test
    fun oldListsAreMigratedWithoutChangingLengths() {
        val old = "1. first\n2. second\nplain\n2026. year"
        val migrated = NumberedLists.migrate(old)
        assertEquals(old.length, migrated.length)
        assertEquals("1.${t}first\n2.${t}second\nplain\n2026. year", migrated)
        // A lone item that is not 1 is not a list.
        assertEquals("7. lonely", NumberedLists.migrate("7. lonely"))
    }

    @Test
    fun aBareItemIsRecognised() {
        assertTrue(NumberedLists.isBareItem("3.$t"))
        assertFalse(NumberedLists.isBareItem("3.${t}text"))
    }
}
