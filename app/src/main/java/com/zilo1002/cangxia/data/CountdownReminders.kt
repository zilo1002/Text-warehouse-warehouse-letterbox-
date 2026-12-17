package com.zilo1002.cangxia.data

import android.Manifest
import android.app.AlarmManager
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.ContentUris
import android.content.ContentValues
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.provider.CalendarContract
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import com.zilo1002.cangxia.MainActivity
import com.zilo1002.cangxia.R
import com.zilo1002.cangxia.data.templates.COUNTDOWN_TEMPLATE
import com.zilo1002.cangxia.data.templates.Countdown
import com.zilo1002.cangxia.data.templates.LetterTemplate
import com.zilo1002.cangxia.ui.templates.TemplateCatalog
import com.zilo1002.cangxia.ui.templates.countdownText
import com.zilo1002.cangxia.util.tr
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import java.time.LocalDateTime
import java.time.ZoneId
import java.util.TimeZone

/**
 * 2.3.0 倒数纪念日: real reminders and the optional system-calendar entry.
 *
 * [rescheduleAll] reads every countdown letter (template 28, not in the trash) and sets one exact alarm per letter
 * for its next reminder (AlarmManager.setExactAndAllowWhileIdle; inexact when the system withholds exact alarms),
 * cancels the alarms of letters that are gone or have no reminder left, and adds / updates / removes each letter's
 * calendar event. It runs whenever the letters change (saved, deleted, restored, imported from a backup), when the
 * app starts, after a reminder fired, after a reboot, a clock / time-zone change and an app update. Everything stays on
 * this device: the alarm ids and calendar event ids live in local preferences, never in backups.
 */
object CountdownReminders {
    const val CHANNEL = "countdown"
    const val ACTION_FIRE = "com.zilo1002.cangxia.COUNTDOWN_FIRE"
    const val EXTRA_NOTE = "noteId"
    private const val PREFS = "countdown_reminders"
    private const val KEY_SCHEDULED = "scheduled"
    private val mutex = Mutex()

