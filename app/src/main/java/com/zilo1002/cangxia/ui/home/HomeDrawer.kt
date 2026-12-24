package com.zilo1002.cangxia.ui.home

import com.zilo1002.cangxia.util.tr

import com.zilo1002.cangxia.R

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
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
import androidx.compose.material3.NavigationDrawerItemDefaults
import androidx.compose.ui.graphics.Color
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
import com.zilo1002.cangxia.ui.theme.isDeskCreamPink
import com.zilo1002.cangxia.ui.theme.isNeoBrutalism
import com.zilo1002.cangxia.ui.theme.NeoOutline
import com.zilo1002.cangxia.ui.theme.NeoKeyYellow
import com.zilo1002.cangxia.ui.theme.NeoEmphasis
import com.zilo1002.cangxia.ui.theme.PlushMilky
import com.zilo1002.cangxia.ui.theme.PlushEarPink
import com.zilo1002.cangxia.ui.theme.PlushStarBlueDesign
import com.zilo1002.cangxia.ui.theme.isPlushStarBlue
import com.zilo1002.cangxia.ui.theme.isLighthouseLetter
import com.zilo1002.cangxia.ui.theme.sceneDrawerColors
import com.zilo1002.cangxia.ui.theme.isSunsetPostbox
import com.zilo1002.cangxia.ui.theme.DeskHandPink
import com.zilo1002.cangxia.ui.theme.DeskHeart
import com.zilo1002.cangxia.ui.theme.DeskMistBlue
import com.zilo1002.cangxia.ui.theme.DeskRose
import androidx.compose.foundation.border
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.draw.clip
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.graphics.graphicsLayer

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
    val drawerPalette = CangxiaPalettes.current
    // 2.5.5.4: B/D 全局主题抽屉配色（选中容器/文字/图标）——单列入口与子项统一走这套，不再落 Material 默认选中胶囊。
    val sceneDrawer = sceneDrawerColors(drawerPalette)
    val drawerItemColors = if (drawerPalette.isNeoBrutalism) NavigationDrawerItemDefaults.colors(
        selectedContainerColor = NeoKeyYellow,
        unselectedContainerColor = Color.White,
        selectedTextColor = NeoOutline,
        unselectedTextColor = NeoOutline,
    ) else if (sceneDrawer != null) NavigationDrawerItemDefaults.colors(
        selectedContainerColor = sceneDrawer.selectedContainer,
        unselectedContainerColor = sceneDrawer.unselectedContainer,
        selectedTextColor = sceneDrawer.selectedText,
        unselectedTextColor = sceneDrawer.unselectedText,
        selectedIconColor = sceneDrawer.selectedIcon,
        unselectedIconColor = sceneDrawer.unselectedIcon,
    ) else NavigationDrawerItemDefaults.colors()
    ModalDrawerSheet(
        modifier = Modifier.then(
            if (drawerPalette.isNeoBrutalism) Modifier.drawBehind {
                // 2.5.2.8 新粗野主义: 抽屉右缘 8dp 生硬右投影（纯实色条，非柔和阴影）。
                drawRect(NeoOutline, topLeft = androidx.compose.ui.geometry.Offset(size.width - 8.dp.toPx(), 0f), size = androidx.compose.ui.geometry.Size(8.dp.toPx(), size.height))
            } else Modifier
        ),
        drawerContainerColor = themeMenuSurfaceColor(CangxiaPalettes.current),
    ) {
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
            Modifier.weight(1f, fill = false)
                // 2.5.2.8 上班猫奶油粉: 微倾改在每条上做（DeskDrawerEntryRow 与 WarehouseDrawerRow 各自小幅倾斜），整列不再统一旋转。
                .verticalScroll(androidx.compose.foundation.rememberScrollState()).padding(bottom = 16.dp),
        ) {
        NavigationDrawerItem(
            label = { DrawerThemeText(tr(R.string.drawer_diary), color = if (selectedWarehouseId == 0L && sceneDrawer != null) sceneDrawer.selectedText else CangxiaInk, backgroundForOutline = if (selectedWarehouseId == 0L && sceneDrawer != null) sceneDrawer.selectedContainer else MaterialTheme.colorScheme.secondaryContainer, chosenOutline = CangxiaPalettes.current.outlineColor) },
            selected = selectedWarehouseId == 0L,
            onClick = { diaryExpanded = !diaryExpanded },
            modifier = Modifier.padding(horizontal = 12.dp),
            icon = {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    // 2.5.2.8 新粗野主义: 父级「日记」选中走黄底（见下方 colors），左侧加 4dp 红条
                    // （设计稿「当前邮仓黄底 + 左侧红条」在父级行上的落点；子行选中红条见 WarehouseDrawerRow）。
                    if (drawerPalette.isNeoBrutalism) {
                        Box(Modifier.size(width = 4.dp, height = 22.dp).background(NeoEmphasis))
                        androidx.compose.foundation.layout.Spacer(Modifier.size(6.dp))
                    }
                    Icon(
                        if (diaryExpanded) Icons.Default.KeyboardArrowDown else Icons.Default.KeyboardArrowRight,
                        contentDescription = null, tint = if (selectedWarehouseId == 0L && sceneDrawer != null) sceneDrawer.selectedIcon else CangxiaMuted,
                    )
                }
            },
            colors = drawerItemColors,
        )
        if (diaryExpanded) {
          // 2.5.2.8 新粗野主义: 邮仓列表是一整块黑框（当前邮仓黄底+左侧红条见 WarehouseDrawerRow）。
          Box(Modifier.then(if (drawerPalette.isNeoBrutalism) Modifier.border(2.5.dp, NeoOutline) else Modifier)) {
          Column {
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
                colors = drawerItemColors,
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
                            colors = drawerItemColors,
                        )
                    }
                    if (level1Notes.isEmpty()) {
                        NavigationDrawerItem(
                            label = { DrawerThemeText(tr(R.string.warehouse_new_note), backgroundForOutline = themeMenuSurfaceColor(CangxiaPalettes.current), chosenOutline = CangxiaPalettes.current.outlineColor) },
                            selected = false, onClick = { onNewDiary(level1.id) },
                            modifier = Modifier.padding(start = 36.dp, end = 12.dp),
                            icon = { Icon(Icons.Default.Add, contentDescription = null, tint = CangxiaMuted) },

                            colors = drawerItemColors,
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

                                    colors = drawerItemColors,
                                )
                            }
                            if (childNotes.isEmpty()) {
                                NavigationDrawerItem(
                                    label = { DrawerThemeText(tr(R.string.warehouse_new_note), backgroundForOutline = themeMenuSurfaceColor(CangxiaPalettes.current), chosenOutline = CangxiaPalettes.current.outlineColor) },
                                    selected = false, onClick = { onNewDiary(level2.id) },
                                    modifier = Modifier.padding(start = 60.dp, end = 12.dp),
                                    icon = { Icon(Icons.Default.Add, contentDescription = null, tint = CangxiaMuted) },

                                    colors = drawerItemColors,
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

                        colors = drawerItemColors,
                    )
                }
            }
            // Keep root-level “New warehouse” after existing warehouses, as requested.
            NavigationDrawerItem(
                label = { DrawerThemeText(tr(R.string.warehouse_new), backgroundForOutline = themeMenuSurfaceColor(CangxiaPalettes.current), chosenOutline = CangxiaPalettes.current.outlineColor) },
                selected = false, onClick = { onNewWarehouse(0L) }, modifier = Modifier.padding(horizontal = 12.dp),
                icon = { Icon(Icons.Default.Add, contentDescription = null, tint = CangxiaMuted) },

                colors = drawerItemColors,
            )
          }
          }
        }
        // 2.5.2.8 毛绒/粗野主义抽屉入口双列：毛绒奶蓝药丸（按压变粉凹陷），粗野主义双列小键帽（按压变黄）；
        // 其它主题（含奶油粉的微斜便利贴列与圣诞）保持原来的单列 NavigationDrawerItem。
        if (drawerPalette.isPlushStarBlue || drawerPalette.isNeoBrutalism) {
            val gridEntries: List<Triple<String, Boolean, () -> Unit>> = listOf(
                Triple(tr(R.string.calendar_title), false, onCalendar),
                Triple(tr(R.string.drawer_media), mediaSelected, onMedia),
                Triple(tr(R.string.settings_appearance), false, onAppearance),
                Triple(tr(R.string.splash_title), false, onSplash),
                Triple(tr(R.string.settings_diary_lock), false, onSecurity),
                Triple(tr(R.string.tags_manage), false, onTags),
                Triple(tr(R.string.trash_title), false, onTrash),
                Triple(tr(R.string.manual_title), false, onManual),
                Triple(tr(R.string.backup_title), false, onBackup),
                Triple(tr(R.string.clear_cache), false, onClearCache),
                Triple(tr(R.string.drawer_share), false, onShare),
                Triple(tr(R.string.about_title), false, onAbout),
            )
            gridEntries.chunked(2).forEach { rowEntries ->
                Row(Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 4.dp)) {
                    rowEntries.forEach { (label, sel, act) ->
                        DrawerThemeEntryCell(label = label, selected = sel, onClick = act, modifier = Modifier.weight(1f))
                        androidx.compose.foundation.layout.Spacer(Modifier.size(8.dp))
                    }
                    if (rowEntries.size == 1) androidx.compose.foundation.layout.Spacer(Modifier.weight(1f))
                }
            }
        } else if (drawerPalette.isDeskCreamPink) {
            // 2.5.2.8 上班猫奶油粉抽屉入口：暖白便利贴条逐条微倾、左缘小彩色贴纸头轮换色，当前项玫红胶囊带小爱心（设计稿抽屉页）。
            val deskEntries: List<Triple<String, Boolean, () -> Unit>> = listOf(
                Triple(tr(R.string.calendar_title), false, onCalendar),
                Triple(tr(R.string.drawer_media), mediaSelected, onMedia),
                Triple(tr(R.string.settings_appearance), false, onAppearance),
                Triple(tr(R.string.splash_title), false, onSplash),
                Triple(tr(R.string.settings_diary_lock), false, onSecurity),
                Triple(tr(R.string.tags_manage), false, onTags),
                Triple(tr(R.string.trash_title), false, onTrash),
                Triple(tr(R.string.manual_title), false, onManual),
                Triple(tr(R.string.backup_title), false, onBackup),
                Triple(tr(R.string.clear_cache), false, onClearCache),
                Triple(tr(R.string.drawer_share), false, onShare),
                Triple(tr(R.string.about_title), false, onAbout),
            )
            deskEntries.forEachIndexed { index, (label, sel, act) ->
                DeskDrawerEntryRow(
                    label = label,
                    selected = sel,
                    showDot = index == deskEntries.lastIndex && showUpdateRedDot,
                    index = index,
                    onClick = act,
                )
            }
        } else {
        NavigationDrawerItem(label = { DrawerThemeText(tr(R.string.calendar_title), backgroundForOutline = themeMenuSurfaceColor(CangxiaPalettes.current), chosenOutline = CangxiaPalettes.current.outlineColor) }, selected = false, onClick = onCalendar, modifier = Modifier.padding(horizontal = 12.dp), colors = drawerItemColors)
        NavigationDrawerItem(label = { DrawerThemeText(tr(R.string.drawer_media), color = if (mediaSelected && sceneDrawer != null) sceneDrawer.selectedText else CangxiaInk, backgroundForOutline = if (mediaSelected && sceneDrawer != null) sceneDrawer.selectedContainer else MaterialTheme.colorScheme.secondaryContainer, chosenOutline = CangxiaPalettes.current.outlineColor) }, selected = mediaSelected, onClick = onMedia, modifier = Modifier.padding(horizontal = 12.dp), colors = drawerItemColors)
        NavigationDrawerItem(label = { DrawerThemeText(tr(R.string.settings_appearance), backgroundForOutline = themeMenuSurfaceColor(CangxiaPalettes.current), chosenOutline = CangxiaPalettes.current.outlineColor) }, selected = false, onClick = onAppearance, modifier = Modifier.padding(horizontal = 12.dp), colors = drawerItemColors)
        NavigationDrawerItem(label = { DrawerThemeText(tr(R.string.splash_title), backgroundForOutline = themeMenuSurfaceColor(CangxiaPalettes.current), chosenOutline = CangxiaPalettes.current.outlineColor) }, selected = false, onClick = onSplash, modifier = Modifier.padding(horizontal = 12.dp), colors = drawerItemColors)
        NavigationDrawerItem(label = { DrawerThemeText(tr(R.string.settings_diary_lock), backgroundForOutline = themeMenuSurfaceColor(CangxiaPalettes.current), chosenOutline = CangxiaPalettes.current.outlineColor) }, selected = false, onClick = onSecurity, modifier = Modifier.padding(horizontal = 12.dp), colors = drawerItemColors)
        NavigationDrawerItem(label = { DrawerThemeText(tr(R.string.tags_manage), backgroundForOutline = themeMenuSurfaceColor(CangxiaPalettes.current), chosenOutline = CangxiaPalettes.current.outlineColor) }, selected = false, onClick = onTags, modifier = Modifier.padding(horizontal = 12.dp), colors = drawerItemColors)
        NavigationDrawerItem(label = { DrawerThemeText(tr(R.string.trash_title), backgroundForOutline = themeMenuSurfaceColor(CangxiaPalettes.current), chosenOutline = CangxiaPalettes.current.outlineColor) }, selected = false, onClick = onTrash, modifier = Modifier.padding(horizontal = 12.dp), colors = drawerItemColors)
        NavigationDrawerItem(label = { DrawerThemeText(tr(R.string.manual_title), backgroundForOutline = themeMenuSurfaceColor(CangxiaPalettes.current), chosenOutline = CangxiaPalettes.current.outlineColor) }, selected = false, onClick = onManual, modifier = Modifier.padding(horizontal = 12.dp), colors = drawerItemColors)
        NavigationDrawerItem(label = { DrawerThemeText(tr(R.string.backup_title), backgroundForOutline = themeMenuSurfaceColor(CangxiaPalettes.current), chosenOutline = CangxiaPalettes.current.outlineColor) }, selected = false, onClick = onBackup, modifier = Modifier.padding(horizontal = 12.dp), colors = drawerItemColors)
        NavigationDrawerItem(label = { DrawerThemeText(tr(R.string.clear_cache), backgroundForOutline = themeMenuSurfaceColor(CangxiaPalettes.current), chosenOutline = CangxiaPalettes.current.outlineColor) }, selected = false, onClick = onClearCache, modifier = Modifier.padding(horizontal = 12.dp), colors = drawerItemColors)
        NavigationDrawerItem(label = { DrawerThemeText(tr(R.string.drawer_share), backgroundForOutline = themeMenuSurfaceColor(CangxiaPalettes.current), chosenOutline = CangxiaPalettes.current.outlineColor) }, selected = false, onClick = onShare, modifier = Modifier.padding(horizontal = 12.dp), colors = drawerItemColors)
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

            colors = drawerItemColors,
        )
        }
        }
    }
}

