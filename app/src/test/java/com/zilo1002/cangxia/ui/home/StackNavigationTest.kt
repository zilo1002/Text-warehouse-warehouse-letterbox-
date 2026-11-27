package com.zilo1002.cangxia.ui.home

import com.zilo1002.cangxia.data.Note
import org.junit.Assert.assertEquals
import org.junit.Test

class StackNavigationTest {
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