    private fun prefs(context: Context) = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)

    /** Fire-and-forget [rescheduleAll] from a receiver or the UI. */
    fun requestReschedule(context: Context, done: (() -> Unit)? = null) {
        val app = context.applicationContext
        CoroutineScope(SupervisorJob() + Dispatchers.IO).launch {
            try { rescheduleAll(app) } catch (_: Throwable) { } finally { done?.invoke() }
        }
    }

    suspend fun rescheduleAll(context: Context) = mutex.withLock {
        val template = TemplateCatalog.get(context, COUNTDOWN_TEMPLATE) ?: return@withLock
        val notes = AppDatabase.get(context).noteDao().getLiveOnce().filter { it.templateId == COUNTDOWN_TEMPLATE }
        val prefs = prefs(context)
        val before = prefs.getStringSet(KEY_SCHEDULED, emptySet()).orEmpty().mapNotNull { it.toLongOrNull() }.toSet()
        val now = LocalDateTime.now()
        val scheduled = HashSet<String>()
        for (note in notes) {
            val spec = Countdown.spec(template, note.body)
            val fire = Countdown.reminderAt(spec, now)
            if (fire != null) {
                schedule(context, note.id, fire.atZone(ZoneId.systemDefault()).toInstant().toEpochMilli())
                scheduled += note.id.toString()
            } else cancel(context, note.id)
            runCatching { CountdownCalendar.sync(context, note, spec, template) }
        }
        val live = notes.map { it.id }.toSet()
        for (id in before - live) cancel(context, id)
        runCatching { CountdownCalendar.removeOrphans(context, live) }
        prefs.edit().putStringSet(KEY_SCHEDULED, scheduled).apply()
    }

    private fun pending(context: Context, id: Long, create: Boolean): PendingIntent? {
        val intent = Intent(context, CountdownAlarmReceiver::class.java).setAction(ACTION_FIRE).putExtra(EXTRA_NOTE, id)
        val flags = PendingIntent.FLAG_IMMUTABLE or (if (create) PendingIntent.FLAG_UPDATE_CURRENT else PendingIntent.FLAG_NO_CREATE)
        return PendingIntent.getBroadcast(context, (id % Int.MAX_VALUE).toInt(), intent, flags)
    }

    /** Whether the system lets this app set exact alarms (always before Android 12). */
    fun canExact(context: Context): Boolean {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.S) return true
        return context.getSystemService(AlarmManager::class.java)?.canScheduleExactAlarms() == true
    }

    private fun schedule(context: Context, id: Long, atMillis: Long) {
        val am = context.getSystemService(AlarmManager::class.java) ?: return
        val pi = pending(context, id, create = true) ?: return
        try {
            if (canExact(context)) am.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, atMillis, pi)
            else am.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, atMillis, pi)
        } catch (_: SecurityException) {
            am.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, atMillis, pi)
        }
    }

    private fun cancel(context: Context, id: Long) {
        val pi = pending(context, id, create = false) ?: return
        context.getSystemService(AlarmManager::class.java)?.cancel(pi)
        pi.cancel()
    }

    /** Whether reminders can show: notifications allowed (and on Android 13+ the permission granted). */
    fun canNotify(context: Context): Boolean =
        NotificationManagerCompat.from(context).areNotificationsEnabled() &&
            (Build.VERSION.SDK_INT < 33 || ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) == PackageManager.PERMISSION_GRANTED)

    /** The reminder of letter [id] went off: show it (when allowed), then set the next one. */
    suspend fun fire(context: Context, id: Long) {
        val note = AppDatabase.get(context).noteDao().getById(id)
        val template = TemplateCatalog.get(context, COUNTDOWN_TEMPLATE)
        if (note != null && note.deletedAt == 0L && note.templateId == COUNTDOWN_TEMPLATE && template != null && canNotify(context)) {
            val spec = Countdown.spec(template, note.body)
            val now = LocalDateTime.now()
            val title = note.title.trim().ifEmpty { tr(R.string.template_name_28) }
            val text = countdownText(Countdown.left(spec, now))
            ensureChannel(context)
            val open = PendingIntent.getActivity(
                context, 0, Intent(context, MainActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP),
                PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
            )
            val n = NotificationCompat.Builder(context, CHANNEL)
                .setSmallIcon(R.drawable.ic_stat_countdown)
                .setContentTitle(title)
                .setContentText(text)
                .setPriority(NotificationCompat.PRIORITY_HIGH)
                .setCategory(NotificationCompat.CATEGORY_REMINDER)
                .setAutoCancel(true)
                .setContentIntent(open)
                .build()
            try { NotificationManagerCompat.from(context).notify((id % Int.MAX_VALUE).toInt(), n) } catch (_: SecurityException) { }
        }
        rescheduleAll(context)
    }

    private fun ensureChannel(context: Context) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return
        val nm = context.getSystemService(NotificationManager::class.java) ?: return
        if (nm.getNotificationChannel(CHANNEL) == null) {
            nm.createNotificationChannel(NotificationChannel(CHANNEL, tr(R.string.countdown_channel), NotificationManager.IMPORTANCE_HIGH))
        }
    }
}

/** 2.3.0: a countdown reminder went off. */
class CountdownAlarmReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val id = intent.getLongExtra(CountdownReminders.EXTRA_NOTE, -1L)
        if (intent.action != CountdownReminders.ACTION_FIRE || id <= 0) return
        val result = goAsync()
        val app = context.applicationContext
        CoroutineScope(SupervisorJob() + Dispatchers.IO).launch {
            try { CountdownReminders.fire(app, id) } catch (_: Throwable) { } finally { result.finish() }
        }
    }
}

/** 2.3.0: reboot, clock / time-zone change, app update, exact-alarm permission change → set the reminders again. */
class CountdownRescheduleReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val result = goAsync()
        CountdownReminders.requestReschedule(context) { result.finish() }
    }
}

/**
 * 2.3.0 同步日历: a countdown letter with 「同步日历：是」 gets one event in the device's primary writable calendar
 * (yearly / monthly letters repeat there too). The event id is kept per letter in local preferences; turning the
 * toggle off, deleting the letter or clearing its time removes the event. Without the calendar permission nothing is
 * written. Reminders stay the app's own (the event carries none, so nothing rings twice).
 */
object CountdownCalendar {
    private const val PREFS = "countdown_calendar"

