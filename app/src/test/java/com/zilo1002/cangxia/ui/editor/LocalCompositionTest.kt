package com.zilo1002.cangxia.ui.editor

import androidx.compose.ui.text.TextRange
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class LocalCompositionTest {
    @Test fun insideBlockIsShifted() = assertEquals(TextRange(2, 4), localComposition(TextRange(12, 14), 10, 20))
    @Test fun noCompositionStaysNull() = assertNull(localComposition(null, 0, 5))
    @Test fun outsideBlockIsDropped() = assertNull(localComposition(TextRange(3, 6), 5, 9))
}
