package com.zilo1002.cangxia.ui.home

import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.OutlinedTextField
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.zilo1002.cangxia.R
import com.zilo1002.cangxia.ui.theme.CangxiaBorder
import com.zilo1002.cangxia.ui.theme.CangxiaInk
import com.zilo1002.cangxia.ui.theme.CangxiaMuted
import com.zilo1002.cangxia.ui.theme.CangxiaPaper
import androidx.compose.material.icons.filled.Menu
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.SearchOff
import androidx.compose.material3.Surface
import androidx.compose.material3.TextButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material.icons.filled.CheckBox
import androidx.compose.material.icons.filled.CheckBoxOutlineBlank
import androidx.compose.material.icons.filled.VerticalSplit
import com.zilo1002.cangxia.ui.adaptive.readableWidth

@Composable
internal fun HomeTopBar(
    onOpenDrawer: () -> Unit,
    searchOpen: Boolean,
    onToggleSearch: () -> Unit,
    query: String,
    onQueryChange: (String) -> Unit,
    onCalendarClick: () -> Unit,
    mindMapGrouping: String,
    oldestFirst: Boolean,
    onViewModeChange: (String) -> Unit,
    onToggleMindMapGrouping: () -> Unit,
    onToggleSort: () -> Unit,
    selectionMode: Boolean,
    selectedCount: Int,
    allCandidatesSelected: Boolean,
    onExitSelection: () -> Unit,
    onToggleSelectAll: () -> Unit,
    onDeleteSelected: () -> Unit,
    showBackupReminder: Boolean,
    onReminderBackup: () -> Unit,
    onReminderDismiss: () -> Unit,
    twoPaneToggleVisible: Boolean = false,
    twoPaneEnabled: Boolean = false,
    onTwoPaneChange: (Boolean) -> Unit = {},
    updateBannerVersion: String? = null,
    onUpdateBannerOpen: () -> Unit = {},
    onUpdateBannerDismiss: () -> Unit = {},
) {
    var menuExpanded by remember { mutableStateOf(false) }
    Column(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 8.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            IconButton(onClick = onOpenDrawer) {
                Icon(Icons.Default.Menu, contentDescription = "打开菜单", tint = CangxiaInk)
            }
            Text(
                text = stringResource(R.string.home_title),
                style = MaterialTheme.typography.displaySmall,
                color = CangxiaInk,
                modifier = Modifier.padding(start = 8.dp),
            )
            Spacer(modifier = Modifier.weight(1f))
            IconButton(onClick = onToggleSearch) {
                Icon(
                    if (searchOpen) Icons.Default.SearchOff else Icons.Default.Search,
                    contentDescription = if (searchOpen) "关闭搜索" else "搜索",
                    tint = CangxiaInk,
                )
            }
            IconButton(onClick = onCalendarClick) {
                Icon(
                    Icons.Default.CalendarMonth,
                    contentDescription = stringResource(R.string.calendar_title),
                    tint = CangxiaInk,
                )
            }
            Box {
                IconButton(onClick = { menuExpanded = true }) {
                    Icon(Icons.Default.MoreVert, contentDescription = "更多选项", tint = CangxiaInk)
                }
                DropdownMenu(expanded = menuExpanded, onDismissRequest = { menuExpanded = false }) {
                    if (twoPaneToggleVisible) {
                        // Wide windows only (tablet, unfolded phone): list + reader side by side, or the list alone.
                        DropdownMenuItem(
                            text = { Text("双栏阅读") },
                            leadingIcon = { Icon(Icons.Default.VerticalSplit, contentDescription = null) },
                            trailingIcon = {
                                Icon(
                                    if (twoPaneEnabled) Icons.Default.CheckBox else Icons.Default.CheckBoxOutlineBlank,
                                    contentDescription = if (twoPaneEnabled) "已开启" else "已关闭（仅列表）",
                                )
                            },
                            onClick = { onTwoPaneChange(!twoPaneEnabled); menuExpanded = false },
                        )
                        HorizontalDivider()
                    }
                    DropdownMenuItem(text = { Text("列表视图") }, onClick = { onViewModeChange("list"); menuExpanded = false })
                    DropdownMenuItem(text = { Text("时间轴视图") }, onClick = { onViewModeChange("timeline"); menuExpanded = false })
                    DropdownMenuItem(text = { Text("思维导图（${if (mindMapGrouping == "tag") "标签" else "时间"}）") }, onClick = { onViewModeChange("mindmap"); menuExpanded = false })
                    DropdownMenuItem(text = { Text("导图分支：${if (mindMapGrouping == "tag") "按标签" else "按时间"}") }, onClick = { onToggleMindMapGrouping(); onViewModeChange("mindmap"); menuExpanded = false })
                    DropdownMenuItem(text = { Text(letterStackModeLabel(LetterStackMode.DRAW)) }, onClick = { onViewModeChange(HomeViewMode.DRAW); menuExpanded = false })
                    DropdownMenuItem(text = { Text(letterStackModeLabel(LetterStackMode.PILE)) }, onClick = { onViewModeChange(HomeViewMode.PILE); menuExpanded = false })
                    DropdownMenuItem(text = { Text("媒体视图") }, onClick = { onViewModeChange("media"); menuExpanded = false })
                    DropdownMenuItem(text = { Text(if (oldestFirst) "排序：最旧优先" else "排序：最新优先") }, onClick = { onToggleSort(); menuExpanded = false })
                }
            }
        }
        if (searchOpen) {
            OutlinedTextField(
                value = query,
                onValueChange = onQueryChange,
                modifier = Modifier.readableWidth().padding(horizontal = 16.dp, vertical = 4.dp),
                singleLine = true,
                label = { Text("搜索标题、正文或标签") },
                trailingIcon = if (query.isNotEmpty()) {
                    { IconButton(onClick = { onQueryChange("") }) { Icon(Icons.Default.Close, contentDescription = "清空搜索") } }
                } else null,
            )
        }
        if (selectionMode) {
            Row(Modifier.fillMaxWidth().padding(horizontal = 12.dp), verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = onExitSelection) {
                    Icon(Icons.Default.Close, contentDescription = "退出选择")
                }
                Text("已选 $selectedCount 条", modifier = Modifier.weight(1f), color = CangxiaInk)
                androidx.compose.material3.TextButton(onClick = onToggleSelectAll) { Text(if (allCandidatesSelected) "取消全选" else "全选") }
                IconButton(onClick = onDeleteSelected) {
                    Icon(Icons.Default.Delete, contentDescription = "删除所选", tint = MaterialTheme.colorScheme.error)
                }
            }
        }
        if (updateBannerVersion != null && !selectionMode) {
            UpdateFoundBanner(updateBannerVersion, onOpen = onUpdateBannerOpen, onDismiss = onUpdateBannerDismiss)
        }
        if (showBackupReminder && !selectionMode) {
            BackupReminderBanner(onBackup = onReminderBackup, onDismiss = onReminderDismiss)
        }
    }
}

