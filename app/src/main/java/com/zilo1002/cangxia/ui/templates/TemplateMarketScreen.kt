package com.zilo1002.cangxia.ui.templates

import com.zilo1002.cangxia.ui.theme.CleanDialogWindow
import com.zilo1002.cangxia.ui.theme.ThemeText

import android.content.Context
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.offset
import androidx.compose.material.icons.filled.Add
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.runtime.DisposableEffect
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.graphicsLayer
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import com.zilo1002.cangxia.data.templates.USER_TEMPLATE_CATEGORY
import com.zilo1002.cangxia.data.templates.UserFolderStore
import androidx.compose.material.icons.outlined.CreateNewFolder
import androidx.compose.ui.graphics.vector.ImageVector
import com.zilo1002.cangxia.data.templates.UserTemplateStore
import com.zilo1002.cangxia.data.templates.templateLanguage
import com.zilo1002.cangxia.ui.theme.CangxiaAccentDark
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.wrapContentHeight
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.FavoriteBorder
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ScrollableTabRow
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.zilo1002.cangxia.R
import com.zilo1002.cangxia.data.templates.LetterTemplate
import com.zilo1002.cangxia.ui.theme.CangxiaAccent
import com.zilo1002.cangxia.ui.theme.CangxiaBorder
import com.zilo1002.cangxia.ui.theme.CangxiaInk
import com.zilo1002.cangxia.ui.theme.CangxiaMuted
import com.zilo1002.cangxia.util.tr
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/** 2.2.2: the list moves of the 收藏 / 最近使用 folders, kept free of Android so they can be tested. */
object TemplateFolders {
    const val FAVORITES = "favorites"
    const val RECENT = "recent"
    const val RECENT_MAX = 12

    /** [id] moved [delta] places within [list] (clamped to the ends); the list unchanged when [id] is not in it. */
    fun moved(list: List<String>, id: String, delta: Int): List<String> {
        val from = list.indexOf(id)
        if (from < 0) return list
        val to = (from + delta).coerceIn(0, list.size - 1)
        if (to == from) return list
        return list.toMutableList().apply { removeAt(from); add(to, id) }
    }

    /** [id] taken out of [from] and put first in [to] (kept to [max] entries). */
    fun transferred(from: List<String>, to: List<String>, id: String, max: Int = Int.MAX_VALUE): Pair<List<String>, List<String>> =
        (from - id) to (listOf(id) + (to - id)).take(max)
}

/** 2.2.0 模板市集: 收藏 and 最近使用, kept in the app's preferences (2.2.2: two folders, each in its own order). */
object TemplateMarketPrefs {
    /** Picked in 换模板 to go back to a plain letter. */
    const val NO_TEMPLATE = "none"
    private const val FAVORITES = "template_favorites"
    private const val RECENT = "template_recent"

    private fun prefs(context: Context) = context.getSharedPreferences("cangxia_preferences", Context.MODE_PRIVATE)
    private fun key(folder: String) = if (folder == TemplateFolders.FAVORITES) FAVORITES else RECENT
    private fun raw(context: Context, folder: String) =
        prefs(context).getString(key(folder), "").orEmpty().split(',').filter { it.isNotEmpty() }.distinct()
    private fun list(context: Context, folder: String) = raw(context, folder).filter { TemplateCatalog.exists(context, it) }
    private fun put(context: Context, folder: String, ids: List<String>) =
        prefs(context).edit().putString(key(folder), ids.joinToString(",")).apply()

    fun favorites(context: Context): List<String> = list(context, TemplateFolders.FAVORITES)
    fun recent(context: Context): List<String> = list(context, TemplateFolders.RECENT)
    fun folder(context: Context, folder: String): List<String> = list(context, folder)

    fun toggleFavorite(context: Context, id: String): Boolean {
        val now = favorites(context)
        val next = if (id in now) now - id else listOf(id) + now
        put(context, TemplateFolders.FAVORITES, next)
        return id in next
    }

    fun markUsed(context: Context, id: String) {
        put(context, TemplateFolders.RECENT, (listOf(id) + recent(context).filter { it != id }).take(TemplateFolders.RECENT_MAX))
    }

