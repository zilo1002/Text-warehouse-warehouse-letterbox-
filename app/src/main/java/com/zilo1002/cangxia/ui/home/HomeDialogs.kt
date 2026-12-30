package com.zilo1002.cangxia.ui.home

import com.zilo1002.cangxia.ui.theme.OpaqueOverlayDialog

import com.zilo1002.cangxia.util.trPlural

import com.zilo1002.cangxia.util.tr

import com.zilo1002.cangxia.R

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.selection.selectable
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
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Switch
import com.zilo1002.cangxia.ui.theme.ThemeText
import androidx.compose.material3.OutlinedTextField
import androidx.compose.runtime.Composable
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.filled.MoreVert
import com.zilo1002.cangxia.data.BackupManager
import com.zilo1002.cangxia.data.Note
import com.zilo1002.cangxia.ui.theme.CangxiaBorder
import com.zilo1002.cangxia.ui.theme.CangxiaInk
import com.zilo1002.cangxia.ui.theme.CangxiaMuted
import com.zilo1002.cangxia.ui.theme.CangxiaPalettes
import com.zilo1002.cangxia.ui.theme.CangxiaAccentDark
import com.zilo1002.cangxia.ui.theme.GlobalThemeStore
import com.zilo1002.cangxia.ui.theme.SavedUserTheme
import com.zilo1002.cangxia.ui.theme.UserTheme
import androidx.compose.ui.platform.LocalContext
import com.zilo1002.cangxia.ui.theme.themeBackdrop
import com.zilo1002.cangxia.util.formatDateTime
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.TextButton
import com.zilo1002.cangxia.data.AutoBackup
import androidx.compose.material3.Checkbox
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

@Composable
internal fun DeleteSelectionDialog(count: Int, onConfirm: () -> Unit, onDismiss: () -> Unit) {
    OpaqueOverlayDialog(
        onDismissRequest = onDismiss,
        title = { ThemeText(tr(R.string.delete_selection_title), backgroundForOutline = MaterialTheme.colorScheme.surface) },
        text = { ThemeText(trPlural(R.plurals.delete_selection_body, count), backgroundForOutline = MaterialTheme.colorScheme.surface) },
        confirmButton = {
            androidx.compose.material3.TextButton(onClick = onConfirm) { ThemeText(tr(R.string.delete), color = MaterialTheme.colorScheme.error, backgroundForOutline = MaterialTheme.colorScheme.surface) }
        },
        dismissButton = { androidx.compose.material3.TextButton(onClick = onDismiss) { ThemeText(tr(R.string.cancel), backgroundForOutline = MaterialTheme.colorScheme.surface) } },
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
    // Frame-skip fix: parsing/counting tags over every note used to run synchronously
    // (twice: flatMap/distinct/sorted on every recomposition, plus TagText.counts) in
    // the dialog's entry frame. One pass on Dispatchers.Default instead; results are
    // identical (distinct-per-note counts, keys sorted). Null = still computing: the
    // reserved-height box below stays empty for that frame rather than flashing
    // tags_none; on a notes change the previous list stays until the new one lands.
    // Empty notes resolve immediately so tags_none still shows on the first frame.
    val tagData by produceState<Pair<List<String>, Map<String, Int>>?>(
        if (notes.isEmpty()) emptyList<String>() to emptyMap() else null,
        notes,
    ) {
        value = withContext(Dispatchers.Default) {
            val counts = HashMap<String, Int>()
            for (note in notes) {
                // 2.0.8: the number beside a tag is how many letters carry it.
                for (tag in tagsOf(note).distinct()) counts[tag] = (counts[tag] ?: 0) + 1
            }
            counts.keys.sorted() to counts
        }
    }
    OpaqueOverlayDialog(
        onDismissRequest = onDismiss,
        title = { ThemeText(tr(R.string.tags_manage), backgroundForOutline = MaterialTheme.colorScheme.surface) },
        text = {
            Column(Modifier.heightIn(min = 180.dp)) {
            val data = tagData
            if (data == null) {
                // Still counting (see above): keep the reserved height, show nothing yet.
            } else if (data.first.isEmpty()) ThemeText(tr(R.string.tags_none), backgroundForOutline = MaterialTheme.colorScheme.surface)
            else Column {
                ThemeText(tr(R.string.tags_manage_hint), color = CangxiaMuted, backgroundForOutline = MaterialTheme.colorScheme.surface)
                Spacer(Modifier.height(10.dp))
                LazyColumn(modifier = Modifier.heightIn(min = 180.dp, max = 360.dp)) {
                    items(data.first, key = { it }) { tag ->
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            androidx.compose.material3.TextButton(
                                onClick = { onOpenTag(tag) },
                                modifier = Modifier.weight(1f),
                            ) { ThemeText("#$tag · ${data.second[tag] ?: 0}", backgroundForOutline = MaterialTheme.colorScheme.surface) }
                            androidx.compose.material3.TextButton(onClick = { onRenameTag(tag) }) { ThemeText(tr(R.string.rename), backgroundForOutline = MaterialTheme.colorScheme.surface) }
                            androidx.compose.material3.TextButton(onClick = { onDeleteTag(tag) }) { ThemeText(tr(R.string.remove), backgroundForOutline = MaterialTheme.colorScheme.surface) }
                        }
                    }
                }
            }
            }
        },
        confirmButton = { androidx.compose.material3.TextButton(onClick = onDismiss) { ThemeText(tr(R.string.done), backgroundForOutline = MaterialTheme.colorScheme.surface) } },
    )
}

@Composable
internal fun RenameTagDialog(input: String, onInputChange: (String) -> Unit, onSave: () -> Unit, onDismiss: () -> Unit) {
    OpaqueOverlayDialog(
        onDismissRequest = onDismiss,
        title = { ThemeText(tr(R.string.rename_tag), backgroundForOutline = MaterialTheme.colorScheme.surface) },
        text = { OutlinedTextField(value = input, onValueChange = onInputChange, singleLine = true, label = { ThemeText(tr(R.string.new_tag_name), backgroundForOutline = MaterialTheme.colorScheme.surface) }) },
        confirmButton = {
            androidx.compose.material3.TextButton(
                enabled = input.trim().removePrefix("#").isNotBlank() && ',' !in input,
                onClick = onSave,
            ) { ThemeText(tr(R.string.save), backgroundForOutline = MaterialTheme.colorScheme.surface) }
        },
        dismissButton = { androidx.compose.material3.TextButton(onClick = onDismiss) { ThemeText(tr(R.string.cancel), backgroundForOutline = MaterialTheme.colorScheme.surface) } },
    )
}

