package com.zilo1002.cangxia.data

import org.junit.Assert.assertEquals
import org.junit.Test

class TextSearchTest {
    @Test fun findsEveryPlaceIgnoringCase() {
        assertEquals(listOf(0..1, 7..8), TextSearch.find("We are we", "WE"))
        assertEquals(listOf(0..1, 2..3), TextSearch.find("人是人是", "人是"))
    }

    @Test fun neverOverlapsAndEmptyQueryFindsNothing() {
        assertEquals(listOf(0..1, 2..3), TextSearch.find("aaaaa", "aa"))
        assertEquals(emptyList<IntRange>(), TextSearch.find("abc", ""))
        assertEquals(emptyList<IntRange>(), TextSearch.find("ab", "abc"))
    }

    @Test fun stepWraps() {
        assertEquals(0, TextSearch.step(2, 3, 1))
        assertEquals(2, TextSearch.step(0, 3, -1))
        assertEquals(-1, TextSearch.step(0, 0, 1))
    }
}
