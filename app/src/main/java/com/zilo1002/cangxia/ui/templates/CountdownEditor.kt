package com.zilo1002.cangxia.ui.templates

import android.Manifest
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.provider.Settings
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.zilo1002.cangxia.R
import com.zilo1002.cangxia.data.CountdownCalendar
import com.zilo1002.cangxia.data.CountdownReminders
import com.zilo1002.cangxia.data.templates.Countdown
import com.zilo1002.cangxia.data.templates.LetterTemplate
import com.zilo1002.cangxia.ui.theme.CangxiaAccentDark
import com.zilo1002.cangxia.ui.theme.CangxiaBorder
import com.zilo1002.cangxia.util.tr
import java.time.LocalDateTime

/**
 * 2.3.0 倒数纪念日: the editor's settings above the page — the moment (date and time pickers, to the minute), repeat,
 * reminder and 同步日历. Each choice rewrites its field line in the body (the body stays the single source, as for every
 * template). Asks for the notification permission when a time is set and for the calendar permission when 同步日历 is
 * turned on; a refusal leaves a short explanation and a way to the system setting.
 */
@Composable
fun CountdownEditorBar(
    template: LetterTemplate,
    body: String,
    lang: String,
    textColor: Color,
    hintColor: Color,
    onBody: (String) -> Unit,
) {
    val context = LocalContext.current
    val spec = remember(body) { Countdown.spec(template, body) }
    // Re-read the system state after a permission answer or a trip to the settings.
    var stateTick by remember { mutableIntStateOf(0) }
    val lifecycleOwner = androidx.lifecycle.compose.LocalLifecycleOwner.current
    androidx.compose.runtime.DisposableEffect(lifecycleOwner) {
        val observer = androidx.lifecycle.LifecycleEventObserver { _, event -> if (event == androidx.lifecycle.Lifecycle.Event.ON_RESUME) stateTick++ }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }
    val notifyLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        stateTick++
        if (!granted) Toast.makeText(context, tr(R.string.countdown_notify_denied), Toast.LENGTH_LONG).show()
    }
    val calendarLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestMultiplePermissions()) { result ->
        stateTick++
        if (result.values.all { it }) onBody(Countdown.withField(template, body, "calendar", tr(R.string.countdown_yes), lang))
        else Toast.makeText(context, tr(R.string.countdown_calendar_denied), Toast.LENGTH_LONG).show()
    }
    fun set(key: String, value: String) = onBody(Countdown.withField(template, body, key, value, lang))
    fun askNotify() {
        if (Build.VERSION.SDK_INT >= 33 && !CountdownReminders.canNotify(context)) notifyLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
    }
    // 2.3.1: a countdown with a moment asks for notifications as soon as its editor opens (not only on the next change),
    // and leaving the editor sets the alarms again on the app's own scope, after the save has landed.
    androidx.compose.runtime.LaunchedEffect(Unit) { if (Countdown.entries(template, "", body).any { it.spec.target != null }) askNotify() }
    androidx.compose.runtime.DisposableEffect(Unit) {
        onDispose { CountdownReminders.requestReschedule(context, delayMs = 1_500L) }
    }
    // 2.3.1 多个纪念日: the extra dates, each written as one 「纪念日：名称｜时间｜重复｜提醒｜日历」 line.
    val extras = remember(body) { Countdown.entries(template, "", body).drop(1) }
    fun writeExtras(list: List<Pair<String, Countdown.Spec>>) = onBody(Countdown.withMore(template, body, list.map { (n, sp) ->
        Countdown.formatMore(n, sp.target, countdownRepeatLabel(sp.repeat), countdownRemindLabel(sp.remindMinutes), tr(if (sp.calendar) R.string.countdown_yes else R.string.countdown_no))
    }, lang))
    fun updateExtra(i: Int, change: (Pair<String, Countdown.Spec>) -> Pair<String, Countdown.Spec>) =
        writeExtras(extras.mapIndexed { k, e -> if (k == i) change(e.name to e.spec) else e.name to e.spec })
    var renaming by remember { androidx.compose.runtime.mutableStateOf<Int?>(null) }
    fun pickExtraMoment(i: Int?) {
        val start = i?.let { extras.getOrNull(it)?.spec?.target } ?: LocalDateTime.now().plusDays(1).withHour(9).withMinute(0)
        android.app.DatePickerDialog(context, { _, y, m, d ->
            android.app.TimePickerDialog(context, { _, h, min ->
                val t = LocalDateTime.of(y, m + 1, d, h, min)
                if (i == null) writeExtras(extras.map { it.name to it.spec } + ("" to Countdown.Spec(target = t)))
                else updateExtra(i) { (n, sp) -> n to sp.copy(target = t) }
                askNotify()
            }, start.hour, start.minute, android.text.format.DateFormat.is24HourFormat(context)).show()
        }, start.year, start.monthValue - 1, start.dayOfMonth).show()
    }
    val calendarExtraLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestMultiplePermissions()) { result ->
        stateTick++
        if (!result.values.all { it }) Toast.makeText(context, tr(R.string.countdown_calendar_denied), Toast.LENGTH_LONG).show()
    }
    fun pickMoment() {
        val start = spec.target ?: LocalDateTime.now().plusDays(1).withHour(9).withMinute(0)
        android.app.DatePickerDialog(context, { _, y, m, d ->
            android.app.TimePickerDialog(context, { _, h, min ->
                set("target", Countdown.formatTarget(LocalDateTime.of(y, m + 1, d, h, min)))
                askNotify()
            }, start.hour, start.minute, android.text.format.DateFormat.is24HourFormat(context)).show()
        }, start.year, start.monthValue - 1, start.dayOfMonth).show()
    }

    val shape = RoundedCornerShape(14.dp)
    @Composable
    fun Chip(label: String, on: Boolean, onClick: () -> Unit) {
        Text(
            label, fontSize = 13.sp, color = if (on) Color.White else textColor,
            modifier = Modifier
                .padding(end = 8.dp)
                .clip(shape)
                .background(if (on) CangxiaAccentDark else Color.Transparent)
                .border(1.dp, if (on) CangxiaAccentDark else CangxiaBorder, shape)
                .clickable(onClick = onClick)
                .padding(horizontal = 12.dp, vertical = 6.dp),
        )
    }

    Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(tr(R.string.countdown_moment), fontSize = 13.sp, color = hintColor, modifier = Modifier.padding(end = 10.dp))
            Chip(spec.target?.let { Countdown.formatTarget(it) } ?: tr(R.string.countdown_pick), spec.target != null) { pickMoment() }
        }
        Text(countdownText(Countdown.left(spec, TplClock.nowLocal())), fontSize = 13.sp, color = textColor)
        Row(Modifier.horizontalScroll(rememberScrollState()), verticalAlignment = Alignment.CenterVertically) {
            Text(tr(R.string.countdown_repeat), fontSize = 13.sp, color = hintColor, modifier = Modifier.padding(end = 10.dp))
            for (r in Countdown.Repeat.entries) Chip(countdownRepeatLabel(r), spec.repeat == r) { set("repeat", countdownRepeatLabel(r)) }
        }
        Row(Modifier.horizontalScroll(rememberScrollState()), verticalAlignment = Alignment.CenterVertically) {
            Text(tr(R.string.countdown_remind), fontSize = 13.sp, color = hintColor, modifier = Modifier.padding(end = 10.dp))
            for (minutes in Countdown.REMIND_CHOICES) Chip(countdownRemindLabel(minutes), spec.remindMinutes == minutes) {
                set("remind", countdownRemindLabel(minutes)); askNotify()
            }
        }
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text(tr(R.string.countdown_calendar), fontSize = 13.sp, color = textColor)
                Text(tr(R.string.countdown_calendar_hint), fontSize = 11.sp, color = hintColor)
            }
            Switch(checked = spec.calendar, onCheckedChange = { on ->
                if (!on) set("calendar", tr(R.string.countdown_no))
                else if (CountdownCalendar.hasPermission(context)) set("calendar", tr(R.string.countdown_yes))
                else calendarLauncher.launch(arrayOf(Manifest.permission.READ_CALENDAR, Manifest.permission.WRITE_CALENDAR))
            })
        }
        // 2.3.1: the other dates of this letter, each with its own name, moment, repeat, reminder and calendar.
        extras.forEachIndexed { i, e ->
            androidx.compose.material3.HorizontalDivider(color = CangxiaBorder)
            Row(verticalAlignment = Alignment.CenterVertically) {
                Chip(e.name.ifEmpty { tr(R.string.countdown_date_name) }, e.name.isNotEmpty()) { renaming = i }
                Chip(e.spec.target?.let { Countdown.formatTarget(it) } ?: tr(R.string.countdown_pick), e.spec.target != null) { pickExtraMoment(i) }
                Text("\u2715", fontSize = 15.sp, color = hintColor, modifier = Modifier.clickable {
                    writeExtras(extras.filterIndexed { k, _ -> k != i }.map { it.name to it.spec })
                }.padding(horizontal = 8.dp, vertical = 6.dp))
            }
            Row(Modifier.horizontalScroll(rememberScrollState()), verticalAlignment = Alignment.CenterVertically) {
                Chip(countdownRepeatLabel(e.spec.repeat), e.spec.repeat != Countdown.Repeat.NONE) {
                    val all = Countdown.Repeat.entries
                    updateExtra(i) { (n, sp) -> n to sp.copy(repeat = all[(all.indexOf(sp.repeat) + 1) % all.size]) }
                }
                Chip(countdownRemindLabel(e.spec.remindMinutes), true) {
                    val choices = Countdown.REMIND_CHOICES
                    updateExtra(i) { (n, sp) -> n to sp.copy(remindMinutes = choices[(choices.indexOf(sp.remindMinutes) + 1).mod(choices.size)]) }
                    askNotify()
                }
                Chip(tr(R.string.countdown_calendar_short), e.spec.calendar) {
                    val on = !e.spec.calendar
                    updateExtra(i) { (n, sp) -> n to sp.copy(calendar = on) }
                    if (on && !CountdownCalendar.hasPermission(context)) calendarExtraLauncher.launch(arrayOf(Manifest.permission.READ_CALENDAR, Manifest.permission.WRITE_CALENDAR))
                }
            }
            Text(countdownText(Countdown.left(e.spec, TplClock.nowLocal())), fontSize = 12.sp, color = textColor)
        }
        if (extras.size < Countdown.MAX_ENTRIES - 1) {
            TextButton(onClick = { pickExtraMoment(null) }) { Text(tr(R.string.countdown_add_date), fontSize = 13.sp) }
        }
        renaming?.let { i ->
            var text by remember(i) { androidx.compose.runtime.mutableStateOf(extras.getOrNull(i)?.name.orEmpty()) }
            androidx.compose.material3.AlertDialog(
                onDismissRequest = { renaming = null },
                title = { Text(tr(R.string.countdown_date_name)) },
                text = { androidx.compose.material3.OutlinedTextField(value = text, onValueChange = { text = it.take(40) }, singleLine = true, placeholder = { Text(tr(R.string.countdown_date_name_hint)) }) },
                confirmButton = { TextButton(onClick = { renaming = null; updateExtra(i) { (_, sp) -> text.trim() to sp } }) { Text(tr(R.string.ok)) } },
                dismissButton = { TextButton(onClick = { renaming = null }) { Text(tr(R.string.cancel)) } },
            )
        }
        // Why a reminder might not ring, and the way to fix it (read again after a permission answer or the settings).
        val canNotify = remember(stateTick) { CountdownReminders.canNotify(context) }
        val canExact = remember(stateTick) { CountdownReminders.canExact(context) }
        if (spec.target != null && !canNotify) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(tr(R.string.countdown_notify_off), fontSize = 11.sp, color = hintColor, modifier = Modifier.weight(1f))
                TextButton(onClick = {
                    context.startActivity(Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS).putExtra(Settings.EXTRA_APP_PACKAGE, context.packageName))
                }) { Text(tr(R.string.countdown_open_settings), fontSize = 12.sp) }
            }
        } else if (spec.target != null && !canExact && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(tr(R.string.countdown_exact_off), fontSize = 11.sp, color = hintColor, modifier = Modifier.weight(1f))
                TextButton(onClick = {
                    runCatching {
                        context.startActivity(Intent(Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM, Uri.parse("package:" + context.packageName)))
                    }
                }) { Text(tr(R.string.countdown_open_settings), fontSize = 12.sp) }
            }
        }
        // 2.3.1: some phones (MIUI / HyperOS, ColorOS, OriginOS, EMUI / HarmonyOS …) hold back a closed app's alarms
        // unless it may start by itself, run in the background and skip battery optimisation.
        val hasMoment = spec.target != null || extras.any { it.spec.target != null }
        if (hasMoment) {
            val ignoring = remember(stateTick) { CountdownReminders.ignoresBatteryOptimizations(context) }
            Text(tr(R.string.countdown_bg_hint), fontSize = 11.sp, color = hintColor)
            Row(Modifier.horizontalScroll(rememberScrollState()), verticalAlignment = Alignment.CenterVertically) {
                if (!ignoring) TextButton(onClick = { requestIgnoreBatteryOptimizations(context) }) { Text(tr(R.string.countdown_battery_button), fontSize = 12.sp) }
                TextButton(onClick = {
                    runCatching { context.startActivity(Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.parse("package:" + context.packageName))) }
                }) { Text(tr(R.string.countdown_app_settings), fontSize = 12.sp) }
            }
        }
    }
}

/** 2.3.1: asks the system to leave the app out of battery optimisation; falls back to the battery settings list. */
@android.annotation.SuppressLint("BatteryLife")
internal fun requestIgnoreBatteryOptimizations(context: android.content.Context) {
    val direct = Intent(Settings.ACTION_REQUEST_IGNORE_BATTERY_OPTIMIZATIONS, Uri.parse("package:" + context.packageName))
    if (runCatching { context.startActivity(direct) }.isSuccess) return
    runCatching { context.startActivity(Intent(Settings.ACTION_IGNORE_BATTERY_OPTIMIZATION_SETTINGS)) }
        .onFailure { runCatching { context.startActivity(Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.parse("package:" + context.packageName))) } }
}
