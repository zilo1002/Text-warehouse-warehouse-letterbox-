package com.zilo1002.cangxia

/**
 * Diary-lock timing rules, kept free of Android types so they are unit-testable.
 *
 * While the lock is on, the window is FLAG_SECURE (no screenshots, blank in recents),
 * so a short grace period after leaving the app is safe: returning from the system
 * photo/file pickers or a quick app switch does not ask for the screen lock again.
 * After [DIARY_RELOCK_GRACE_MS] in the background, the diary locks again.
 */
internal const val DIARY_RELOCK_GRACE_MS = 2 * 60 * 1000L

internal fun diaryShouldRelock(
    lockEnabled: Boolean,
    backgroundedAtMs: Long?,
    nowMs: Long,
    graceMs: Long = DIARY_RELOCK_GRACE_MS,
): Boolean {
    if (!lockEnabled || backgroundedAtMs == null) return false
    val away = nowMs - backgroundedAtMs
    // A clock that went backwards (should not happen with elapsedRealtime) locks to be safe.
    return away < 0 || away >= graceMs
}
