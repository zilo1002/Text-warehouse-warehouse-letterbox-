package com.zilo1002.cangxia.data

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject
import java.security.MessageDigest
import java.security.SecureRandom

/**
 * 2.5.1.7 应用锁（连线图案锁）：复用笔记锁的图案绘制/校验口径（[NoteLock]）。
 * 图案以盐哈希存（p1:...），密保答案同样盐哈希存，绝不明文。默认关闭；
 * 没设任何密保问题时忘记图案无法进入——设置入口必须明确警告。
 */
object AppLockCrypto {
    private const val PREFIX = "a1"
    private const val ROUNDS = 2000

    /** Answer comparison is forgiving about typing, never about facts: trim, collapse
     *  inner whitespace, fold full-width to half-width and lowercase Latin letters. */
    fun normalizeAnswer(raw: String): String {
        val full = raw.trim().replace(Regex("\\s+"), " ")
        val sb = StringBuilder(full.length)
        for (c in full) {
            sb.append(when (c) {
                '　' -> ' '
                in '！'..'～' -> (c.code - 0xFEE0).toChar().let { if (it in 'A'..'Z') it.lowercaseChar() else it }
                else -> if (c in 'A'..'Z') c.lowercaseChar() else c
            })
        }
        return sb.toString().trim()
    }

    fun hashAnswer(answer: String, salt: ByteArray = ByteArray(16).also { SecureRandom().nextBytes(it) }): String {
        val normalized = normalizeAnswer(answer)
        require(normalized.isNotEmpty()) { "empty answer" }
        return "$PREFIX:${salt.hex()}:${digest(salt, normalized).hex()}"
    }

    fun verifyAnswer(stored: String, answer: String): Boolean {
        val parts = stored.split(':')
        if (parts.size != 3 || parts[0] != PREFIX) return false
        val salt = parts[1].unhex() ?: return false
        val expect = parts[2].unhex() ?: return false
        return MessageDigest.isEqual(digest(salt, normalizeAnswer(answer)), expect)
    }

    private fun digest(salt: ByteArray, text: String): ByteArray {
        var d = MessageDigest.getInstance("SHA-256").digest(salt + text.toByteArray(Charsets.UTF_8))
        repeat(ROUNDS) { d = MessageDigest.getInstance("SHA-256").digest(d) }
        return d
    }

    /** Foreground relock decision (pure): once away longer than [GRACE_MS] the gate returns. */
    const val GRACE_MS = 60_000L
    fun shouldRelock(unlocked: Boolean, backgroundedAtElapsedMs: Long?, nowElapsedMs: Long): Boolean =
        unlocked && backgroundedAtElapsedMs != null && (nowElapsedMs - backgroundedAtElapsedMs) > GRACE_MS

    private fun ByteArray.hex(): String = joinToString("") { "%02x".format(it) }
    private fun String.unhex(): ByteArray? =
        if (length % 2 != 0 || any { it !in '0'..'9' && it !in 'a'..'f' }) null
        else ByteArray(length / 2) { i -> substring(i * 2, i * 2 + 2).toInt(16).toByte() }
}

/** One security question: text kept readable, answer kept only as a salted hash inside the stored JSON. */
data class AppSecurityQuestion(val question: String, val answerHash: String)

object AppLockStore {
    private const val FILE = "cangxia_prefs"
    private const val KEY_HASH = "app_lock_hash"
    private const val KEY_QUESTIONS = "app_lock_questions"

    fun prefs(context: Context) = context.getSharedPreferences(FILE, Context.MODE_PRIVATE)
    fun patternHash(context: Context): String = prefs(context).getString(KEY_HASH, "").orEmpty()
    fun isEnabled(context: Context): Boolean = NoteLock.isValidHash(patternHash(context))
    fun setPatternHash(context: Context, hash: String) {
        prefs(context).edit().putString(KEY_HASH, hash).apply()
    }
    fun clear(context: Context) {
        prefs(context).edit().remove(KEY_HASH).remove(KEY_QUESTIONS).apply()
    }

    fun questions(context: Context): List<AppSecurityQuestion> {
        val raw = prefs(context).getString(KEY_QUESTIONS, "").orEmpty()
        if (raw.isBlank()) return emptyList()
        return runCatching {
            val array = JSONArray(raw)
            (0 until array.length()).map { i ->
                val o = array.getJSONObject(i)
                AppSecurityQuestion(o.optString("q"), o.optString("h"))
            }.filter { it.question.isNotBlank() && it.answerHash.isNotBlank() }
        }.getOrDefault(emptyList())
    }

    /** Stores up to three questions; answers are hashed here and never reach prefs in plain text. */
    fun setQuestions(context: Context, pairs: List<Pair<String, String>>) {
        val cleaned = pairs.map { it.first.trim() to it.second }.filter { it.first.isNotBlank() && it.second.isNotBlank() }.take(3)
        val array = JSONArray()
        cleaned.forEach { (q, a) -> array.put(JSONObject().put("q", q).put("h", AppLockCrypto.hashAnswer(a))) }
        prefs(context).edit().putString(KEY_QUESTIONS, array.toString()).apply()
    }

    fun clearQuestions(context: Context) {
        prefs(context).edit().remove(KEY_QUESTIONS).apply()
    }
}
