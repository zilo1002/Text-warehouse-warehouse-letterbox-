package com.zilo1002.cangxia.ui.home

import androidx.compose.foundation.layout.padding
import androidx.compose.material3.ModalDrawerSheet
import androidx.compose.material3.NavigationDrawerItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.zilo1002.cangxia.ui.theme.CangxiaBackground
import com.zilo1002.cangxia.ui.theme.CangxiaInk

/** Drawer entries. Backup lives in one place: 备份与恢复 opens a dialog with export, restore and auto backup. */
@Composable
internal fun HomeDrawerContent(
    allNotesSelected: Boolean,
    mediaSelected: Boolean,
    onAllNotes: () -> Unit,
    onCalendar: () -> Unit,
    onMedia: () -> Unit,
    onAppearance: () -> Unit,
    onSecurity: () -> Unit,
    onTags: () -> Unit,
    onBackup: () -> Unit,
    onExportText: () -> Unit,
    onInstallUpdate: () -> Unit,
    onShare: () -> Unit,
    onAbout: () -> Unit,
) {
    ModalDrawerSheet(drawerContainerColor = CangxiaBackground) {
        Text("仓匣 · 我的日记", style = MaterialTheme.typography.titleLarge, color = CangxiaInk, modifier = Modifier.padding(horizontal = 24.dp, vertical = 24.dp))
        NavigationDrawerItem(label = { Text("全部记录") }, selected = allNotesSelected, onClick = onAllNotes, modifier = Modifier.padding(horizontal = 12.dp))
        NavigationDrawerItem(label = { Text("日历") }, selected = false, onClick = onCalendar, modifier = Modifier.padding(horizontal = 12.dp))
        NavigationDrawerItem(label = { Text("媒体") }, selected = mediaSelected, onClick = onMedia, modifier = Modifier.padding(horizontal = 12.dp))
        NavigationDrawerItem(label = { Text("界面颜色") }, selected = false, onClick = onAppearance, modifier = Modifier.padding(horizontal = 12.dp))
        NavigationDrawerItem(label = { Text("日记锁") }, selected = false, onClick = onSecurity, modifier = Modifier.padding(horizontal = 12.dp))
        NavigationDrawerItem(label = { Text("标签管理") }, selected = false, onClick = onTags, modifier = Modifier.padding(horizontal = 12.dp))
        NavigationDrawerItem(label = { Text("备份与恢复") }, selected = false, onClick = onBackup, modifier = Modifier.padding(horizontal = 12.dp))
        NavigationDrawerItem(label = { Text("另存为文本文件") }, selected = false, onClick = onExportText, modifier = Modifier.padding(horizontal = 12.dp))
        NavigationDrawerItem(label = { Text("安装更新包") }, selected = false, onClick = onInstallUpdate, modifier = Modifier.padding(horizontal = 12.dp))
        NavigationDrawerItem(label = { Text("分享应用程序") }, selected = false, onClick = onShare, modifier = Modifier.padding(horizontal = 12.dp))
        NavigationDrawerItem(label = { Text("设置 / 关于") }, selected = false, onClick = onAbout, modifier = Modifier.padding(horizontal = 12.dp))
    }
}
