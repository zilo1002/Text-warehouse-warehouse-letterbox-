package com.zilo1002.cangxia.ui.home

import com.zilo1002.cangxia.data.Note
import com.zilo1002.cangxia.data.NoteLock
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.io.File

/** 2.3.1: a locked letter opens to its pattern pad from every entry point, envelope modes included. */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class LockedLetterEntryTest {
    private val hash = NoteLock.hash(listOf(0, 1, 2, 5))

    @Test fun envelopeCardOfALockedLetterIsMarkedSoAnyTapOpensTheReader() {
        val locked = NoteLock.masked(Note(id = 3, title = "t", body = "secret", lockHash = hash, createdAt = 2), "\uD83D\uDD12")
        val open = Note(id = 4, title = "u", body = "x", createdAt = 1)
        val json = letterStackPayloadJson(listOf(locked, open), { "#FFFFFF" }, { "" })
        assertTrue(json.contains("\"id\":\"3\"") && json.contains("\"locked\":true"))
        assertFalse(json.contains("secret"))
        assertFalse(json.substringAfter("\"id\":\"4\"").contains("locked"))
        val page = File("src/main/assets/letter_stack/index.html").readText()
        assertTrue(page.contains("locked: it.locked === true"))
        assertTrue(page.contains("(cur && cur.locked)"))
    }

    @Test fun aLetterLockedThisSessionAsksAgainOnceItsScreensAreGone() {
        NoteLock.forgetAll()
        val note = Note(id = 77, title = "t", body = "b", lockHash = hash)
        // Just set in the reader: open while that reader is showing.
        NoteLock.hold(77); NoteLock.markOpen(77)
        assertTrue(NoteLock.isOpen(note))
        // Back to home: the next open asks for the pattern.
        NoteLock.release(77) { it.run() }
        assertFalse(NoteLock.isOpen(note))
        assertTrue(NoteLock.verify(note.lockHash, listOf(0, 1, 2, 5)))
        NoteLock.markOpen(77)
        assertTrue(NoteLock.isOpen(note))
        NoteLock.forgetAll()
    }
}
