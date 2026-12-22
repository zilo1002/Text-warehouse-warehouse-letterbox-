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
 * [rescheduleAll] reads every countdown letter (template 28, not in the trash) and sets one alarm per date for its next
 * reminder, cancels the alarms of dates that are gone or have no reminder left, and adds / updates / removes each
 * date's calendar event. It runs whenever the letters change (saved, deleted, restored, imported from a backup), when
 * the app starts, after a reminder fired, after a reboot, a clock / time-zone change and an app update.
 *
 * 2.3.1: reminders ring with the app closed or killed. The alarm is an alarm clock (AlarmManager.setAlarmClock: exempt
 * from Doze and kept by most phone makers' battery managers; inexact-while-idle only when exact alarms are withheld),
 * delivered to a receiver declared in the manifest, which needs no running app. Each (letter, date) has its own alarm
 * id ([Countdown.requestCode]) and its own intent data, so several letters and several dates in one letter never
 * replace each other. The notification channel is high importance with sound and vibration; tapping the notification
 * opens the letter. Everything stays on this device: alarm ids and calendar event ids live in local preferences.
 */
object CountdownReminders {
    /** 2.3.1: a new channel id, since a channel's importance / sound cannot change once created ("countdown" was 2.3.0). */
    const val CHANNEL = "countdown_alarm"
    private const val OLD_CHANNEL = "countdown"
    const val ACTION_FIRE = "com.zilo1002.cangxia.COUNTDOWN_FIRE"
    const val EXTRA_NOTE = "noteId"
    const val EXTRA_INDEX = "dateIndex"
    /** MainActivity opens this letter in the reader (set by a tapped reminder). */
    const val EXTRA_OPEN_NOTE = "com.zilo1002.cangxia.OPEN_NOTE"
    private const val PREFS = "countdown_reminders"
    private const val KEY_SCHEDULED = "scheduled"
    private val mutex = Mutex()

    private fun prefs(context: Context) = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)

    /** The key of date [index] of letter [noteId] in the scheduled set ("12:0"). */
    fun key(noteId: Long, index: Int): String = "$noteId:$index"

    /**
     * Fire-and-forget [rescheduleAll] from a receiver or the UI, on its own scope (it outlives the screen that asked).
     * [delayMs] lets a save that is still being written land first.
     */
    fun requestReschedule(context: Context, delayMs: Long = 0L, done: (() -> Unit)? = null) {
        val app = context.applicationContext
        CoroutineScope(SupervisorJob() + Dispatchers.IO).launch {
            try {
                if (delayMs > 0) kotlinx.coroutines.delay(delayMs)
                rescheduleAll(app)
            } catch (_: Throwable) { } finally { done?.invoke() }
        }
    }

    /** One alarm to set: date [index] of letter [noteId] reminds at [at]. */
    data class Planned(val noteId: Long, val index: Int, val at: LocalDateTime) {
        val key: String get() = key(noteId, index)
        val requestCode: Int get() = Countdown.requestCode(noteId, index)
    }

    /** Pure: the alarms for [letters] (id to its dates) at [now] — one per date that still has a reminder ahead. */
    fun plan(letters: List<Pair<Long, List<Countdown.Entry>>>, now: LocalDateTime): List<Planned> =
        letters.flatMap { (id, entries) -> entries.mapNotNull { e -> Countdown.reminderAt(e.spec, now)?.let { Planned(id, e.index, it) } } }

    /** Pure: what to cancel — scheduled before ([before], keys or 2.3.0 bare ids) and not planned now. */
    fun stale(before: Set<String>, planned: Set<String>): Set<String> = before - planned

    suspend fun rescheduleAll(context: Context): Unit = mutex.withLock {
        com.zilo1002.cangxia.util.L10n.init(context)
        val template = TemplateCatalog.get(context, COUNTDOWN_TEMPLATE) ?: return@withLock
        val notes = AppDatabase.get(context).noteDao().getLiveOnce().filter { it.templateId == COUNTDOWN_TEMPLATE }
        applySchedule(context, template, notes, LocalDateTime.now())
        Unit
    }

    /** Sets / cancels the alarms (and calendar events) for [notes], the live countdown letters, at [now]. */
    internal fun applySchedule(context: Context, template: LetterTemplate, notes: List<Note>, now: LocalDateTime): List<Planned> {
        val prefs = prefs(context)
        val before = prefs.getStringSet(KEY_SCHEDULED, emptySet()).orEmpty().toSet()
        val letters = notes.map { it to Countdown.entries(template, it.title, it.body) }
        val planned = plan(letters.map { (n, e) -> n.id to e }, now)
        for (p in planned) schedule(context, p.noteId, p.index, p.at.atZone(ZoneId.systemDefault()).toInstant().toEpochMilli())
        val plannedKeys = planned.mapTo(HashSet()) { it.key }
        for (k in stale(before, plannedKeys)) cancelKey(context, k)
        // Calendar: one event per date with 同步日历 on.
        val liveEvents = HashSet<String>()
        for ((note, entries) in letters) for (e in entries) {
            liveEvents += CountdownCalendar.eventKey(note.id, e.index)
            runCatching { CountdownCalendar.sync(context, note, e, template) }
        }
        runCatching { CountdownCalendar.removeOrphans(context, liveEvents) }
        prefs.edit().putStringSet(KEY_SCHEDULED, plannedKeys).apply()
        return planned
    }

    private fun intent(context: Context, id: Long, index: Int): Intent =
        Intent(context, CountdownAlarmReceiver::class.java)
            .setAction(ACTION_FIRE)
            // Own data per (letter, date): two alarms are never the same PendingIntent, whatever their request codes.
            .setData(android.net.Uri.parse("cangxia://countdown/$id/$index"))
            .putExtra(EXTRA_NOTE, id)
            .putExtra(EXTRA_INDEX, index)

    private fun pending(context: Context, id: Long, index: Int, create: Boolean): PendingIntent? {
        val flags = PendingIntent.FLAG_IMMUTABLE or (if (create) PendingIntent.FLAG_UPDATE_CURRENT else PendingIntent.FLAG_NO_CREATE)
        return PendingIntent.getBroadcast(context, Countdown.requestCode(id, index), intent(context, id, index), flags)
    }

    /** Whether the system lets this app set exact alarms (always before Android 12). */
    fun canExact(context: Context): Boolean {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.S) return true
        return context.getSystemService(AlarmManager::class.java)?.canScheduleExactAlarms() == true
    }

    private fun schedule(context: Context, id: Long, index: Int, atMillis: Long) {
        val am = context.getSystemService(AlarmManager::class.java) ?: return
        val pi = pending(context, id, index, create = true) ?: return
        try {
            if (canExact(context)) {
                // An alarm clock: rings on time even in Doze and survives most battery managers; tapping the status-bar
                // alarm icon opens the letter.
                val show = PendingIntent.getActivity(
                    context, Countdown.requestCode(id, index), openIntent(context, id),
                    PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
                )
                am.setAlarmClock(AlarmManager.AlarmClockInfo(atMillis, show), pi)
            } else am.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, atMillis, pi)
        } catch (_: SecurityException) {
            am.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, atMillis, pi)
        }
    }

    private fun cancelKey(context: Context, key: String) {
        val am = context.getSystemService(AlarmManager::class.java)
        val parts = key.split(':')
        val id = parts[0].toLongOrNull() ?: return
        val pi = if (parts.size == 1) {
            // 2.3.0 alarms: request code = the letter id, no intent data.
            val legacy = Intent(context, CountdownAlarmReceiver::class.java).setAction(ACTION_FIRE).putExtra(EXTRA_NOTE, id)
            PendingIntent.getBroadcast(context, (id % Int.MAX_VALUE).toInt(), legacy, PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_NO_CREATE)
        } else pending(context, id, parts[1].toIntOrNull() ?: return, create = false)
        pi ?: return
        am?.cancel(pi)
        pi.cancel()
    }

    /** Opens letter [id] in the reader (a locked letter asks for its pattern first). */
    fun openIntent(context: Context, id: Long): Intent =
        Intent(context, MainActivity::class.java)
            .setAction(Intent.ACTION_VIEW)
            .setData(android.net.Uri.parse("cangxia://note/$id"))
            .putExtra(EXTRA_OPEN_NOTE, id)
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP)

    /** Whether reminders can show: notifications allowed (and on Android 13+ the permission granted). */
    fun canNotify(context: Context): Boolean =
        NotificationManagerCompat.from(context).areNotificationsEnabled() &&
            (Build.VERSION.SDK_INT < 33 || ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) == PackageManager.PERMISSION_GRANTED)

    /** Whether the system leaves this app out of battery optimisation (reminders are then least likely to be held back). */
    fun ignoresBatteryOptimizations(context: Context): Boolean =
        context.getSystemService(android.os.PowerManager::class.java)?.isIgnoringBatteryOptimizations(context.packageName) == true

    /** Date [index] of letter [id] went off: show it (when allowed), then set the next alarms. */
    suspend fun fire(context: Context, id: Long, index: Int) {
        com.zilo1002.cangxia.util.L10n.init(context)
        val note = AppDatabase.get(context).noteDao().getById(id)
        val template = TemplateCatalog.get(context, COUNTDOWN_TEMPLATE)
        if (note != null && note.deletedAt == 0L && note.templateId == COUNTDOWN_TEMPLATE && template != null && canNotify(context)) {
            val entries = Countdown.entries(template, note.title, note.body)
            val entry = entries.firstOrNull { it.index == index } ?: entries.first()
            val now = LocalDateTime.now()
            val letterTitle = note.title.trim().ifEmpty { tr(R.string.template_name_28) }
            val title = entry.name.ifEmpty { letterTitle }
            // A locked letter's notification says nothing of its text beyond the date's name.
            val text = countdownText(Countdown.left(entry.spec, now))
            ensureChannel(context)
            val open = PendingIntent.getActivity(
                context, Countdown.requestCode(id, index), openIntent(context, id),
                PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
            )
            val n = NotificationCompat.Builder(context, CHANNEL)
                .setSmallIcon(R.drawable.ic_stat_countdown)
                .setContentTitle(title)
                .setContentText(text)
                .setPriority(NotificationCompat.PRIORITY_HIGH)
                .setCategory(NotificationCompat.CATEGORY_REMINDER)
                .setDefaults(NotificationCompat.DEFAULT_ALL)
                .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
                .setAutoCancel(true)
                .setContentIntent(open)
                .build()
            try { NotificationManagerCompat.from(context).notify(Countdown.requestCode(id, index), n) } catch (_: SecurityException) { }
        }
        rescheduleAll(context)
    }

    /** Creates the reminder channel (high importance, sound, vibration, shown on the lock screen) before any post. */
    fun ensureChannel(context: Context) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return
        val nm = context.getSystemService(NotificationManager::class.java) ?: return
        if (nm.getNotificationChannel(CHANNEL) == null) {
            val channel = NotificationChannel(CHANNEL, tr(R.string.countdown_channel), NotificationManager.IMPORTANCE_HIGH).apply {
                enableVibration(true)
                vibrationPattern = longArrayOf(0, 400, 200, 400)
                enableLights(true)
                lockscreenVisibility = android.app.Notification.VISIBILITY_PUBLIC
                setSound(
                    android.media.RingtoneManager.getDefaultUri(android.media.RingtoneManager.TYPE_NOTIFICATION),
                    android.media.AudioAttributes.Builder()
                        .setUsage(android.media.AudioAttributes.USAGE_NOTIFICATION_EVENT)
                        .setContentType(android.media.AudioAttributes.CONTENT_TYPE_SONIFICATION)
                        .build(),
                )
            }
            nm.createNotificationChannel(channel)
        }
        runCatching { if (nm.getNotificationChannel(OLD_CHANNEL) != null) nm.deleteNotificationChannel(OLD_CHANNEL) }
    }
}