    /** 2.2.3 添加到文件夹: [id] put first in [folder] (最近使用 keeps its cap); a template already there keeps its place. */
    fun addTo(context: Context, folder: String, id: String) {
        val now = list(context, folder)
        if (id in now) return
        val max = if (folder == TemplateFolders.RECENT) TemplateFolders.RECENT_MAX else Int.MAX_VALUE
        put(context, folder, (listOf(id) + now).take(max))
    }

    /** 长按 → 删除: takes [id] out of [folder] only (the template itself stays). */
    fun remove(context: Context, folder: String, id: String) { put(context, folder, list(context, folder) - id) }

    /** 长按 → 移动: [id] goes from [folder] to the first place of the other folder. */
    fun moveToOther(context: Context, folder: String, id: String) {
        val other = if (folder == TemplateFolders.FAVORITES) TemplateFolders.RECENT else TemplateFolders.FAVORITES
        val max = if (other == TemplateFolders.RECENT) TemplateFolders.RECENT_MAX else Int.MAX_VALUE
        val (from, to) = TemplateFolders.transferred(list(context, folder), list(context, other), id, max)
        put(context, folder, from); put(context, other, to)
    }

    /** 长按 → 上移 / 下移 within [folder]. */
    fun move(context: Context, folder: String, id: String, delta: Int) { put(context, folder, TemplateFolders.moved(list(context, folder), id, delta)) }

    /** A deleted template leaves both folders. */
    fun forget(context: Context, id: String) {
        put(context, TemplateFolders.FAVORITES, raw(context, TemplateFolders.FAVORITES) - id)
        put(context, TemplateFolders.RECENT, raw(context, TemplateFolders.RECENT) - id)
    }
}

private val MarketBg = androidx.compose.ui.graphics.Color(0xFFF0EEE6)

/**
 * The market (2.2.2): a shelf of folder tiles on top — 收藏, 最近使用 and 新建模板 — then category tabs and every
 * template (the built-in ones and the writer's own) as a two-column grid of cards drawn with its own example.
 * A card opens its details ([TemplateDetailScreen]); a folder opens its own grid; 新建模板 opens the template editor.
 * Long-press: inside a folder → move to the other folder, move up / down, remove from the folder; on a writer's own
 * template → edit or delete it.
 * 2.2.3: the writer's own folders follow on a second shelf row (2.2.4: 新建文件夹 now shares the 新建模板 tile). Long-press one → rename, move
 * up / down, delete (the grouping only). Every template's menu gains 添加到文件夹… (grid) / 移到文件夹… (folder).
 */
