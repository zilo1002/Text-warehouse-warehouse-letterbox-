package com.zilo1002.cangxia.ui.home

import com.zilo1002.cangxia.data.Note
import org.junit.Assert.assertEquals
import org.junit.Test

class StackNavigationTest {
    @Test
    fun mobilePileUsesReferenceTabletopPoseAndLowerScreenLayout() {
        assertEquals(52f, STACK_PILE_ROTATION_X_DEGREES, 0f)
        assertEquals(6f, STACK_PILE_ROTATION_Z_DEGREES, 0f)
        assertEquals(.78f, STACK_PILE_VIEWPORT_FRACTION, 0f)
        assertEquals(.16f, STACK_PILE_TOP_INSET_FRACTION, 0f)
        assertEquals(72f, STACK_PILE_VERTICAL_OFFSET_DP, 0f)
    }

    @Test
    fun everyEnvelopeKeepsAboutTwoThirdsOfItsFaceExposedForTouchSelection() {
        val exposed = stackEnvelopeVisibleFraction()
        assertEquals(true, exposed >= .66f)
        assertEquals(true, exposed <= .75f)
        assertEquals(0f, stackEnvelopeDiagonalOffsetDp(-2), 0f)
        assertEquals(24f, stackEnvelopeDiagonalOffsetDp(9), 0f)
    }

    @Test
    fun envelopesAreNewestFirstAndEveryNoteRemainsSelectableByItsPosition() {
        val notes = listOf(
            Note(id = 10, title = "older", createdAt = 100),
            Note(id = 20, title = "newest", createdAt = 300),
            Note(id = 30, title = "middle", createdAt = 200),
        )

        val stack = envelopeStackNotes(notes)

        assertEquals(listOf(20L, 30L, 10L), stack.map { it.id })
        assertEquals("middle", stack[1].title)
        assertEquals("older", stack[2].title)
        assertEquals(10L, selectEnvelopeStackNote(stack, 10L)?.id)
        assertEquals(null, selectEnvelopeStackNote(stack, 999L))
    }

    @Test
    fun stagedOpeningKeepsPaperHiddenUntilTheThirdTap() {
        assertEquals(true, envelopeOpeningStageShowsTitle(0))
        assertEquals(false, envelopeOpeningStageShowsCreatedAt(0))
        assertEquals(false, envelopeOpeningStageShowsPage(0))

        assertEquals(false, envelopeOpeningStageShowsTitle(1))
        assertEquals(true, envelopeOpeningStageShowsCreatedAt(1))
        assertEquals(false, envelopeOpeningStageShowsPage(1))

        assertEquals(false, envelopeOpeningStageShowsTitle(2))
        assertEquals(false, envelopeOpeningStageShowsCreatedAt(2))
        assertEquals(true, envelopeOpeningStageShowsPage(2))
    }

    @Test
    fun emptyStackHasNoEnvelopes() {
        assertEquals(emptyList<Note>(), envelopeStackNotes(emptyList()))
    }

    @Test
    fun savingAnEditReturnsToItsOriginatingFixedView() {
        assertEquals("home", editorSaveReturnDestination("home"))
        assertEquals("calendar", editorSaveReturnDestination("calendar"))
        assertEquals("home", editorSaveReturnDestination("preview"))
    }
}
