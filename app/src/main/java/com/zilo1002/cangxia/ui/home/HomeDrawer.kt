package com.zilo1002.cangxia.ui.home

import com.zilo1002.cangxia.util.tr

import com.zilo1002.cangxia.R

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KeyboardArrowRight
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ModalDrawerSheet
import androidx.compose.material3.NavigationDrawerItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.zilo1002.cangxia.data.Warehouse
import com.zilo1002.cangxia.data.Note
import com.zilo1002.cangxia.data.WarehouseTree
import com.zilo1002.cangxia.ui.theme.CangxiaBackground
import com.zilo1002.cangxia.ui.theme.CangxiaInk
import com.zilo1002.cangxia.ui.theme.CangxiaMuted
import com.zilo1002.cangxia.ui.theme.CangxiaPalettes
import com.zilo1002.cangxia.ui.theme.ThemeText
import com.zilo1002.cangxia.ui.theme.themeMenuSurfaceColor

/** Drawer entries (1.8.8: 另存为文本文件 removed; 备份与恢复 covers it). Backup lives in one place: 备份与恢复 opens a dialog with export, restore and auto backup. */
/**
 * 2.5.1.7: 抽屉顶上改「仓匣📮」(只改抽屉这一处, 主题预览里的旧标题不变),
 * 下面改「日记✉️」: 点开展开 全部记录 / 新建邮仓 / 已有邮仓.
 * 一级邮仓可展开并新建二级邮仓 (最多两级); 全部记录下不建仓、不可改名删.
 */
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
    /** 2.5.1.7 邮仓 (默认空 = 旧调用不变). */
    warehouses: List<Warehouse> = emptyList(),
    notes: List<Note> = emptyList(),
    selectedWarehouseId: Long = 0L,
    onOpenNote: (Note) -> Unit = {},
    onNewDiary: (Long) -> Unit = {},
    onSelectWarehouse: (Long) -> Unit = {},
    onNewWarehouse: (Long) -> Unit = {},
    onRenameWarehouse: (Warehouse) -> Unit = {},
    onDeleteWarehouse: (Warehouse) -> Unit = {},
    signature: String = "",
    avatarFileName: String? = null,
    onAvatarClick: (() -> Unit)? = null,
) {
    var diaryExpanded by remember { mutableStateOf(false) }
    var expandedIds by remember { mutableStateOf<Set<Long>>(emptySet()) }
    ModalDrawerSheet(drawerContainerColor = themeMenuSurfaceColor(CangxiaPalettes.current)) {
        // 1.8.8: the title stays fixed at the top; only the entries below it scroll (1.8.0).
        val title = tr(R.string.drawer_title_postal).replace("📮", if (notes.isEmpty()) "📭" else "📬")
        Row(
            Modifier.fillMaxWidth().padding(start = 24.dp, end = 20.dp, top = 18.dp, bottom = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            DrawerThemeText(
                title, modifier = Modifier.weight(1f),
                style = MaterialTheme.typography.titleLarge, color = CangxiaInk,
                backgroundForOutline = themeMenuSurfaceColor(CangxiaPalettes.current),
                chosenOutline = CangxiaPalettes.current.outlineColor,
            )
            if (signature.isNotBlank()) {
                DrawerThemeText(
                    signature, modifier = Modifier.widthIn(max = 96.dp),
                    style = MaterialTheme.typography.titleSmall, color = CangxiaInk,
                    backgroundForOutline = themeMenuSurfaceColor(CangxiaPalettes.current),
                    chosenOutline = CangxiaPalettes.current.outlineColor,
                    maxLines = 1, overflow = TextOverflow.Ellipsis,
                )
                androidx.compose.foundation.layout.Spacer(Modifier.size(8.dp))
            }
            ProfileAvatar(author = signature, fileName = avatarFileName, size = 52.dp, onClick = onAvatarClick)
        }
        androidx.compose.foundation.layout.Column(
            Modifier.weight(1f, fill = false).verticalScroll(androidx.compose.foundation.rememberScrollState()).padding(bottom = 16.dp),
        ) {
        NavigationDrawerItem(
            label = { DrawerThemeText(tr(R.string.drawer_diary), backgroundForOutline = MaterialTheme.colorScheme.secondaryContainer, chosenOutline = CangxiaPalettes.current.outlineColor) },
            selected = selectedWarehouseId == 0L,
            onClick = { diaryExpanded = !diaryExpanded },
            modifier = Modifier.padding(horizontal = 12.dp),
            icon = {
                Icon(
                    if (diaryExpanded) Icons.Default.KeyboardArrowDown else Icons.Default.KeyboardArrowRight,
                    contentDescription = null, tint = CangxiaMuted,
                )
            },
        )
        if (diaryExpanded) {
            // 2.5.1.8: 「全部记录」不要选中药丸/阴影块——它与父级「日记✉️」共用同一条 selected 条件时会
            // 叠出两层 secondaryContainer 药丸; 这里只去子级这层 (selected=false, 平底), 字色仍按
            // 是否选中该仓: 选中用墨色、未选中用 muted。父级保留它自己的展开/选中指示。
            NavigationDrawerItem(
                label = {
                    DrawerThemeText(
                        tr(R.string.drawer_all),
                        color = CangxiaInk,
                        backgroundForOutline = themeMenuSurfaceColor(CangxiaPalettes.current),
                        chosenOutline = CangxiaPalettes.current.outlineColor,
                    )
                },
                selected = false, onClick = onAllNotes, modifier = Modifier.padding(horizontal = 12.dp),
            )
            WarehouseTree.childrenOf(warehouses, 0L).forEach { level1 ->
                val expanded = level1.id in expandedIds
                WarehouseDrawerRow(
                    name = level1.name,
                    selected = selectedWarehouseId == level1.id,
                    indentDp = 12,
                    onClick = { onSelectWarehouse(level1.id) },
                    onRename = { onRenameWarehouse(level1) },
                    onDelete = { onDeleteWarehouse(level1) },
                    trailing = {
                        IconButton(onClick = { expandedIds = if (expanded) expandedIds - level1.id else expandedIds + level1.id }) {
                            Icon(if (expanded) Icons.Default.KeyboardArrowDown else Icons.Default.KeyboardArrowRight, contentDescription = null, tint = CangxiaMuted)
                        }
                    },
                )
                if (expanded) {
                    val level1Notes = notes.filter { it.warehouseId == level1.id }
                    level1Notes.forEach { note ->
                        NavigationDrawerItem(
                            label = { DrawerThemeText("✉️ " + note.title.ifBlank { tr(R.string.untitled_short) }, backgroundForOutline = themeMenuSurfaceColor(CangxiaPalettes.current), chosenOutline = CangxiaPalettes.current.outlineColor, maxLines = 1) },
                            selected = false, onClick = { onOpenNote(note) },
                            modifier = Modifier.padding(start = 36.dp, end = 12.dp),
                        )
                    }
                    if (level1Notes.isEmpty()) {
                        NavigationDrawerItem(
                            label = { DrawerThemeText(tr(R.string.warehouse_new_note), backgroundForOutline = themeMenuSurfaceColor(CangxiaPalettes.current), chosenOutline = CangxiaPalettes.current.outlineColor) },
                            selected = false, onClick = { onNewDiary(level1.id) },
                            modifier = Modifier.padding(start = 36.dp, end = 12.dp),
                            icon = { Icon(Icons.Default.Add, contentDescription = null, tint = CangxiaMuted) },
                        )
                    }
                    WarehouseTree.childrenOf(warehouses, level1.id).forEach { level2 ->
                        val childExpanded = level2.id in expandedIds
                        WarehouseDrawerRow(
                            name = level2.name,
                            selected = selectedWarehouseId == level2.id,
                            indentDp = 36,
                            onClick = { onSelectWarehouse(level2.id) },
                            onRename = { onRenameWarehouse(level2) },
                            onDelete = { onDeleteWarehouse(level2) },
                            trailing = {
                                IconButton(onClick = { expandedIds = if (childExpanded) expandedIds - level2.id else expandedIds + level2.id }) {
                                    Icon(if (childExpanded) Icons.Default.KeyboardArrowDown else Icons.Default.KeyboardArrowRight, contentDescription = null, tint = CangxiaMuted)
                                }
                            },
                        )
                        if (childExpanded) {
                            val childNotes = notes.filter { it.warehouseId == level2.id }
                            childNotes.forEach { note ->
                                NavigationDrawerItem(
                                    label = { DrawerThemeText("✉️ " + note.title.ifBlank { tr(R.string.untitled_short) }, backgroundForOutline = themeMenuSurfaceColor(CangxiaPalettes.current), chosenOutline = CangxiaPalettes.current.outlineColor, maxLines = 1) },
                                    selected = false, onClick = { onOpenNote(note) },
                                    modifier = Modifier.padding(start = 60.dp, end = 12.dp),
                                )
                            }
                            if (childNotes.isEmpty()) {
                                NavigationDrawerItem(
                                    label = { DrawerThemeText(tr(R.string.warehouse_new_note), backgroundForOutline = themeMenuSurfaceColor(CangxiaPalettes.current), chosenOutline = CangxiaPalettes.current.outlineColor) },
                                    selected = false, onClick = { onNewDiary(level2.id) },
                                    modifier = Modifier.padding(start = 60.dp, end = 12.dp),
                                    icon = { Icon(Icons.Default.Add, contentDescription = null, tint = CangxiaMuted) },
                                )
                            }
                        }
                    }
                    // This button always creates the second-level warehouse; the label stays simply “New warehouse”.
                    NavigationDrawerItem(
                        label = { DrawerThemeText(tr(R.string.warehouse_new), backgroundForOutline = themeMenuSurfaceColor(CangxiaPalettes.current), chosenOutline = CangxiaPalettes.current.outlineColor) },
                        selected = false, onClick = { onNewWarehouse(level1.id) },
                        modifier = Modifier.padding(start = 36.dp, end = 12.dp),
                        icon = { Icon(Icons.Default.Add, contentDescription = null, tint = CangxiaMuted) },
                    )
                }
            }
            // Keep root-level “New warehouse” after existing warehouses, as requested.
            NavigationDrawerItem(
                label = { DrawerThemeText(tr(R.string.warehouse_new), backgroundForOutline = themeMenuSurfaceColor(CangxiaPalettes.current), chosenOutline = CangxiaPalettes.current.outlineColor) },
                selected = false, onClick = { onNewWarehouse(0L) }, modifier = Modifier.padding(horizontal = 12.dp),
                icon = { Icon(Icons.Default.Add, contentDescription = null, tint = CangxiaMuted) },
            )
        }
        NavigationDrawerItem(label = { DrawerThemeText(tr(R.string.calendar_title), backgroundForOutline = themeMenuSurfaceColor(CangxiaPalettes.current), chosenOutline = CangxiaPalettes.current.outlineColor) }, selected = false, onClick = onCalendar, modifier = Modifier.padding(horizontal = 12.dp))
        NavigationDrawerItem(label = { DrawerThemeText(tr(R.string.drawer_media), backgroundForOutline = MaterialTheme.colorScheme.secondaryContainer, chosenOutline = CangxiaPalettes.current.outlineColor) }, selected = mediaSelected, onClick = onMedia, modifier = Modifier.padding(horizontal = 12.dp))
        NavigationDrawerItem(label = { DrawerThemeText(tr(R.string.settings_appearance), backgroundForOutline = themeMenuSurfaceColor(CangxiaPalettes.current), chosenOutline = CangxiaPalettes.current.outlineColor) }, selected = false, onClick = onAppearance, modifier = Modifier.padding(horizontal = 12.dp))
        NavigationDrawerItem(label = { DrawerThemeText(tr(R.string.splash_title), backgroundForOutline = themeMenuSurfaceColor(CangxiaPalettes.current), chosenOutline = CangxiaPalettes.current.outlineColor) }, selected = false, onClick = onSplash, modifier = Modifier.padding(horizontal = 12.dp))
        NavigationDrawerItem(label = { DrawerThemeText(tr(R.string.settings_diary_lock), backgroundForOutline = themeMenuSurfaceColor(CangxiaPalettes.current), chosenOutline = CangxiaPalettes.current.outlineColor) }, selected = false, onClick = onSecurity, modifier = Modifier.padding(horizontal = 12.dp))
        NavigationDrawerItem(label = { DrawerThemeText(tr(R.string.tags_manage), backgroundForOutline = themeMenuSurfaceColor(CangxiaPalettes.current), chosenOutline = CangxiaPalettes.current.outlineColor) }, selected = false, onClick = onTags, modifier = Modifier.padding(horizontal = 12.dp))
        NavigationDrawerItem(label = { DrawerThemeText(tr(R.string.trash_title), backgroundForOutline = themeMenuSurfaceColor(CangxiaPalettes.current), chosenOutline = CangxiaPalettes.current.outlineColor) }, selected = false, onClick = onTrash, modifier = Modifier.padding(horizontal = 12.dp))
        NavigationDrawerItem(label = { DrawerThemeText(tr(R.string.manual_title), backgroundForOutline = themeMenuSurfaceColor(CangxiaPalettes.current), chosenOutline = CangxiaPalettes.current.outlineColor) }, selected = false, onClick = onManual, modifier = Modifier.padding(horizontal = 12.dp))
        NavigationDrawerItem(label = { DrawerThemeText(tr(R.string.backup_title), backgroundForOutline = themeMenuSurfaceColor(CangxiaPalettes.current), chosenOutline = CangxiaPalettes.current.outlineColor) }, selected = false, onClick = onBackup, modifier = Modifier.padding(horizontal = 12.dp))
        NavigationDrawerItem(label = { DrawerThemeText(tr(R.string.clear_cache), backgroundForOutline = themeMenuSurfaceColor(CangxiaPalettes.current), chosenOutline = CangxiaPalettes.current.outlineColor) }, selected = false, onClick = onClearCache, modifier = Modifier.padding(horizontal = 12.dp))
        NavigationDrawerItem(label = { DrawerThemeText(tr(R.string.drawer_share), backgroundForOutline = themeMenuSurfaceColor(CangxiaPalettes.current), chosenOutline = CangxiaPalettes.current.outlineColor) }, selected = false, onClick = onShare, modifier = Modifier.padding(horizontal = 12.dp))
        NavigationDrawerItem(
            label = { DrawerThemeText(tr(R.string.about_title), backgroundForOutline = themeMenuSurfaceColor(CangxiaPalettes.current), chosenOutline = CangxiaPalettes.current.outlineColor) },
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

/** 一行邮仓: 点名字进仓, 右侧是展开位 (一级仓且给了 trailing 时) / 改名 / 删除. */
@Composable
private fun WarehouseDrawerRow(
    name: String,
    selected: Boolean,
    indentDp: Int,
    onClick: () -> Unit,
    onRename: () -> Unit,
    onDelete: () -> Unit,
    trailing: (@Composable () -> Unit)? = null,
) {
    Row(
        Modifier.fillMaxWidth().padding(start = indentDp.dp, end = 4.dp)
            .clickable(onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        DrawerThemeText(
            name,
            color = CangxiaInk,
            modifier = Modifier.weight(1f),
            backgroundForOutline = themeMenuSurfaceColor(CangxiaPalettes.current),
            chosenOutline = CangxiaPalettes.current.outlineColor,
        )
        trailing?.invoke()
        IconButton(onClick = onRename) {
            Icon(Icons.Default.Edit, contentDescription = tr(R.string.warehouse_rename), tint = CangxiaMuted, modifier = Modifier.size(18.dp))
        }
        IconButton(onClick = onDelete) {
            Icon(Icons.Default.Delete, contentDescription = tr(R.string.warehouse_delete), tint = CangxiaMuted, modifier = Modifier.size(18.dp))
        }
    }
}


@Composable
private fun DrawerThemeText(
    text: String,
    modifier: Modifier = Modifier,
    color: androidx.compose.ui.graphics.Color = CangxiaInk,
    style: androidx.compose.ui.text.TextStyle = androidx.compose.ui.text.TextStyle.Default,
    backgroundForOutline: androidx.compose.ui.graphics.Color? = null,
    chosenOutline: androidx.compose.ui.graphics.Color? = null,
    maxLines: Int = Int.MAX_VALUE,
    overflow: TextOverflow = TextOverflow.Clip,
) = ThemeText(text, modifier, color = color, style = style, backgroundForOutline = backgroundForOutline, chosenOutline = chosenOutline, maxLines = maxLines, overflow = overflow)