@Composable
internal fun DeleteTagDialog(tag: String, onConfirm: () -> Unit, onDismiss: () -> Unit) {
    OpaqueOverlayDialog(
        onDismissRequest = onDismiss,
        title = { ThemeText(tr(R.string.remove_tag_title, tag), backgroundForOutline = MaterialTheme.colorScheme.surface) },
        text = { ThemeText(tr(R.string.remove_tag_body), backgroundForOutline = MaterialTheme.colorScheme.surface) },
        confirmButton = { androidx.compose.material3.TextButton(onClick = onConfirm) { ThemeText(tr(R.string.remove_tag), backgroundForOutline = MaterialTheme.colorScheme.surface) } },
        dismissButton = { androidx.compose.material3.TextButton(onClick = onDismiss) { ThemeText(tr(R.string.cancel), backgroundForOutline = MaterialTheme.colorScheme.surface) } },
    )
}

@Composable
internal fun SettingsDialog(
    section: String,
    onPaletteChange: (String) -> Unit,
    signature: String = "",
    onSignatureChange: (String) -> Unit = {},
    avatarFileName: String? = null,
    onChooseAvatar: () -> Unit = {},
    onRemoveAvatar: () -> Unit = {},
    /** 2.2.9 自定义主题: opens the editor. */
    onCustomTheme: () -> Unit = {},
    /** 2.5.5.6: opens the editor for one saved「另存」copy, and applies a saved copy. */
    onCustomThemeForSaved: (String) -> Unit = {},
    onApplySavedTheme: (String) -> Unit = {},
    /** 2.4.0 定时护眼: minutes of day for the scheduled window (default 21:00-07:00). */
    eyeAutoEnabled: Boolean = false,
    onEyeAutoEnabledChange: (Boolean) -> Unit = {},
    eyeAutoStartMinute: Int = 1260,
    eyeAutoEndMinute: Int = 420,
    onEyeAutoStartChange: (Int) -> Unit = {},
    onEyeAutoEndChange: (Int) -> Unit = {},
    /** 2.5.1.7 夜间模式: 主题下面, 与护眼共用整屏覆盖层. */
    nightMode: Boolean = false,
    onNightModeChange: (Boolean) -> Unit = {},
    /** 2.5.1.7 应用锁: opens the in-app pattern-lock settings dialog. */
    onAppLockClick: () -> Unit = {},
    appLockEnabled: Boolean = false,
    onRemoveAppLock: () -> Unit = {},
    /** 2.5.1.7 应用锁密保问题数: 0 时安全区提示未设密保忘图案的风险. */
    appLockQuestionsCount: Int = 0,
    onDismiss: () -> Unit,
) {
    val selectedPalette = CangxiaPalettes.current.key
    // Read here (composition), not in the LazyColumn DSL, so save/rename/delete recomposes the list.
    val savedThemes = UserTheme.savedThemes
    val context = LocalContext.current
    var renameSaved by remember { mutableStateOf<SavedUserTheme?>(null) }
    var renameText by remember { mutableStateOf("") }
    var deleteSaved by remember { mutableStateOf<SavedUserTheme?>(null) }
    renameSaved?.let { saved ->
        OpaqueOverlayDialog(
            onDismissRequest = { renameSaved = null },
            title = { ThemeText(tr(R.string.user_theme_rename), backgroundForOutline = MaterialTheme.colorScheme.surface) },
            text = {
                OutlinedTextField(value = renameText, onValueChange = { renameText = it }, label = { ThemeText(tr(R.string.user_theme_name), backgroundForOutline = MaterialTheme.colorScheme.surface) }, singleLine = true)
            },
            confirmButton = {
                TextButton(onClick = { UserTheme.renameSavedTheme(context, saved.id, renameText); renameSaved = null }) { ThemeText(tr(R.string.save), backgroundForOutline = MaterialTheme.colorScheme.surface) }
            },
            dismissButton = {
                TextButton(onClick = { renameSaved = null }) { ThemeText(tr(R.string.cancel), backgroundForOutline = MaterialTheme.colorScheme.surface) }
            },
        )
    }
    deleteSaved?.let { saved ->
        OpaqueOverlayDialog(
            onDismissRequest = { deleteSaved = null },
            title = { ThemeText(tr(R.string.delete), backgroundForOutline = MaterialTheme.colorScheme.surface) },
            text = { ThemeText(context.getString(R.string.user_theme_delete_confirm, saved.name), backgroundForOutline = MaterialTheme.colorScheme.surface) },
            confirmButton = {
                TextButton(onClick = { UserTheme.deleteSavedTheme(context, saved.id); deleteSaved = null }) { ThemeText(tr(R.string.delete), backgroundForOutline = MaterialTheme.colorScheme.surface) }
            },
            dismissButton = {
                TextButton(onClick = { deleteSaved = null }) { ThemeText(tr(R.string.cancel), backgroundForOutline = MaterialTheme.colorScheme.surface) }
            },
        )
    }
    OpaqueOverlayDialog(
        onDismissRequest = onDismiss,
        title = { ThemeText(when (section) { "appearance" -> tr(R.string.settings_appearance); "security" -> tr(R.string.settings_diary_lock); else -> tr(R.string.about_title) }, backgroundForOutline = MaterialTheme.colorScheme.surface) },
        text = {
            when (section) {
                // Frame-skip fix: was Column+verticalScroll composing every section at once
                // (~29 palette swatches, switches, signature, avatar) in the entry frame.
                // LazyColumn composes only the sections in the 460dp viewport; keyed items
                // keep each section's state/scroll identity. Same height cap and order.
                "appearance" -> LazyColumn(Modifier.heightIn(max = 460.dp)) {
                    item(key = "appearance-custom") {
                        Column {
                            ThemeText(tr(R.string.appearance_hint), backgroundForOutline = MaterialTheme.colorScheme.surface)
                            Spacer(Modifier.height(8.dp))
                            ThemeText(tr(R.string.palette_group_custom), style = MaterialTheme.typography.titleSmall, backgroundForOutline = MaterialTheme.colorScheme.surface)
                            Spacer(Modifier.height(4.dp))
                            // 2.2.9 自定义主题: the writer's own theme first (choose it, or open its editor).
                            Row(modifier = Modifier.fillMaxWidth().padding(vertical = 6.dp), verticalAlignment = Alignment.CenterVertically) {
                                val user = CangxiaPalettes.userPalette
                                RadioButton(selected = selectedPalette == com.zilo1002.cangxia.ui.theme.UserTheme.KEY, enabled = user != null,
                                    onClick = {
                                        if (selectedPalette != com.zilo1002.cangxia.ui.theme.UserTheme.KEY) {
                                            onPaletteChange(com.zilo1002.cangxia.ui.theme.UserTheme.KEY)
                                        }
                                    })
                                if (user != null) PaletteSwatch(user)
                                ThemeText(tr(R.string.palette_user), modifier = Modifier.padding(start = 10.dp).weight(1f), backgroundForOutline = MaterialTheme.colorScheme.surface)
                                androidx.compose.material3.TextButton(onClick = onCustomTheme) { ThemeText(tr(if (user == null) R.string.user_theme_create else R.string.user_theme_edit), backgroundForOutline = MaterialTheme.colorScheme.surface) }
                            }
                            // 2.5.5.6: saved「另存」copies — apply, edit, rename or delete each one independently.
                            // 2.5.5.7: 选择器里也能直接「另存」当前「我的主题」整套存成独立副本（自定义主题N），
                            // 不用进编辑器去找按钮；存下后副本立刻出现在下面的列表里，点圆圈即可选用。
                            // 2.5.5.8: 另存按钮单独一行、提示小字在它下面，不再和按钮挤在同一行。
                            Column(modifier = Modifier.fillMaxWidth().padding(vertical = 6.dp)) {
                                if (UserTheme.config != null) {
                                    androidx.compose.material3.TextButton(onClick = {
                                        val created = UserTheme.saveAs(context, UserTheme.config!!)
                                        android.widget.Toast.makeText(context, context.getString(R.string.user_theme_saved_as, created.name), android.widget.Toast.LENGTH_LONG).show()
                                    }) { ThemeText(tr(R.string.user_theme_save_as_current), backgroundForOutline = MaterialTheme.colorScheme.surface) }
                                    ThemeText(tr(R.string.user_theme_save_as_hint_short), fontSize = 12.sp, modifier = Modifier.padding(start = 12.dp), backgroundForOutline = MaterialTheme.colorScheme.surface)
                                } else {
                                    ThemeText(tr(R.string.user_theme_save_as_need_edit), modifier = Modifier.padding(start = 10.dp), backgroundForOutline = MaterialTheme.colorScheme.surface)
                                }
                            }
                        }
                    }
                    // 2.5.5.8: 另存副本一行 = 单选圈 + 小色样 + 名字（占满剩余宽度、过长省略）+ 编辑笔 + ⋮（改名 / 删除）。
                    // 旧版三个文字按钮把名字挤成 0 宽，所以名字看不见；整行点一下即选用。
                    items(savedThemes, key = { "saved-theme-${it.id}" }) { saved ->
                        var rowMenu by remember(saved.id) { mutableStateOf(false) }
                        Row(
                            modifier = Modifier.fillMaxWidth().clickable { onApplySavedTheme(saved.id) }.padding(vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            val isActive = selectedPalette == UserTheme.KEY && UserTheme.activeSavedId == saved.id
                            RadioButton(selected = isActive, onClick = { onApplySavedTheme(saved.id) })
                            PaletteSwatch(UserTheme.palette(saved.config), compact = true)
                            ThemeText(
                                saved.name.ifBlank { tr(R.string.user_theme_name) },
                                modifier = Modifier.padding(start = 8.dp).weight(1f),
                                maxLines = 1,
                                overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis,
                                backgroundForOutline = MaterialTheme.colorScheme.surface,
                            )
                            androidx.compose.material3.IconButton(onClick = { onCustomThemeForSaved(saved.id) }, modifier = Modifier.size(40.dp)) {
                                androidx.compose.material3.Icon(androidx.compose.material.icons.Icons.Outlined.Edit, contentDescription = tr(R.string.user_theme_edit), modifier = Modifier.size(20.dp))
                            }
                            Box {
                                androidx.compose.material3.IconButton(onClick = { rowMenu = true }, modifier = Modifier.size(40.dp)) {
                                    androidx.compose.material3.Icon(androidx.compose.material.icons.Icons.Default.MoreVert, contentDescription = tr(R.string.more_actions), modifier = Modifier.size(20.dp))
                                }
                                androidx.compose.material3.DropdownMenu(expanded = rowMenu, onDismissRequest = { rowMenu = false },
                                    containerColor = com.zilo1002.cangxia.ui.theme.themeMenuSurfaceColor(CangxiaPalettes.current),
                                    tonalElevation = 0.dp,
                                ) {
                                    androidx.compose.material3.DropdownMenuItem(
                                        text = { ThemeText(tr(R.string.user_theme_rename), backgroundForOutline = com.zilo1002.cangxia.ui.theme.themeMenuSurfaceColor(CangxiaPalettes.current)) },
                                        onClick = { rowMenu = false; renameSaved = saved; renameText = saved.name },
                                    )
                                    androidx.compose.material3.DropdownMenuItem(
                                        text = { ThemeText(tr(R.string.delete), backgroundForOutline = com.zilo1002.cangxia.ui.theme.themeMenuSurfaceColor(CangxiaPalettes.current)) },
                                        onClick = { rowMenu = false; deleteSaved = saved },
                                    )
                                }
                            }
                        }
                    }
                    item(key = "palette-solid") {
                        Column {
                            Spacer(Modifier.height(12.dp))
                            // 2.4.9.5 主题分类: 纯色 is warm..matcha, 系列主题 is kraft..hark_echo plus the two cat themes;
                            // the existing 全局主题 and 护眼主题 groups stay below so no theme is lost. Two per row in each group.
                            PaletteChoiceGroup(
                                titleRes = R.string.palette_group_solid,
                                palettes = CangxiaPalettes.options.filter { it.category == com.zilo1002.cangxia.ui.theme.PaletteCategory.SOLID },
                                selectedPalette = selectedPalette,
                                onPaletteChange = onPaletteChange,
                            )
                        }
                    }
                    item(key = "palette-series") {
                        Column {
                            Spacer(Modifier.height(12.dp))
                            PaletteChoiceGroup(
                                titleRes = R.string.palette_group_series,
                                palettes = CangxiaPalettes.options.filter { it.category == com.zilo1002.cangxia.ui.theme.PaletteCategory.SERIES },
                                selectedPalette = selectedPalette,
                                onPaletteChange = onPaletteChange,
                            )
                        }
                    }
                    item(key = "palette-global") {
                        Column {
                            Spacer(Modifier.height(12.dp))
                            PaletteChoiceGroup(
                                titleRes = R.string.palette_group_global,
                                palettes = CangxiaPalettes.options.filter { it.category == com.zilo1002.cangxia.ui.theme.PaletteCategory.GLOBAL },
                                selectedPalette = selectedPalette,
                                onPaletteChange = onPaletteChange,
                            )
                        }
                    }
                    item(key = "palette-eye") {
                        Column {
                            Spacer(Modifier.height(12.dp))
                            PaletteChoiceGroup(
                                titleRes = R.string.palette_group_eye,
                                palettes = CangxiaPalettes.options.filter { it.category == com.zilo1002.cangxia.ui.theme.PaletteCategory.EYE },
                                selectedPalette = selectedPalette,
                                onPaletteChange = onPaletteChange,
                            )
                        }
                    }
                    item(key = "appearance-night") {
                        Column {
                            // 2.5.1.7 夜间模式: 放在主题Palette下面, 整体暖暗助眠; 与护眼共用覆盖层避免双重过暗.
                            Spacer(Modifier.height(16.dp))
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                ThemeText(tr(R.string.night_mode), modifier = Modifier.weight(1f), backgroundForOutline = MaterialTheme.colorScheme.surface)
                                Switch(checked = nightMode, onCheckedChange = onNightModeChange)
                            }
                            ThemeText(tr(R.string.night_mode_hint), color = CangxiaMuted, style = MaterialTheme.typography.bodySmall, backgroundForOutline = MaterialTheme.colorScheme.surface)
                        }
                    }
                    item(key = "appearance-eye-schedule") {
                        Column {
                            // 2.4.0 定时护眼: eye protection follows this window instead of the manual switch.
                            Spacer(Modifier.height(16.dp))
                            ThemeText(tr(R.string.eye_schedule_title), style = MaterialTheme.typography.titleSmall, backgroundForOutline = MaterialTheme.colorScheme.surface)
                            Spacer(Modifier.height(4.dp))
                            ThemeText(tr(R.string.eye_schedule_hint), color = CangxiaMuted, style = MaterialTheme.typography.bodySmall, backgroundForOutline = MaterialTheme.colorScheme.surface)
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                ThemeText(tr(R.string.eye_schedule_title), modifier = Modifier.weight(1f), backgroundForOutline = MaterialTheme.colorScheme.surface)
                                Switch(checked = eyeAutoEnabled, onCheckedChange = onEyeAutoEnabledChange)
                            }
                            if (eyeAutoEnabled) {
                                val eyeContext = androidx.compose.ui.platform.LocalContext.current
                                fun fmtMinute(minute: Int): String = "%02d:%02d".format(minute.coerceIn(0, 1439) / 60, minute.coerceIn(0, 1439) % 60)
                                ThemeText(
                                    tr(R.string.eye_schedule_start, fmtMinute(eyeAutoStartMinute)),
                                    modifier = Modifier.fillMaxWidth().clickable {
                                        android.app.TimePickerDialog(eyeContext, { _, h, m -> onEyeAutoStartChange(h * 60 + m) },
                                            eyeAutoStartMinute.coerceIn(0, 1439) / 60, eyeAutoStartMinute.coerceIn(0, 1439) % 60, true).show()
                                    }.padding(vertical = 10.dp),
                                 backgroundForOutline = MaterialTheme.colorScheme.surface,)
                                ThemeText(
                                    tr(R.string.eye_schedule_end, fmtMinute(eyeAutoEndMinute)),
                                    modifier = Modifier.fillMaxWidth().clickable {
                                        android.app.TimePickerDialog(eyeContext, { _, h, m -> onEyeAutoEndChange(h * 60 + m) },
                                            eyeAutoEndMinute.coerceIn(0, 1439) / 60, eyeAutoEndMinute.coerceIn(0, 1439) % 60, true).show()
                                    }.padding(vertical = 10.dp),
                                 backgroundForOutline = MaterialTheme.colorScheme.surface,)
                            }
                        }
                    }
                    item(key = "appearance-time-format") {
                        Column {
                            // 2.3.0 时间显示: how note dates and times are written everywhere (cards, reader, table, calendar, feed).
                            Spacer(Modifier.height(16.dp))
                            ThemeText(tr(R.string.time_format_title), style = MaterialTheme.typography.titleSmall, backgroundForOutline = MaterialTheme.colorScheme.surface)
                            val timeContext = androidx.compose.ui.platform.LocalContext.current
                            val sampleMillis = androidx.compose.runtime.remember {
                                java.time.LocalDateTime.of(2000, 10, 10, 11, 20).atZone(java.time.ZoneId.systemDefault()).toInstant().toEpochMilli()
                            }
                            val timeLocale = java.util.Locale.getDefault()
                            val tf = com.zilo1002.cangxia.util.NoteTimeFormat
                            com.zilo1002.cangxia.util.NoteDateStyle.entries.forEach { st ->
                                Row(
                                    modifier = Modifier.fillMaxWidth().clickable { tf.set(timeContext, newStyle = st) }.padding(vertical = 6.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    RadioButton(selected = tf.style == st, onClick = { tf.set(timeContext, newStyle = st) })
                                    val example = tf.dateTime(sampleMillis, timeLocale, st, tf.hour12)
                                    ThemeText(if (st == com.zilo1002.cangxia.util.NoteDateStyle.AUTO) tr(R.string.time_format_auto, example) else example,
                                        modifier = Modifier.padding(start = 6.dp), backgroundForOutline = MaterialTheme.colorScheme.surface)
                                }
                            }
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                ThemeText(tr(R.string.time_format_12h), modifier = Modifier.weight(1f), backgroundForOutline = MaterialTheme.colorScheme.surface)
                                Switch(checked = tf.hour12, onCheckedChange = { tf.set(timeContext, newHour12 = it) })
                            }
                            // 2.5.1.1 短年份: with the date format, in the same 时间显示 section. On shows 24年,
                            // off shows 2024年; 今年 / 去年 labels never change.
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                ThemeText(tr(R.string.time_format_short_year), modifier = Modifier.weight(1f), backgroundForOutline = MaterialTheme.colorScheme.surface)
                                Switch(checked = tf.shortYear, onCheckedChange = { tf.set(timeContext, newShortYear = it) })
                            }
                            ThemeText(tr(R.string.time_format_short_year_hint), color = CangxiaMuted, style = MaterialTheme.typography.bodySmall, backgroundForOutline = MaterialTheme.colorScheme.surface)
                        }
                    }
                    item(key = "appearance-photo-timeline") {
                        Column {
                            val timeContext = androidx.compose.ui.platform.LocalContext.current
                            // 2.5.1.1 插入图片自动填入定位 (default off: the editor asks each time instead).
                            Spacer(Modifier.height(12.dp))
                            var photoAutoFill by androidx.compose.runtime.remember { androidx.compose.runtime.mutableStateOf(com.zilo1002.cangxia.data.PhotoLocationStore.autoFillEnabled(timeContext)) }
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                ThemeText(tr(R.string.photo_location_auto_title), modifier = Modifier.weight(1f), backgroundForOutline = MaterialTheme.colorScheme.surface)
                                Switch(checked = photoAutoFill, onCheckedChange = {
                                    photoAutoFill = it
                                    com.zilo1002.cangxia.data.PhotoLocationStore.setAutoFillEnabled(timeContext, it)
                                })
                            }
                            ThemeText(tr(R.string.photo_location_auto_hint), color = CangxiaMuted, style = MaterialTheme.typography.bodySmall, backgroundForOutline = MaterialTheme.colorScheme.surface)
                            // 2.5.1.1 时间轴同步手机位置; 2.5.1.2: the timeline's own weather/place row also
                            // offers this (tap → 使用手机定位). Permission is asked only from those two places,
                            // never just by opening the timeline; declining keeps it off and nothing asks again.
                            Spacer(Modifier.height(12.dp))
                            var timelineSyncPlace by androidx.compose.runtime.remember { androidx.compose.runtime.mutableStateOf(com.zilo1002.cangxia.data.DevicePlaceStore.syncEnabled(timeContext)) }
                            val locationPermissionLauncher = androidx.activity.compose.rememberLauncherForActivityResult(
                                androidx.activity.result.contract.ActivityResultContracts.RequestMultiplePermissions(),
                            ) { grants ->
                                val granted = grants.values.any { it }
                                timelineSyncPlace = granted
                                com.zilo1002.cangxia.data.DevicePlaceStore.setDeviceEnabled(timeContext, granted)
                            }
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                ThemeText(tr(R.string.timeline_sync_place), modifier = Modifier.weight(1f), backgroundForOutline = MaterialTheme.colorScheme.surface)
                                Switch(checked = timelineSyncPlace, onCheckedChange = { want ->
                                    if (!want) {
                                        timelineSyncPlace = false
                                        com.zilo1002.cangxia.data.DevicePlaceStore.setDeviceEnabled(timeContext, false)
                                    } else if (com.zilo1002.cangxia.data.DevicePlaceStore.hasPermission(timeContext)) {
                                        timelineSyncPlace = true
                                        com.zilo1002.cangxia.data.DevicePlaceStore.setDeviceEnabled(timeContext, true)
                                    } else {
                                        locationPermissionLauncher.launch(
                                            arrayOf(
                                                android.Manifest.permission.ACCESS_COARSE_LOCATION,
                                                android.Manifest.permission.ACCESS_FINE_LOCATION,
                                            ),
                                        )
                                    }
                                })
                            }
                            ThemeText(tr(R.string.timeline_sync_place_hint), color = CangxiaMuted, style = MaterialTheme.typography.bodySmall, backgroundForOutline = MaterialTheme.colorScheme.surface)
                        }
                    }
                    item(key = "appearance-signature") {
                        Column {
                            // 1.6.3 「署名」: the name the 动态 view shows. Stored only on this device.
                            Spacer(Modifier.height(16.dp))
                            ThemeText(tr(R.string.signature_title), style = MaterialTheme.typography.titleSmall, backgroundForOutline = MaterialTheme.colorScheme.surface)
                            Spacer(Modifier.height(4.dp))
                            ThemeText(tr(R.string.signature_hint), color = CangxiaMuted, style = MaterialTheme.typography.bodySmall, backgroundForOutline = MaterialTheme.colorScheme.surface)
                            Spacer(Modifier.height(6.dp))
                            androidx.compose.material3.OutlinedTextField(
                                value = signature,
                                onValueChange = onSignatureChange,
                                singleLine = true,
                                label = { ThemeText(tr(R.string.signature_title), backgroundForOutline = MaterialTheme.colorScheme.surface) },
                                placeholder = { ThemeText(tr(R.string.feed_default_author), color = Color(0xFF6B6761)) },
                                colors = androidx.compose.material3.OutlinedTextFieldDefaults.colors(
                                    focusedTextColor = Color(0xFF1F1E1D), unfocusedTextColor = Color(0xFF1F1E1D),
                                    cursorColor = Color(0xFF1F1E1D), focusedContainerColor = Color(0xFFFBFAF6),
                                    unfocusedContainerColor = Color(0xFFFBFAF6), focusedLabelColor = Color(0xFF1F1E1D),
                                    unfocusedLabelColor = Color(0xFF1F1E1D), focusedBorderColor = Color(0xFF6B6761),
                                    unfocusedBorderColor = Color(0xFF8A867F),
                                ),
                                modifier = Modifier.fillMaxWidth(),
                            )
                            Spacer(Modifier.height(10.dp))
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                ProfileAvatar(author = signature, fileName = avatarFileName, size = 44.dp)
                                Spacer(Modifier.width(12.dp))
                                TextButton(onClick = onChooseAvatar) { ThemeText(tr(R.string.profile_avatar_choose), backgroundForOutline = MaterialTheme.colorScheme.surface) }
                                if (avatarFileName != null) TextButton(onClick = onRemoveAvatar) { ThemeText(tr(R.string.remove), backgroundForOutline = MaterialTheme.colorScheme.surface) }
                            }
                        }
                    }
                }
                "security" -> Column {
                    // 2.5.1.9: remove the separate device-level diary-lock switch from this page;
                    // each note keeps its own independent password, while the app pattern lock is configured here.
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        ThemeText(tr(R.string.app_lock_title), color = appLockSettingsTitleColor(CangxiaPalettes.current), modifier = Modifier.weight(1f), backgroundForOutline = MaterialTheme.colorScheme.surface)
                        if (appLockEnabled) {
                            TextButton(onClick = onRemoveAppLock) {
                                ThemeText(tr(R.string.app_lock_remove), color = Color(0xFFD64541), backgroundForOutline = MaterialTheme.colorScheme.surface)
                            }
                        }
                        TextButton(onClick = onAppLockClick) { ThemeText(tr(R.string.app_lock_set), backgroundForOutline = MaterialTheme.colorScheme.surface) }
                    }
                    if (appLockQuestionsCount == 0) {
                        ThemeText(tr(R.string.app_lock_no_questions_warning), color = CangxiaMuted, style = MaterialTheme.typography.bodySmall, backgroundForOutline = MaterialTheme.colorScheme.surface)
                    }
                }
                else -> ThemeText(tr(R.string.about_local_note), backgroundForOutline = MaterialTheme.colorScheme.surface)
            }
        },
        confirmButton = { androidx.compose.material3.TextButton(onClick = onDismiss) { ThemeText(tr(R.string.done), backgroundForOutline = MaterialTheme.colorScheme.surface) } },
    )
}