@OptIn(ExperimentalFoundationApi::class)
@Composable
fun TemplateMarketScreen(
    onBack: () -> Unit,
    onOpen: (String) -> Unit,
    /** 换模板: also offers going back to plain paper. */
    picking: Boolean = false,
    onPickNone: () -> Unit = {},
) {
    val context = LocalContext.current
    var version by remember { mutableIntStateOf(0) }
    // Folders and templates change on other screens (收藏 in the details, 最近使用 in the editor): read them again on return.
    val lifecycle = androidx.lifecycle.compose.LocalLifecycleOwner.current.lifecycle
    DisposableEffect(lifecycle) {
        val observer = LifecycleEventObserver { _, e -> if (e == Lifecycle.Event.ON_RESUME) version++ }
        lifecycle.addObserver(observer)
        onDispose { lifecycle.removeObserver(observer) }
    }
    val builtIn by produceState<Map<String, LetterTemplate>?>(null) { value = withContext(Dispatchers.IO) { TemplateCatalog.all(context) } }
    val mine by produceState<List<LetterTemplate>>(emptyList(), version) {
        value = withContext(Dispatchers.IO) { UserTemplateStore.list(context).map { it.toLetterTemplate() } }
    }
    var tab by rememberSaveable { mutableIntStateOf(0) }
    var folder by rememberSaveable { mutableStateOf<String?>(null) }
    /** "new", a template id being edited, or null. */
    var editing by rememberSaveable { mutableStateOf<String?>(null) }
    var deleting by remember { mutableStateOf<LetterTemplate?>(null) }
    /** 2.2.3: "new" for 新建文件夹, a folder id for 重命名, or null. */
    var naming by rememberSaveable { mutableStateOf<String?>(null) }
    var deletingFolder by rememberSaveable { mutableStateOf<String?>(null) }
    /** 添加到 / 移到文件夹: the template, and the folder it is moved out of ("" when adding from the grid). */
    var pickingFor by rememberSaveable { mutableStateOf<String?>(null) }
    var pickingFrom by rememberSaveable { mutableStateOf("") }
    val userFolders = remember(version) { UserFolderStore.list(context) }
    val favorites = remember(version) { TemplateMarketPrefs.favorites(context) }
    val recent = remember(version) { TemplateMarketPrefs.recent(context) }
    val refresh: () -> Unit = { version++ }

    BackHandler(enabled = editing != null || folder != null) { if (editing != null) editing = null else folder = null }

    val editingId = editing
    if (editingId != null) {
        UserTemplateEditorScreen(
            id = editingId.takeIf { it != "new" },
            onBack = { editing = null },
            onSaved = { editing = null; refresh() },
        )
        return
    }

    val all = builtIn
    val byId: Map<String, LetterTemplate> = (all ?: emptyMap()) + mine.associateBy { it.id }
    val tabs = TemplateCatalog.categories + (USER_TEMPLATE_CATEGORY to R.string.template_cat_mine)
    // A folder deleted (or restored away) while open closes.
    val openFolder = folder?.takeIf { ShelfFolders.isBuiltIn(it) || userFolders.any { f -> f.id == it } }
    val title = when (openFolder) {
        TemplateFolders.FAVORITES -> tr(R.string.template_folder_favorites)
        TemplateFolders.RECENT -> tr(R.string.template_folder_recent)
        null -> tr(if (picking) R.string.template_change_title else R.string.template_market_title)
        else -> userFolders.firstOrNull { it.id == openFolder }?.name.orEmpty()
    }
    Column(Modifier.fillMaxSize().background(MarketBg)) {
        Row(Modifier.fillMaxWidth().padding(horizontal = 4.dp, vertical = 4.dp), verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = { if (openFolder != null) folder = null else onBack() }) {
                Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = tr(R.string.back), tint = CangxiaInk)
            }
            ThemeText(title, style = MaterialTheme.typography.titleLarge, color = CangxiaInk, modifier = Modifier.weight(1f), backgroundForOutline = MarketBg)
            if (picking && openFolder == null) TextButton(onClick = onPickNone) { ThemeText(tr(R.string.template_none), color = CangxiaInk, backgroundForOutline = MarketBg) }
        }
        if (all == null) return@Column
        if (openFolder != null) {
            val ids = when (openFolder) {
                TemplateFolders.FAVORITES -> favorites
                TemplateFolders.RECENT -> recent
                else -> userFolders.firstOrNull { it.id == openFolder }?.templateIds.orEmpty()
            }
            FolderGrid(
                folder = openFolder,
                folderName = title,
                ids = ids.filter { it in byId },
                templates = byId,
                onOpen = onOpen,
                onChanged = refresh,
                onEdit = { editing = it },
                onDelete = { deleting = byId[it] },
                onMoveToFolder = { pickingFor = it; pickingFrom = openFolder },
            )
        } else {
            ScrollableTabRow(selectedTabIndex = tab.coerceAtMost(tabs.size - 1), containerColor = MarketBg, contentColor = CangxiaInk, edgePadding = 12.dp, divider = {}) {
                tabs.forEachIndexed { i, (_, res) -> Tab(selected = tab == i, onClick = { tab = i }, text = { ThemeText(tr(res), backgroundForOutline = MarketBg) }) }
            }
            val category = tabs[tab.coerceAtMost(tabs.size - 1)].first
            val shown: List<String> = when (category) {
                "all" -> TemplateCatalog.ids + mine.map { it.id }
                USER_TEMPLATE_CATEGORY -> mine.map { it.id }
                else -> TemplateCatalog.ids.filter { all[it]?.category == category }
            }
            LazyVerticalGrid(
                // 2.3.0: more columns on tablets / landscape (each thumbnail ≈ 200 dp), never fewer than 2.
                columns = GridCells.Fixed((androidx.compose.ui.platform.LocalConfiguration.current.screenWidthDp / 200).coerceAtLeast(2)),
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(12.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp),
            ) {
                if (category == "all" || category == USER_TEMPLATE_CATEGORY) {
                    item(key = "shelf", span = { GridItemSpan(2) }) {
                        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                FolderTile(tr(R.string.template_folder_favorites), favorites.mapNotNull { byId[it] }, Modifier.weight(1f)) { folder = TemplateFolders.FAVORITES }
                                FolderTile(tr(R.string.template_folder_recent), recent.mapNotNull { byId[it] }, Modifier.weight(1f)) { folder = TemplateFolders.RECENT }
                                // 2.2.4: 新建模板 and 新建文件夹 share one tile, top and bottom.
                                NewTemplateFolderTile(Modifier.weight(1f), onNewTemplate = { editing = "new" }, onNewFolder = { naming = "new" })
                            }
                            // 2.2.3: the writer's folders, three to a row.
                            val cells: List<String?> = userFolders.map { it.id }
                            cells.chunked(3).forEach { row ->
                                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                    row.forEach { fid ->
                                        if (fid == null) {
                                            Spacer(Modifier.weight(1f))
                                        } else {
                                            val f = userFolders.first { it.id == fid }
                                            val at = userFolders.indexOf(f)
                                            var folderMenu by remember(fid) { mutableStateOf(false) }
                                            Box(Modifier.weight(1f)) {
                                                FolderTile(f.name, f.templateIds.mapNotNull { byId[it] }, onLongClick = { folderMenu = true }) { folder = f.id }
                                                DropdownMenu(expanded = folderMenu, onDismissRequest = { folderMenu = false },
                                containerColor = com.zilo1002.cangxia.ui.theme.themeMenuSurfaceColor(com.zilo1002.cangxia.ui.theme.CangxiaPalettes.current),
                                tonalElevation = 0.dp,
                    ) {
                                                    DropdownMenuItem(text = { ThemeText(tr(R.string.template_folder_rename), backgroundForOutline = com.zilo1002.cangxia.ui.theme.themeMenuSurfaceColor(com.zilo1002.cangxia.ui.theme.CangxiaPalettes.current)) }, onClick = { folderMenu = false; naming = f.id })
                                                    if (at > 0) DropdownMenuItem(text = { ThemeText(tr(R.string.template_move_up), backgroundForOutline = com.zilo1002.cangxia.ui.theme.themeMenuSurfaceColor(com.zilo1002.cangxia.ui.theme.CangxiaPalettes.current)) },
                                                        onClick = { folderMenu = false; UserFolderStore.moveFolder(context, f.id, -1); refresh() })
                                                    if (at < userFolders.size - 1) DropdownMenuItem(text = { ThemeText(tr(R.string.template_move_down), backgroundForOutline = com.zilo1002.cangxia.ui.theme.themeMenuSurfaceColor(com.zilo1002.cangxia.ui.theme.CangxiaPalettes.current)) },
                                                        onClick = { folderMenu = false; UserFolderStore.moveFolder(context, f.id, 1); refresh() })
                                                    DropdownMenuItem(text = { ThemeText(tr(R.string.template_folder_delete), backgroundForOutline = com.zilo1002.cangxia.ui.theme.themeMenuSurfaceColor(com.zilo1002.cangxia.ui.theme.CangxiaPalettes.current)) }, onClick = { folderMenu = false; deletingFolder = f.id })
                                                }
                                            }
                                        }
                                    }
                                    repeat(3 - row.size) { Spacer(Modifier.weight(1f)) }
                                }
                            }
                        }
                    }
                }
                items(shown, key = { it }) { id ->
                    val t = byId[id] ?: return@items
                    var menu by remember { mutableStateOf(false) }
                    val isMine = UserTemplateStore.isUserId(id)
                    Box {
                        Column(Modifier.combinedClickable(onClick = { onOpen(id) }, onLongClick = { menu = true })) {
                            TemplateThumb(t, Modifier.fillMaxWidth())
                            ThemeText(templateName(id), style = MaterialTheme.typography.bodyMedium, color = CangxiaInk, maxLines = 1,
                                overflow = TextOverflow.Ellipsis, modifier = Modifier.padding(top = 6.dp), backgroundForOutline = MarketBg)
                        }
                        DropdownMenu(expanded = menu, onDismissRequest = { menu = false },
                                containerColor = com.zilo1002.cangxia.ui.theme.themeMenuSurfaceColor(com.zilo1002.cangxia.ui.theme.CangxiaPalettes.current),
                                tonalElevation = 0.dp,
                    ) {
                            val fav = id in favorites
                            DropdownMenuItem(text = { ThemeText(tr(if (fav) R.string.template_unfavorite else R.string.template_favorite), backgroundForOutline = com.zilo1002.cangxia.ui.theme.themeMenuSurfaceColor(com.zilo1002.cangxia.ui.theme.CangxiaPalettes.current)) },
                                onClick = { menu = false; TemplateMarketPrefs.toggleFavorite(context, id); refresh() })
                            DropdownMenuItem(text = { ThemeText(tr(R.string.template_add_to_folder), backgroundForOutline = com.zilo1002.cangxia.ui.theme.themeMenuSurfaceColor(com.zilo1002.cangxia.ui.theme.CangxiaPalettes.current)) },
                                onClick = { menu = false; pickingFor = id; pickingFrom = "" })
                            if (isMine) {
                                DropdownMenuItem(text = { ThemeText(tr(R.string.template_edit), backgroundForOutline = com.zilo1002.cangxia.ui.theme.themeMenuSurfaceColor(com.zilo1002.cangxia.ui.theme.CangxiaPalettes.current)) }, onClick = { menu = false; editing = id })
                                DropdownMenuItem(text = { ThemeText(tr(R.string.template_delete), backgroundForOutline = com.zilo1002.cangxia.ui.theme.themeMenuSurfaceColor(com.zilo1002.cangxia.ui.theme.CangxiaPalettes.current)) }, onClick = { menu = false; deleting = t })
                            }
                        }
                    }
                }
                item(key = "end", span = { GridItemSpan(2) }) { Spacer(Modifier.navigationBarsPadding()) }
            }
        }
    }
    deleting?.let { t ->
        AlertDialog(
            onDismissRequest = { deleting = null },
            title = { CleanDialogWindow(); ThemeText(tr(R.string.template_delete_confirm_title, t.displayName), backgroundForOutline = MaterialTheme.colorScheme.surface) },
            text = { ThemeText(tr(R.string.template_delete_confirm_body), backgroundForOutline = MaterialTheme.colorScheme.surface) },
            confirmButton = {
                TextButton(onClick = {
                    UserTemplateStore.delete(context, t.id)
                    TemplateMarketPrefs.forget(context, t.id)
                    UserFolderStore.forgetTemplate(context, t.id)
                    deleting = null
                    refresh()
                }) { ThemeText(tr(R.string.delete), color = CangxiaAccentDark, backgroundForOutline = MaterialTheme.colorScheme.surface) }
            },
            dismissButton = { TextButton(onClick = { deleting = null }) { ThemeText(tr(R.string.cancel), backgroundForOutline = MaterialTheme.colorScheme.surface) } },
        )
    }
    naming?.let { n ->
        FolderNameDialog(renaming = n.takeIf { it != "new" }, onDismiss = { naming = null }) { naming = null; refresh() }
    }
    deletingFolder?.let { fid ->
        DeleteFolderDialog(fid, onDismiss = { deletingFolder = null }) {
            deletingFolder = null
            if (folder == fid) folder = null
            refresh()
        }
    }
    pickingFor?.let { tid ->
        FolderPickerDialog(tid, from = pickingFrom.ifEmpty { null }, onDismiss = { pickingFor = null }, onChanged = refresh)
    }
}

