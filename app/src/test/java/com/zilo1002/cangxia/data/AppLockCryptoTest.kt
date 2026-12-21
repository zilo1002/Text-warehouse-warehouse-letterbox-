package com.zilo1002.cangxia.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/** 2.5.1.7 应用锁密保: answers are salted hashes, compared forgivingly but never stored in plain text. */
class AppLockCryptoTest {
    @Test fun hashAndVerifyRoundTrip() {
        val stored = AppLockCrypto.hashAnswer("我家猫叫年糕")
        assertTrue(stored.startsWith("a1:"))
        assertFalse(stored.contains("年糕"))
        assertTrue(AppLockCrypto.verifyAnswer(stored, "我家猫叫年糕"))
        assertFalse(AppLockCrypto.verifyAnswer(stored, "我家狗叫年糕"))
        assertFalse(AppLockCrypto.verifyAnswer(stored, ""))
    }

    @Test fun sameAnswerDifferentSaltsBothVerify() {
        val a = AppLockCrypto.hashAnswer("答案一")
        val b = AppLockCrypto.hashAnswer("答案一")
        assertFalse(a == b)
        assertTrue(AppLockCrypto.verifyAnswer(a, "答案一"))
        assertTrue(AppLockCrypto.verifyAnswer(b, "答案一"))
    }

    @Test fun normalizeFoldsWidthCaseAndWhitespace() {
        assertEquals("abc def", AppLockCrypto.normalizeAnswer("  ＡＢＣ　Def  "))
        assertEquals("hello world", AppLockCrypto.normalizeAnswer("Hello\t\n World"))
        assertEquals("café au lait", AppLockCrypto.normalizeAnswer("CAFÉ  au lait".lowercase()))
        val stored = AppLockCrypto.hashAnswer("My Cat")
        assertTrue(AppLockCrypto.verifyAnswer(stored, "  my　CAT "))
        assertTrue(AppLockCrypto.verifyAnswer(stored, "ＭＹ cat"))
    }

    @Test fun malformedStoredHashesNeverVerify() {
        assertFalse(AppLockCrypto.verifyAnswer("", "x"))
        assertFalse(AppLockCrypto.verifyAnswer("a1:zz:yy", "x"))
        assertFalse(AppLockCrypto.verifyAnswer("b9:0011:2233", "x"))
        assertFalse(AppLockCrypto.verifyAnswer("a1:0011", "x"))
        assertFalse(AppLockCrypto.verifyAnswer("a1:0011:2233:4455", "x"))
    }

    @Test fun emptyAnswerCannotBeHashed() {
        val failure = runCatching { AppLockCrypto.hashAnswer("   ") }.exceptionOrNull()
        assertTrue(failure is IllegalArgumentException)
    }

    @Test fun relockAfterGraceOnlyWhenUnlocked() {
        assertTrue(AppLockCrypto.shouldRelock(unlocked = true, backgroundedAtElapsedMs = 1_000, nowElapsedMs = 1_000 + 61_000))
        assertFalse(AppLockCrypto.shouldRelock(unlocked = true, backgroundedAtElapsedMs = 1_000, nowElapsedMs = 1_000 + 60_000))
        assertFalse(AppLockCrypto.shouldRelock(unlocked = true, backgroundedAtElapsedMs = 1_000, nowElapsedMs = 1_000 + 5_000))
        assertFalse(AppLockCrypto.shouldRelock(unlocked = false, backgroundedAtElapsedMs = 1_000, nowElapsedMs = 999_000))
        assertFalse(AppLockCrypto.shouldRelock(unlocked = true, backgroundedAtElapsedMs = null, nowElapsedMs = 999_000))
    }
}
