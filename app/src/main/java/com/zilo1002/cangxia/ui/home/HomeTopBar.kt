package com.zilo1002.cangxia.ui.home

import com.zilo1002.cangxia.util.trPlural

import com.zilo1002.cangxia.util.tr

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.DriveFileMove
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
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.zilo1002.cangxia.R
import com.zilo1002.cangxia.ui.theme.CangxiaBorder
import com.zilo1002.cangxia.ui.theme.CangxiaInk
import com.zilo1002.cangxia.ui.theme.CangxiaInkOnThemeBackdrop
import com.zilo1002.cangxia.ui.theme.CangxiaMuted
import com.zilo1002.cangxia.ui.theme.CangxiaPaper
import com.zilo1002.cangxia.ui.theme.CangxiaPalettes
import com.zilo1002.cangxia.ui.theme.isPaperMinimal
import com.zilo1002.cangxia.ui.theme.ThemeText
import com.zilo1002.cangxia.ui.theme.UserTheme
import androidx.compose.ui.unit.sp
import androidx.compose.material.icons.filled.Menu
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.SearchOff
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.TextButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material.icons.filled.CheckBox
import androidx.compose.material.icons.filled.CheckBoxOutlineBlank
import androidx.compose.material.icons.filled.VerticalSplit
import androidx.compose.material.icons.filled.Check
import com.zilo1002.cangxia.ui.adaptive.readableWidth

