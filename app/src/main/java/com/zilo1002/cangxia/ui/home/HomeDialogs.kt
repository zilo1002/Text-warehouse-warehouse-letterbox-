package com.zilo1002.cangxia.ui.home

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
import com.zilo1002.cangxia.util.formatDateTime
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.TextButton
import com.zilo1002.cangxia.data.AutoBackup

@Composable
internal fun DeleteSelectionDialog(count: Int, onConfirm: () -> Unit, onDismiss: () -> Unit) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("删除所选记录？") },
        text = { Text("将永久删除 $count 条记录及其附件，无法撤销。") },
        confirmButton = {
            androidx.compose.material3.TextButton(onClick = onConfirm) { Text("删除", color = MaterialTheme.colorScheme.error) }
        },
        dismissButton = { androidx.compose.material3.TextButton(onClick = onDismiss) { Text("取消") } },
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
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("标签管理") },
        text = {
            if (tags.isEmpty()) Text("还没有添加标签。")
            else Column {
                Text("重命名或移除标签；移除标签不会删除记录。", color = CangxiaMuted)
                Spacer(Modifier.height(10.dp))
                LazyColumn(modifier = Modifier.heightIn(max = 360.dp)) {
                    items(tags, key = { it }) { tag ->
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            androidx.compose.material3.TextButton(
                                onClick = { onOpenTag(tag) },
                                modifier = Modifier.weight(1f),
                            ) { Text("#$tag · ${tagsOf(notes.filter { tag in tagsOf(it) }.firstOrNull() ?: return@TextButton).size}") }
                            androidx.compose.material3.TextButton(onClick = { onRenameTag(tag) }) { Text("改名") }
                            androidx.compose.material3.TextButton(onClick = { onDeleteTag(tag) }) { Text("移除") }
                        }
                    }
                }
            }
        },
        confirmButton = { androidx.compose.material3.TextButton(onClick = onDismiss) { Text("完成") } },
    )
}

@Composable
internal fun RenameTagDialog(input: String, onInputChange: (String) -> Unit, onSave: () -> Unit, onDismiss: () -> Unit) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("重命名标签") },
        text = { OutlinedTextField(value = input, onValueChange = onInputChange, singleLine = true, label = { Text("新标签名") }) },
        confirmButton = {
            androidx.compose.material3.TextButton(
                enabled = input.trim().removePrefix("#").isNotBlank() && ',' !in input,
                onClick = onSave,
            ) { Text("保存") }
        },
        dismissButton = { androidx.compose.material3.TextButton(onClick = onDismiss) { Text("取消") } },
    )
}

@Composable
internal fun DeleteTagDialog(tag: String, onConfirm: () -> Unit, onDismiss: () -> Unit) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("移除 #$tag？") },
        text = { Text("只会从记录中移除这个标签，记录内容不会删除。") },
        confirmButton = { androidx.compose.material3.TextButton(onClick = onConfirm) { Text("移除标签") } },
        dismissButton = { androidx.compose.material3.TextButton(onClick = onDismiss) { Text("取消") } },
    )
}