/** One folder's own grid (收藏, 最近使用 or one of the writer's), three to a row like a bookshelf; long-press for its menu. */
@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun FolderGrid(
    folder: String,
    folderName: String,
    ids: List<String>,
    templates: Map<String, LetterTemplate>,
    onOpen: (String) -> Unit,
    onChanged: () -> Unit,
    onEdit: (String) -> Unit,
    onDelete: (String) -> Unit,
    onMoveToFolder: (String) -> Unit,
) {
    val context = LocalContext.current
    val favorites = folder == TemplateFolders.FAVORITES
    val builtIn = ShelfFolders.isBuiltIn(folder)
    val hasUserFolders = remember(ids) { UserFolderStore.list(context).isNotEmpty() }
    if (ids.isEmpty()) {
        ThemeText(
            tr(when (folder) {
                TemplateFolders.FAVORITES -> R.string.template_folder_empty_favorites
                TemplateFolders.RECENT -> R.string.template_folder_empty_recent
                else -> R.string.template_folder_empty_user
            }),
            style = MaterialTheme.typography.bodyMedium, color = CangxiaMuted,
            modifier = Modifier.padding(horizontal = 24.dp, vertical = 32.dp),
        backgroundForOutline = MarketBg,)
        return
    }
    LazyVerticalGrid(
        columns = GridCells.Fixed((androidx.compose.ui.platform.LocalConfiguration.current.screenWidthDp / 130).coerceAtLeast(3)),
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(12.dp),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        item(key = "hint", span = { GridItemSpan(3) }) {
            ThemeText(tr(R.string.template_folder_hint), style = MaterialTheme.typography.labelMedium, color = CangxiaMuted, backgroundForOutline = MarketBg)
        }
        items(ids, key = { it }) { id ->
            val t = templates[id] ?: return@items
            var menu by remember { mutableStateOf(false) }
            val index = ids.indexOf(id)
            Box {
                Column(Modifier.combinedClickable(onClick = { onOpen(id) }, onLongClick = { menu = true })) {
                    TemplateThumb(t, Modifier.fillMaxWidth())
                    ThemeText(templateName(id), fontSize = 12.sp, color = CangxiaInk, maxLines = 1, overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.padding(top = 5.dp), backgroundForOutline = MarketBg)
                }
                DropdownMenu(expanded = menu, onDismissRequest = { menu = false },
                                containerColor = com.zilo1002.cangxia.ui.theme.themeMenuSurfaceColor(com.zilo1002.cangxia.ui.theme.CangxiaPalettes.current),
                                tonalElevation = 0.dp,
                    ) {
                    if (builtIn) DropdownMenuItem(
                        text = { ThemeText(tr(if (favorites) R.string.template_move_to_recent else R.string.template_move_to_favorites), backgroundForOutline = com.zilo1002.cangxia.ui.theme.themeMenuSurfaceColor(com.zilo1002.cangxia.ui.theme.CangxiaPalettes.current)) },
                        onClick = { menu = false; TemplateMarketPrefs.moveToOther(context, folder, id); onChanged() },
                    )
                    // 2.2.3: 移到文件夹… lists every other folder (and 新建文件夹).
                    if (!builtIn || hasUserFolders) DropdownMenuItem(text = { ThemeText(tr(R.string.template_move_to_folder), backgroundForOutline = com.zilo1002.cangxia.ui.theme.themeMenuSurfaceColor(com.zilo1002.cangxia.ui.theme.CangxiaPalettes.current)) },
                        onClick = { menu = false; onMoveToFolder(id) })
                    if (index > 0) DropdownMenuItem(text = { ThemeText(tr(R.string.template_move_up), backgroundForOutline = com.zilo1002.cangxia.ui.theme.themeMenuSurfaceColor(com.zilo1002.cangxia.ui.theme.CangxiaPalettes.current)) },
                        onClick = { menu = false; ShelfFolders.moveWithin(context, folder, id, -1); onChanged() })
                    if (index < ids.size - 1) DropdownMenuItem(text = { ThemeText(tr(R.string.template_move_down), backgroundForOutline = com.zilo1002.cangxia.ui.theme.themeMenuSurfaceColor(com.zilo1002.cangxia.ui.theme.CangxiaPalettes.current)) },
                        onClick = { menu = false; ShelfFolders.moveWithin(context, folder, id, 1); onChanged() })
                    DropdownMenuItem(
                        text = {
                            ThemeText(when (folder) {
                                TemplateFolders.FAVORITES -> tr(R.string.template_remove_from_favorites)
                                TemplateFolders.RECENT -> tr(R.string.template_remove_from_recent)
                                else -> tr(R.string.template_remove_from_folder, folderName)
                            }, backgroundForOutline = com.zilo1002.cangxia.ui.theme.themeMenuSurfaceColor(com.zilo1002.cangxia.ui.theme.CangxiaPalettes.current))
                        },
                        onClick = { menu = false; ShelfFolders.remove(context, folder, id); onChanged() },
                    )
                    if (UserTemplateStore.isUserId(id)) {
                        DropdownMenuItem(text = { ThemeText(tr(R.string.template_edit), backgroundForOutline = com.zilo1002.cangxia.ui.theme.themeMenuSurfaceColor(com.zilo1002.cangxia.ui.theme.CangxiaPalettes.current)) }, onClick = { menu = false; onEdit(id) })
                        DropdownMenuItem(text = { ThemeText(tr(R.string.template_delete), backgroundForOutline = com.zilo1002.cangxia.ui.theme.themeMenuSurfaceColor(com.zilo1002.cangxia.ui.theme.CangxiaPalettes.current)) }, onClick = { menu = false; onDelete(id) })
                    }
                }
            }
        }
        item(key = "end", span = { GridItemSpan(3) }) { Spacer(Modifier.navigationBarsPadding()) }
    }
}

