package com.zilo1002.cangxia.ui.editor.features

import com.zilo1002.cangxia.ui.theme.CleanDialogWindow
import com.zilo1002.cangxia.ui.theme.ThemeText
import androidx.compose.material3.MaterialTheme

import com.zilo1002.cangxia.util.tr

import com.zilo1002.cangxia.R

import android.content.Context
import android.util.LruCache
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.res.ResourcesCompat
import com.zilo1002.cangxia.data.CloudFonts
import com.zilo1002.cangxia.data.UserFontStore
import com.zilo1002.cangxia.ui.theme.CangxiaAccentDark
import com.zilo1002.cangxia.ui.theme.CangxiaBorder
import com.zilo1002.cangxia.ui.theme.CangxiaInk
import com.zilo1002.cangxia.ui.theme.CangxiaMuted
import com.zilo1002.cangxia.ui.theme.CangxiaPaper
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/** Picker tabs. Index is saved across recomposition. */
internal val FontPickerTabs = listOf(R.string.font_tab_zh, R.string.font_tab_en, R.string.font_tab_mine)

private const val SAMPLE_ZH = "「见字如面」"
private const val SAMPLE_EN = "Dear you,"

// Picker previews only: a small LRU so scrolling through ~40 fonts never keeps them all in memory.
private val previewFamilies by lazy { LruCache<String, FontFamily>(10) }

/** Loads the preview family for a bundled or imported font. Blocking: call off the main thread. */
private fun loadPreviewFamily(context: Context, key: String): FontFamily? {
    previewFamilies.get(key)?.let { return it }
    val family = when {
        UserFontStore.isUserFontId(key) -> userFontFamily(key)
        cloudFontSpec(key) != null -> CloudFonts.fileFor(cloudFontSpec(key)!!)?.let { file ->
            runCatching { android.graphics.Typeface.createFromFile(file) }.getOrNull()?.let { FontFamily(it) }
        }
        else -> bundledFontRes(key)?.let { res ->
            runCatching { ResourcesCompat.getFont(context, res) }.getOrNull()?.let { FontFamily(it) }
        }
    } ?: return null
    previewFamilies.put(key, family)
    return family
}

/**
 * The family to preview [key] in. System families are immediate; bundled and imported fonts load on
 * a background thread when their row first scrolls into view, so opening the picker reads no font files.
 * Null while loading (or when an imported font cannot be read).
 */
@Composable
private fun rememberPreviewFamily(key: String): FontFamily? {
    val context = LocalContext.current.applicationContext
    val spec = cloudFontSpec(key)
    val readyFiles by CloudFonts.ready.collectAsState()
    // A downloadable font that is not on the device yet has nothing to preview (the row says so instead).
    val cloudReady = spec == null || spec.file in readyFiles
    val needsLoading = (bundledFontRes(key) != null || spec != null || UserFontStore.isUserFontId(key)) && cloudReady
    val initial = remember(key, cloudReady) { if (needsLoading) previewFamilies.get(key) else if (spec != null) null else fontFamilyFor(key).first }
    val state = produceState(initial, key, cloudReady) {
        if (value == null && needsLoading) {
            value = withContext(Dispatchers.IO) { loadPreviewFamily(context, key) }
        }
    }
    return state.value
}

/**
 * 2.1.0: the font picker is the panel's only scrolling list. [header] items (the font tools) come first, the
 * 中文 / English / 我的字体 tabs stay pinned at the top once scrolled to, then the fonts of the chosen tab.
 */
