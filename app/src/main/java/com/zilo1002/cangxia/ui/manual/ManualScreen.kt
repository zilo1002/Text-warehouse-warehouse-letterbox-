package com.zilo1002.cangxia.ui.manual

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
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

/** 2.3.0 使用手册: the main features in short sections, in the app's language. Offline, nothing is loaded. */
internal val MANUAL_SECTIONS: List<Pair<Int, Int>> = listOf(
    R.string.manual_write_title to R.string.manual_write_body,
    R.string.manual_templates_title to R.string.manual_templates_body,
    R.string.manual_countdown_title to R.string.manual_countdown_body,
    R.string.manual_papers_title to R.string.manual_papers_body,
    R.string.manual_views_title to R.string.manual_views_body,
    R.string.manual_tags_title to R.string.manual_tags_body,
    R.string.manual_table_title to R.string.manual_table_body,
    R.string.manual_export_title to R.string.manual_export_body,
    R.string.manual_lock_title to R.string.manual_lock_body,
    R.string.manual_backup_title to R.string.manual_backup_body,
    R.string.manual_cache_title to R.string.manual_cache_body,
    R.string.manual_theme_title to R.string.manual_theme_body,
)

@Composable
fun ManualScreen(onBack: () -> Unit) {
    Scaffold(
        containerColor = CangxiaBackground,
        topBar = {
            Row(Modifier.fillMaxWidth().padding(8.dp), verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = onBack) {
                    Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = tr(R.string.back), tint = CangxiaInk)
                }
                Text(tr(R.string.manual_title), style = MaterialTheme.typography.titleLarge, color = CangxiaInk)
            }
        },
    ) { padding ->
        Column(
            Modifier
                .fillMaxSize()
                .padding(padding)
                .verticalScroll(rememberScrollState())
                .readableWidth()
                .padding(horizontal = 20.dp),
        ) {
            Text(tr(R.string.manual_intro), style = MaterialTheme.typography.bodyMedium, color = CangxiaMuted)
            Spacer(Modifier.height(12.dp))
            MANUAL_SECTIONS.forEachIndexed { i, (title, body) ->
                if (i > 0) HorizontalDivider(color = CangxiaBorder, modifier = Modifier.padding(vertical = 12.dp))
                Text(tr(title), style = MaterialTheme.typography.titleMedium, color = CangxiaInk)
                Spacer(Modifier.height(6.dp))
                Text(tr(body), style = MaterialTheme.typography.bodyMedium, color = CangxiaInk)
            }
            Spacer(Modifier.height(32.dp))
        }
    }
}