@Composable
internal fun SettingsDialog(
    section: String,
    diaryLockEnabled: Boolean,
    onDiaryLockChange: (Boolean) -> Unit,
    onPaletteChange: (String) -> Unit,
    onDismiss: () -> Unit,
) {
    val selectedPalette = CangxiaPalettes.current.key
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(when (section) { "appearance" -> "界面颜色"; "security" -> "日记锁"; else -> "关于仓匣" }) },
        text = {
            when (section) {
                "appearance" -> Column(Modifier.heightIn(max = 460.dp).verticalScroll(rememberScrollState())) {
                    Text("只更改应用界面，不会改动每封信的外观。")
                    Spacer(Modifier.height(8.dp))
                    CangxiaPalettes.options.forEach { palette ->
                        Row(
                            modifier = Modifier.fillMaxWidth().clickable { onPaletteChange(palette.key) }.padding(vertical = 2.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            RadioButton(selected = selectedPalette == palette.key, onClick = { onPaletteChange(palette.key) })
                            PaletteSwatch(palette)
                            Text(palette.name, modifier = Modifier.padding(start = 10.dp))
                        }
                    }
                }
                "security" -> Column {
                    Text("用设备的屏幕锁验证后才能查看日记；仓匣不会保存你的锁屏密码。")
                    Spacer(Modifier.height(8.dp))
                    Text("开启后，多任务界面里不显示日记内容，也无法截屏；离开仓匣超过 2 分钟再回来需要重新验证。", color = CangxiaMuted)
                    Spacer(Modifier.height(12.dp))
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text("启用日记锁", modifier = Modifier.weight(1f))
                        Switch(checked = diaryLockEnabled, onCheckedChange = onDiaryLockChange)
                    }
                }
                else -> Text("记录默认保存在此设备。备份文件由你选择保存位置；应用不会自动上传记录。")
            }
        },
        confirmButton = { androidx.compose.material3.TextButton(onClick = onDismiss) { Text("完成") } },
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
        title = { Text("备份与恢复") },
        text = {
            Column {
                Text(
                    "上次备份：" + (status?.lastBackupAt?.takeIf { it > 0 }?.let(::formatDateTime) ?: "还没有备份"),
                    color = CangxiaInk,
                )
                Spacer(Modifier.height(4.dp))
                Text("备份包含全部记录、附件和历史版本，保存为一个 zip 文件。", color = CangxiaMuted, style = MaterialTheme.typography.bodySmall)
                Spacer(Modifier.height(12.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedButton(onClick = onExport, enabled = !busy, modifier = Modifier.weight(1f)) { Text("导出备份") }
                    OutlinedButton(onClick = onRestore, enabled = !busy, modifier = Modifier.weight(1f)) { Text("恢复备份") }
                }
                Spacer(Modifier.height(16.dp))
                Box(Modifier.fillMaxWidth().height(1.dp).background(CangxiaBorder))
                Spacer(Modifier.height(12.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text("自动备份到文件夹", modifier = Modifier.weight(1f), color = CangxiaInk)
                    Switch(checked = autoEnabled, enabled = !busy && status != null, onCheckedChange = onAutoBackupChange)
                }
                Text(
                    "每周一次，打开仓匣时自动备份到你选的文件夹，只保留最近 5 份自动备份。",
                    color = CangxiaMuted,
                    style = MaterialTheme.typography.bodySmall,
                )
                if (autoEnabled) {
                    Spacer(Modifier.height(8.dp))
                    Text("文件夹：${status.folderLabel}", style = MaterialTheme.typography.bodySmall, color = CangxiaInk)
                    Text(
                        "上次自动备份：" + (status.lastAutoBackupAt.takeIf { it > 0 }?.let(::formatDateTime) ?: "还没有"),
                        style = MaterialTheme.typography.bodySmall,
                        color = CangxiaInk,
                    )
                    if (status.lastAutoError.isNotBlank()) {
                        Text("上次自动备份失败：${status.lastAutoError}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.error)
                    }
                    Row {
                        androidx.compose.material3.TextButton(onClick = onBackupNow, enabled = !busy) { Text(if (busy) "正在备份…" else "立即备份") }
                        androidx.compose.material3.TextButton(onClick = onChangeFolder, enabled = !busy) { Text("更换文件夹") }
                    }
                }
            }
        },
        confirmButton = { androidx.compose.material3.TextButton(onClick = onDismiss) { Text("完成") } },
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
        title = { Text("恢复本地备份") },
        text = { Text("格式 v${summary.formatVersion} · ${summary.noteCount} 条记录 · ${summary.mediaCount} 个媒体文件 · ${summary.conflictCount} 条编号冲突。选择如何处理冲突记录。") },
        confirmButton = {
            Row {
                androidx.compose.material3.TextButton(onClick = onSkipDuplicates) { Text("跳过重复项") }
                if (summary.conflictCount > 0) androidx.compose.material3.TextButton(onClick = onReplaceConflicts) { Text("替换冲突项") }
            }
        },
        dismissButton = { androidx.compose.material3.TextButton(onClick = onDismiss) { Text("取消") } },
    )
}

/** Small preview of a palette: its background, a sheet of its paper with an ink line, and its accent. */
@Composable
internal fun PaletteSwatch(palette: CangxiaPaletteOption) {
    Box(
        Modifier.size(width = 52.dp, height = 32.dp).clip(RoundedCornerShape(7.dp))
            .background(palette.background).border(1.dp, palette.border, RoundedCornerShape(7.dp)),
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
