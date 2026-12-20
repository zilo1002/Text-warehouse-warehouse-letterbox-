package com.zilo1002.cangxia.ui.home

import com.zilo1002.cangxia.util.trPlural

import com.zilo1002.cangxia.util.tr

import com.zilo1002.cangxia.R

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import com.zilo1002.cangxia.ui.theme.CangxiaPaletteOption
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.OutlinedTextField
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.unit.dp
import com.zilo1002.cangxia.data.BackupManager
import com.zilo1002.cangxia.data.Note
import com.zilo1002.cangxia.ui.theme.CangxiaBorder
import com.zilo1002.cangxia.ui.theme.CangxiaInk
import com.zilo1002.cangxia.ui.theme.CangxiaMuted
import com.zilo1002.cangxia.ui.theme.CangxiaPalettes
import com.zilo1002.cangxia.ui.theme.themeBackdrop
import com.zilo1002.cangxia.util.formatDateTime
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.TextButton
import com.zilo1002.cangxia.data.AutoBackup

@Composable
internal fun DeleteSelectionDialog(count: Int, onConfirm: () -> Unit, onDismiss: () -> Unit) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(tr(R.string.delete_selection_title)) },
        text = { Text(trPlural(R.plurals.delete_selection_body, count)) },
        confirmButton = {
            androidx.compose.material3.TextButton(onClick = onConfirm) { Text(tr(R.string.delete), color = MaterialTheme.colorScheme.error) }
        },
        dismissButton = { androidx.compose.material3.TextButton(onClick = onDismiss) { Text(tr(R.string.cancel)) } },
    )
}

@Composable
internal fun TagBrowserDialog(
    notes: List<Note>,
    onOpenTag: (String) -> Unit,
    onRenameTag: (String) -> Unit,
    onDeleteTag: (String) -> Unit,
    onDismiss: () -> Unit,
) {
    val tags = notes.flatMap(::tagsOf).distinct().sorted()
    // 2.0.8: the number beside a tag is how many letters carry it.
    val tagCounts = remember(notes) { com.zilo1002.cangxia.data.TagText.counts(notes.map(::tagsOf)) }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(tr(R.string.tags_manage)) },
        text = {
            if (tags.isEmpty()) Text(tr(R.string.tags_none))
            else Column {
                Text(tr(R.string.tags_manage_hint), color = CangxiaMuted)
                Spacer(Modifier.height(10.dp))
                LazyColumn(modifier = Modifier.heightIn(max = 360.dp)) {
                    items(tags, key = { it }) { tag ->
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            androidx.compose.material3.TextButton(
                                onClick = { onOpenTag(tag) },
                                modifier = Modifier.weight(1f),
                            ) { Text("#$tag · ${tagCounts[tag] ?: 0}") }
                            androidx.compose.material3.TextButton(onClick = { onRenameTag(tag) }) { Text(tr(R.string.rename)) }
                            androidx.compose.material3.TextButton(onClick = { onDeleteTag(tag) }) { Text(tr(R.string.remove)) }
                        }
                    }
                }
            }
        },
        confirmButton = { androidx.compose.material3.TextButton(onClick = onDismiss) { Text(tr(R.string.done)) } },
    )
}

@Composable
internal fun RenameTagDialog(input: String, onInputChange: (String) -> Unit, onSave: () -> Unit, onDismiss: () -> Unit) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(tr(R.string.rename_tag)) },
        text = { OutlinedTextField(value = input, onValueChange = onInputChange, singleLine = true, label = { Text(tr(R.string.new_tag_name)) }) },
        confirmButton = {
            androidx.compose.material3.TextButton(
                enabled = input.trim().removePrefix("#").isNotBlank() && ',' !in input,
                onClick = onSave,
            ) { Text(tr(R.string.save)) }
        },
        dismissButton = { androidx.compose.material3.TextButton(onClick = onDismiss) { Text(tr(R.string.cancel)) } },
    )
}

@Composable
internal fun DeleteTagDialog(tag: String, onConfirm: () -> Unit, onDismiss: () -> Unit) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(tr(R.string.remove_tag_title, tag)) },
        text = { Text(tr(R.string.remove_tag_body)) },
        confirmButton = { androidx.compose.material3.TextButton(onClick = onConfirm) { Text(tr(R.string.remove_tag)) } },
        dismissButton = { androidx.compose.material3.TextButton(onClick = onDismiss) { Text(tr(R.string.cancel)) } },
    )
}

