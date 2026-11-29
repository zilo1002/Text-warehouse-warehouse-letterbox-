package com.zilo1002.cangxia.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.ZoneId

class AutoBackupPolicyTest {
    private val day = 24L * 60 * 60 * 1000
    private val now = 1_800_000_000_000L

    @Test
    fun fileNameIsSortableAndRecognisedAsAutomatic() {
        val name = autoBackupFileName(0L, ZoneId.of("UTC"))
        assertEquals("cangxia-auto-backup-19700101-000000.zip", name)
        assertTrue(autoBackupNamesToDelete(listOf(name), keep = 0) == listOf(name))
    }

    @Test
    fun dueWhenNeverRunOrAWeekPassed() {
        assertTrue(isAutoBackupDue(0L, now))
        assertFalse(isAutoBackupDue(now - 6 * day, now))
        assertTrue(isAutoBackupDue(now - 7 * day, now))
        // A clock moved backwards should not block backups forever.
        assertTrue(isAutoBackupDue(now + day, now))
    }

    @Test
    fun keepsNewestFiveAutomaticArchivesAndIgnoresOtherFiles() {
        val autos = (1..8).map { "cangxia-auto-backup-2026110$it-120000.zip" }
        val others = listOf("cangxia-backup.zip", "我的照片.jpg", "cangxia-auto-backup-notes.txt")
        val doomed = autoBackupNamesToDelete((autos + others).shuffled(java.util.Random(7)))
        assertEquals(autos.take(3).toSet(), doomed.toSet())
        others.forEach { assertFalse(it in doomed) }
    }

    @Test
    fun providerRenamedDuplicatesAndMissingExtensionStillCount() {
        val names = listOf(
            "cangxia-auto-backup-20261101-120000.zip",
            "cangxia-auto-backup-20261102-120000 (1).zip",
            "cangxia-auto-backup-20261103-120000",
        )
        assertEquals(listOf("cangxia-auto-backup-20261101-120000.zip"), autoBackupNamesToDelete(names, keep = 2))
    }

    @Test
    fun fewerThanFiveDeletesNothing() {
        assertTrue(autoBackupNamesToDelete(listOf("cangxia-auto-backup-20261101-120000.zip")).isEmpty())
    }

    private fun reminder(
        autoEnabled: Boolean = false,
        autoFailing: Boolean = false,
        hasNotes: Boolean = true,
        lastBackupAt: Long = 0L,
        referenceAt: Long = now - 60 * day,
        dismissedAt: Long = 0L,
    ) = shouldShowBackupReminder(autoEnabled, autoFailing, hasNotes, lastBackupAt, referenceAt, dismissedAt, now)

    @Test
    fun remindsWhenAutoOffAndNoBackupForThirtyDays() {
        assertTrue(reminder())
        assertTrue(reminder(lastBackupAt = now - 31 * day))
    }

    @Test
    fun noReminderAfterRecentBackupOrForNewInstall() {
        assertFalse(reminder(lastBackupAt = now - 10 * day))
        assertFalse(reminder(referenceAt = now - 5 * day))
    }

    @Test
    fun noReminderWithoutNotesOrWithWorkingAutoBackup() {
        assertFalse(reminder(hasNotes = false))
        assertFalse(reminder(autoEnabled = true))
        assertTrue(reminder(autoEnabled = true, autoFailing = true))
    }

    @Test
    fun dismissHidesForThirtyDays() {
        assertFalse(reminder(dismissedAt = now - day))
        assertTrue(reminder(dismissedAt = now - 31 * day))
    }
}
