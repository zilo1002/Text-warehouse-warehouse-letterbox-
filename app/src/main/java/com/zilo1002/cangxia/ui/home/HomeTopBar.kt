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
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.Label
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.DriveFileMove
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.graphicsLayer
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
import com.zilo1002.cangxia.ui.theme.isDeskCreamPink
import com.zilo1002.cangxia.ui.theme.isPlushStarBlue
import com.zilo1002.cangxia.ui.theme.isNeoBrutalism
import com.zilo1002.cangxia.ui.theme.isLighthouseLetter
import com.zilo1002.cangxia.ui.theme.isSunsetPostbox
import com.zilo1002.cangxia.ui.theme.isChristmasB
import com.zilo1002.cangxia.ui.theme.hasGlobalThemeChrome
import com.zilo1002.cangxia.ui.theme.CangxiaPaletteOption
import com.zilo1002.cangxia.ui.theme.DeskHandPink
import com.zilo1002.cangxia.ui.theme.DeskRoseDeep
import com.zilo1002.cangxia.ui.theme.DeskStickyYellow
import com.zilo1002.cangxia.ui.theme.DeskHeart
import com.zilo1002.cangxia.ui.theme.DeskMistBlue
import com.zilo1002.cangxia.ui.theme.PlushDeepSea
import com.zilo1002.cangxia.ui.theme.PlushEarPink
import com.zilo1002.cangxia.ui.theme.PlushMilky
import com.zilo1002.cangxia.ui.theme.PlushStarBlueDesign
import com.zilo1002.cangxia.ui.theme.NeoEmphasis
import com.zilo1002.cangxia.ui.theme.NeoKeyYellow
import com.zilo1002.cangxia.ui.theme.NeoOutline
import com.zilo1002.cangxia.ui.theme.globalThemeCardShadow
import com.zilo1002.cangxia.ui.theme.plushStitchEdge
import com.zilo1002.cangxia.ui.theme.ThemeText
import com.zilo1002.cangxia.ui.theme.UserTheme
import androidx.compose.ui.unit.sp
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
    /** 2.5.2.8: current view so the 四套全局主题菜单能标出当前项（红点/白点/小爱心）。 */
    currentViewMode: String = "",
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
    onBulkTags: () -> Unit = {},
    onBulkLock: () -> Unit = {},
    /** 全局/护眼主题: the four selection actions live in a bottom capsule, not up here. */
    selectionActionsAtBottom: Boolean = false,
    /** 2.6.0: custom-theme selection style shown at the top right (null = plain four icons). */
    customSelectionCfg: com.zilo1002.cangxia.ui.theme.UserThemeConfig? = null,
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
            // 2.5.2.8 四套全局主题在菜单/多选条/提示条上的专用面只认这一个当前 palette。
            val topPalette = CangxiaPalettes.current
            Column(modifier = Modifier.padding(start = 8.dp)) {
                // 2.5.5.8 三套场景主题标题按设计稿用衬线字：深海灯塔信奶油、落日邮筒酒红棕、夜雪松金金色。
                val sceneTitle = topPalette.isLighthouseLetter || topPalette.isSunsetPostbox || topPalette.isChristmasB
                ThemeText(
                    text = stringResource(R.string.home_title),
                    style = if (paperMinimal) MaterialTheme.typography.displaySmall.copy(fontSize = 32.sp, lineHeight = 36.sp)
                        else if (sceneTitle && topPalette.themeFontKey.isBlank()) MaterialTheme.typography.displaySmall.copy(fontFamily = androidx.compose.ui.text.font.FontFamily.Serif)
                        else MaterialTheme.typography.displaySmall,
                    color = if (topPalette.isChristmasB) topPalette.accent else CangxiaInkOnThemeBackdrop,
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
                            Icons.Default.MoreVert,
                            contentDescription = tr(R.string.more_options),
                            tint = CangxiaInkOnThemeBackdrop,
                        )
                    }
                    // 2.5.2.8 上班猫奶油粉: 更多菜单遮罩按设计稿由黑半透明改为雾蓝淡遮罩。
                    // DropdownMenu 没有现成 scrim 挂点，故在菜单 Popup 之前先放一层全屏雾蓝 Popup（点它即关菜单）；
                    // 菜单 Popup 后创建、在其上层，菜单项点击不受影响。只在该主题出现。
                    if (menuExpanded && topPalette.isDeskCreamPink) {
                        androidx.compose.ui.window.Popup(
                            onDismissRequest = { menuExpanded = false },
                            properties = androidx.compose.ui.window.PopupProperties(focusable = false),
                        ) {
                            Box(
                                Modifier.fillMaxSize().background(DeskMistBlue.copy(alpha = .38f)).clickable { menuExpanded = false },
                            )
                        }
                    }
                    DropdownMenu(expanded = menuExpanded, onDismissRequest = { menuExpanded = false },
                                containerColor = com.zilo1002.cangxia.ui.theme.themeMenuSurfaceColor(com.zilo1002.cangxia.ui.theme.CangxiaPalettes.current),
                                tonalElevation = 0.dp,
                    ) {
                    // 2.4.2: the menu grew long (view modes + sort + grouping); cap its height and let it scroll.
                    // 2.5.2.8 上班猫奶油粉: 菜单一叠便利贴——底下垫两张微斜的（奶油黄 + 手绘粉）。
                    Box {
                    if (topPalette.isDeskCreamPink) {
                        Box(Modifier.matchParentSize().offset(x = 6.dp, y = (-6).dp).graphicsLayer { rotationZ = 1.6f }.background(DeskStickyYellow, RoundedCornerShape(12.dp)))
                        Box(Modifier.matchParentSize().offset(x = (-5).dp, y = 5.dp).graphicsLayer { rotationZ = -1.2f }.background(DeskHandPink.copy(alpha = .45f), RoundedCornerShape(12.dp)))
                    }
                    Column(
                        modifier = Modifier
                            .heightIn(max = (LocalConfiguration.current.screenHeightDp * 0.72f).dp)
                            .verticalScroll(rememberScrollState()),
                    ) {
                        if (twoPaneToggleVisible) {
                            if (topPalette.hasGlobalThemeChrome) GlobalMenuSectionHeader(tr(R.string.section_dual_column))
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
                        if (topPalette.hasGlobalThemeChrome) GlobalMenuSectionHeader(tr(R.string.section_views))
                        DropdownMenuItem(trailingIcon = globalMenuCurrentTrail(topPalette, currentViewMode == HomeViewMode.LIST), text = { ThemeText(tr(R.string.view_list), backgroundForOutline = com.zilo1002.cangxia.ui.theme.themeMenuSurfaceColor(com.zilo1002.cangxia.ui.theme.CangxiaPalettes.current), chosenOutline = CangxiaPalettes.current.outlineColor) }, modifier = Modifier.neoMenuCurrent(topPalette, currentViewMode == HomeViewMode.LIST), onClick = { onViewModeChange("list"); menuExpanded = false })
                        if (topPalette.isNeoBrutalism) HorizontalDivider(color = NeoOutline, thickness = 2.dp)
                        DropdownMenuItem(trailingIcon = globalMenuCurrentTrail(topPalette, currentViewMode == HomeViewMode.GRID), text = { ThemeText(tr(R.string.view_grid), backgroundForOutline = com.zilo1002.cangxia.ui.theme.themeMenuSurfaceColor(com.zilo1002.cangxia.ui.theme.CangxiaPalettes.current), chosenOutline = CangxiaPalettes.current.outlineColor) }, modifier = Modifier.neoMenuCurrent(topPalette, currentViewMode == HomeViewMode.GRID), onClick = { onViewModeChange(HomeViewMode.GRID); menuExpanded = false })
                        if (topPalette.isNeoBrutalism) HorizontalDivider(color = NeoOutline, thickness = 2.dp)
                        DropdownMenuItem(trailingIcon = globalMenuCurrentTrail(topPalette, currentViewMode == HomeViewMode.WATERFALL), text = { ThemeText(tr(R.string.view_waterfall), backgroundForOutline = com.zilo1002.cangxia.ui.theme.themeMenuSurfaceColor(com.zilo1002.cangxia.ui.theme.CangxiaPalettes.current), chosenOutline = CangxiaPalettes.current.outlineColor) }, modifier = Modifier.neoMenuCurrent(topPalette, currentViewMode == HomeViewMode.WATERFALL), onClick = { onViewModeChange(HomeViewMode.WATERFALL); menuExpanded = false })
                        if (topPalette.isNeoBrutalism) HorizontalDivider(color = NeoOutline, thickness = 2.dp)
                        DropdownMenuItem(trailingIcon = globalMenuCurrentTrail(topPalette, currentViewMode == HomeViewMode.CARDS), text = { ThemeText(tr(R.string.view_cards), backgroundForOutline = com.zilo1002.cangxia.ui.theme.themeMenuSurfaceColor(com.zilo1002.cangxia.ui.theme.CangxiaPalettes.current), chosenOutline = CangxiaPalettes.current.outlineColor) }, modifier = Modifier.neoMenuCurrent(topPalette, currentViewMode == HomeViewMode.CARDS), onClick = { onViewModeChange(HomeViewMode.CARDS); menuExpanded = false })
                        if (topPalette.isNeoBrutalism) HorizontalDivider(color = NeoOutline, thickness = 2.dp)
                        DropdownMenuItem(trailingIcon = globalMenuCurrentTrail(topPalette, currentViewMode == HomeViewMode.TABLE), text = { ThemeText(tr(R.string.view_table), backgroundForOutline = com.zilo1002.cangxia.ui.theme.themeMenuSurfaceColor(com.zilo1002.cangxia.ui.theme.CangxiaPalettes.current), chosenOutline = CangxiaPalettes.current.outlineColor) }, modifier = Modifier.neoMenuCurrent(topPalette, currentViewMode == HomeViewMode.TABLE), onClick = { onViewModeChange(HomeViewMode.TABLE); menuExpanded = false })
                        if (topPalette.isNeoBrutalism) HorizontalDivider(color = NeoOutline, thickness = 2.dp)
                        DropdownMenuItem(trailingIcon = globalMenuCurrentTrail(topPalette, currentViewMode == HomeViewMode.FEED), text = { ThemeText(tr(R.string.view_feed), backgroundForOutline = com.zilo1002.cangxia.ui.theme.themeMenuSurfaceColor(com.zilo1002.cangxia.ui.theme.CangxiaPalettes.current), chosenOutline = CangxiaPalettes.current.outlineColor) }, modifier = Modifier.neoMenuCurrent(topPalette, currentViewMode == HomeViewMode.FEED), onClick = { onViewModeChange(HomeViewMode.FEED); menuExpanded = false })
                        if (topPalette.isNeoBrutalism) HorizontalDivider(color = NeoOutline, thickness = 2.dp)
                        DropdownMenuItem(trailingIcon = globalMenuCurrentTrail(topPalette, currentViewMode == HomeViewMode.MOMENTS), text = { ThemeText(tr(R.string.view_moments), backgroundForOutline = com.zilo1002.cangxia.ui.theme.themeMenuSurfaceColor(com.zilo1002.cangxia.ui.theme.CangxiaPalettes.current), chosenOutline = CangxiaPalettes.current.outlineColor) }, modifier = Modifier.neoMenuCurrent(topPalette, currentViewMode == HomeViewMode.MOMENTS), onClick = { onViewModeChange(HomeViewMode.MOMENTS); menuExpanded = false })
                        if (topPalette.isNeoBrutalism) HorizontalDivider(color = NeoOutline, thickness = 2.dp)
                        DropdownMenuItem(trailingIcon = globalMenuCurrentTrail(topPalette, currentViewMode == "timeline"), text = { ThemeText(tr(R.string.view_timeline), backgroundForOutline = com.zilo1002.cangxia.ui.theme.themeMenuSurfaceColor(com.zilo1002.cangxia.ui.theme.CangxiaPalettes.current), chosenOutline = CangxiaPalettes.current.outlineColor) }, modifier = Modifier.neoMenuCurrent(topPalette, currentViewMode == "timeline"), onClick = { onViewModeChange("timeline"); menuExpanded = false })
                        if (topPalette.isNeoBrutalism) HorizontalDivider(color = NeoOutline, thickness = 2.dp)
                        DropdownMenuItem(trailingIcon = globalMenuCurrentTrail(topPalette, currentViewMode == "mindmap"), text = { ThemeText(if (mindMapGrouping == "tag") tr(R.string.view_mindmap_tag) else tr(R.string.view_mindmap_time), backgroundForOutline = com.zilo1002.cangxia.ui.theme.themeMenuSurfaceColor(com.zilo1002.cangxia.ui.theme.CangxiaPalettes.current), chosenOutline = CangxiaPalettes.current.outlineColor) }, modifier = Modifier.neoMenuCurrent(topPalette, currentViewMode == "mindmap"), onClick = { onViewModeChange("mindmap"); menuExpanded = false })
                        if (topPalette.isNeoBrutalism) HorizontalDivider(color = NeoOutline, thickness = 2.dp)
                        DropdownMenuItem(text = { ThemeText(if (mindMapGrouping == "tag") tr(R.string.mindmap_branch_tag) else tr(R.string.mindmap_branch_time), backgroundForOutline = com.zilo1002.cangxia.ui.theme.themeMenuSurfaceColor(com.zilo1002.cangxia.ui.theme.CangxiaPalettes.current), chosenOutline = CangxiaPalettes.current.outlineColor) }, onClick = { onToggleMindMapGrouping(); onViewModeChange("mindmap"); menuExpanded = false })
                        if (topPalette.isNeoBrutalism) HorizontalDivider(color = NeoOutline, thickness = 2.dp)
                        DropdownMenuItem(trailingIcon = globalMenuCurrentTrail(topPalette, currentViewMode == HomeViewMode.DRAW), text = { ThemeText(tr(letterStackModeLabel(LetterStackMode.DRAW)), backgroundForOutline = com.zilo1002.cangxia.ui.theme.themeMenuSurfaceColor(com.zilo1002.cangxia.ui.theme.CangxiaPalettes.current), chosenOutline = CangxiaPalettes.current.outlineColor) }, modifier = Modifier.neoMenuCurrent(topPalette, currentViewMode == HomeViewMode.DRAW), onClick = { onViewModeChange(HomeViewMode.DRAW); menuExpanded = false })
                        if (topPalette.isNeoBrutalism) HorizontalDivider(color = NeoOutline, thickness = 2.dp)
                        DropdownMenuItem(trailingIcon = globalMenuCurrentTrail(topPalette, currentViewMode == HomeViewMode.PILE), text = { ThemeText(tr(letterStackModeLabel(LetterStackMode.PILE)), backgroundForOutline = com.zilo1002.cangxia.ui.theme.themeMenuSurfaceColor(com.zilo1002.cangxia.ui.theme.CangxiaPalettes.current), chosenOutline = CangxiaPalettes.current.outlineColor) }, modifier = Modifier.neoMenuCurrent(topPalette, currentViewMode == HomeViewMode.PILE), onClick = { onViewModeChange(HomeViewMode.PILE); menuExpanded = false })
                        if (topPalette.isNeoBrutalism) HorizontalDivider(color = NeoOutline, thickness = 2.dp)
                        if (topPalette.hasGlobalThemeChrome) GlobalMenuSectionHeader(tr(R.string.section_organize))
                        // 2.2.4 sort / 2.4.1 grouping: the last items open their small popups.
                        DropdownMenuItem(text = { ThemeText(tr(R.string.sort_title), backgroundForOutline = com.zilo1002.cangxia.ui.theme.themeMenuSurfaceColor(com.zilo1002.cangxia.ui.theme.CangxiaPalettes.current), chosenOutline = CangxiaPalettes.current.outlineColor) }, onClick = { menuExpanded = false; sortOpen = true })
                        if (topPalette.isNeoBrutalism) HorizontalDivider(color = NeoOutline, thickness = 2.dp)
                        DropdownMenuItem(text = { ThemeText(tr(R.string.group_title), backgroundForOutline = com.zilo1002.cangxia.ui.theme.themeMenuSurfaceColor(com.zilo1002.cangxia.ui.theme.CangxiaPalettes.current), chosenOutline = CangxiaPalettes.current.outlineColor) }, onClick = { menuExpanded = false; groupOpen = true })
                    }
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
            // 2.5.2.8 多选专用面：毛绒=深海蓝条+白字（删除耳粉），粗野主义=黑条黄字（删除红键）；其它主题原样。
            val selPalette = CangxiaPalettes.current
            val selPlush = selPalette.isPlushStarBlue
            val selNeo = selPalette.isNeoBrutalism
            val selBarTint = when {
                selNeo -> NeoKeyYellow
                selPlush -> androidx.compose.ui.graphics.Color.White
                else -> CangxiaInkOnThemeBackdrop
            }
            Column(
                Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 4.dp)
                    .then(
                        when {
                            selPlush -> Modifier.clip(RoundedCornerShape(24.dp)).background(PlushDeepSea)
                            selNeo -> Modifier.clip(RoundedCornerShape(2.dp)).background(NeoOutline)
                            else -> Modifier
                        },
                    )
                    .padding(horizontal = if (selPlush || selNeo) 8.dp else 0.dp, vertical = if (selPlush || selNeo) 4.dp else 0.dp),
            ) {
                Row(
                    Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    IconButton(onClick = onExitSelection) {
                        Icon(Icons.Default.Close, contentDescription = tr(R.string.exit_selection), tint = selBarTint)
                    }
                    if (!selectionActionsAtBottom && customSelectionCfg == null) Spacer(Modifier.weight(1f))
                    // 2.5.5.1: the count sits horizontally under Select all instead of taking a weighted
                    // share of this crowded row, where it used to wrap into a tall vertical column.
                    if (selectionActionsAtBottom) {
                        androidx.compose.material3.TextButton(onClick = onToggleSelectAll) {
                            ThemeText(
                                if (allCandidatesSelected) tr(R.string.deselect_all) else tr(R.string.select_all),
                                color = if (selPlush || selNeo) selBarTint else androidx.compose.ui.graphics.Color.Unspecified,
                                backgroundsForOutline = if (selPlush || selNeo) listOf(if (selNeo) NeoOutline else PlushDeepSea) else UserTheme.currentBackdropOutlineGrounds(),
                                chosenOutline = CangxiaPalettes.current.outlineColor,
                            )
                        }
                        ThemeText(
                            trPlural(R.plurals.selected_count, selectedCount),
                            color = selBarTint,
                            maxLines = 1,
                            softWrap = false,
                            backgroundsForOutline = if (selPlush || selNeo) listOf(if (selNeo) NeoOutline else PlushDeepSea) else UserTheme.currentBackdropOutlineGrounds(),
                            chosenOutline = CangxiaPalettes.current.outlineColor,
                        )
                        Spacer(Modifier.weight(1f))
                    } else if (customSelectionCfg != null) {
                        // 2.6.6.0 自定义选中样式在上方: 全选 and the count on one line (no cramped stacked
                        // column next to the buttons), the buttons at the chosen left or right corner.
                        val left = customSelectionCfg.selectionPositionEnum.isLeft
                        val styled: @Composable () -> Unit = {
                            StyledSelectionActions(
                                cfg = customSelectionCfg,
                                onBulkTags = onBulkTags, onBulkLock = onBulkLock,
                                onMoveSelected = onMoveSelected, onDeleteSelected = onDeleteSelected,
                            )
                        }
                        if (left) styled()
                        // 2.6.6.2: the buttons are measured first and always show whole; 全选 / 已选
                        // take what is left and move toward the ×.
                        Row(
                            Modifier.weight(1f).clipToBounds(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = if (left) androidx.compose.foundation.layout.Arrangement.End else androidx.compose.foundation.layout.Arrangement.Start,
                        ) {
                        androidx.compose.material3.TextButton(
                            onClick = onToggleSelectAll,
                            // TextButton's 58dp minimum width ate the room the count needs.
                            modifier = Modifier.defaultMinSize(minWidth = 1.dp),
                            contentPadding = androidx.compose.foundation.layout.PaddingValues(horizontal = 4.dp),
                        ) {
                            ThemeText(
                                if (allCandidatesSelected) tr(R.string.deselect_all) else tr(R.string.select_all),
                                maxLines = 1, softWrap = false,
                                backgroundsForOutline = UserTheme.currentBackdropOutlineGrounds(),
                                chosenOutline = CangxiaPalettes.current.outlineColor,
                            )
                        }
                        ThemeText(
                            trPlural(R.plurals.selected_count, selectedCount),
                            modifier = Modifier.padding(end = 4.dp),
                            color = selBarTint,
                            style = MaterialTheme.typography.labelLarge,
                            maxLines = 1,
                            softWrap = false,
                            backgroundsForOutline = UserTheme.currentBackdropOutlineGrounds(),
                            chosenOutline = CangxiaPalettes.current.outlineColor,
                        )
                        }
                        if (!left) styled()
                    } else {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        androidx.compose.material3.TextButton(onClick = onToggleSelectAll) {
                            ThemeText(
                                if (allCandidatesSelected) tr(R.string.deselect_all) else tr(R.string.select_all),
                                color = if (selPlush || selNeo) selBarTint else androidx.compose.ui.graphics.Color.Unspecified,
                                backgroundsForOutline = if (selPlush || selNeo) listOf(if (selNeo) NeoOutline else PlushDeepSea) else UserTheme.currentBackdropOutlineGrounds(),
                                chosenOutline = CangxiaPalettes.current.outlineColor,
                            )
                        }
                        ThemeText(
                            trPlural(R.plurals.selected_count, selectedCount),
                            modifier = Modifier.padding(bottom = 2.dp),
                            color = selBarTint,
                            style = MaterialTheme.typography.labelSmall,
                            maxLines = 1,
                            softWrap = false,
                            backgroundsForOutline = if (selPlush || selNeo) listOf(if (selNeo) NeoOutline else PlushDeepSea) else UserTheme.currentBackdropOutlineGrounds(),
                            chosenOutline = CangxiaPalettes.current.outlineColor,
                        )
                    }
                    if (customSelectionCfg != null) {
                        StyledSelectionActions(
                            cfg = customSelectionCfg,
                            onBulkTags = onBulkTags, onBulkLock = onBulkLock,
                            onMoveSelected = onMoveSelected, onDeleteSelected = onDeleteSelected,
                        )
                    } else {
                    IconButton(onClick = onBulkTags) { Icon(Icons.Default.Label, contentDescription = tr(R.string.bulk_add_tags), tint = selBarTint) }
                    IconButton(onClick = onBulkLock) { Icon(Icons.Default.Lock, contentDescription = tr(R.string.bulk_lock), tint = selBarTint) }
                    IconButton(onClick = onMoveSelected) {
                        Icon(Icons.Default.DriveFileMove, contentDescription = tr(R.string.warehouse_move_to), tint = selBarTint)
                    }
                    IconButton(onClick = onDeleteSelected, modifier = if (selNeo) Modifier.clip(CircleShape).background(NeoEmphasis) else Modifier) {
                        Icon(Icons.Default.Delete, contentDescription = tr(R.string.delete_selected), tint = if (selNeo) androidx.compose.ui.graphics.Color.White else if (selPlush) PlushEarPink else MaterialTheme.colorScheme.error)
                    }
                    }
                    }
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
    // 2.5.2.8 提示条专用面：奶油粉奶油黄便签微斜、毛绒奶蓝粉边圆角、粗野主义黄键黑框硬影；其它主题原样。
    val bannerPalette = CangxiaPalettes.current
    val bannerColor = when {
        bannerPalette.isDeskCreamPink -> DeskStickyYellow
        bannerPalette.isPlushStarBlue -> PlushMilky
        bannerPalette.isNeoBrutalism -> NeoKeyYellow
        else -> CangxiaPaper
    }
    val bannerShape = when {
        bannerPalette.isPlushStarBlue -> RoundedCornerShape(24.dp)
        bannerPalette.isNeoBrutalism -> RoundedCornerShape(2.dp)
        bannerPalette.isDeskCreamPink -> RoundedCornerShape(6.dp)
        else -> RoundedCornerShape(12.dp)
    }
    val bannerBorder = when {
        bannerPalette.isNeoBrutalism -> 2.5.dp to NeoOutline
        bannerPalette.isPlushStarBlue -> 1.5.dp to PlushEarPink
        bannerPalette.isDeskCreamPink -> 1.dp to DeskHandPink
        else -> 1.dp to CangxiaBorder
    }
    Surface(
        color = bannerColor,
        shape = bannerShape,
        modifier = Modifier
            .readableWidth()
            .padding(horizontal = 16.dp, vertical = 4.dp)
            .then(if (bannerPalette.isDeskCreamPink) Modifier.graphicsLayer { rotationZ = -1.2f } else Modifier)
            .globalThemeCardShadow(bannerPalette)
            .border(bannerBorder.first, bannerBorder.second, bannerShape)
            .plushStitchEdge(bannerPalette, 24f),
    ) {
        Row(Modifier.padding(start = 14.dp, top = 6.dp, bottom = 6.dp, end = 4.dp), verticalAlignment = Alignment.CenterVertically) {
            ThemeText(tr(R.string.update_banner, versionName), style = MaterialTheme.typography.bodySmall, color = CangxiaInk, modifier = Modifier.weight(1f), backgroundForOutline = bannerColor, chosenOutline = CangxiaPalettes.current.outlineColor)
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
    // 2.5.2.8: 备份提醒同提示条面（设计稿粗野主义是黄底黑框块、奶油粉是钉住的奶油黄便签）。
    val bannerPalette = CangxiaPalettes.current
    val bannerColor = when {
        bannerPalette.isDeskCreamPink -> DeskStickyYellow
        bannerPalette.isPlushStarBlue -> PlushMilky
        bannerPalette.isNeoBrutalism -> NeoKeyYellow
        else -> CangxiaPaper
    }
    val bannerShape = when {
        bannerPalette.isPlushStarBlue -> RoundedCornerShape(24.dp)
        bannerPalette.isNeoBrutalism -> RoundedCornerShape(2.dp)
        bannerPalette.isDeskCreamPink -> RoundedCornerShape(6.dp)
        else -> RoundedCornerShape(12.dp)
    }
    val bannerBorder = when {
        bannerPalette.isNeoBrutalism -> 2.5.dp to NeoOutline
        bannerPalette.isPlushStarBlue -> 1.5.dp to PlushEarPink
        bannerPalette.isDeskCreamPink -> 1.dp to DeskHandPink
        else -> 1.dp to CangxiaBorder
    }
    Surface(
        color = bannerColor,
        shape = bannerShape,
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 4.dp)
            .then(if (bannerPalette.isDeskCreamPink) Modifier.graphicsLayer { rotationZ = -1.2f } else Modifier)
            .globalThemeCardShadow(bannerPalette)
            .border(bannerBorder.first, bannerBorder.second, bannerShape)
            .plushStitchEdge(bannerPalette, 24f),
    ) {
        Row(Modifier.padding(start = 14.dp, top = 6.dp, bottom = 6.dp, end = 4.dp), verticalAlignment = Alignment.CenterVertically) {
            ThemeText(
                tr(R.string.backup_reminder),
                style = MaterialTheme.typography.bodySmall,
                color = CangxiaInk,
                modifier = Modifier.weight(1f),
                backgroundForOutline = bannerColor,
                chosenOutline = CangxiaPalettes.current.outlineColor,
            )
            androidx.compose.material3.TextButton(onClick = onBackup) { ThemeText(tr(R.string.backup_reminder_action), color = if (bannerPalette.isNeoBrutalism) NeoOutline else androidx.compose.ui.graphics.Color.Unspecified, backgroundForOutline = bannerColor, chosenOutline = CangxiaPalettes.current.outlineColor) }
            IconButton(onClick = onDismiss) {
                Icon(Icons.Default.Close, contentDescription = tr(R.string.backup_reminder_later), tint = CangxiaMuted)
            }
        }
    }
}

/**
 * 2.5.2.8 四套全局主题「更多」菜单的小节头：粗野主义黑底黄字条、毛绒星蓝条白字、
 * 奶油粉玫瑰小字拉开字距；圣诞与其它主题不显示（菜单保持原样）。
 */
@Composable
private fun GlobalMenuSectionHeader(text: String) {
    val palette = CangxiaPalettes.current
    val menuBg = com.zilo1002.cangxia.ui.theme.themeMenuSurfaceColor(palette)
    when {
        palette.isNeoBrutalism -> Box(
            Modifier.fillMaxWidth().background(NeoOutline).padding(horizontal = 16.dp, vertical = 6.dp),
        ) {
            ThemeText(text, style = MaterialTheme.typography.labelMedium, color = NeoKeyYellow, backgroundForOutline = NeoOutline, chosenOutline = palette.outlineColor)
        }
        palette.isPlushStarBlue -> Box(
            Modifier.fillMaxWidth().background(PlushStarBlueDesign).padding(horizontal = 16.dp, vertical = 6.dp),
        ) {
            ThemeText(text, style = MaterialTheme.typography.labelMedium, color = androidx.compose.ui.graphics.Color.White, backgroundForOutline = PlushStarBlueDesign, chosenOutline = palette.outlineColor)
        }
        palette.isDeskCreamPink -> ThemeText(
            text,
            style = MaterialTheme.typography.labelMedium.copy(letterSpacing = 2.sp),
            color = DeskRoseDeep,
            modifier = Modifier.padding(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 4.dp),
            backgroundForOutline = menuBg,
            chosenOutline = palette.outlineColor,
        )
        else -> Unit
    }
}

/** 2.5.2.8 粗野主义菜单当前项底面：黄底 + 2dp 黑框（设计稿「选中文字：黄底 + 2px 黑框」）；非当前项/其它主题原样。 */
private fun Modifier.neoMenuCurrent(palette: CangxiaPaletteOption, current: Boolean): Modifier =
    if (palette.isNeoBrutalism && current) background(NeoKeyYellow).border(2.dp, NeoOutline, RoundedCornerShape(2.dp)) else this

/** 2.5.2.8: 当前视图标记——粗野主义红点、毛绒白点、奶油粉小爱心、圣诞金点；非当前项不加。 */
@Composable
private fun globalMenuCurrentTrail(palette: CangxiaPaletteOption, current: Boolean): (@Composable () -> Unit)? {
    if (!current || !palette.hasGlobalThemeChrome) return null
    return {
        when {
            palette.isNeoBrutalism -> Box(Modifier.size(10.dp).background(NeoEmphasis, CircleShape))
            palette.isPlushStarBlue -> Box(Modifier.size(10.dp).background(androidx.compose.ui.graphics.Color.White, CircleShape))
            palette.isDeskCreamPink -> DeskHeart(Modifier.size(14.dp))
            else -> Box(Modifier.size(10.dp).background(palette.accent, CircleShape))
        }
    }
}

/**
 * 全局/护眼主题多选底栏: the four selection actions (标签 / 上锁 / 移动 / 删除) as one
 * long capsule at the bottom, beside the + button. Other themes keep them up top.
 */
@Composable
internal fun SelectionActionCapsule(
    modifier: Modifier = Modifier,
    onBulkTags: () -> Unit,
    onBulkLock: () -> Unit,
    onMoveSelected: () -> Unit,
    onDeleteSelected: () -> Unit,
) {
    val palette = CangxiaPalettes.current
    val plush = palette.isPlushStarBlue
    val neo = palette.isNeoBrutalism
    val tint = when {
        neo -> NeoKeyYellow
        plush -> androidx.compose.ui.graphics.Color.White
        else -> palette.ink
    }
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(50.dp),
        color = when {
            neo -> NeoOutline
            plush -> PlushDeepSea
            else -> palette.paper
        },
        border = if (neo || plush) null else androidx.compose.foundation.BorderStroke(1.dp, palette.border),
        shadowElevation = 8.dp,
    ) {
        // Same height as the + button beside it; icons spread evenly across the capsule
        // so it reads as one long bar, not four buttons bunched at the left.
        Row(
            Modifier.fillMaxWidth().padding(horizontal = 6.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = androidx.compose.foundation.layout.Arrangement.SpaceEvenly,
        ) {
            IconButton(onClick = onBulkTags) { Icon(Icons.Default.Label, contentDescription = tr(R.string.bulk_add_tags), tint = tint) }
            IconButton(onClick = onBulkLock) { Icon(Icons.Default.Lock, contentDescription = tr(R.string.bulk_lock), tint = tint) }
            IconButton(onClick = onMoveSelected) {
                Icon(Icons.Default.DriveFileMove, contentDescription = tr(R.string.warehouse_move_to), tint = tint)
            }
            IconButton(onClick = onDeleteSelected, modifier = if (neo) Modifier.clip(CircleShape).background(NeoEmphasis) else Modifier) {
                Icon(
                    Icons.Default.Delete,
                    contentDescription = tr(R.string.delete_selected),
                    tint = if (neo) androidx.compose.ui.graphics.Color.White else if (plush) PlushEarPink else MaterialTheme.colorScheme.error,
                )
            }
        }
    }
}

/**
 * 2.6.0: the four selection actions （标签/上锁/移动/删除） in a custom-theme style.
 * Non-default styles take their background and per-button colours from [cfg]
 * (null = palette defaults). Also used as the live preview in the theme editor.
 */
@Composable
internal fun StyledSelectionActions(
    cfg: com.zilo1002.cangxia.ui.theme.UserThemeConfig,
    paletteOverride: com.zilo1002.cangxia.ui.theme.CangxiaPaletteOption? = null,
    onBulkTags: () -> Unit,
    onBulkLock: () -> Unit,
    onMoveSelected: () -> Unit,
    onDeleteSelected: () -> Unit,
    preview: Boolean = false,
) {
    val palette = paletteOverride ?: CangxiaPalettes.current
    val bgBase = cfg.selectionBgColor?.let { androidx.compose.ui.graphics.Color(it) } ?: palette.paper
    // 背景材质: 实色 (old look) / 毛玻璃 (frosted alpha + hairline edge) / 透明 (writer-set opacity).
    val bg = when (cfg.selectionBgMaterial) {
        "glass" -> bgBase.copy(alpha = com.zilo1002.cangxia.ui.theme.glassFillAlpha(cfg.glassIntensity))
        "transparent" -> bgBase.copy(alpha = (cfg.selectionBgOpacity ?: .35f).coerceIn(0f, 1f))
        else -> bgBase
    }
    val actions = listOf(
        Triple(Icons.Default.Label, tr(R.string.bulk_add_tags), onBulkTags) to
            (cfg.selectionTagColor?.let { androidx.compose.ui.graphics.Color(it) } ?: palette.ink),
        Triple(Icons.Default.Lock, tr(R.string.bulk_lock), onBulkLock) to
            (cfg.selectionLockColor?.let { androidx.compose.ui.graphics.Color(it) } ?: palette.ink),
        Triple(Icons.Default.DriveFileMove, tr(R.string.warehouse_move_to), onMoveSelected) to
            (cfg.selectionMoveColor?.let { androidx.compose.ui.graphics.Color(it) } ?: palette.ink),
        Triple(Icons.Default.Delete, tr(R.string.delete_selected), onDeleteSelected) to
            (cfg.selectionDeleteColor?.let { androidx.compose.ui.graphics.Color(it) } ?: MaterialTheme.colorScheme.error),
    )
    val pos = cfg.selectionPositionEnum
    // 2.6.6.0: a translucent surface must not cast a shadow — it shows through as a grey block.
    val solidBg = cfg.selectionBgMaterial != "glass" && cfg.selectionBgMaterial != "transparent"
    val lift = if (solidBg) 6.dp else 0.dp
    val edge: (androidx.compose.ui.graphics.Shape) -> Modifier = { shape ->
        if (solidBg) Modifier else Modifier.border(1.dp, palette.border.copy(alpha = .55f), shape)
    }
    // One button size everywhere so the styles line up with the top bar and the + button.
    // In the top bar the buttons are tighter so 全选 / 已选 keep room beside them (2.6.6.3).
    val btn = if (pos.isBottom) 44.dp else 36.dp
    val ico = if (pos.isBottom) 22.dp else 20.dp
    @Composable
    fun ActionButton(action: Triple<androidx.compose.ui.graphics.vector.ImageVector, String, () -> Unit>, tint: androidx.compose.ui.graphics.Color) {
        Box(
            Modifier.size(btn).clip(CircleShape).clickable { action.third() },
            contentAlignment = Alignment.Center,
        ) { Icon(action.first, contentDescription = action.second, tint = tint, modifier = Modifier.size(ico)) }
    }
    when (cfg.selectionStyleEnum) {
        com.zilo1002.cangxia.ui.theme.SelectionStyle.CAPSULE -> {
            val shape = RoundedCornerShape(50.dp)
            Surface(shape = shape, color = bg, shadowElevation = lift, modifier = edge(shape)) {
                Row(
                    Modifier.padding(horizontal = if (pos.isBottom) 6.dp else 4.dp, vertical = 2.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = androidx.compose.foundation.layout.Arrangement.spacedBy(if (pos.isBottom) 2.dp else 0.dp),
                ) { actions.forEach { (action, tint) -> ActionButton(action, tint) } }
            }
        }
        com.zilo1002.cangxia.ui.theme.SelectionStyle.BUBBLE -> {
            // 气泡型: four equal round bubbles in one row, each just enclosing its 18dp icon (32dp, as chosen in 2.6.5).
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = androidx.compose.foundation.layout.Arrangement.spacedBy(8.dp),
            ) {
                actions.forEach { (action, tint) ->
                    Surface(shape = CircleShape, color = bg, shadowElevation = if (solidBg) 3.dp else 0.dp, modifier = edge(CircleShape)) {
                        Box(
                            Modifier.size(32.dp).clickable { action.third() },
                            contentAlignment = Alignment.Center,
                        ) { Icon(action.first, contentDescription = action.second, tint = tint, modifier = Modifier.size(18.dp)) }
                    }
                }
            }
        }
        com.zilo1002.cangxia.ui.theme.SelectionStyle.PANEL -> {
            var expanded by remember(preview) { mutableStateOf(preview) }
            // At the bottom the trigger matches the + button; in the top bar it matches the icons there.
            val trigger = if (pos.isBottom) 56.dp else btn
            val panelShape = RoundedCornerShape(20.dp)
            val panel: @Composable () -> Unit = {
                Surface(shape = panelShape, color = bg, shadowElevation = lift, modifier = edge(panelShape)) {
                    Column(Modifier.padding(6.dp)) {
                        actions.chunked(2).forEach { rowActions ->
                            Row {
                                rowActions.forEach { (action, tint) ->
                                    Column(
                                        Modifier.size(width = 84.dp, height = 64.dp)
                                            .clip(RoundedCornerShape(14.dp))
                                            .clickable { expanded = preview; action.third() },
                                        horizontalAlignment = Alignment.CenterHorizontally,
                                        verticalArrangement = androidx.compose.foundation.layout.Arrangement.spacedBy(4.dp, Alignment.CenterVertically),
                                    ) {
                                        Icon(action.first, contentDescription = null, tint = tint, modifier = Modifier.size(ico))
                                        ThemeText(
                                            action.second, fontSize = 12.sp, color = tint,
                                            backgroundForOutline = bg, chosenOutline = palette.outlineColor,
                                            maxLines = 1, softWrap = false,
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
            val triggerButton: @Composable () -> Unit = {
                Surface(shape = CircleShape, color = bg, shadowElevation = lift, modifier = edge(CircleShape)) {
                    Box(Modifier.size(trigger).clickable { expanded = !expanded }, contentAlignment = Alignment.Center) {
                        Icon(
                            if (expanded) Icons.Default.Close else Icons.Default.MoreVert,
                            contentDescription = tr(R.string.media_tool_more),
                            tint = palette.ink,
                            modifier = Modifier.size(ico),
                        )
                    }
                }
            }
            if (preview) {
                // Theme preview: drawn inline so it stays inside the preview frame.
                Column(horizontalAlignment = if (pos.isLeft) Alignment.Start else Alignment.End, verticalArrangement = androidx.compose.foundation.layout.Arrangement.spacedBy(8.dp)) {
                    if (pos.isBottom) { panel(); triggerButton() } else { triggerButton(); panel() }
                }
            } else {
                // Home: the panel floats over the list (below the trigger at the top, above it at the
                // bottom) instead of pushing the top bar or the + button around.
                Box {
                    triggerButton()
                    if (expanded) {
                        val gap = with(androidx.compose.ui.platform.LocalDensity.current) { (trigger + 8.dp).roundToPx() }
                        androidx.compose.ui.window.Popup(
                            alignment = when (pos) {
                                com.zilo1002.cangxia.ui.theme.SelectionPosition.TOP_LEFT -> Alignment.TopStart
                                com.zilo1002.cangxia.ui.theme.SelectionPosition.TOP_RIGHT -> Alignment.TopEnd
                                com.zilo1002.cangxia.ui.theme.SelectionPosition.BOTTOM_LEFT -> Alignment.BottomStart
                                com.zilo1002.cangxia.ui.theme.SelectionPosition.BOTTOM_RIGHT -> Alignment.BottomEnd
                            },
                            offset = androidx.compose.ui.unit.IntOffset(0, if (pos.isBottom) -gap else gap),
                            // 2.6.6.2: no outside-tap dismiss — it closed the panel on the × tap and the
                            // same tap reopened it. The × and the actions close it.
                            properties = androidx.compose.ui.window.PopupProperties(focusable = false, dismissOnClickOutside = false, dismissOnBackPress = false),
                            onDismissRequest = { expanded = false },
                        ) { panel() }
                    }
                }
            }
        }
        com.zilo1002.cangxia.ui.theme.SelectionStyle.SIDE -> {
            val shape = RoundedCornerShape(50.dp)
            Surface(shape = shape, color = bg, shadowElevation = lift, modifier = edge(shape)) {
                Column(
                    // 56dp wide at the bottom so it sits exactly where the + button is.
                    Modifier.width(if (pos.isBottom) 56.dp else 52.dp).padding(vertical = 6.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = androidx.compose.foundation.layout.Arrangement.spacedBy(4.dp),
                ) { actions.forEach { (action, tint) -> ActionButton(action, tint) } }
            }
        }
        else -> {
            // 默认普通 at another corner: the plain four icons, no container.
            Row(verticalAlignment = Alignment.CenterVertically) {
                actions.forEach { (action, tint) -> ActionButton(action, tint) }
            }
        }
    }
}