/** 「发现新安装包」: a newer package is waiting in the 安装更新包 folder. Non-blocking, dismissible. */
@Composable
internal fun UpdateFoundBanner(versionName: String, onOpen: () -> Unit, onDismiss: () -> Unit) {
    Surface(
        color = CangxiaPaper,
        shape = RoundedCornerShape(12.dp),
        modifier = Modifier
            .readableWidth()
            .padding(horizontal = 16.dp, vertical = 4.dp)
            .border(1.dp, CangxiaBorder, RoundedCornerShape(12.dp)),
    ) {
        Row(Modifier.padding(start = 14.dp, top = 6.dp, bottom = 6.dp, end = 4.dp), verticalAlignment = Alignment.CenterVertically) {
            Text("发现新安装包 $versionName", style = MaterialTheme.typography.bodySmall, color = CangxiaInk, modifier = Modifier.weight(1f))
            androidx.compose.material3.TextButton(onClick = onOpen) { Text("去安装") }
            IconButton(onClick = onDismiss) {
                Icon(Icons.Default.Close, contentDescription = "关闭提示", tint = CangxiaMuted)
            }
        }
    }
}

/** Gentle, dismissible nudge when letters have gone 30+ days without any backup. */
@Composable
internal fun BackupReminderBanner(onBackup: () -> Unit, onDismiss: () -> Unit) {
    Surface(
        color = CangxiaPaper,
        shape = RoundedCornerShape(12.dp),
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 4.dp)
            .border(1.dp, CangxiaBorder, RoundedCornerShape(12.dp)),
    ) {
        Row(Modifier.padding(start = 14.dp, top = 6.dp, bottom = 6.dp, end = 4.dp), verticalAlignment = Alignment.CenterVertically) {
            Text(
                "已经超过 30 天没有备份了。备份一下，换手机或误删时信也不会丢。",
                style = MaterialTheme.typography.bodySmall,
                color = CangxiaInk,
                modifier = Modifier.weight(1f),
            )
            androidx.compose.material3.TextButton(onClick = onBackup) { Text("去备份") }
            IconButton(onClick = onDismiss) {
                Icon(Icons.Default.Close, contentDescription = "暂不提醒", tint = CangxiaMuted)
            }
        }
    }
}