@OptIn(ExperimentalFoundationApi::class)
@Composable
internal fun FontPicker(
    currentFamily: String,
    onFamily: (String) -> Unit,
    modifier: Modifier = Modifier,
    header: LazyListScope.() -> Unit = {},
) {
    val context = LocalContext.current
    remember { UserFontStore.init(context) }
    val userFonts by UserFontStore.fonts.collectAsState()
    remember { CloudFonts.init(context) }
    val readyFiles by CloudFonts.ready.collectAsState()
    val downloadingFiles by CloudFonts.downloading.collectAsState()
    var tab by rememberSaveable { mutableStateOf(fontPickerTabFor(currentFamily)) }
    var importing by remember { mutableStateOf(false) }
    var pendingDelete by remember { mutableStateOf<UserFontStore.UserFont?>(null) }
    val scope = rememberCoroutineScope()

    val importLauncher = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) {
            importing = true
            scope.launch {
                try {
                    val font = UserFontStore.import(context, uri)
                    tab = 2
                    onFamily(font.id)
                    Toast.makeText(context, tr(R.string.font_imported, font.name), Toast.LENGTH_SHORT).show()
                } catch (e: Exception) {
                    val message = (e as? IllegalArgumentException)?.message ?: tr(R.string.font_import_failed)
                    Toast.makeText(context, message, Toast.LENGTH_LONG).show()
                } finally {
                    importing = false
                }
            }
        }
    }

    LazyColumn(modifier = modifier, contentPadding = PaddingValues(horizontal = 16.dp, vertical = 16.dp)) {
        header()
        // Tabs, pinned while the fonts scroll under them.
        stickyHeader(key = "font-tabs") {
    Box(modifier = Modifier.fillMaxWidth().background(CangxiaPaper).padding(bottom = 8.dp)) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(10.dp))
            .border(1.dp, CangxiaBorder, RoundedCornerShape(10.dp)),
    ) {
        FontPickerTabs.forEachIndexed { index, title ->
            val selected = tab == index
            Box(
                modifier = Modifier
                    .weight(1f)
                    .background(if (selected) CangxiaAccentDark else Color.Transparent)
                    .clickable { tab = index }
                    .padding(vertical = 8.dp),
                contentAlignment = Alignment.Center,
            ) {
                ThemeText(text = tr(title), fontSize = 14.sp, color = if (selected) CangxiaPaper else CangxiaInk, backgroundForOutline = MaterialTheme.colorScheme.surface)
            }
        }
    }
    }
        }
        when (tab) {
            0 -> {
                item(key = "h-system") { SectionHeader(tr(R.string.font_section_system)) }
                items(SystemFontChoices, key = { it.first }) { (key, label) ->
                    FontRow(key, tr(label), null, "见字如面 · Hello", currentFamily == key, onClick = { onFamily(key) })
                }
                item(key = "h-zh") { SectionHeader(tr(R.string.font_section_zh)) }
                items(BundledFonts.filter { it.group == FontGroup.Chinese }, key = { it.key }) { font ->
                    val spec = font.cloud
                    val ready = spec == null || spec.file in readyFiles
                    val busy = spec != null && spec.file in downloadingFiles
                    val status = when {
                        ready -> null
                        busy -> tr(R.string.font_cloud_downloading)
                        else -> tr(R.string.font_cloud_tap_to_download, formatFontSize(spec!!.bytes))
                    }
                    FontRow(font.key, font.displayName(), status ?: font.displayStyle(), SAMPLE_ZH, currentFamily == font.key, onClick = {
                        onFamily(font.key)
                        if (spec != null && !ready) scope.launch {
                            if (!CloudFonts.ensure(spec)) Toast.makeText(context, tr(R.string.font_cloud_failed), Toast.LENGTH_LONG).show()
                        }
                    })
                }
            }
            1 -> {
                item(key = "h-en") { SectionHeader(tr(R.string.font_section_en)) }
                items(BundledFonts.filter { it.group == FontGroup.English }, key = { it.key }) { font ->
                    FontRow(font.key, font.displayName(), font.displayStyle(), SAMPLE_EN, currentFamily == font.key, onClick = { onFamily(font.key) })
                }
            }
            else -> {
                item(key = "import") {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(8.dp))
                            .clickable(enabled = !importing) { importLauncher.launch(UserFontStore.PICKER_MIME_TYPES) }
                            .padding(vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Icon(Icons.Default.Add, contentDescription = null, tint = CangxiaAccentDark, modifier = Modifier.size(20.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        ThemeText(
                            text = if (importing) tr(R.string.font_importing) else tr(R.string.font_import),
                            fontSize = 16.sp,
                            color = CangxiaAccentDark,
                        backgroundForOutline = MaterialTheme.colorScheme.surface,)
                    }
                }
                item(key = "import-hint") {
                    ThemeText(
                        text = tr(R.string.font_import_hint),
                        fontSize = 12.sp,
                        color = CangxiaMuted,
                        modifier = Modifier.padding(bottom = 8.dp),
                    backgroundForOutline = MaterialTheme.colorScheme.surface,)
                }
                if (userFonts.isEmpty()) {
                    item(key = "empty") {
                        ThemeText(text = tr(R.string.font_none_imported), fontSize = 14.sp, color = CangxiaMuted, modifier = Modifier.padding(vertical = 12.dp), backgroundForOutline = MaterialTheme.colorScheme.surface)
                    }
                } else {
                    item(key = "h-mine") { SectionHeader(tr(R.string.font_tab_mine)) }
                    items(userFonts, key = { it.id }) { font ->
                        FontRow(
                            key = font.id,
                            label = font.name,
                            style = null,
                            sample = "见字如面 Dear you,",
                            selected = currentFamily == font.id,
                            onClick = { onFamily(font.id) },
                            onDelete = { pendingDelete = font },
                        )
                    }
                }
            }
        }
    }

    pendingDelete?.let { font ->
        AlertDialog(
            onDismissRequest = { pendingDelete = null },
            title = { CleanDialogWindow(); ThemeText(tr(R.string.font_delete_title), backgroundForOutline = MaterialTheme.colorScheme.surface) },
            text = { ThemeText(tr(R.string.font_delete_body, font.name), backgroundForOutline = MaterialTheme.colorScheme.surface) },
            confirmButton = {
                TextButton(onClick = {
                    pendingDelete = null
                    scope.launch {
                        UserFontStore.delete(context, font.id)
                        previewFamilies.remove(font.id)
                        if (currentFamily == font.id) onFamily("default")
                    }
                }) { ThemeText(tr(R.string.delete), backgroundForOutline = MaterialTheme.colorScheme.surface) }
            },
            dismissButton = { TextButton(onClick = { pendingDelete = null }) { ThemeText(tr(R.string.cancel), backgroundForOutline = MaterialTheme.colorScheme.surface) } },
        )
    }
}

