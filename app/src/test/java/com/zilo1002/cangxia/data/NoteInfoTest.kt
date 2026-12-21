package com.zilo1002.cangxia.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/** 2.4.0 笔记信息: the reader's info panel aggregates one note and its attachments. */
class NoteInfoTest {
    private fun att(kind: String) = Attachment(noteId = 9, kind = kind, path = "f-$kind")

    @Test fun aggregatesTheNote() {
        val note = Note(
            id = 9, title = "Trip", body = "hello world", createdAt = 1000L, updatedAt = 2000L,
            mood = "happy", tags = "travel, #food,, ", templateId = "26", foldPaperSize = "a5",
            pinnedAt = 5L, lockHash = "hash",
        )
        val info = NoteInfo.build(note, listOf(att("photo"), att("photo"), att("video"), att("voice")))
        assertEquals("Trip", info.title)
        assertEquals(1000L, info.createdAt)
        assertEquals(2000L, info.updatedAt)
        assertEquals(WordCount.of(note), info.wordCount)
        assertEquals(listOf("travel", "food"), info.tags)
        assertEquals("26", info.templateId)
        assertEquals("a5", info.foldPaperSize)
        assertEquals("happy", info.mood)
        assertEquals(mapOf("photo" to 2, "video" to 1, "voice" to 1), info.counts)
        assertEquals(4, info.attachmentTotal)
        assertTrue(info.pinned)
        assertTrue(info.locked)
    }

    @Test fun gifCountsAsItsOwnKindAndOldGifPhotosToo() {
        val gif = Attachment(noteId = 9, kind = "gif", path = "anim.gif")
        val oldGif = Attachment(noteId = 9, kind = "photo", path = "old.GIF")
        val info = NoteInfo.build(Note(id = 9, body = "x"), listOf(att("photo"), gif, oldGif, att("video")))
        assertEquals(mapOf("photo" to 1, "gif" to 2, "video" to 1), info.counts)
        assertEquals(4, info.attachmentTotal)
    }

    @Test fun emptyNoteStaysEmpty() {
        val info = NoteInfo.build(Note(id = 1, body = ""), emptyList())
        assertEquals("", info.title)
        assertEquals(0, info.wordCount)
        assertTrue(info.tags.isEmpty())
        assertEquals(0, info.attachmentTotal)
        assertFalse(info.pinned)
        assertFalse(info.locked)
    }
}
