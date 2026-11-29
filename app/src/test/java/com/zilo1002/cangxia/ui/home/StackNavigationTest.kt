package com.zilo1002.cangxia.ui.home

import com.zilo1002.cangxia.data.Note
import org.junit.Assert.assertEquals
import org.junit.Test

class StackNavigationTest {
    @Test
    fun mobilePileUsesReferenceTabletopPoseAndLowerScreenLayout() {
        assertEquals(35f, STACK_PILE_ROTATION_X_DEGREES, 0f)
        assertEquals(6f, STACK_PILE_ROTATION_Z_DEGREES, 0f)
        assertEquals(.78f, STACK_PILE_VIEWPORT_FRACTION, 0f)
        assertEquals(.92f, STACK_PILE_WIDTH_FRACTION, 0f)
        assertEquals(8f, STACK_PILE_LEFT_INSET_DP, 0f)
        assertEquals(8f, STACK_PILE_TOP_INSET_DP, 0f)
    }

    @Test
    fun growingPileAutomaticallyCompressesWithoutHidingOlderEnvelopes() {
        val one = stackEnvelopeOverlapDp(1)
        val ten = stackEnvelopeOverlapDp(10)
        val hundred = stackEnvelopeOverlapDp(100)
        val thousand = stackEnvelopeOverlapDp(1_000)
        val million = stackEnvelopeOverlapDp(1_000_000)
        assertEquals(58f, one, 0f)
        assertEquals(true, ten > one)
        assertEquals(true, hundred > ten)
        assertEquals(true, thousand > hundred)
        assertEquals(true, million > thousand)
        assertEquals(STACK_ENVELOPE_SLOT_HEIGHT_DP - STACK_ENVELOPE_MIN_TOUCH_BAND_DP, million, 0f)
        assertEquals(true, stackEnvelopeVisibleFraction(1) > .70f)
        assertEquals(true, stackEnvelopeVisibleFraction(1_000_000) >= STACK_ENVELOPE_MIN_TOUCH_BAND_DP / STACK_ENVELOPE_ART_HEIGHT_DP)
        assertEquals(0f, stackEnvelopeDiagonalOffsetDp(-2), 0f)
        assertEquals(24f, stackEnvelopeDiagonalOffsetDp(9), 0f)
    }

    @Test
    fun envelopesAreNewestFirstAndEveryNoteRemainsSelectableByItsPosition() {
        val notes = listOf(
            Note(id = 10, title = "older", createdAt = 100, body = "older body"),
            Note(id = 20, title = "newest", createdAt = 300, body = "newest body"),
            Note(id = 30, title = "middle", createdAt = 200, body = "middle body"),
        )

        val stack = envelopeStackNotes(notes)

        assertEquals(listOf(20L, 30L, 10L), stack.map { it.id })
        assertEquals(notes.size, stack.size)
        assertEquals("middle", stack[1].title)
        assertEquals("older", stack[2].title)
        assertEquals(10L, selectEnvelopeStackNote(stack, 10L)?.id)
        assertEquals(null, selectEnvelopeStackNote(stack, 999L))
        val tappedOlderEnvelope = envelopeStackNoteAtPosition(stack, 2)
        assertEquals(10L, tappedOlderEnvelope?.id)
        assertEquals("older", tappedOlderEnvelope?.title)
        assertEquals(100L, tappedOlderEnvelope?.createdAt)
        assertEquals("older body", tappedOlderEnvelope?.body)
        assertEquals(null, envelopeStackNoteAtPosition(stack, 3))
    }

    @Test
    fun tappingAnyEnvelopeIdPullsOnlyThatEnvelopeTowardTheFront() {
        val notes = listOf(
            Note(id = 10, title = "older", createdAt = 100),
            Note(id = 20, title = "newest", createdAt = 300),
            Note(id = 30, title = "middle", createdAt = 200),
        )
        val stack = envelopeStackNotes(notes)
        listOf(20L, 30L, 10L).forEach { tappedId ->
            val pulled = selectEnvelopeStackNote(stack, tappedId)
            assertEquals(tappedId, pulled?.id)
            val tappedIndex = stack.indexOfFirst { it.id == tappedId }
            stack.forEach { item ->
                assertEquals(item.id == tappedId, stackEnvelopeIsPulling(item.id, pulled?.id))
            }
            assertEquals(true, stackEnvelopeZIndex(stack.size, tappedIndex, true) > stack.indices
                .filter { it != tappedIndex }
                .map { stackEnvelopeZIndex(stack.size, it, false) }
                .maxOrNull()!!)
        }
        assertEquals(0f, stackEnvelopePullTranslationYDp(0f), 0f)
        assertEquals(true, stackEnvelopePullTranslationYDp(.5f) > 0f)
        assertEquals(STACK_ENVELOPE_PULL_DISTANCE_DP, stackEnvelopePullTranslationYDp(1f), 0f)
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
    fun stackRendersExactlyOneEnvelopePerNoteWithoutACountCap() {
        listOf(0, 1, 2, 128).forEach { count ->
            val notes = (0 until count).map { index ->
                Note(id = index.toLong() + 1L, title = "note-$index", createdAt = index.toLong())
            }
            assertEquals(count, envelopeStackNotes(notes).size)
        }
        assertEquals(emptyList<Note>(), envelopeStackNotes(emptyList()))
    }

    @Test
    fun savingAnEditReturnsToItsOriginatingFixedView() {
        assertEquals("home", editorSaveReturnDestination("home"))
        assertEquals("calendar", editorSaveReturnDestination("calendar"))
        assertEquals("home", editorSaveReturnDestination("preview"))
    }
}
