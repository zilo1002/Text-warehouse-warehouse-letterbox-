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
        NoteLock.onAppStopped(1_000L)
        NoteLock.onAppStarted(2_000L)
        assertTrue(NoteLock.isOpen(note))
        NoteLock.onAppStopped(1_000L)
        NoteLock.onAppStarted(1_000L + NoteLock.RELOCK_AFTER_MS + 1)
        assertFalse(NoteLock.isOpen(note))
    }
}
