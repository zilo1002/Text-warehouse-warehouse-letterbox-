package com.zilo1002.cangxia.ui.editor.features

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class FoldPanelTest {
    @Test fun exposesDistinctStandardSheetSizes() {
        assertEquals(listOf("a3", "a4", "a5", "letter", "legal", "square", "long"), FoldPaperSizes.map { it.key })
        assertTrue(FoldPaperSizes.take(5).all { it.dimensions.contains("mm") })
    }

    @Test fun sizesChangeTheRenderedFoldedSheet() {
        assertTrue(foldPaperHeightDp("a5") < foldPaperHeightDp("a4"))
        assertTrue(foldPaperWidthFraction("a5") < foldPaperWidthFraction("a4"))
        assertEquals(foldPaperHeightDp("a4"), foldPaperHeightDp("unknown"))
    }
}