    private fun prefs(context: Context) = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)

    fun hasPermission(context: Context): Boolean =
        ContextCompat.checkSelfPermission(context, Manifest.permission.WRITE_CALENDAR) == PackageManager.PERMISSION_GRANTED &&
            ContextCompat.checkSelfPermission(context, Manifest.permission.READ_CALENDAR) == PackageManager.PERMISSION_GRANTED

    /** The primary calendar the app may write to, else the first writable visible one. */
    private fun calendarId(context: Context): Long? {
        val projection = arrayOf(CalendarContract.Calendars._ID, CalendarContract.Calendars.IS_PRIMARY, CalendarContract.Calendars.CALENDAR_ACCESS_LEVEL, CalendarContract.Calendars.VISIBLE)
        context.contentResolver.query(CalendarContract.Calendars.CONTENT_URI, projection, null, null, null)?.use { c ->
            var first: Long? = null
            while (c.moveToNext()) {
                val access = c.getInt(2)
                if (access < CalendarContract.Calendars.CAL_ACCESS_CONTRIBUTOR || c.getInt(3) == 0) continue
                val id = c.getLong(0)
                if (c.getInt(1) == 1) return id
                if (first == null) first = id
            }
            return first
        }
        return null
    }

    fun sync(context: Context, note: Note, spec: Countdown.Spec, template: LetterTemplate) {
        val prefs = prefs(context)
        val key = "event_${note.id}"
        val sigKey = "sig_${note.id}"
        val existing = prefs.getLong(key, -1L)
        val target = spec.target
        if (!spec.calendar || target == null) {
            if (existing > 0) delete(context, existing)
            prefs.edit().remove(key).remove(sigKey).apply()
            return
        }
        if (!hasPermission(context)) return
        val title = note.title.trim().ifEmpty { tr(R.string.template_name_28) }
        val description = com.zilo1002.cangxia.data.templates.TemplateDoc.parse(template, "", note.body, emptyList(), 0L).text
        val signature = listOf(title, description, target.toString(), spec.repeat.name, TimeZone.getDefault().id).joinToString("\u0001").hashCode().toString()
        if (existing > 0 && prefs.getString(sigKey, null) == signature && exists(context, existing)) return
        val start = target.atZone(ZoneId.systemDefault()).toInstant().toEpochMilli()
        val values = ContentValues().apply {
            put(CalendarContract.Events.TITLE, title)
            put(CalendarContract.Events.DESCRIPTION, description)
            put(CalendarContract.Events.DTSTART, start)
            put(CalendarContract.Events.EVENT_TIMEZONE, TimeZone.getDefault().id)
            when (spec.repeat) {
                Countdown.Repeat.NONE -> { put(CalendarContract.Events.DTEND, start + 60 * 60_000L); putNull(CalendarContract.Events.RRULE); putNull(CalendarContract.Events.DURATION) }
                Countdown.Repeat.YEARLY -> { put(CalendarContract.Events.RRULE, "FREQ=YEARLY"); put(CalendarContract.Events.DURATION, "PT1H"); putNull(CalendarContract.Events.DTEND) }
                Countdown.Repeat.MONTHLY -> { put(CalendarContract.Events.RRULE, "FREQ=MONTHLY"); put(CalendarContract.Events.DURATION, "PT1H"); putNull(CalendarContract.Events.DTEND) }
            }
        }
        val updated = existing > 0 && runCatching {
            context.contentResolver.update(ContentUris.withAppendedId(CalendarContract.Events.CONTENT_URI, existing), values, null, null)
        }.getOrDefault(0) > 0
        val eventId = if (updated) existing else {
            val calendar = calendarId(context) ?: return
            values.put(CalendarContract.Events.CALENDAR_ID, calendar)
            context.contentResolver.insert(CalendarContract.Events.CONTENT_URI, values)?.lastPathSegment?.toLongOrNull() ?: return
        }
        prefs.edit().putLong(key, eventId).putString(sigKey, signature).apply()
    }

    /** Removes the events of letters that are no longer countdown letters (deleted, emptied, template changed). */
    fun removeOrphans(context: Context, liveIds: Set<Long>) {
        val prefs = prefs(context)
        val edit = prefs.edit()
        for ((k, v) in prefs.all) {
            if (!k.startsWith("event_")) continue
            val id = k.removePrefix("event_").toLongOrNull() ?: continue
            if (id in liveIds) continue
            (v as? Long)?.let { delete(context, it) }
            edit.remove(k).remove("sig_$id")
        }
        edit.apply()
    }

    private fun exists(context: Context, eventId: Long): Boolean = runCatching {
        context.contentResolver.query(ContentUris.withAppendedId(CalendarContract.Events.CONTENT_URI, eventId), arrayOf(CalendarContract.Events.DELETED), null, null, null)
            ?.use { it.moveToFirst() && it.getInt(0) == 0 } ?: false
    }.getOrDefault(false)

    private fun delete(context: Context, eventId: Long) {
        if (!hasPermission(context)) return
        runCatching { context.contentResolver.delete(ContentUris.withAppendedId(CalendarContract.Events.CONTENT_URI, eventId), null, null) }
    }
}
