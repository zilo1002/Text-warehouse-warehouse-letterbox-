package com.zilo1002.cangxia.ui.about

import android.content.Context
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.zilo1002.cangxia.R
import com.zilo1002.cangxia.ui.theme.CangxiaAccentDark
import com.zilo1002.cangxia.ui.theme.CangxiaBackground
import com.zilo1002.cangxia.ui.theme.CangxiaInk
import com.zilo1002.cangxia.ui.theme.CangxiaMuted
import com.zilo1002.cangxia.util.tr
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/** One version's notes: "1.9.0" and its points. */
data class ChangelogEntry(val version: String, val points: List<String>)

/** 1.9.0 更新日志: assets/changelog.md (made from README's "## x.y.z 更新" sections by tools/changelog.py). */
object Changelog {
    fun parse(markdown: String): List<ChangelogEntry> {
        val result = ArrayList<ChangelogEntry>()
        var version: String? = null
        var points = ArrayList<String>()
        fun flush() { version?.let { result += ChangelogEntry(it, points) }; points = ArrayList() }
        for (raw in markdown.lines()) {
            val line = raw.trimEnd()
            val heading = Regex("^## (\\d+\\.\\d+\\.\\d+)").find(line)
            if (heading != null) { flush(); version = heading.groupValues[1]; continue }
            if (version == null) continue
            val trimmed = line.trim()
            when {
                trimmed.startsWith("- ") -> points += trimmed.removePrefix("- ").trim()
                trimmed.isNotEmpty() && points.isNotEmpty() -> points[points.lastIndex] = points.last() + " " + trimmed
                trimmed.isNotEmpty() -> points += trimmed
            }
        }
        flush()
        return result
    }

    suspend fun load(context: Context): List<ChangelogEntry> = withContext(Dispatchers.IO) {
        runCatching { context.assets.open("changelog.md").bufferedReader().use { parse(it.readText()) } }.getOrDefault(emptyList())
    }
}

/** Full-screen list of every version's notes, newest first. */
@Composable
fun ChangelogDialog(onDismiss: () -> Unit) {
    val context = LocalContext.current
    val entries by produceState<List<ChangelogEntry>?>(null) { value = Changelog.load(context) }
    Dialog(onDismissRequest = onDismiss, properties = DialogProperties(usePlatformDefaultWidth = false)) {
        Column(Modifier.fillMaxSize().background(CangxiaBackground).statusBarsPadding().navigationBarsPadding()) {
            Row(Modifier.fillMaxWidth().padding(8.dp), verticalAlignment = Alignment.CenterVertically) {
                Text(tr(R.string.about_changelog), style = MaterialTheme.typography.titleLarge, color = CangxiaInk, modifier = Modifier.weight(1f).padding(start = 12.dp))
                IconButton(onClick = onDismiss) { Icon(Icons.Default.Close, contentDescription = tr(R.string.close), tint = CangxiaInk) }
            }
            LazyColumn(Modifier.fillMaxSize().padding(horizontal = 20.dp)) {
                items(entries.orEmpty(), key = { it.version }) { entry ->
                    Spacer(Modifier.height(12.dp))
                    Text(entry.version, style = MaterialTheme.typography.titleMedium, color = CangxiaAccentDark)
                    Spacer(Modifier.height(6.dp))
                    for (point in entry.points) {
                        Row(Modifier.padding(vertical = 3.dp)) {
                            Text("•  ", color = CangxiaMuted)
                            Text(point, style = MaterialTheme.typography.bodyMedium, color = CangxiaInk)
                        }
                    }
                    Spacer(Modifier.height(8.dp))
                }
                item { Spacer(Modifier.height(24.dp)) }
            }
        }
    }
}