private val FolderBody = androidx.compose.ui.graphics.Color(0xFFE6DCCB)
private val FolderTab = androidx.compose.ui.graphics.Color(0xFFD8CAB3)

/** A folder on the shelf: a tab, up to three covers fanned inside, then its name and count. */
@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun FolderTile(
    name: String,
    covers: List<LetterTemplate>,
    modifier: Modifier = Modifier,
    /** 2.2.3: the writer's folders only; 收藏 and 最近使用 have no menu. */
    onLongClick: (() -> Unit)? = null,
    onClick: () -> Unit,
) {
    Column(modifier.combinedClickable(onClick = onClick, onLongClick = onLongClick)) {
        Box(Modifier.fillMaxWidth().aspectRatio(.92f)) {
            Box(Modifier.padding(start = 6.dp).width(38.dp).height(12.dp).clip(RoundedCornerShape(topStart = 5.dp, topEnd = 5.dp)).background(FolderTab))
            Box(
                Modifier.padding(top = 9.dp).fillMaxSize().clip(RoundedCornerShape(8.dp)).background(FolderBody)
                    .border(1.dp, CangxiaBorder, RoundedCornerShape(8.dp)).padding(8.dp),
            ) {
                val shown = covers.take(3)
                shown.forEachIndexed { i, t ->
                    Box(
                        Modifier.fillMaxHeight().aspectRatio(340f / 600f)
                            .offset(x = (i * 14).dp)
                            .graphicsLayer { rotationZ = (i - 1) * 4f }
                            .shadow(2.dp, RoundedCornerShape(4.dp))
                            .clip(RoundedCornerShape(4.dp))
                            .background(androidx.compose.ui.graphics.Color(0xFFF3EDE3)),
                    ) { TemplateSampleCanvas(t, Modifier.wrapContentHeight(Alignment.Top, unbounded = true)) }
                }
                if (shown.isEmpty()) ThemeText("\u2014", color = CangxiaMuted, modifier = Modifier.align(Alignment.Center), backgroundForOutline = FolderBody)
            }
        }
        ThemeText(name, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Medium, color = CangxiaInk, maxLines = 1,
            overflow = TextOverflow.Ellipsis, modifier = Modifier.padding(top = 6.dp), backgroundForOutline = MarketBg)
        ThemeText(tr(R.string.template_folder_count, covers.size), fontSize = 11.sp, color = CangxiaMuted, maxLines = 1, backgroundForOutline = MarketBg)
    }
}

