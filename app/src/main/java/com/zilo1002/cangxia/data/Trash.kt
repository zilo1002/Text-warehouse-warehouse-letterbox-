package com.zilo1002.cangxia.data

/** 1.8.0 回收站: deleted letters wait here for [KEEP_DAYS] days, then they are removed for good. */
object Trash {
    const val KEEP_DAYS = 30
    const val DAY_MS = 24L * 60 * 60 * 1000
    const val KEEP_MS = KEEP_DAYS * DAY_MS

    fun isExpired(deletedAt: Long, now: Long): Boolean = deletedAt > 0 && now - deletedAt >= KEEP_MS

    /** Whole days left before the letter is removed (rounded up, never below 0). */
    fun daysLeft(deletedAt: Long, now: Long): Int {
        if (deletedAt <= 0) return KEEP_DAYS
        val left = deletedAt + KEEP_MS - now
        return if (left <= 0) 0 else ((left + DAY_MS - 1) / DAY_MS).toInt()
    }
}
