package com.zilo1002.cangxia.data

import android.app.NotificationManager
import android.content.Context
import android.Manifest
import androidx.test.core.app.ApplicationProvider
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config
import org.robolectric.shadows.ShadowAlarmManager

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class NoteRemindersTest {
    private val context: Context get() = ApplicationProvider.getApplicationContext()

    @Test fun invalidOrPastTimeIsNotSaved() {
        val result = NoteReminders.schedule(context, 31, "测试", System.currentTimeMillis() - 1, "notification")
        assertEquals(NoteReminders.ScheduleResult.INVALID_TIME, result)
        assertTrue(context.getSharedPreferences("note_reminders", Context.MODE_PRIVATE).all.isEmpty())
    }

    @Test fun disabledNotificationsDoNotSaveOrScheduleReminder() {
        shadowOf(context.getSystemService(NotificationManager::class.java)).setNotificationsEnabled(false)
        val result = NoteReminders.schedule(context, 32, "测试", System.currentTimeMillis() + 60_000, "notification")
        assertEquals(NoteReminders.ScheduleResult.NOTIFICATIONS_DISABLED, result)
        assertTrue(context.getSharedPreferences("note_reminders", Context.MODE_PRIVATE).all.isEmpty())
        assertTrue(shadowOf(context.getSystemService(android.app.AlarmManager::class.java)).scheduledAlarms.isEmpty())
    }

    @Test fun notificationReminderStoresAndReschedulesAfterAppRestart() {
        shadowOf(context.getSystemService(NotificationManager::class.java)).setNotificationsEnabled(true)
        shadowOf(context.applicationContext as android.app.Application).grantPermissions(Manifest.permission.POST_NOTIFICATIONS)
                ShadowAlarmManager.setCanScheduleExactAlarms(true)
        val at = System.currentTimeMillis() + 60_000
        assertEquals(NoteReminders.ScheduleResult.SCHEDULED, NoteReminders.schedule(context, 34, "测试", at, "notification"))
        assertTrue(context.getSharedPreferences("note_reminders", Context.MODE_PRIVATE).contains("n_34"))
        val alarmManager = context.getSystemService(android.app.AlarmManager::class.java)
        assertEquals(1, shadowOf(alarmManager).scheduledAlarms.size)
        ShadowAlarmManager.reset()
        NoteReminders.rescheduleAll(context)
        assertEquals(1, shadowOf(alarmManager).scheduledAlarms.size)
    }

    @Test fun alarmModeDoesNotSilentlyDowngradeWhenExactPermissionIsDenied() {
        shadowOf(context.getSystemService(NotificationManager::class.java)).setNotificationsEnabled(true)
        shadowOf(context.applicationContext as android.app.Application).grantPermissions(Manifest.permission.POST_NOTIFICATIONS)
                ShadowAlarmManager.setCanScheduleExactAlarms(false)
        val result = NoteReminders.schedule(context, 33, "测试", System.currentTimeMillis() + 60_000, "alarm")
        assertEquals(NoteReminders.ScheduleResult.EXACT_ALARM_PERMISSION_REQUIRED, result)
        assertTrue(context.getSharedPreferences("note_reminders", Context.MODE_PRIVATE).all.isEmpty())
        assertTrue(shadowOf(context.getSystemService(android.app.AlarmManager::class.java)).scheduledAlarms.isEmpty())
    }
}
