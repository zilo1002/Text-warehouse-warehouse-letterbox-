package com.zilo1002.cangxia.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/** 2.2.9 笔记连线密码. */
class NoteLockTest {
    private val pattern = listOf(0, 1, 2, 5, 8)

    @Test
    fun aPatternVerifiesAndOthersDoNot() {
        val stored = NoteLock.hash(pattern)
        assertTrue(NoteLock.isValidHash(stored))
        assertTrue(NoteLock.verify(stored, pattern))
        assertFalse(NoteLock.verify(stored, listOf(0, 1, 2, 5)))
        assertFalse(NoteLock.verify(stored, pattern.reversed()))
        assertFalse(stored.contains("0-1-2"))
    }

    @Test
    fun hashesAreSalted() {
        assertNotEquals(NoteLock.hash(pattern), NoteLock.hash(pattern))
        val salt = ByteArray(16) { it.toByte() }
        assertEquals(NoteLock.hash(pattern, salt), NoteLock.hash(pattern, salt))
    }

    @Test
    fun atLeastFourDistinctDots() {
        assertFalse(NoteLock.isValidPattern(listOf(0, 1, 2)))
        assertFalse(NoteLock.isValidPattern(listOf(0, 1, 1, 2)))
        assertFalse(NoteLock.isValidPattern(listOf(0, 1, 2, 9)))
        assertTrue(NoteLock.isValidPattern(listOf(4, 0, 8, 2)))
        assertFalse(NoteLock.isValidHash("garbage"))
        assertFalse(NoteLock.verify("garbage", pattern))
    }

    @Test
    fun lockedLettersAreMaskedAndOpenOnlyAfterUnlocking() {
        val note = Note(id = 9, title = "T", body = "secret", lockHash = NoteLock.hash(pattern), templateId = "09", stickers = "x")
        val masked = NoteLock.masked(note, "locked")
        assertEquals("T", masked.title)
        assertEquals("locked", masked.body)
        assertEquals("", masked.templateId)
        assertEquals("", masked.stickers)
        val plain = Note(id = 10, body = "open")
        assertEquals(plain, NoteLock.masked(plain, "locked"))
        NoteLock.forgetAll()
        assertFalse(NoteLock.isOpen(note))
        NoteLock.markOpen(9)
        assertTrue(NoteLock.isOpen(note))
        NoteLock.forgetAll()
    }

    @Test
    fun aLetterLocksAgainOnceItsLastScreenCloses() {
        val note = Note(id = 11, title = "T", body = "secret", lockHash = NoteLock.hash(pattern))
        val now: (Runnable) -> Unit = { it.run() }
        NoteLock.forgetAll()
        // Reader opens and is unlocked, then the editor of the same letter opens before the reader closes.
        NoteLock.hold(11); NoteLock.markOpen(11)
        NoteLock.hold(11); NoteLock.release(11, now)
        assertTrue(NoteLock.isOpen(note))
        // The editor closes too: the letter is shut, the next open asks again.
        NoteLock.release(11, now)
        assertFalse(NoteLock.isOpen(note))
        // A hand-over: the closing screen's lock waits; the next screen takes the letter before it runs.
        NoteLock.hold(11); NoteLock.markOpen(11)
        var pending: Runnable? = null
        NoteLock.release(11) { pending = it }
        NoteLock.hold(11)
        pending!!.run()
        assertTrue(NoteLock.isOpen(note))
        NoteLock.release(11, now)
        assertFalse(NoteLock.isOpen(note))
    }
}
