package com.zilo1002.cangxia.ui.manual
import com.zilo1002.cangxia.ui.theme.ThemeText

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.zilo1002.cangxia.R
import com.zilo1002.cangxia.ui.adaptive.readableWidth
import com.zilo1002.cangxia.ui.theme.CangxiaBackground
import com.zilo1002.cangxia.ui.theme.CangxiaBorder
import com.zilo1002.cangxia.ui.theme.CangxiaInk
import com.zilo1002.cangxia.ui.theme.CangxiaMuted
import com.zilo1002.cangxia.util.tr

/** One feature of the 使用手册: its name and what it does. */
internal typealias ManualItem = Pair<Int, Int>

/** 2.3.1: a group of related features under one heading (写作与编辑, 模板与纸张, …). */
internal data class ManualGroup(val title: Int, val items: List<ManualItem>)

/** 2.3.0 使用手册; 2.3.1: organised by feature group, each group listing its features. Offline, nothing is loaded. */
internal val MANUAL_GROUPS: List<ManualGroup> = listOf(
    ManualGroup(R.string.manual_group_write, listOf(
        R.string.manual_write_title to R.string.manual_write_body,
        R.string.manual_media_title to R.string.manual_media_body,
        R.string.manual_history_title to R.string.manual_history_body,
    )),
    ManualGroup(R.string.manual_group_templates, listOf(
        R.string.manual_templates_title to R.string.manual_templates_body,
        R.string.manual_papers_title to R.string.manual_papers_body,
    )),
    ManualGroup(R.string.manual_group_browse, listOf(
        R.string.manual_views_title to R.string.manual_views_body,
        R.string.manual_tags_title to R.string.manual_tags_body,
        R.string.manual_table_title to R.string.manual_table_body,
        R.string.manual_search_title to R.string.manual_search_body,
    )),
    ManualGroup(R.string.manual_group_export, listOf(
        R.string.manual_export_title to R.string.manual_export_body,
    )),
    ManualGroup(R.string.manual_group_privacy, listOf(
        R.string.manual_lock_app_title to R.string.manual_lock_app_body,
        R.string.manual_lock_title to R.string.manual_lock_body,
    )),
    ManualGroup(R.string.manual_group_backup, listOf(
        R.string.manual_backup_title to R.string.manual_backup_body,
    )),
    ManualGroup(R.string.manual_group_personal, listOf(
        R.string.manual_theme_title to R.string.manual_theme_body,
        R.string.manual_time_title to R.string.manual_time_body,
        R.string.manual_splash_title to R.string.manual_splash_body,
    )),
    ManualGroup(R.string.manual_group_countdown, listOf(
        R.string.manual_countdown_title to R.string.manual_countdown_body,
        R.string.manual_countdown_bg_title to R.string.manual_countdown_bg_body,
    )),
    ManualGroup(R.string.manual_group_other, listOf(
        R.string.manual_cache_title to R.string.manual_cache_body,
    )),
)

@Composable
fun ManualScreen(onBack: () -> Unit) {
    // All manual sections start closed; only a deliberate tap opens one.
    var expanded by androidx.compose.runtime.saveable.rememberSaveable { androidx.compose.runtime.mutableStateOf(emptyList<Int>()) }
    Scaffold(
        containerColor = CangxiaBackground,
        topBar = {
            Row(Modifier.fillMaxWidth().padding(8.dp), verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = onBack) {
                    Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = tr(R.string.back), tint = CangxiaInk)
                }
                ThemeText(tr(R.string.manual_title), style = MaterialTheme.typography.titleLarge, color = CangxiaInk, backgroundForOutline = CangxiaBackground)
            }
        },
    ) { padding ->
        // LazyColumn: group headers are keyed items and an expanded group's entries are
        // separate keyed items, so only visible headers/entries are composed — collapsed
        // groups and off-screen entries cost nothing. Same order/spacing as before.
        LazyColumn(
            Modifier
                .fillMaxSize()
                .padding(padding)
                .readableWidth()
                .padding(horizontal = 20.dp),
        ) {
            item(key = "manual-intro") {
                ThemeText(tr(R.string.manual_intro), style = MaterialTheme.typography.bodyMedium, color = CangxiaMuted, backgroundForOutline = CangxiaBackground)
            }
            item(key = "manual-intro-spacer") { Spacer(Modifier.height(8.dp)) }
            MANUAL_GROUPS.forEachIndexed { g, group ->
                val open = g in expanded
                item(key = "manual-group-$g") {
                    Column {
                        HorizontalDivider(color = CangxiaBorder, modifier = Modifier.padding(top = 8.dp))
                        Row(
                            Modifier
                                .fillMaxWidth()
                                .clickable { expanded = if (open) expanded - g else expanded + g }
                                .padding(vertical = 12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            ThemeText(tr(group.title), style = MaterialTheme.typography.titleMedium, color = CangxiaInk, modifier = Modifier.weight(1f), backgroundForOutline = CangxiaBackground)
                            ThemeText(if (open) "\u25BE" else "\u25B8", color = CangxiaMuted, backgroundForOutline = CangxiaBackground)
                        }
                    }
                }
                if (open) items(group.items, key = { (title, _) -> "manual-item-$g-$title" }) { (title, body) ->
                    Column(Modifier.padding(start = 10.dp, bottom = 12.dp)) {
                        ThemeText("\u00B7 " + tr(title), style = MaterialTheme.typography.titleSmall, color = CangxiaInk, backgroundForOutline = CangxiaBackground)
                        Spacer(Modifier.height(4.dp))
                        ThemeText(tr(body), style = MaterialTheme.typography.bodyMedium, color = CangxiaInk, backgroundForOutline = CangxiaBackground)
                    }
                }
            }
            item(key = "manual-bottom-spacer") { Spacer(Modifier.height(32.dp)) }
        }
    }
}