@Composable
private fun SectionHeader(text: String) {
    ThemeText(
        text = text,
        fontSize = 12.sp,
        color = CangxiaMuted,
        modifier = Modifier.padding(top = 10.dp, bottom = 4.dp),
    backgroundForOutline = MaterialTheme.colorScheme.surface,)
}

@Composable
private fun FontRow(
    key: String,
    label: String,
    style: String?,
    sample: String,
    selected: Boolean,
    onClick: () -> Unit,
    onDelete: (() -> Unit)? = null,
) {
    val family = rememberPreviewFamily(key)
    val weight = if (key == "bold") FontWeight.Bold else FontWeight.Normal
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(8.dp))
            .background(if (selected) CangxiaBorder.copy(alpha = 0.35f) else Color.Transparent)
            .clickable(onClick = onClick)
            .padding(horizontal = 6.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(modifier = Modifier.weight(1f)) {
            // Sample and name in the font itself; a faint default-font placeholder while it loads.
            ThemeText(
                text = sample,
                fontFamily = family ?: FontFamily.Default,
                fontWeight = weight,
                fontSize = 22.sp,
                color = if (family == null) CangxiaMuted.copy(alpha = 0.4f) else CangxiaInk,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            backgroundForOutline = if (selected) CangxiaBorder else MaterialTheme.colorScheme.surface,)
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                ThemeText(
                    text = label,
                    fontFamily = family ?: FontFamily.Default,
                    fontWeight = weight,
                    fontSize = 15.sp,
                    color = CangxiaMuted,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f, fill = false),
                backgroundForOutline = if (selected) CangxiaBorder else MaterialTheme.colorScheme.surface,)
                if (style != null) ThemeText(text = style, fontSize = 11.sp, color = CangxiaMuted.copy(alpha = 0.8f), maxLines = 1, backgroundForOutline = if (selected) CangxiaBorder else MaterialTheme.colorScheme.surface)
            }
        }
        if (selected) {
            Icon(Icons.Default.Check, contentDescription = tr(R.string.selected_cd), tint = CangxiaAccentDark, modifier = Modifier.size(18.dp))
        }
        if (onDelete != null) {
            IconButton(onClick = onDelete) {
                Icon(Icons.Default.Delete, contentDescription = tr(R.string.font_delete_title), tint = CangxiaMuted)
            }
        }
    }
}

/** "5.6 MB" style size for the download hint. */
internal fun formatFontSize(bytes: Long): String = String.format(java.util.Locale.ROOT, "%.1f MB", bytes / 1_048_576.0)