/**
 * 2.2.4: 新建模板 (top half) and 新建文件夹 (bottom half) in one dashed tile, a dashed line between; each half is its
 * own button. It sits where a folder would, so its name line is left blank.
 */
@Composable
private fun NewTemplateFolderTile(modifier: Modifier = Modifier, onNewTemplate: () -> Unit, onNewFolder: () -> Unit) {
    val dash = androidx.compose.ui.graphics.Color(0xFFB9AC97)
    Column(modifier) {
        Box(Modifier.fillMaxWidth().aspectRatio(.92f).padding(top = 9.dp)) {
            androidx.compose.foundation.Canvas(Modifier.fillMaxSize()) {
                val effect = androidx.compose.ui.graphics.PathEffect.dashPathEffect(floatArrayOf(6.dp.toPx(), 4.dp.toPx()))
                drawRoundRect(
                    color = dash,
                    cornerRadius = androidx.compose.ui.geometry.CornerRadius(8.dp.toPx()),
                    style = androidx.compose.ui.graphics.drawscope.Stroke(width = 1.2.dp.toPx(), pathEffect = effect),
                )
                val y = size.height / 2
                drawLine(dash, androidx.compose.ui.geometry.Offset(8.dp.toPx(), y), androidx.compose.ui.geometry.Offset(size.width - 8.dp.toPx(), y),
                    strokeWidth = 1.dp.toPx(), pathEffect = effect)
            }
            Column(Modifier.fillMaxSize()) {
                NewTileHalf(tr(R.string.template_new), Icons.Filled.Add, Modifier.weight(1f).fillMaxWidth(), onNewTemplate)
                NewTileHalf(tr(R.string.template_new_folder), Icons.Outlined.CreateNewFolder, Modifier.weight(1f).fillMaxWidth(), onNewFolder)
            }
        }
        Text(" ", style = MaterialTheme.typography.bodyMedium, modifier = Modifier.padding(top = 6.dp))
        Text(" ", fontSize = 11.sp)
    }
}

