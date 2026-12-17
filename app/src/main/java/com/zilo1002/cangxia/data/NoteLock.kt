package com.zilo1002.cangxia.data

import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import java.security.MessageDigest
import java.security.SecureRandom

/**
 * 2.2.9 笔记连线密码: a letter's own pattern lock (3 × 3 dots, at least [MIN_DOTS] joined).
 *
 * Stored in Note.lockHash as "p1:<salt hex>:<hash hex>" — SHA-256 over the salt and the dot sequence, repeated
 * [ROUNDS] times. The pattern itself is never kept. The value travels in backups as it is, so a restored letter opens
 * with the same pattern. The app-wide 日记锁 is separate and unchanged.
 *
 * While a locked letter is shut, lists and cards show its title and a lock instead of its text ([masked]).
 */
object NoteLock {
    const val MIN_DOTS = 4
    private const val ROUNDS = 2000
    private const val PREFIX = "p1"

    /** The dots joined in order (0..8, row by row) as stored before hashing: "0-1-2-5". */
    fun encodePattern(dots: List<Int>): String = dots.joinToString("-")

    /** Whether [dots] can be a pattern: at least [MIN_DOTS], each 0..8 once. */
    fun isValidPattern(dots: List<Int>): Boolean = dots.size >= MIN_DOTS && dots.all { it in 0..8 } && dots.toSet().size == dots.size

    fun hash(dots: List<Int>, salt: ByteArray = ByteArray(16).also { SecureRandom().nextBytes(it) }): String {
        require(isValidPattern(dots))
        return "$PREFIX:${salt.hex()}:${digest(salt, encodePattern(dots)).hex()}"
    }

    fun verify(stored: String, dots: List<Int>): Boolean {
        if (!isValidHash(stored) || !isValidPattern(dots)) return false
        val parts = stored.split(':')
        val salt = parts[1].unhex() ?: return false
        return MessageDigest.isEqual(digest(salt, encodePattern(dots)), parts[2].unhex() ?: return false)
    }

    fun isValidHash(stored: String): Boolean {
        val parts = stored.split(':')
        return parts.size == 3 && parts[0] == PREFIX && parts[1].length == 32 && parts[2].length == 64 &&
            (parts[1] + parts[2]).all { it in '0'..'9' || it in 'a'..'f' }
    }

    fun isLocked(note: Note): Boolean = note.lockHash.isNotEmpty()

    /**
     * Letters opened with their pattern in this run of the app. Snapshot state, so an open reader shuts again when
     * they are forgotten (after a minute away from the app, [RELOCK_AFTER_MS]); a killed app forgets them too.
     */
    private var unlocked by androidx.compose.runtime.mutableStateOf(emptySet<Long>())
    const val RELOCK_AFTER_MS = 60_000L
    private var stoppedAt: Long? = null

    fun isOpen(note: Note): Boolean = !isLocked(note) || note.id in unlocked
    fun markOpen(id: Long) { unlocked = unlocked + id }
    fun forget(id: Long) { unlocked = unlocked - id }
    fun forgetAll() { unlocked = emptySet() }

    /** The app left the screen (a picker or share sheet over it counts too, hence the grace time). */
    fun onAppStopped(now: Long) { stoppedAt = now }

    /** The app is back: forget the opened letters when it was away longer than [RELOCK_AFTER_MS]. */
    fun onAppStarted(now: Long) {
        val at = stoppedAt
        stoppedAt = null
        if (at != null && now - at > RELOCK_AFTER_MS) forgetAll()
    }

    /**
     * What lists and cards show for a locked letter: its title, the [placeholder] for the text, no template / stickers
     * (so nothing of its text is drawn). Never saved — every write goes by id.
     */
    fun masked(note: Note, placeholder: String): Note =
        if (!isLocked(note)) note else note.copy(body = placeholder, templateId = "", stickers = "", paraStyle = "", textAlign = "left")

    private fun digest(salt: ByteArray, pattern: String): ByteArray {
        val md = MessageDigest.getInstance("SHA-256")
        var out = md.digest(salt + pattern.toByteArray(Charsets.UTF_8))
        repeat(ROUNDS - 1) { md.reset(); out = md.digest(salt + out) }
        return out
    }

    private fun ByteArray.hex(): String = joinToString("") { "%02x".format(it.toInt() and 0xFF) }
    private fun String.unhex(): ByteArray? = if (length % 2 != 0) null else runCatching { chunked(2).map { it.toInt(16).toByte() }.toByteArray() }.getOrNull()
}