/**
 * 2.5.2.8 上班猫奶油粉抽屉入口行：暖白便利贴条逐条微倾（角度按序号轮换）、左缘小彩色贴纸头轮换色；
 * 当前项玫红胶囊 + 白色小爱心；「关于」行尾保留新版红点。只在 desk_cream_pink 抽屉里用。
 */
@Composable
private fun DeskDrawerEntryRow(
    label: String,
    selected: Boolean,
    showDot: Boolean,
    index: Int,
    onClick: () -> Unit,
) {
    val palette = CangxiaPalettes.current
    val tilts = listOf(-1f, 0.7f, -0.5f, 1f)
    val tabs = listOf(DeskRose, DeskMistBlue, DeskHandPink, Color(0xFF2B3A4D))
    val bg = if (selected) DeskRose else Color(0xFFFFFDF7)
    val shape = RoundedCornerShape(10.dp)
    Row(
        Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 3.dp)
            .graphicsLayer { rotationZ = tilts[index % tilts.size] }
            .clip(shape)
            .background(bg)
            .border(1.dp, DeskHandPink.copy(alpha = .55f), shape)
            .clickable(onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            Modifier.size(width = 7.dp, height = 22.dp)
                .clip(RoundedCornerShape(3.dp))
                .background(tabs[index % tabs.size]),
        )
        androidx.compose.foundation.layout.Spacer(Modifier.size(10.dp))
        DrawerThemeText(
            label,
            color = if (selected) Color.White else CangxiaInk,
            modifier = Modifier.weight(1f),
            backgroundForOutline = bg,
            chosenOutline = palette.outlineColor,
        )
        if (selected) DeskHeart(Modifier.size(14.dp), color = Color.White)
        if (showDot) {
            Box(
                Modifier.size(9.dp).background(
                    Color(0xFFD92D20),
                    androidx.compose.foundation.shape.CircleShape,
                ),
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
    // 2.5.2.8: 邮仓选中态专用面——粗野主义黄底+左侧红条、毛绒白底粉边；其它主题原样无底。
    val rowPalette = CangxiaPalettes.current
    val rowShape = when {
        rowPalette.isPlushStarBlue -> RoundedCornerShape(16.dp)
        rowPalette.isDeskCreamPink -> RoundedCornerShape(10.dp)
        // 2.5.5.3 深海灯塔信/落日邮筒改为全局主题：邮仓行圆角跟各自卡面圆角走。
        rowPalette.isLighthouseLetter -> RoundedCornerShape(16.dp)
        rowPalette.isSunsetPostbox -> RoundedCornerShape(18.dp)
        else -> RoundedCornerShape(2.dp)
    }
    Row(
        Modifier.fillMaxWidth().padding(start = indentDp.dp, end = 4.dp)
            // 2.5.2.8 上班猫奶油粉: 邮仓行也是微倾便利贴，倾角按仓名散列小幅轮换（左缘彩色贴纸头在行内）。
            .then(if (rowPalette.isDeskCreamPink) Modifier.graphicsLayer { rotationZ = listOf(-0.8f, 0.5f, -0.3f)[kotlin.math.abs(name.hashCode()) % 3] } else Modifier)
            .clip(rowShape)
            .then(
                when {
                    rowPalette.isNeoBrutalism && selected -> Modifier.background(NeoKeyYellow).drawBehind {
                        drawRect(NeoEmphasis, topLeft = androidx.compose.ui.geometry.Offset(0f, 0f), size = androidx.compose.ui.geometry.Size(4.dp.toPx(), size.height))
                    }
                    rowPalette.isPlushStarBlue && selected -> Modifier.background(androidx.compose.ui.graphics.Color.White).border(2.5.dp, PlushEarPink, rowShape)
                    rowPalette.isDeskCreamPink && selected -> Modifier.background(DeskRose)
                    // 2.5.5.3: 深海灯塔信选中落板岩蓝卡面、落日邮筒选中落焦橙（与抽屉选中胶囊同源）。
                    rowPalette.isLighthouseLetter && selected -> Modifier.background(rowPalette.paper)
                    rowPalette.isSunsetPostbox && selected -> Modifier.background(rowPalette.accent)
                    else -> Modifier
                },
            )
            .clickable(onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (rowPalette.isDeskCreamPink) {
            Box(
                Modifier.size(width = 6.dp, height = 20.dp)
                    .clip(RoundedCornerShape(3.dp))
                    .background(listOf(DeskRose, DeskMistBlue, DeskHandPink, Color(0xFF2B3A4D))[kotlin.math.abs(name.hashCode()) % 4]),
            )
            androidx.compose.foundation.layout.Spacer(Modifier.size(8.dp))
        }
        DrawerThemeText(
            name,
            color = when {
                rowPalette.isDeskCreamPink && selected -> Color.White
                rowPalette.isSunsetPostbox && selected -> (rowPalette.card.onAccent ?: Color.White)
                else -> CangxiaInk
            },
            modifier = Modifier.weight(1f),
            backgroundForOutline = when {
                rowPalette.isDeskCreamPink && selected -> DeskRose
                rowPalette.isSunsetPostbox && selected -> rowPalette.accent
                rowPalette.isLighthouseLetter && selected -> rowPalette.paper
                else -> themeMenuSurfaceColor(CangxiaPalettes.current)
            },
            chosenOutline = CangxiaPalettes.current.outlineColor,
        )
        trailing?.invoke()
        IconButton(onClick = onRename) {
            Icon(Icons.Default.Edit, contentDescription = tr(R.string.warehouse_rename), tint = when {
                rowPalette.isDeskCreamPink && selected -> Color.White
                rowPalette.isSunsetPostbox && selected -> (rowPalette.card.onAccent ?: Color.White)
                else -> CangxiaMuted
            }, modifier = Modifier.size(18.dp))
        }
        IconButton(onClick = onDelete) {
            Icon(Icons.Default.Delete, contentDescription = tr(R.string.warehouse_delete), tint = when {
                rowPalette.isDeskCreamPink && selected -> Color.White
                rowPalette.isSunsetPostbox && selected -> (rowPalette.card.onAccent ?: Color.White)
                else -> CangxiaMuted
            }, modifier = Modifier.size(18.dp))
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

/**
 * 2.5.2.8 毛绒/粗野主义抽屉双列入口格：毛绒=奶蓝药丸、蓝圆字芯、按下变粉并缩小（凹陷）；
 * 粗野主义=白键黑框硬影、小黄方字芯、按下变黄且硬影收拢。只在这两套主题的抽屉里用。
 */
@Composable
private fun DrawerThemeEntryCell(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val palette = CangxiaPalettes.current
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val plush = palette.isPlushStarBlue
    val shape = if (plush) RoundedCornerShape(50) else RoundedCornerShape(2.dp)
    val cellModifier = modifier
        .then(
            if (plush) Modifier
                .graphicsLayer {
                    val sc = if (pressed) .94f else 1f
                    scaleX = sc; scaleY = sc
                }
                .clip(shape)
                .background(if (pressed || selected) PlushEarPink else PlushMilky)
                .border(if (selected) 2.5.dp else 1.dp, if (selected) PlushEarPink else PlushEarPink.copy(alpha = .5f), shape)
            else Modifier
                .drawBehind {
                    val off = if (pressed) 1.dp.toPx() else 3.dp.toPx()
                    val r = 2.dp.toPx()
                    drawRoundRect(
                        color = NeoOutline,
                        topLeft = androidx.compose.ui.geometry.Offset(off, off),
                        size = androidx.compose.ui.geometry.Size(size.width, size.height),
                        cornerRadius = androidx.compose.ui.geometry.CornerRadius(r, r),
                    )
                }
                .graphicsLayer {
                    if (pressed) { translationX = 2.dp.toPx(); translationY = 2.dp.toPx() }
                }
                .clip(shape)
                .background(if (pressed || selected) NeoKeyYellow else androidx.compose.ui.graphics.Color.White)
                .border(2.dp, NeoOutline, shape),
        )
        .clickable(interactionSource = interaction, indication = null, onClick = onClick)
        .padding(horizontal = 10.dp, vertical = 9.dp)
    Row(cellModifier, verticalAlignment = Alignment.CenterVertically) {
        // 设计稿的小字芯：毛绒蓝圆、粗野黄方，取标题首字。
        val chipText = label.firstOrNull()?.toString().orEmpty()
        if (plush) {
            Box(
                Modifier.size(22.dp).clip(androidx.compose.foundation.shape.CircleShape).background(PlushStarBlueDesign),
                contentAlignment = Alignment.Center,
            ) {
                DrawerThemeText(chipText, color = androidx.compose.ui.graphics.Color.White, backgroundForOutline = PlushStarBlueDesign, chosenOutline = palette.outlineColor)
            }
        } else {
            Box(
                Modifier.size(20.dp).background(NeoKeyYellow).border(1.5.dp, NeoOutline),
                contentAlignment = Alignment.Center,
            ) {
                DrawerThemeText(chipText, color = NeoOutline, backgroundForOutline = NeoKeyYellow, chosenOutline = palette.outlineColor)
            }
        }
        androidx.compose.foundation.layout.Spacer(Modifier.size(7.dp))
        DrawerThemeText(
            label,
            color = if (plush) CangxiaInk else NeoOutline,
            modifier = Modifier.weight(1f),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            backgroundForOutline = if (plush) (if (pressed || selected) PlushEarPink else PlushMilky) else (if (pressed || selected) NeoKeyYellow else androidx.compose.ui.graphics.Color.White),
            chosenOutline = palette.outlineColor,
        )
    }
}
