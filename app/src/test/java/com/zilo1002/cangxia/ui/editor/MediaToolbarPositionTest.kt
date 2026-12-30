package com.zilo1002.cangxia.ui.editor

import androidx.compose.ui.unit.IntRect
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.LayoutDirection
import com.zilo1002.cangxia.ui.editor.features.BelowAnchor
import com.zilo1002.cangxia.ui.editor.features.mediaToolbarWidthPx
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

    @Test
    fun toolbarWidthFollowsPictureWidthExactly() {
        // Wider picture = wider bar, narrower = narrower; no intrinsic
        // floor/cap (icons scroll inside a narrow bar instead).
        assertEquals(600, mediaToolbarWidthPx(imageWidthPx = 600, windowWidthPx = 800, marginPx = 24))
        assertEquals(200, mediaToolbarWidthPx(imageWidthPx = 200, windowWidthPx = 800, marginPx = 24))
        assertEquals(90, mediaToolbarWidthPx(imageWidthPx = 90, windowWidthPx = 800, marginPx = 24))
        assertEquals(0, mediaToolbarWidthPx(imageWidthPx = 0, windowWidthPx = 800, marginPx = 24))
    }

    @Test
    fun toolbarWidthClampsToScreenWithMargins() {
        // Full-bleed picture wider than the screen: bar stops at the margins.
        assertEquals(800 - 48, mediaToolbarWidthPx(imageWidthPx = 1000, windowWidthPx = 800, marginPx = 24))
        assertEquals(800 - 48, mediaToolbarWidthPx(imageWidthPx = 800, windowWidthPx = 800, marginPx = 24))
    }

    @Test
    fun sameWidthToolbarEdgesLineUpWithPicture() {
        val anchor = IntRect(left = 60, top = 100, right = 660, bottom = 400)
        val pos = BelowAnchor(gapPx = 12, marginPx = 24).calculatePosition(
            anchor, IntSize(800, 1600), LayoutDirection.Ltr, IntSize(600, 90),
        )
        assertEquals(anchor.left, pos.x)
        assertEquals(412, pos.y)
    }

    @Test
    fun screenClampedToolbarStaysInsideMargins() {
        // Bleed picture spans past both edges; clamped bar keeps its margins.
        val anchor = IntRect(left = -100, top = 100, right = 900, bottom = 400)
        val pos = BelowAnchor(gapPx = 12, marginPx = 24).calculatePosition(
            anchor, IntSize(800, 1600), LayoutDirection.Ltr, IntSize(752, 90),
        )
        assertEquals(24, pos.x)
        assertTrue(pos.x + 752 <= 800 - 24)
    }
}