@Composable
private fun NewTileHalf(label: String, icon: ImageVector, modifier: Modifier, onClick: () -> Unit) {
    Column(
        modifier.clip(RoundedCornerShape(8.dp)).clickable(onClick = onClick).padding(horizontal = 4.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        Icon(icon, contentDescription = null, tint = CangxiaMuted, modifier = Modifier.size(22.dp))
        ThemeText(label, style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Medium, color = CangxiaInk,
            maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.padding(top = 2.dp), backgroundForOutline = MarketBg)
    }
}

/** A template's name: the string resource of a built-in one, the writer's own name for theirs. */
fun templateName(id: String): String =
    TemplateCatalog.entry(id)?.let { tr(it.nameRes) } ?: UserTemplateStore.cachedName(id).orEmpty()

/** A template's example at the design's page proportions (340 × 600), top-aligned and clipped. */
@Composable
fun TemplateThumb(template: LetterTemplate, modifier: Modifier = Modifier) {
    Box(
        modifier
            .aspectRatio(340f / 600f)
            .clip(RoundedCornerShape(8.dp))
            .border(1.dp, CangxiaBorder, RoundedCornerShape(8.dp))
            .background(androidx.compose.ui.graphics.Color(0xFFF3EDE3)),
    ) {
        TemplateSampleCanvas(template, Modifier.wrapContentHeight(Alignment.Top, unbounded = true))
    }
}

/** One template: the large example, its one-line description, 收藏, and 使用这个模板. */
@Composable
fun TemplateDetailScreen(
    id: String,
    onBack: () -> Unit,
    onUse: (String) -> Unit,
    picking: Boolean = false,
) {
    val context = LocalContext.current
    val template by produceState<LetterTemplate?>(null, id) { value = withContext(Dispatchers.IO) { TemplateCatalog.get(context, id) } }
    var favorite by remember { mutableStateOf(id in TemplateMarketPrefs.favorites(context)) }
    Column(Modifier.fillMaxSize().background(MarketBg)) {
        Row(Modifier.fillMaxWidth().padding(horizontal = 4.dp, vertical = 4.dp), verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = tr(R.string.back), tint = CangxiaInk) }
            ThemeText(template?.displayName?.ifEmpty { null } ?: templateName(id), style = MaterialTheme.typography.titleLarge, color = CangxiaInk, modifier = Modifier.weight(1f), backgroundForOutline = MarketBg)
            IconButton(onClick = { favorite = TemplateMarketPrefs.toggleFavorite(context, id) }) {
                Icon(
                    if (favorite) Icons.Filled.Favorite else Icons.Filled.FavoriteBorder,
                    contentDescription = tr(if (favorite) R.string.template_unfavorite else R.string.template_favorite),
                    tint = if (favorite) CangxiaAccent else CangxiaInk,
                )
            }
        }
        val t = template ?: return@Column
        Column(Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(horizontal = 20.dp)) {
            Box(Modifier.fillMaxWidth().clip(RoundedCornerShape(10.dp)).border(1.dp, CangxiaBorder, RoundedCornerShape(10.dp))) {
                TemplateSampleCanvas(t)
            }
            Spacer(Modifier.height(12.dp))
            val desc = TemplateCatalog.entry(id)?.let { tr(it.descRes) }
                ?: tr(R.string.template_user_desc, t.fields.joinToString(" \u00B7 ") { it.label(templateLanguage(context.resources.configuration.locales[0])) })
            ThemeText(desc, style = MaterialTheme.typography.bodyMedium, color = CangxiaMuted, backgroundForOutline = MarketBg)
            Spacer(Modifier.height(16.dp))
        }
        Button(
            onClick = { onUse(id) },
            colors = ButtonDefaults.buttonColors(containerColor = CangxiaAccent, contentColor = CangxiaInk),
            modifier = Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 12.dp).navigationBarsPadding(),
        ) {
            ThemeText(tr(if (picking) R.string.template_use_for_letter else R.string.template_use), fontWeight = FontWeight.Medium, backgroundForOutline = CangxiaAccent)
        }
    }
}
