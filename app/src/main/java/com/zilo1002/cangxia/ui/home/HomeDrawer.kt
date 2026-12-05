package com.zilo1002.cangxia.ui.home

import com.zilo1002.cangxia.util.tr

import com.zilo1002.cangxia.R

import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.verticalScroll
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
    onTrash: () -> Unit = {},
    onExportText: () -> Unit,
    onShare: () -> Unit,
    onAbout: () -> Unit,
) {
    ModalDrawerSheet(drawerContainerColor = CangxiaBackground) {
        // 1.8.0: more entries than fit on short screens, so the drawer scrolls.
        androidx.compose.foundation.layout.Column(
            Modifier.verticalScroll(androidx.compose.foundation.rememberScrollState()).padding(bottom = 16.dp),
        ) {
        Text(tr(R.string.drawer_title), style = MaterialTheme.typography.titleLarge, color = CangxiaInk, modifier = Modifier.padding(horizontal = 24.dp, vertical = 24.dp))
        NavigationDrawerItem(label = { Text(tr(R.string.drawer_all)) }, selected = allNotesSelected, onClick = onAllNotes, modifier = Modifier.padding(horizontal = 12.dp))
        NavigationDrawerItem(label = { Text(tr(R.string.calendar_title)) }, selected = false, onClick = onCalendar, modifier = Modifier.padding(horizontal = 12.dp))
        NavigationDrawerItem(label = { Text(tr(R.string.drawer_media)) }, selected = mediaSelected, onClick = onMedia, modifier = Modifier.padding(horizontal = 12.dp))
        NavigationDrawerItem(label = { Text(tr(R.string.settings_appearance)) }, selected = false, onClick = onAppearance, modifier = Modifier.padding(horizontal = 12.dp))
        NavigationDrawerItem(label = { Text(tr(R.string.settings_diary_lock)) }, selected = false, onClick = onSecurity, modifier = Modifier.padding(horizontal = 12.dp))
        NavigationDrawerItem(label = { Text(tr(R.string.tags_manage)) }, selected = false, onClick = onTags, modifier = Modifier.padding(horizontal = 12.dp))
        NavigationDrawerItem(label = { Text(tr(R.string.trash_title)) }, selected = false, onClick = onTrash, modifier = Modifier.padding(horizontal = 12.dp))
        NavigationDrawerItem(label = { Text(tr(R.string.backup_title)) }, selected = false, onClick = onBackup, modifier = Modifier.padding(horizontal = 12.dp))
        NavigationDrawerItem(label = { Text(tr(R.string.drawer_export_text)) }, selected = false, onClick = onExportText, modifier = Modifier.padding(horizontal = 12.dp))
        NavigationDrawerItem(label = { Text(tr(R.string.drawer_share)) }, selected = false, onClick = onShare, modifier = Modifier.padding(horizontal = 12.dp))
        NavigationDrawerItem(label = { Text(tr(R.string.about_title)) }, selected = false, onClick = onAbout, modifier = Modifier.padding(horizontal = 12.dp))
        }
    }
}
