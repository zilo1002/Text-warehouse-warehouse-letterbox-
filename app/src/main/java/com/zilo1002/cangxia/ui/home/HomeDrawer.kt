package com.zilo1002.cangxia.ui.home

import com.zilo1002.cangxia.util.tr

import com.zilo1002.cangxia.R

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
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
import com.zilo1002.cangxia.ui.theme.CangxiaPalettes
import com.zilo1002.cangxia.ui.theme.ThemeText

/** Drawer entries (1.8.8: 另存为文本文件 removed; 备份与恢复 covers it). Backup lives in one place: 备份与恢复 opens a dialog with export, restore and auto backup. */
@Composable
internal fun HomeDrawerContent(
    allNotesSelected: Boolean,
    mediaSelected: Boolean,
    onAllNotes: () -> Unit,
    onCalendar: () -> Unit,
    onMedia: () -> Unit,
    onAppearance: () -> Unit,
    /** 2.2.9 开屏动画. */
    onSplash: () -> Unit = {},
    onSecurity: () -> Unit,
    onTags: () -> Unit,
    onBackup: () -> Unit,
    /** 2.3.0 使用手册. */
    onManual: () -> Unit = {},
    onTrash: () -> Unit = {},
    /** 2.2.9 清理缓存. */
    onClearCache: () -> Unit = {},
    onShare: () -> Unit,
    onAbout: () -> Unit,
    /** 2.5.1.1: same newer-version dot, on the 「关于仓匣」 entry. */
    showUpdateRedDot: Boolean = false,
) {
    ModalDrawerSheet(drawerContainerColor = CangxiaBackground) {
        // 1.8.8: the title stays fixed at the top; only the entries below it scroll (1.8.0).
        ThemeText(tr(R.string.drawer_title), style = MaterialTheme.typography.titleLarge, color = CangxiaInk, modifier = Modifier.padding(horizontal = 24.dp, vertical = 24.dp), backgroundForOutline = CangxiaBackground, chosenOutline = CangxiaPalettes.current.outlineColor)
        androidx.compose.foundation.layout.Column(
            Modifier.weight(1f, fill = false).verticalScroll(androidx.compose.foundation.rememberScrollState()).padding(bottom = 16.dp),
        ) {
        NavigationDrawerItem(label = { ThemeText(tr(R.string.drawer_all), backgroundForOutline = MaterialTheme.colorScheme.secondaryContainer, chosenOutline = CangxiaPalettes.current.outlineColor) }, selected = allNotesSelected, onClick = onAllNotes, modifier = Modifier.padding(horizontal = 12.dp))
        NavigationDrawerItem(label = { ThemeText(tr(R.string.calendar_title), backgroundForOutline = CangxiaBackground, chosenOutline = CangxiaPalettes.current.outlineColor) }, selected = false, onClick = onCalendar, modifier = Modifier.padding(horizontal = 12.dp))
        NavigationDrawerItem(label = { ThemeText(tr(R.string.drawer_media), backgroundForOutline = MaterialTheme.colorScheme.secondaryContainer, chosenOutline = CangxiaPalettes.current.outlineColor) }, selected = mediaSelected, onClick = onMedia, modifier = Modifier.padding(horizontal = 12.dp))
        NavigationDrawerItem(label = { ThemeText(tr(R.string.settings_appearance), backgroundForOutline = CangxiaBackground, chosenOutline = CangxiaPalettes.current.outlineColor) }, selected = false, onClick = onAppearance, modifier = Modifier.padding(horizontal = 12.dp))
        NavigationDrawerItem(label = { ThemeText(tr(R.string.splash_title), backgroundForOutline = CangxiaBackground, chosenOutline = CangxiaPalettes.current.outlineColor) }, selected = false, onClick = onSplash, modifier = Modifier.padding(horizontal = 12.dp))
        NavigationDrawerItem(label = { ThemeText(tr(R.string.settings_diary_lock), backgroundForOutline = CangxiaBackground, chosenOutline = CangxiaPalettes.current.outlineColor) }, selected = false, onClick = onSecurity, modifier = Modifier.padding(horizontal = 12.dp))
        NavigationDrawerItem(label = { ThemeText(tr(R.string.tags_manage), backgroundForOutline = CangxiaBackground, chosenOutline = CangxiaPalettes.current.outlineColor) }, selected = false, onClick = onTags, modifier = Modifier.padding(horizontal = 12.dp))
        NavigationDrawerItem(label = { ThemeText(tr(R.string.trash_title), backgroundForOutline = CangxiaBackground, chosenOutline = CangxiaPalettes.current.outlineColor) }, selected = false, onClick = onTrash, modifier = Modifier.padding(horizontal = 12.dp))
        NavigationDrawerItem(label = { ThemeText(tr(R.string.manual_title), backgroundForOutline = CangxiaBackground, chosenOutline = CangxiaPalettes.current.outlineColor) }, selected = false, onClick = onManual, modifier = Modifier.padding(horizontal = 12.dp))
        NavigationDrawerItem(label = { ThemeText(tr(R.string.backup_title), backgroundForOutline = CangxiaBackground, chosenOutline = CangxiaPalettes.current.outlineColor) }, selected = false, onClick = onBackup, modifier = Modifier.padding(horizontal = 12.dp))
        NavigationDrawerItem(label = { ThemeText(tr(R.string.clear_cache), backgroundForOutline = CangxiaBackground, chosenOutline = CangxiaPalettes.current.outlineColor) }, selected = false, onClick = onClearCache, modifier = Modifier.padding(horizontal = 12.dp))
        NavigationDrawerItem(label = { ThemeText(tr(R.string.drawer_share), backgroundForOutline = CangxiaBackground, chosenOutline = CangxiaPalettes.current.outlineColor) }, selected = false, onClick = onShare, modifier = Modifier.padding(horizontal = 12.dp))
        NavigationDrawerItem(
            label = { ThemeText(tr(R.string.about_title), backgroundForOutline = CangxiaBackground, chosenOutline = CangxiaPalettes.current.outlineColor) },
            selected = false,
            onClick = onAbout,
            modifier = Modifier.padding(horizontal = 12.dp),
            badge = {
                if (showUpdateRedDot) {
                    androidx.compose.foundation.layout.Box(
                        Modifier.size(9.dp).background(
                            androidx.compose.ui.graphics.Color(0xFFD92D20),
                            androidx.compose.foundation.shape.CircleShape,
                        ),
                    )
                }
            },
        )
        }
    }
}
