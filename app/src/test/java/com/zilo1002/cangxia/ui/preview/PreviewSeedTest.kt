package com.zilo1002.cangxia.ui.preview

import com.zilo1002.cangxia.data.Attachment
import com.zilo1002.cangxia.data.Note
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

/** 2.4.9.6: the reader seeds its first frame from the already-loaded lists, so opening a
 *  letter does not flash a blank default-paper frame before the database read lands. */
class PreviewSeedTest {
    @Test
    fun seedNoteFindsTheOpenedLetter() {
        val notes = listOf(Note(id = 1), Note(id = 2, title = "target"), Note(id = 3))
        assertEquals("target", seedNoteFor(2, notes)?.title)
        assertNull(seedNoteFor(99, notes))
        assertNull(seedNoteFor(2, emptyList()))
    }

    @Test
    fun seedAttachmentsKeepOnlyThatLetterInDisplayOrder() {
        val all = listOf(
            Attachment(id = 1, noteId = 2, kind = "photo", path = "b.jpg", position = 2),
            Attachment(id = 2, noteId = 9, kind = "photo", path = "other.jpg", position = 0),
            Attachment(id = 3, noteId = 2, kind = "voice", path = "a.m4a", position = 1),
            Attachment(id = 4, noteId = 2, kind = "drawing", path = "c.jpg", position = 3),
        )
        assertEquals(listOf("a.m4a", "b.jpg", "c.jpg"), seedAttachmentsFor(2, all).map { it.path })
        assertEquals(emptyList<String>(), seedAttachmentsFor(7, all).map { it.path })
    }
}