/** 2.3.0: a countdown reminder went off. Declared in the manifest, so it runs with the app closed. */
class CountdownAlarmReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val id = intent.getLongExtra(CountdownReminders.EXTRA_NOTE, -1L)
        if (intent.action != CountdownReminders.ACTION_FIRE || id <= 0) return
        val index = intent.getIntExtra(CountdownReminders.EXTRA_INDEX, 0)
        val result = goAsync()
        val app = context.applicationContext
        CoroutineScope(SupervisorJob() + Dispatchers.IO).launch {
            try { CountdownReminders.fire(app, id, index) } catch (_: Throwable) { } finally { result.finish() }
        }
    }
}

/** 2.3.0: reboot, clock / time-zone change, app update, exact-alarm permission change → set the reminders again. */
class CountdownRescheduleReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val result = goAsync()
        val app = context.applicationContext
        CoroutineScope(SupervisorJob() + Dispatchers.IO).launch {
            try { CountdownReminders.rescheduleAll(app); NoteReminders.rescheduleAll(app) } finally { result.finish() }
        }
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

    /** 2.3.1: date 0 keeps the 2.3.0 key ("12"), extra dates add their index ("12_3"). */
    fun eventKey(noteId: Long, index: Int): String = if (index == 0) "$noteId" else "${noteId}_$index"

    fun sync(context: Context, note: Note, entry: Countdown.Entry, template: LetterTemplate) {
        val spec = entry.spec
        val prefs = prefs(context)
        val ek = eventKey(note.id, entry.index)
        val key = "event_$ek"
        val sigKey = "sig_$ek"
        val existing = prefs.getLong(key, -1L)
        val target = spec.target
        if (!spec.calendar || target == null) {
            if (existing > 0) delete(context, existing)
            prefs.edit().remove(key).remove(sigKey).apply()
            return
        }
        if (!hasPermission(context)) return
        val letterTitle = note.title.trim().ifEmpty { tr(R.string.template_name_28) }
        val title = entry.name.ifEmpty { letterTitle }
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

    /** Removes the events of dates that are gone (letter deleted or emptied, template changed, extra date removed). */
    fun removeOrphans(context: Context, liveKeys: Set<String>) {
        val prefs = prefs(context)
        val edit = prefs.edit()
        for ((k, v) in prefs.all) {
            if (!k.startsWith("event_")) continue
            val ek = k.removePrefix("event_")
            if (ek in liveKeys) continue
            (v as? Long)?.let { delete(context, it) }
            edit.remove(k).remove("sig_$ek")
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