@Composable
internal fun SettingsDialog(
    section: String,
    diaryLockEnabled: Boolean,
    onDiaryLockChange: (Boolean) -> Unit,
    onPaletteChange: (String) -> Unit,
    signature: String = "",
    onSignatureChange: (String) -> Unit = {},
    /** 2.2.9 自定义主题: opens the editor. */
    onCustomTheme: () -> Unit = {},
    /** 2.4.0 定时护眼: minutes of day for the scheduled window (default 21:00-07:00). */
    eyeAutoEnabled: Boolean = false,
    onEyeAutoEnabledChange: (Boolean) -> Unit = {},
    eyeAutoStartMinute: Int = 1260,
    eyeAutoEndMinute: Int = 420,
    onEyeAutoStartChange: (Int) -> Unit = {},
    onEyeAutoEndChange: (Int) -> Unit = {},
    onDismiss: () -> Unit,
) {
    val selectedPalette = CangxiaPalettes.current.key
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(when (section) { "appearance" -> tr(R.string.settings_appearance); "security" -> tr(R.string.settings_diary_lock); else -> tr(R.string.about_title) }) },
        text = {
            when (section) {
                "appearance" -> Column(Modifier.heightIn(max = 460.dp).verticalScroll(rememberScrollState())) {
                    Text(tr(R.string.appearance_hint))
                    Spacer(Modifier.height(8.dp))
                    // 2.2.9 自定义主题: the writer's own theme first (choose it, or open its editor).
                    Row(modifier = Modifier.fillMaxWidth().padding(vertical = 2.dp), verticalAlignment = Alignment.CenterVertically) {
                        val user = CangxiaPalettes.userPalette
                        RadioButton(selected = selectedPalette == com.zilo1002.cangxia.ui.theme.UserTheme.KEY, enabled = user != null,
                            onClick = { onPaletteChange(com.zilo1002.cangxia.ui.theme.UserTheme.KEY) })
                        if (user != null) PaletteSwatch(user)
                        Text(tr(R.string.palette_user), modifier = Modifier.padding(start = 10.dp).weight(1f))
                        androidx.compose.material3.TextButton(onClick = onCustomTheme) { Text(tr(if (user == null) R.string.user_theme_create else R.string.user_theme_edit)) }
                    }
                    CangxiaPalettes.options.filter { it.category == com.zilo1002.cangxia.ui.theme.PaletteCategory.NORMAL }.forEach { palette ->
                        Row(
                            modifier = Modifier.fillMaxWidth().clickable { onPaletteChange(palette.key) }.padding(vertical = 2.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            RadioButton(selected = selectedPalette == palette.key, onClick = { onPaletteChange(palette.key) })
                            PaletteSwatch(palette)
                            Text(tr(palette.nameRes), modifier = Modifier.padding(start = 10.dp))
                        }
                    }
                    // 2.4.9.4 全局主题: whole-app looks, grouped on their own.
                    Spacer(Modifier.height(12.dp))
                    Text(tr(R.string.palette_group_global), style = MaterialTheme.typography.titleSmall)
                    Spacer(Modifier.height(4.dp))
                    CangxiaPalettes.options.filter { it.category == com.zilo1002.cangxia.ui.theme.PaletteCategory.GLOBAL }.forEach { palette ->
                        Row(
                            modifier = Modifier.fillMaxWidth().clickable { onPaletteChange(palette.key) }.padding(vertical = 2.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            RadioButton(selected = selectedPalette == palette.key, onClick = { onPaletteChange(palette.key) })
                            PaletteSwatch(palette)
                            Text(tr(palette.nameRes), modifier = Modifier.padding(start = 10.dp))
                        }
                    }
                    // 2.4.0 护眼色主题: the amber anti-blue-light themes, grouped on their own.
                    Spacer(Modifier.height(12.dp))
                    Text(tr(R.string.palette_group_eye), style = MaterialTheme.typography.titleSmall)
                    Spacer(Modifier.height(4.dp))
                    CangxiaPalettes.options.filter { it.category == com.zilo1002.cangxia.ui.theme.PaletteCategory.EYE }.forEach { palette ->
                        Row(
                            modifier = Modifier.fillMaxWidth().clickable { onPaletteChange(palette.key) }.padding(vertical = 2.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            RadioButton(selected = selectedPalette == palette.key, onClick = { onPaletteChange(palette.key) })
                            PaletteSwatch(palette)
                            Text(tr(palette.nameRes), modifier = Modifier.padding(start = 10.dp))
                        }
                    }
                    // 2.4.0 定时护眼: eye protection follows this window instead of the manual switch.
                    Spacer(Modifier.height(16.dp))
                    Text(tr(R.string.eye_schedule_title), style = MaterialTheme.typography.titleSmall)
                    Spacer(Modifier.height(4.dp))
                    Text(tr(R.string.eye_schedule_hint), color = CangxiaMuted, style = MaterialTheme.typography.bodySmall)
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(tr(R.string.eye_schedule_title), modifier = Modifier.weight(1f))
                        Switch(checked = eyeAutoEnabled, onCheckedChange = onEyeAutoEnabledChange)
                    }
                    if (eyeAutoEnabled) {
                        val eyeContext = androidx.compose.ui.platform.LocalContext.current
                        fun fmtMinute(minute: Int): String = "%02d:%02d".format(minute.coerceIn(0, 1439) / 60, minute.coerceIn(0, 1439) % 60)
                        Text(
                            tr(R.string.eye_schedule_start, fmtMinute(eyeAutoStartMinute)),
                            modifier = Modifier.fillMaxWidth().clickable {
                                android.app.TimePickerDialog(eyeContext, { _, h, m -> onEyeAutoStartChange(h * 60 + m) },
                                    eyeAutoStartMinute.coerceIn(0, 1439) / 60, eyeAutoStartMinute.coerceIn(0, 1439) % 60, true).show()
                            }.padding(vertical = 10.dp),
                        )
                        Text(
                            tr(R.string.eye_schedule_end, fmtMinute(eyeAutoEndMinute)),
                            modifier = Modifier.fillMaxWidth().clickable {
                                android.app.TimePickerDialog(eyeContext, { _, h, m -> onEyeAutoEndChange(h * 60 + m) },
                                    eyeAutoEndMinute.coerceIn(0, 1439) / 60, eyeAutoEndMinute.coerceIn(0, 1439) % 60, true).show()
                            }.padding(vertical = 10.dp),
                        )
                    }
                    // 2.3.0 时间显示: how note dates and times are written everywhere (cards, reader, table, calendar, feed).
                    Spacer(Modifier.height(16.dp))
                    Text(tr(R.string.time_format_title), style = MaterialTheme.typography.titleSmall)
                    val timeContext = androidx.compose.ui.platform.LocalContext.current
                    val sampleMillis = androidx.compose.runtime.remember {
                        java.time.LocalDateTime.of(2000, 10, 10, 11, 20).atZone(java.time.ZoneId.systemDefault()).toInstant().toEpochMilli()
                    }
                    val timeLocale = java.util.Locale.getDefault()
                    val tf = com.zilo1002.cangxia.util.NoteTimeFormat
                    com.zilo1002.cangxia.util.NoteDateStyle.entries.forEach { st ->
                        Row(
                            modifier = Modifier.fillMaxWidth().clickable { tf.set(timeContext, newStyle = st) }.padding(vertical = 2.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            RadioButton(selected = tf.style == st, onClick = { tf.set(timeContext, newStyle = st) })
                            val example = tf.dateTime(sampleMillis, timeLocale, st, tf.hour12)
                            Text(if (st == com.zilo1002.cangxia.util.NoteDateStyle.AUTO) tr(R.string.time_format_auto, example) else example,
                                modifier = Modifier.padding(start = 6.dp))
                        }
                    }
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(tr(R.string.time_format_12h), modifier = Modifier.weight(1f))
                        Switch(checked = tf.hour12, onCheckedChange = { tf.set(timeContext, newHour12 = it) })
                    }
                    // 1.6.3 「署名」: the name the 动态 view shows. Stored only on this device.
                    Spacer(Modifier.height(16.dp))
                    Text(tr(R.string.signature_title), style = MaterialTheme.typography.titleSmall)
                    Spacer(Modifier.height(4.dp))
                    Text(tr(R.string.signature_hint), color = CangxiaMuted, style = MaterialTheme.typography.bodySmall)
                    Spacer(Modifier.height(6.dp))
                    androidx.compose.material3.OutlinedTextField(
                        value = signature,
                        onValueChange = onSignatureChange,
                        singleLine = true,
                        label = { Text(tr(R.string.signature_title)) },
                        placeholder = { Text(tr(R.string.feed_default_author)) },
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
                "security" -> Column {
                    Text(tr(R.string.lock_hint))
                    Spacer(Modifier.height(8.dp))
                    Text(tr(R.string.lock_hint_more), color = CangxiaMuted)
                    Spacer(Modifier.height(12.dp))
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(tr(R.string.lock_enable), modifier = Modifier.weight(1f))
                        Switch(checked = diaryLockEnabled, onCheckedChange = onDiaryLockChange)
                    }
                }
                else -> Text(tr(R.string.about_local_note))
            }
        },
        confirmButton = { androidx.compose.material3.TextButton(onClick = onDismiss) { Text(tr(R.string.done)) } },
    )
}

/** One place for everything backup: export, restore and the weekly automatic backup. */
@Composable
internal fun BackupDialog(
    status: AutoBackup.Status?,
    busy: Boolean,
    onExport: () -> Unit,
    onRestore: () -> Unit,
    onAutoBackupChange: (Boolean) -> Unit,
    onChangeFolder: () -> Unit,
    onBackupNow: () -> Unit,
    onDismiss: () -> Unit,
) {
    val autoEnabled = status?.autoEnabled == true
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(tr(R.string.backup_title)) },
        text = {
            Column {
                Text(
                    tr(R.string.backup_last, status?.lastBackupAt?.takeIf { it > 0 }?.let { formatDateTime(it) } ?: tr(R.string.backup_never)),
                    color = CangxiaInk,
                )
                Spacer(Modifier.height(4.dp))
                Text(tr(R.string.backup_contents_hint), color = CangxiaMuted, style = MaterialTheme.typography.bodySmall)
                Spacer(Modifier.height(12.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedButton(onClick = onExport, enabled = !busy, modifier = Modifier.weight(1f)) { Text(tr(R.string.backup_export)) }
                    OutlinedButton(onClick = onRestore, enabled = !busy, modifier = Modifier.weight(1f)) { Text(tr(R.string.backup_restore)) }
                }
                Spacer(Modifier.height(16.dp))
                Box(Modifier.fillMaxWidth().height(1.dp).background(CangxiaBorder))
                Spacer(Modifier.height(12.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(tr(R.string.backup_auto), modifier = Modifier.weight(1f), color = CangxiaInk)
                    Switch(checked = autoEnabled, enabled = !busy && status != null, onCheckedChange = onAutoBackupChange)
                }
                Text(
                    tr(R.string.backup_auto_hint),
                    color = CangxiaMuted,
                    style = MaterialTheme.typography.bodySmall,
                )
                if (autoEnabled) {
                    Spacer(Modifier.height(8.dp))
                    Text(tr(R.string.backup_folder, status.folderLabel), style = MaterialTheme.typography.bodySmall, color = CangxiaInk)
                    Text(
                        tr(R.string.backup_last_auto, status.lastAutoBackupAt.takeIf { it > 0 }?.let { formatDateTime(it) } ?: tr(R.string.backup_never_short)),
                        style = MaterialTheme.typography.bodySmall,
                        color = CangxiaInk,
                    )
                    if (status.lastAutoError.isNotBlank()) {
                        Text(tr(R.string.backup_last_auto_failed, status.lastAutoError), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.error)
                    }
                    Row {
                        androidx.compose.material3.TextButton(onClick = onBackupNow, enabled = !busy) { Text(if (busy) tr(R.string.backup_running) else tr(R.string.backup_now)) }
                        androidx.compose.material3.TextButton(onClick = onChangeFolder, enabled = !busy) { Text(tr(R.string.change_folder)) }
                    }
                }
            }
        },
        confirmButton = { androidx.compose.material3.TextButton(onClick = onDismiss) { Text(tr(R.string.done)) } },
    )
}

@Composable
internal fun RestoreSummaryDialog(
    summary: BackupManager.Summary,
    onSkipDuplicates: () -> Unit,
    onReplaceConflicts: () -> Unit,
    onDismiss: () -> Unit,
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(tr(R.string.restore_title)) },
        text = { Text(tr(R.string.restore_summary, summary.formatVersion, summary.noteCount, summary.mediaCount, summary.conflictCount)) },
        confirmButton = {
            Row {
                androidx.compose.material3.TextButton(onClick = onSkipDuplicates) { Text(tr(R.string.restore_skip)) }
                if (summary.conflictCount > 0) androidx.compose.material3.TextButton(onClick = onReplaceConflicts) { Text(tr(R.string.restore_replace)) }
            }
        },
        dismissButton = { androidx.compose.material3.TextButton(onClick = onDismiss) { Text(tr(R.string.cancel)) } },
    )
}

/** Small preview of a palette: its background, a sheet of its paper with an ink line, and its accent. */
@Composable
internal fun PaletteSwatch(palette: CangxiaPaletteOption) {
    Box(
        Modifier.size(width = 52.dp, height = 32.dp).clip(RoundedCornerShape(7.dp))
            .themeBackdrop(palette).border(1.dp, palette.border, RoundedCornerShape(7.dp)),
    ) {
        Box(
            Modifier.padding(start = 6.dp, top = 6.dp).size(width = 30.dp, height = 20.dp)
                .clip(RoundedCornerShape(3.dp)).background(palette.paper),
        ) {
            Box(Modifier.padding(start = 4.dp, top = 5.dp).size(width = 18.dp, height = 2.dp).background(palette.ink))
            Box(Modifier.padding(start = 4.dp, top = 11.dp).size(width = 12.dp, height = 2.dp).background(palette.muted))
        }
        Box(Modifier.align(Alignment.BottomEnd).padding(end = 5.dp, bottom = 5.dp).size(11.dp).clip(CircleShape).background(palette.accent))
    }
}
