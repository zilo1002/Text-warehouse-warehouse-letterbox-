package com.zilo1002.cangxia.data

import android.annotation.SuppressLint
import android.app.AlarmManager
import android.app.NotificationChannel
import android.app.NotificationManager
import android.media.AudioAttributes
import android.media.RingtoneManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import com.zilo1002.cangxia.MainActivity
import com.zilo1002.cangxia.R
import com.zilo1002.cangxia.util.tr
import kotlinx.coroutines.launch

/** Local, one-shot reminders attached to a reading-page note. */
object NoteReminders {
    const val ACTION = "com.zilo1002.cangxia.NOTE_REMINDER"
    private const val PREFS = "note_reminders"
    private const val CHANNEL_NOTIFICATION = "note_reminders_notification_v1"
    private const val CHANNEL_ALARM = "note_reminders_alarm_v1"

    enum class ScheduleResult { SCHEDULED, INVALID_TIME, NOTIFICATIONS_DISABLED, EXACT_ALARM_PERMISSION_REQUIRED, ALARM_SERVICE_UNAVAILABLE }

    fun canNotify(context: Context): Boolean =
        NotificationManagerCompat.from(context).areNotificationsEnabled() &&
            (Build.VERSION.SDK_INT < 33 || androidx.core.content.ContextCompat.checkSelfPermission(context, android.Manifest.permission.POST_NOTIFICATIONS) == android.content.pm.PackageManager.PERMISSION_GRANTED)

    fun canScheduleExact(context: Context): Boolean = Build.VERSION.SDK_INT < Build.VERSION_CODES.S ||
        context.getSystemService(AlarmManager::class.java)?.canScheduleExactAlarms() == true

    fun schedule(context: Context, noteId: Long, title: String, atMillis: Long, mode: String): ScheduleResult {
        if (noteId <= 0 || atMillis <= System.currentTimeMillis() || mode !in setOf("notification", "alarm")) return ScheduleResult.INVALID_TIME
        if (!canNotify(context)) return ScheduleResult.NOTIFICATIONS_DISABLED
        if (mode == "alarm" && !canScheduleExact(context)) return ScheduleResult.EXACT_ALARM_PERMISSION_REQUIRED
        if (!setAlarm(context, noteId, atMillis, mode)) return ScheduleResult.ALARM_SERVICE_UNAVAILABLE
        val stored = "$atMillis|$mode|${title.replace('|', ' ')}"
        if (!context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit().putString("n_$noteId", stored).commit()) {
            pending(context, noteId, false)?.let { context.getSystemService(AlarmManager::class.java)?.cancel(it); it.cancel() }
            return ScheduleResult.ALARM_SERVICE_UNAVAILABLE
        }
        return ScheduleResult.SCHEDULED
    }
    fun rescheduleAll(context: Context) {
        val prefs=context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        prefs.all.forEach { (key,value) ->
            val id=key.removePrefix("n_").toLongOrNull() ?: return@forEach
            val parts=(value as? String)?.split('|', limit=3) ?: return@forEach
            val at=parts.getOrNull(0)?.toLongOrNull() ?: return@forEach
            val mode=parts.getOrNull(1) ?: "notification"
            if(at > System.currentTimeMillis()) setAlarm(context,id,at,mode) else prefs.edit().remove(key).apply()
        }
    }
    private fun pending(context: Context, id: Long, create: Boolean): PendingIntent? {
        val intent=Intent(context, NoteReminderReceiver::class.java).setAction(ACTION).setData(android.net.Uri.parse("cangxia://note-reminder/$id")).putExtra("noteId",id)
        return PendingIntent.getBroadcast(context,id.toInt(),intent,PendingIntent.FLAG_IMMUTABLE or if(create) PendingIntent.FLAG_UPDATE_CURRENT else PendingIntent.FLAG_NO_CREATE)
    }
    private fun setAlarm(context: Context, id: Long, at: Long, mode: String): Boolean {
        val am = context.getSystemService(AlarmManager::class.java) ?: return false
        val pi = pending(context, id, true) ?: return false
        return try {
            if (mode == "alarm") {
                val show = PendingIntent.getActivity(context, id.toInt(), Intent(context, MainActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP), PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT)
                am.setAlarmClock(AlarmManager.AlarmClockInfo(at, show), pi)
            } else if (canScheduleExact(context)) {
                am.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, at, pi)
            } else {
                am.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, at, pi)
            }
            true
        } catch (_: SecurityException) {
            if (mode == "alarm") false else runCatching { am.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, at, pi); true }.getOrDefault(false)
        } catch (_: RuntimeException) { false }
    }
    @SuppressLint("MissingPermission")
    suspend fun fire(context: Context,id:Long) {
        val prefs=context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        val raw=prefs.getString("n_$id",null) ?: return
        prefs.edit().remove("n_$id").apply()
        val parts=raw.split('|',limit=3)
        val note=runCatching { AppDatabase.get(context).noteDao().getById(id) }.getOrNull()
        if(note==null || note.deletedAt!=0L) return
        if (!canNotify(context)) return
        val isAlarm = parts.getOrNull(1) == "alarm"
        val channel = if (isAlarm) CHANNEL_ALARM else CHANNEL_NOTIFICATION
        ensureChannel(context, isAlarm)
        val open = PendingIntent.getActivity(context, id.toInt(), CountdownReminders.openIntent(context,id), PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT)
        val title = note.title.ifBlank { tr(R.string.note_reminder_title) }
        val kind = if (isAlarm) tr(R.string.note_reminder_alarm) else tr(R.string.note_reminder_notification)
        val notification = NotificationCompat.Builder(context, channel)
            .setSmallIcon(R.drawable.ic_stat_countdown).setContentTitle(title).setContentText(kind)
            .setCategory(if (isAlarm) NotificationCompat.CATEGORY_ALARM else NotificationCompat.CATEGORY_REMINDER)
            .setPriority(NotificationCompat.PRIORITY_HIGH).setAutoCancel(true).setContentIntent(open).build()
        runCatching { NotificationManagerCompat.from(context).notify(id.toInt(),notification) }
    }

    private fun ensureChannel(context: Context, alarm: Boolean) {
        val manager = context.getSystemService(NotificationManager::class.java) ?: return
        val id = if (alarm) CHANNEL_ALARM else CHANNEL_NOTIFICATION
        if (manager.getNotificationChannel(id) != null) return
        val channel = NotificationChannel(id, tr(if (alarm) R.string.note_reminder_alarm else R.string.note_reminder_channel), NotificationManager.IMPORTANCE_HIGH)
        if (alarm) channel.setSound(RingtoneManager.getDefaultUri(RingtoneManager.TYPE_ALARM), AudioAttributes.Builder().setUsage(AudioAttributes.USAGE_ALARM).setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION).build())
        manager.createNotificationChannel(channel)
    }
}
class NoteReminderReceiver: BroadcastReceiver() {
    override fun onReceive(context:Context,intent:Intent) {
        if(intent.action!=NoteReminders.ACTION) return
        val pending=goAsync(); val app=context.applicationContext
        kotlinx.coroutines.CoroutineScope(kotlinx.coroutines.SupervisorJob()+kotlinx.coroutines.Dispatchers.IO).launch {
            try { NoteReminders.fire(app,intent.getLongExtra("noteId",-1L)) } finally { pending.finish() }
        }
    }
}