/**
 * 2.4.9.5: one theme group in the appearance settings, two choices per row.
 * The row is the single selectable surface (the radio is display-only), and re-tapping the
 * palette already selected does nothing, so switching themes cannot fire twice and flash.
 */
@Composable
private fun PaletteChoiceGroup(
    titleRes: Int,
    palettes: List<CangxiaPaletteOption>,
    selectedPalette: String,
    onPaletteChange: (String) -> Unit,
) {
    if (palettes.isEmpty()) return
    // 2.5.2.8 可下载全局主题: the downloaded set is snapshot state, so finishing a download
    // recomposes this group and flips its row from 下载 to 已下载 right away.
    val context = androidx.compose.ui.platform.LocalContext.current
    val downloadedKeys = CangxiaPalettes.downloadedGlobalThemes
    ThemeText(tr(titleRes), style = MaterialTheme.typography.titleSmall, backgroundForOutline = MaterialTheme.colorScheme.surface)
    Spacer(Modifier.height(6.dp))
    palettes.chunked(2).forEach { pair ->
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            pair.forEach { palette ->
                val selected = selectedPalette == palette.key
                // 2.5.2.8: downloadable global themes download first, then apply; after the
                // deadline a not-yet-downloaded theme shows 下载已结束 and does nothing, while
                // a downloaded copy stays selectable forever (已下载).
                val paletteDownloaded = palette.key in downloadedKeys
                val paletteCanDownload = GlobalThemeStore.canDownload(palette.key)
                Row(
                    modifier = Modifier.weight(1f)
                        .selectable(selected = selected, role = Role.RadioButton, onClick = {
                            if (!selected) {
                                when {
                                    !palette.requiresDownload -> onPaletteChange(palette.key)
                                    paletteDownloaded -> onPaletteChange(palette.key)
                                    paletteCanDownload && GlobalThemeStore.download(context, palette.key) -> onPaletteChange(palette.key)
                                    else -> Unit
                                }
                            }
                        })
                        .padding(vertical = 6.dp, horizontal = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    RadioButton(selected = selected, onClick = null, modifier = Modifier.size(24.dp))
                    PaletteSwatch(palette, compact = true)
                    Column(Modifier.padding(start = 6.dp).weight(1f, fill = false)) {
                        ThemeText(tr(palette.nameRes), backgroundForOutline = MaterialTheme.colorScheme.surface)
                        if (palette.requiresDownload) {
                            val labelRes = when {
                                paletteDownloaded -> R.string.palette_downloaded
                                paletteCanDownload -> R.string.palette_download
                                else -> R.string.palette_download_ended
                            }
                            ThemeText(
                                tr(labelRes),
                                color = if (!paletteDownloaded && paletteCanDownload) CangxiaAccentDark else CangxiaMuted,
                                style = MaterialTheme.typography.labelSmall,
                                backgroundForOutline = MaterialTheme.colorScheme.surface,
                            )
                        }
                    }
                }
            }
            if (pair.size == 1) Spacer(Modifier.weight(1f))
        }
    }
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
    // 2.6.5.4: back in the normal in-activity layer (2.6.5.3's own window hid the sub-dialogs and
    // flashed home). While open, the activity is adjustNothing and the frame ignores the IME, so
    // the stale keyboard height after the export file picker no longer clips it.
    com.zilo1002.cangxia.ui.theme.SuspendImeResizeWhileShown()
    OpaqueOverlayDialog(
        onDismissRequest = onDismiss,
        // Sits a little above centre so the 「备份已导出」 Toast clears 完成.
        verticalBias = -0.35f,
        title = { ThemeText(tr(R.string.backup_title), backgroundForOutline = MaterialTheme.colorScheme.surface) },
        text = {
            // 2.5.5.3: 最小高度兜住自动备份多出的三行，弹窗首帧不再因状态行出现而长高跳一下。
            Column(Modifier.heightIn(min = 250.dp)) {
                ThemeText(
                    tr(R.string.backup_last, status?.lastBackupAt?.takeIf { it > 0 }?.let { formatDateTime(it) } ?: tr(R.string.backup_never)),
                    color = CangxiaInk,
                 backgroundForOutline = MaterialTheme.colorScheme.surface,)
                Spacer(Modifier.height(4.dp))
                ThemeText(tr(R.string.backup_contents_hint), color = CangxiaMuted, style = MaterialTheme.typography.bodySmall, backgroundForOutline = MaterialTheme.colorScheme.surface)
                // 2.5.2.8: the same entry also imports single files from other apps.
                ThemeText(tr(R.string.import_hint), color = CangxiaMuted, style = MaterialTheme.typography.bodySmall, backgroundForOutline = MaterialTheme.colorScheme.surface)
                Spacer(Modifier.height(12.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedButton(onClick = onExport, enabled = !busy, modifier = Modifier.weight(1f)) { ThemeText(tr(R.string.backup_export), backgroundForOutline = MaterialTheme.colorScheme.surface) }
                    OutlinedButton(onClick = onRestore, enabled = !busy, modifier = Modifier.weight(1f)) { ThemeText(tr(R.string.backup_restore_import), backgroundForOutline = MaterialTheme.colorScheme.surface) }
                }
                Spacer(Modifier.height(16.dp))
                Box(Modifier.fillMaxWidth().height(1.dp).background(CangxiaBorder))
                Spacer(Modifier.height(12.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    ThemeText(tr(R.string.backup_auto), modifier = Modifier.weight(1f), color = CangxiaInk, backgroundForOutline = MaterialTheme.colorScheme.surface)
                    Switch(checked = autoEnabled, enabled = !busy && status != null, onCheckedChange = onAutoBackupChange)
                }
                ThemeText(
                    tr(R.string.backup_auto_hint),
                    color = CangxiaMuted,
                    style = MaterialTheme.typography.bodySmall,
                 backgroundForOutline = MaterialTheme.colorScheme.surface,)
                if (autoEnabled) {
                    Spacer(Modifier.height(8.dp))
                    ThemeText(tr(R.string.backup_folder, status.folderLabel), style = MaterialTheme.typography.bodySmall, color = CangxiaInk, backgroundForOutline = MaterialTheme.colorScheme.surface)
                    ThemeText(
                        tr(R.string.backup_last_auto, status.lastAutoBackupAt.takeIf { it > 0 }?.let { formatDateTime(it) } ?: tr(R.string.backup_never_short)),
                        style = MaterialTheme.typography.bodySmall,
                        color = CangxiaInk,
                     backgroundForOutline = MaterialTheme.colorScheme.surface,)
                    if (status.lastAutoError.isNotBlank()) {
                        ThemeText(tr(R.string.backup_last_auto_failed, status.lastAutoError), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.error, backgroundForOutline = MaterialTheme.colorScheme.surface)
                    }
                    Row {
                        androidx.compose.material3.TextButton(onClick = onBackupNow, enabled = !busy) { ThemeText(if (busy) tr(R.string.backup_running) else tr(R.string.backup_now), backgroundForOutline = MaterialTheme.colorScheme.surface) }
                        androidx.compose.material3.TextButton(onClick = onChangeFolder, enabled = !busy) { ThemeText(tr(R.string.change_folder), backgroundForOutline = MaterialTheme.colorScheme.surface) }
                    }
                }
            }
        },
        confirmButton = { androidx.compose.material3.TextButton(onClick = onDismiss) { ThemeText(tr(R.string.done), backgroundForOutline = MaterialTheme.colorScheme.surface) } },
    )
}

@Composable
internal fun RestoreSummaryDialog(
    summary: BackupManager.Summary,
    onSkipDuplicates: () -> Unit,
    onReplaceConflicts: () -> Unit,
    onDismiss: () -> Unit,
) {
    OpaqueOverlayDialog(
        onDismissRequest = onDismiss,
        title = { ThemeText(tr(R.string.restore_title), backgroundForOutline = MaterialTheme.colorScheme.surface) },
        text = { ThemeText(tr(R.string.restore_summary, summary.formatVersion, summary.noteCount, summary.mediaCount, summary.conflictCount), backgroundForOutline = MaterialTheme.colorScheme.surface) },
        confirmButton = {
            Row {
                androidx.compose.material3.TextButton(onClick = onSkipDuplicates) { ThemeText(tr(R.string.restore_skip), backgroundForOutline = MaterialTheme.colorScheme.surface) }
                if (summary.conflictCount > 0) androidx.compose.material3.TextButton(onClick = onReplaceConflicts) { ThemeText(tr(R.string.restore_replace), backgroundForOutline = MaterialTheme.colorScheme.surface) }
            }
        },
        dismissButton = { androidx.compose.material3.TextButton(onClick = onDismiss) { ThemeText(tr(R.string.cancel), backgroundForOutline = MaterialTheme.colorScheme.surface) } },
    )
}

/** 2.5.5.1: final counts and per-file failures after a multi-file import selection. */
@Composable
internal fun MultiImportSummaryDialog(body: String, onDismiss: () -> Unit) {
    OpaqueOverlayDialog(
        onDismissRequest = onDismiss,
        title = { ThemeText(tr(R.string.import_batch_title), backgroundForOutline = MaterialTheme.colorScheme.surface) },
        text = {
            Column(Modifier.heightIn(max = 340.dp).verticalScroll(rememberScrollState())) {
                ThemeText(body, backgroundForOutline = MaterialTheme.colorScheme.surface)
            }
        },
        confirmButton = { androidx.compose.material3.TextButton(onClick = onDismiss) { ThemeText(tr(R.string.done), backgroundForOutline = MaterialTheme.colorScheme.surface) } },
    )
}

/** Small preview of a palette: its background, a sheet of its paper with an ink line, and its accent. */
@Composable
internal fun PaletteSwatch(palette: CangxiaPaletteOption, compact: Boolean = false) {
    Box(
        Modifier.size(width = if (compact) 38.dp else 52.dp, height = if (compact) 24.dp else 32.dp).clip(RoundedCornerShape(7.dp))
            .themeBackdrop(palette).border(1.dp, palette.border, RoundedCornerShape(7.dp)),
    ) {
        Box(
            Modifier.padding(start = if (compact) 4.dp else 6.dp, top = if (compact) 4.dp else 6.dp)
                .size(width = if (compact) 22.dp else 30.dp, height = if (compact) 14.dp else 20.dp)
                .clip(RoundedCornerShape(3.dp)).background(palette.paper),
        ) {
            Box(Modifier.padding(start = if (compact) 3.dp else 4.dp, top = if (compact) 3.dp else 5.dp).size(width = if (compact) 12.dp else 18.dp, height = 2.dp).background(palette.ink))
            Box(Modifier.padding(start = if (compact) 3.dp else 4.dp, top = if (compact) 7.dp else 11.dp).size(width = if (compact) 8.dp else 12.dp, height = 2.dp).background(palette.muted))
        }
        Box(Modifier.align(Alignment.BottomEnd).padding(end = if (compact) 3.dp else 5.dp, bottom = if (compact) 3.dp else 5.dp).size(if (compact) 8.dp else 11.dp).clip(CircleShape).background(palette.accent))
    }
}

/** 2.5.1.7 导出备份二层窗口: 先选文件 (全选/单选), 再选 Zip / pdf / epub. */
@Composable
internal fun ExportBackupDialog(
    notes: List<Note>,
    onDismiss: () -> Unit,
    onExport: (Set<Long>, String) -> Unit,
) {
    var step by remember { mutableStateOf(0) }
    var selected by remember { mutableStateOf(notes.map { it.id }.toSet()) }
    OpaqueOverlayDialog(
        onDismissRequest = onDismiss,
        title = { ThemeText(tr(if (step == 0) R.string.export_choose_files else R.string.export_format_title), backgroundForOutline = MaterialTheme.colorScheme.surface) },
        text = {
            Column(Modifier.fillMaxWidth()) {
                if (step == 0) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        ThemeText(tr(R.string.export_selected_count, selected.size), modifier = Modifier.weight(1f), color = CangxiaMuted, backgroundForOutline = MaterialTheme.colorScheme.surface)
                        TextButton(onClick = { selected = notes.map { it.id }.toSet() }) { ThemeText(tr(R.string.export_all), backgroundForOutline = MaterialTheme.colorScheme.surface) }
                        TextButton(onClick = { selected = emptySet() }) { ThemeText(tr(R.string.deselect_all), backgroundForOutline = MaterialTheme.colorScheme.surface) }
                    }
                    LazyColumn(Modifier.fillMaxWidth().heightIn(max = 320.dp)) {
                        items(notes, key = { it.id }) { note ->
                            val checked = note.id in selected
                            Row(
                                Modifier.fillMaxWidth().clickable {
                                    selected = if (checked) selected - note.id else selected + note.id
                                }.padding(vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Checkbox(checked = checked, onCheckedChange = { on ->
                                    selected = if (on) selected + note.id else selected - note.id
                                })
                                ThemeText(
                                    note.title.ifBlank { formatDateTime(note.createdAt) },
                                    modifier = Modifier.weight(1f), maxLines = 1,
                                    backgroundForOutline = MaterialTheme.colorScheme.surface,
                                )
                            }
                        }
                    }
                } else {
                    TextButton(onClick = { onExport(selected, "zip") }, modifier = Modifier.fillMaxWidth()) { ThemeText("Zip", backgroundForOutline = MaterialTheme.colorScheme.surface) }
                    TextButton(onClick = { onExport(selected, "pdf") }, modifier = Modifier.fillMaxWidth()) { ThemeText(tr(R.string.export_pdf), backgroundForOutline = MaterialTheme.colorScheme.surface) }
                    TextButton(onClick = { onExport(selected, "epub") }, modifier = Modifier.fillMaxWidth()) { ThemeText(tr(R.string.export_epub), backgroundForOutline = MaterialTheme.colorScheme.surface) }
                    TextButton(onClick = { onExport(selected, "txt") }, modifier = Modifier.fillMaxWidth()) { ThemeText(tr(R.string.export_txt), backgroundForOutline = MaterialTheme.colorScheme.surface) }
                }
            }
        },
        confirmButton = {
            if (step == 0) {
                TextButton(onClick = { step = 1 }, enabled = selected.isNotEmpty()) { ThemeText(tr(R.string.export_format_title), backgroundForOutline = MaterialTheme.colorScheme.surface) }
            }
        },
        dismissButton = { TextButton(onClick = onDismiss) { ThemeText(tr(R.string.cancel), backgroundForOutline = MaterialTheme.colorScheme.surface) } },
    )
}

/** 2.5.1.7 邮仓新建/重命名输入 (title 由调用方按语言写好). */
@Composable
internal fun WarehouseNameDialog(
    title: String,
    initial: String,
    onDismiss: () -> Unit,
    onConfirm: (String) -> Unit,
) {
    var name by remember(initial) { mutableStateOf(initial) }
    OpaqueOverlayDialog(
        onDismissRequest = onDismiss,
        title = { ThemeText(title, backgroundForOutline = MaterialTheme.colorScheme.surface) },
        text = {
            OutlinedTextField(
                value = name, onValueChange = { name = it },
                label = { ThemeText(tr(R.string.warehouse_name_hint), backgroundForOutline = MaterialTheme.colorScheme.surface) },
                singleLine = true, modifier = Modifier.fillMaxWidth(),
            )
        },
        confirmButton = {
            TextButton(onClick = { onConfirm(name.trim()) }, enabled = name.isNotBlank()) { ThemeText(tr(R.string.save), backgroundForOutline = MaterialTheme.colorScheme.surface) }
        },
        dismissButton = { TextButton(onClick = onDismiss) { ThemeText(tr(R.string.cancel), backgroundForOutline = MaterialTheme.colorScheme.surface) } },
    )
}

/** 2.5.1.7 整仓删除确认: body 由调用方按一级/二级写明仓内笔记一并删除. */
@Composable
internal fun WarehouseDeleteDialog(
    body: String,
    onDismiss: () -> Unit,
    onConfirm: () -> Unit,
) {
    OpaqueOverlayDialog(
        onDismissRequest = onDismiss,
        title = { ThemeText(tr(R.string.warehouse_delete_title), backgroundForOutline = MaterialTheme.colorScheme.surface) },
        text = { ThemeText(body, color = CangxiaMuted, backgroundForOutline = MaterialTheme.colorScheme.surface) },
        confirmButton = { TextButton(onClick = onConfirm) { ThemeText(tr(R.string.delete), backgroundForOutline = MaterialTheme.colorScheme.surface) } },
        dismissButton = { TextButton(onClick = onDismiss) { ThemeText(tr(R.string.cancel), backgroundForOutline = MaterialTheme.colorScheme.surface) } },
    )
}

/** 2.5.1.7 笔记跨仓移动目标选择: 只改归属 (全部记录=0 / 一级仓 / 二级仓, 含他仓二级). */
@Composable
internal fun WarehouseMoveDialog(
    count: Int,
    targets: List<Pair<Long, String>>,
    onDismiss: () -> Unit,
    onPick: (Long) -> Unit,
) {
    OpaqueOverlayDialog(
        onDismissRequest = onDismiss,
        title = { ThemeText(tr(R.string.warehouse_move_title, count), backgroundForOutline = MaterialTheme.colorScheme.surface) },
        text = {
            LazyColumn(Modifier.fillMaxWidth().heightIn(max = 320.dp)) {
                items(targets, key = { it.first }) { (id, label) ->
                    Row(
                        Modifier.fillMaxWidth().clickable { onPick(id) }.padding(vertical = 10.dp, horizontal = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        ThemeText(label, modifier = Modifier.weight(1f), backgroundForOutline = MaterialTheme.colorScheme.surface)
                    }
                }
            }
        },
        confirmButton = {},
        dismissButton = { TextButton(onClick = onDismiss) { ThemeText(tr(R.string.cancel), backgroundForOutline = MaterialTheme.colorScheme.surface) } },
    )
}



@Composable
internal fun BatchTagsDialog(existingTags: List<String>, onDismiss: () -> Unit, onApply: (List<String>) -> Unit) {
    var selected by remember { mutableStateOf(emptySet<String>()) }
    var input by remember { mutableStateOf("") }
    val options = com.zilo1002.cangxia.data.TagSelection.options(existingTags, input)
    OpaqueOverlayDialog(
        onDismissRequest = onDismiss,
        title = { ThemeText(tr(R.string.bulk_add_tags), backgroundForOutline = MaterialTheme.colorScheme.surface) },
        text = { Column(Modifier.fillMaxWidth()) {
            OutlinedTextField(value = input, onValueChange = { input = it }, label = { ThemeText(tr(R.string.m2_tag_hint), backgroundForOutline = MaterialTheme.colorScheme.surface) }, modifier = Modifier.fillMaxWidth())
            LazyColumn(Modifier.heightIn(max = 280.dp)) { items(options) { tag -> Row(Modifier.fillMaxWidth().clickable { selected = com.zilo1002.cangxia.data.TagSelection.toggle(selected, tag) }.padding(vertical = 6.dp), verticalAlignment = Alignment.CenterVertically) { Checkbox(checked = tag in selected, onCheckedChange = { selected = com.zilo1002.cangxia.data.TagSelection.toggle(selected, tag) }); ThemeText("#$tag", backgroundForOutline = MaterialTheme.colorScheme.surface) } } }
        } },
        confirmButton = { TextButton(onClick = { onApply(selected.toList()) }, enabled = selected.isNotEmpty()) { ThemeText(tr(R.string.save), backgroundForOutline = MaterialTheme.colorScheme.surface) } },
        dismissButton = { TextButton(onClick = onDismiss) { ThemeText(tr(R.string.cancel), backgroundForOutline = MaterialTheme.colorScheme.surface) } },
    )
}
