package com.zilo1002.cangxia.ui.editor

import androidx.compose.ui.unit.IntRect
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.LayoutDirection
import com.zilo1002.cangxia.ui.editor.features.BelowAnchor
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class MediaToolbarPositionTest {
    @Test
    fun toolbarSitsBelowPictureInsideItsColumn() {
        val anchor = IntRect(left = 20, top = 100, right = 220, bottom = 400)
        val pos = BelowAnchor(gapPx = 12).calculatePosition(
            anchor, IntSize(800, 1600), LayoutDirection.Ltr, IntSize(200, 90),
        )
        assertEquals(412, pos.y) // below the picture, not on it
        assertTrue(pos.x >= anchor.left && pos.x + 200 <= anchor.right)
    }

    @Test
    fun noRoomBelowGoesAboveNeverOnPicture() {
        val anchor = IntRect(left = 20, top = 1200, right = 220, bottom = 1550)
        val pos = BelowAnchor(gapPx = 12).calculatePosition(
            anchor, IntSize(800, 1600), LayoutDirection.Ltr, IntSize(200, 90),
        )
        assertEquals(1200 - 12 - 90, pos.y)
    }
}