@Composable
internal fun HomeTopBar(
    onOpenDrawer: () -> Unit,
    searchOpen: Boolean,
    onToggleSearch: () -> Unit,
    query: String,
    onQueryChange: (String) -> Unit,
    onCalendarClick: () -> Unit,
    momentsViewActive: Boolean = false,
    momentsDynamicBackgroundEnabled: Boolean = false,
    onMomentsDynamicBackgroundChange: (Boolean) -> Unit = {},
    mindMapGrouping: String,
    /** 2.2.4 排序: the current order and a new choice from the 排序 popup. */
    homeSort: HomeSort,
    homeGroup: HomeGroup,
    onViewModeChange: (String) -> Unit,
    onToggleMindMapGrouping: () -> Unit,
    onSortChange: (HomeSort) -> Unit,
    onGroupChange: (HomeGroup) -> Unit,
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
    /** 2.4.9.7 方案 A: dynamic month/count line under the big title; shown only in 纸笺极简. */
    paperMinimalSubtitle: String? = null,
    /** 2.5.1.1: a newer version was discovered and the installed app is still older — dot on the ☰ button. */
    showUpdateRedDot: Boolean = false,
    /** While the profile drawer header overlays this row, hide actions underneath its name/avatar. */
    drawerOpen: Boolean = false,
    /** 2.5.1.7: 笔记跨仓移动 (selection bar). */
    onMoveSelected: () -> Unit = {},
) {
    var menuExpanded by remember { mutableStateOf(false) }
    var sortOpen by remember { mutableStateOf(false) }
    var groupOpen by remember { mutableStateOf(false) }
    Column(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 8.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box {
                IconButton(onClick = onOpenDrawer) {
                    // 2.4.9.9: this row sits on the theme backdrop (+ user picture), not on a paper card.
                    Icon(Icons.Default.Menu, contentDescription = tr(R.string.open_menu), tint = CangxiaInkOnThemeBackdrop)
                }
                if (showUpdateRedDot) {
                    Box(
                        Modifier.align(Alignment.TopEnd).padding(top = 10.dp, end = 10.dp).size(9.dp)
                            .background(androidx.compose.ui.graphics.Color(0xFFD92D20), androidx.compose.foundation.shape.CircleShape),
                    )
                }
            }
            // 2.4.9.7 方案 A: 纸笺极简 brings the 32sp serif title + month/count line; other themes keep the 28sp title alone.
            val paperMinimal = CangxiaPalettes.current.isPaperMinimal
            Column(modifier = Modifier.padding(start = 8.dp)) {
                ThemeText(
                    text = stringResource(R.string.home_title),
                    style = if (paperMinimal) MaterialTheme.typography.displaySmall.copy(fontSize = 32.sp, lineHeight = 36.sp) else MaterialTheme.typography.displaySmall,
                    color = CangxiaInkOnThemeBackdrop,
                    backgroundsForOutline = UserTheme.currentBackdropOutlineGrounds(),
                    chosenOutline = CangxiaPalettes.current.outlineColor,
                )
                if (paperMinimal && paperMinimalSubtitle != null) {
                    ThemeText(
                        text = paperMinimalSubtitle,
                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = androidx.compose.ui.text.font.FontWeight.Normal),
                        color = CangxiaMuted,
                        maxLines = 1,
                        backgroundsForOutline = UserTheme.currentBackdropOutlineGrounds(),
                        chosenOutline = CangxiaPalettes.current.outlineColor,
                    )
                }
            }
            if (!drawerOpen) {
                Spacer(modifier = Modifier.weight(1f))
                if (!momentsViewActive) {
                    IconButton(onClick = onToggleSearch) {
                        Icon(
                            if (searchOpen) Icons.Default.SearchOff else Icons.Default.Search,
                            contentDescription = if (searchOpen) tr(R.string.search_close) else tr(R.string.search),
                            tint = CangxiaInkOnThemeBackdrop,
                        )
                    }
                    IconButton(onClick = onCalendarClick) {
                        Icon(
                            Icons.Default.CalendarMonth,
                            contentDescription = stringResource(R.string.calendar_title),
                            tint = CangxiaInkOnThemeBackdrop,
                        )
                    }
                }
                Box {
                    IconButton(onClick = { menuExpanded = true }) {
                        Icon(
                            if (momentsViewActive) Icons.Default.Settings else Icons.Default.MoreVert,
                            contentDescription = tr(if (momentsViewActive) R.string.moments_settings else R.string.more_options),
                            tint = CangxiaInkOnThemeBackdrop,
                        )
                    }
                    DropdownMenu(expanded = menuExpanded, onDismissRequest = { menuExpanded = false },
                                containerColor = com.zilo1002.cangxia.ui.theme.themeMenuSurfaceColor(com.zilo1002.cangxia.ui.theme.CangxiaPalettes.current),
                                tonalElevation = 0.dp,
                    ) {
                    // 2.4.2: the menu grew long (view modes + sort + grouping); cap its height and let it scroll.
                    Column(
                        modifier = Modifier
                            .heightIn(max = (LocalConfiguration.current.screenHeightDp * 0.72f).dp)
                            .verticalScroll(rememberScrollState()),
                    ) {
                        if (momentsViewActive) {
                            Row(
                                modifier = Modifier.fillMaxWidth()
                                    .clickable { onMomentsDynamicBackgroundChange(!momentsDynamicBackgroundEnabled) }
                                    .padding(horizontal = 16.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                ThemeText(
                                    tr(R.string.moments_dynamic_background),
                                    modifier = Modifier.weight(1f),
                                    backgroundForOutline = com.zilo1002.cangxia.ui.theme.themeMenuSurfaceColor(com.zilo1002.cangxia.ui.theme.CangxiaPalettes.current),
                                    chosenOutline = CangxiaPalettes.current.outlineColor,
                                )
                                Switch(checked = momentsDynamicBackgroundEnabled, onCheckedChange = null)
                            }
                            HorizontalDivider()
                        }
                        if (twoPaneToggleVisible) {
                            // Wide windows only (tablet, unfolded phone): list + reader side by side, or the list alone.
                            DropdownMenuItem(
                                text = { ThemeText(tr(R.string.two_pane), backgroundForOutline = com.zilo1002.cangxia.ui.theme.themeMenuSurfaceColor(com.zilo1002.cangxia.ui.theme.CangxiaPalettes.current), chosenOutline = CangxiaPalettes.current.outlineColor) },
                                leadingIcon = { Icon(Icons.Default.VerticalSplit, contentDescription = null) },
                                trailingIcon = {
                                    Icon(
                                        if (twoPaneEnabled) Icons.Default.CheckBox else Icons.Default.CheckBoxOutlineBlank,
                                        contentDescription = if (twoPaneEnabled) tr(R.string.two_pane_on_cd) else tr(R.string.two_pane_off_cd),
                                    )
                                },
                                onClick = { onTwoPaneChange(!twoPaneEnabled); menuExpanded = false },
                            )
                            HorizontalDivider()
                        }
                        DropdownMenuItem(text = { ThemeText(tr(R.string.view_list), backgroundForOutline = com.zilo1002.cangxia.ui.theme.themeMenuSurfaceColor(com.zilo1002.cangxia.ui.theme.CangxiaPalettes.current), chosenOutline = CangxiaPalettes.current.outlineColor) }, onClick = { onViewModeChange("list"); menuExpanded = false })
                        DropdownMenuItem(text = { ThemeText(tr(R.string.view_grid), backgroundForOutline = com.zilo1002.cangxia.ui.theme.themeMenuSurfaceColor(com.zilo1002.cangxia.ui.theme.CangxiaPalettes.current), chosenOutline = CangxiaPalettes.current.outlineColor) }, onClick = { onViewModeChange(HomeViewMode.GRID); menuExpanded = false })
                        DropdownMenuItem(text = { ThemeText(tr(R.string.view_waterfall), backgroundForOutline = com.zilo1002.cangxia.ui.theme.themeMenuSurfaceColor(com.zilo1002.cangxia.ui.theme.CangxiaPalettes.current), chosenOutline = CangxiaPalettes.current.outlineColor) }, onClick = { onViewModeChange(HomeViewMode.WATERFALL); menuExpanded = false })
                        DropdownMenuItem(text = { ThemeText(tr(R.string.view_cards), backgroundForOutline = com.zilo1002.cangxia.ui.theme.themeMenuSurfaceColor(com.zilo1002.cangxia.ui.theme.CangxiaPalettes.current), chosenOutline = CangxiaPalettes.current.outlineColor) }, onClick = { onViewModeChange(HomeViewMode.CARDS); menuExpanded = false })
                        DropdownMenuItem(text = { ThemeText(tr(R.string.view_table), backgroundForOutline = com.zilo1002.cangxia.ui.theme.themeMenuSurfaceColor(com.zilo1002.cangxia.ui.theme.CangxiaPalettes.current), chosenOutline = CangxiaPalettes.current.outlineColor) }, onClick = { onViewModeChange(HomeViewMode.TABLE); menuExpanded = false })
                        DropdownMenuItem(text = { ThemeText(tr(R.string.view_feed), backgroundForOutline = com.zilo1002.cangxia.ui.theme.themeMenuSurfaceColor(com.zilo1002.cangxia.ui.theme.CangxiaPalettes.current), chosenOutline = CangxiaPalettes.current.outlineColor) }, onClick = { onViewModeChange(HomeViewMode.FEED); menuExpanded = false })
                        DropdownMenuItem(text = { ThemeText(tr(R.string.view_moments), backgroundForOutline = com.zilo1002.cangxia.ui.theme.themeMenuSurfaceColor(com.zilo1002.cangxia.ui.theme.CangxiaPalettes.current), chosenOutline = CangxiaPalettes.current.outlineColor) }, onClick = { onViewModeChange(HomeViewMode.MOMENTS); menuExpanded = false })
                        DropdownMenuItem(text = { ThemeText(tr(R.string.view_timeline), backgroundForOutline = com.zilo1002.cangxia.ui.theme.themeMenuSurfaceColor(com.zilo1002.cangxia.ui.theme.CangxiaPalettes.current), chosenOutline = CangxiaPalettes.current.outlineColor) }, onClick = { onViewModeChange("timeline"); menuExpanded = false })
                        DropdownMenuItem(text = { ThemeText(if (mindMapGrouping == "tag") tr(R.string.view_mindmap_tag) else tr(R.string.view_mindmap_time), backgroundForOutline = com.zilo1002.cangxia.ui.theme.themeMenuSurfaceColor(com.zilo1002.cangxia.ui.theme.CangxiaPalettes.current), chosenOutline = CangxiaPalettes.current.outlineColor) }, onClick = { onViewModeChange("mindmap"); menuExpanded = false })
                        DropdownMenuItem(text = { ThemeText(if (mindMapGrouping == "tag") tr(R.string.mindmap_branch_tag) else tr(R.string.mindmap_branch_time), backgroundForOutline = com.zilo1002.cangxia.ui.theme.themeMenuSurfaceColor(com.zilo1002.cangxia.ui.theme.CangxiaPalettes.current), chosenOutline = CangxiaPalettes.current.outlineColor) }, onClick = { onToggleMindMapGrouping(); onViewModeChange("mindmap"); menuExpanded = false })
                        DropdownMenuItem(text = { ThemeText(tr(letterStackModeLabel(LetterStackMode.DRAW)), backgroundForOutline = com.zilo1002.cangxia.ui.theme.themeMenuSurfaceColor(com.zilo1002.cangxia.ui.theme.CangxiaPalettes.current), chosenOutline = CangxiaPalettes.current.outlineColor) }, onClick = { onViewModeChange(HomeViewMode.DRAW); menuExpanded = false })
                        DropdownMenuItem(text = { ThemeText(tr(letterStackModeLabel(LetterStackMode.PILE)), backgroundForOutline = com.zilo1002.cangxia.ui.theme.themeMenuSurfaceColor(com.zilo1002.cangxia.ui.theme.CangxiaPalettes.current), chosenOutline = CangxiaPalettes.current.outlineColor) }, onClick = { onViewModeChange(HomeViewMode.PILE); menuExpanded = false })
                        // 2.2.4 sort / 2.4.1 grouping: the last items open their small popups.
                        DropdownMenuItem(text = { ThemeText(tr(R.string.sort_title), backgroundForOutline = com.zilo1002.cangxia.ui.theme.themeMenuSurfaceColor(com.zilo1002.cangxia.ui.theme.CangxiaPalettes.current), chosenOutline = CangxiaPalettes.current.outlineColor) }, onClick = { menuExpanded = false; sortOpen = true })
                        DropdownMenuItem(text = { ThemeText(tr(R.string.group_title), backgroundForOutline = com.zilo1002.cangxia.ui.theme.themeMenuSurfaceColor(com.zilo1002.cangxia.ui.theme.CangxiaPalettes.current), chosenOutline = CangxiaPalettes.current.outlineColor) }, onClick = { menuExpanded = false; groupOpen = true })
                    }
                }
                HomeSortMenu(expanded = sortOpen, current = homeSort, onDismiss = { sortOpen = false }, onPick = { onSortChange(it); sortOpen = false })
                HomeGroupMenu(expanded = groupOpen, current = homeGroup, onDismiss = { groupOpen = false }, onPick = { onGroupChange(it); groupOpen = false })
            }
            }
        }
        if (searchOpen) {
            OutlinedTextField(
                value = query,
                onValueChange = onQueryChange,
                modifier = Modifier.readableWidth().padding(horizontal = 16.dp, vertical = 4.dp),
                singleLine = true,
                label = { ThemeText(tr(R.string.search_hint), backgroundsForOutline = UserTheme.currentBackdropOutlineGrounds(), chosenOutline = CangxiaPalettes.current.outlineColor) },
                trailingIcon = if (query.isNotEmpty()) {
                    { IconButton(onClick = { onQueryChange("") }) { Icon(Icons.Default.Close, contentDescription = tr(R.string.search_clear)) } }
                } else null,
            )
        }
        if (selectionMode) {
            Row(Modifier.fillMaxWidth().padding(horizontal = 12.dp), verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = onExitSelection) {
                    Icon(Icons.Default.Close, contentDescription = tr(R.string.exit_selection), tint = CangxiaInkOnThemeBackdrop)
                }
                ThemeText(trPlural(R.plurals.selected_count, selectedCount), modifier = Modifier.weight(1f), color = CangxiaInkOnThemeBackdrop, backgroundsForOutline = UserTheme.currentBackdropOutlineGrounds(), chosenOutline = CangxiaPalettes.current.outlineColor)
                androidx.compose.material3.TextButton(onClick = onToggleSelectAll) { ThemeText(if (allCandidatesSelected) tr(R.string.deselect_all) else tr(R.string.select_all), backgroundsForOutline = UserTheme.currentBackdropOutlineGrounds(), chosenOutline = CangxiaPalettes.current.outlineColor) }
                IconButton(onClick = onMoveSelected) {
                    Icon(Icons.Default.DriveFileMove, contentDescription = tr(R.string.warehouse_move_to), tint = CangxiaInkOnThemeBackdrop)
                }
                IconButton(onClick = onDeleteSelected) {
                    Icon(Icons.Default.Delete, contentDescription = tr(R.string.delete_selected), tint = MaterialTheme.colorScheme.error)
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

/** 2.2.4 排序: two small headed groups, 常规 and 时间, a tick beside the order in use. */
@Composable
internal fun HomeSortMenu(expanded: Boolean, current: HomeSort, onDismiss: () -> Unit, onPick: (HomeSort) -> Unit) {
    DropdownMenu(expanded = expanded, onDismissRequest = onDismiss,
                                containerColor = com.zilo1002.cangxia.ui.theme.themeMenuSurfaceColor(com.zilo1002.cangxia.ui.theme.CangxiaPalettes.current),
                                tonalElevation = 0.dp,
                    ) {
        listOf(R.string.sort_section_general to false, R.string.sort_section_time to true).forEachIndexed { i, (header, time) ->
            if (i > 0) HorizontalDivider(Modifier.padding(vertical = 4.dp))
            ThemeText(
                tr(header),
                style = MaterialTheme.typography.labelMedium,
                color = CangxiaMuted,
                modifier = Modifier.padding(start = 16.dp, end = 16.dp, top = 6.dp, bottom = 2.dp),
                backgroundForOutline = com.zilo1002.cangxia.ui.theme.themeMenuSurfaceColor(com.zilo1002.cangxia.ui.theme.CangxiaPalettes.current),
                chosenOutline = CangxiaPalettes.current.outlineColor,
            )
            HomeSort.entries.filter { it.time == time }.forEach { option ->
                val chosen = option == current
                DropdownMenuItem(
                    text = { ThemeText(tr(option.labelRes), color = CangxiaInk, backgroundForOutline = com.zilo1002.cangxia.ui.theme.themeMenuSurfaceColor(com.zilo1002.cangxia.ui.theme.CangxiaPalettes.current), chosenOutline = CangxiaPalettes.current.outlineColor) },
                    trailingIcon = if (chosen) {
                        { Icon(Icons.Default.Check, contentDescription = tr(R.string.sort_current_cd), tint = com.zilo1002.cangxia.ui.theme.CangxiaAccentDark) }
                    } else null,
                    onClick = { onPick(option) },
                )
            }
        }
    }
}

/** 2.4.1 grouping: one plain list (no grouping / by year / by month / by day / by tag), a tick beside the choice in use. */
@Composable
internal fun HomeGroupMenu(expanded: Boolean, current: HomeGroup, onDismiss: () -> Unit, onPick: (HomeGroup) -> Unit) {
    DropdownMenu(expanded = expanded, onDismissRequest = onDismiss,
                                containerColor = com.zilo1002.cangxia.ui.theme.themeMenuSurfaceColor(com.zilo1002.cangxia.ui.theme.CangxiaPalettes.current),
                                tonalElevation = 0.dp,
                    ) {
        HomeGroup.entries.forEach { option ->
            val chosen = option == current
            DropdownMenuItem(
                text = { ThemeText(tr(option.labelRes), color = CangxiaInk, backgroundForOutline = com.zilo1002.cangxia.ui.theme.themeMenuSurfaceColor(com.zilo1002.cangxia.ui.theme.CangxiaPalettes.current), chosenOutline = CangxiaPalettes.current.outlineColor) },
                trailingIcon = if (chosen) {
                    { Icon(Icons.Default.Check, contentDescription = tr(R.string.group_current_cd), tint = com.zilo1002.cangxia.ui.theme.CangxiaAccentDark) }
                } else null,
                onClick = { onPick(option) },
            )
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
            ThemeText(tr(R.string.update_banner, versionName), style = MaterialTheme.typography.bodySmall, color = CangxiaInk, modifier = Modifier.weight(1f), backgroundForOutline = CangxiaPaper, chosenOutline = CangxiaPalettes.current.outlineColor)
            androidx.compose.material3.TextButton(onClick = onOpen) { ThemeText(tr(R.string.update_banner_install), backgroundForOutline = CangxiaPaper, chosenOutline = CangxiaPalettes.current.outlineColor) }
            IconButton(onClick = onDismiss) {
                Icon(Icons.Default.Close, contentDescription = tr(R.string.dismiss_hint), tint = CangxiaMuted)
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
            ThemeText(
                tr(R.string.backup_reminder),
                style = MaterialTheme.typography.bodySmall,
                color = CangxiaInk,
                modifier = Modifier.weight(1f),
                backgroundForOutline = CangxiaPaper,
                chosenOutline = CangxiaPalettes.current.outlineColor,
            )
            androidx.compose.material3.TextButton(onClick = onBackup) { ThemeText(tr(R.string.backup_reminder_action), backgroundForOutline = CangxiaPaper, chosenOutline = CangxiaPalettes.current.outlineColor) }
            IconButton(onClick = onDismiss) {
                Icon(Icons.Default.Close, contentDescription = tr(R.string.backup_reminder_later), tint = CangxiaMuted)
            }
        }
    }
}
