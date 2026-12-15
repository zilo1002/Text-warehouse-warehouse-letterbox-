package com.zilo1002.cangxia.ui.templates

import android.content.Context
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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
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

/** 2.2.0 模板市集: 收藏 and 最近使用, kept in the app's preferences. */
object TemplateMarketPrefs {
    /** Picked in 换模板 to go back to a plain letter. */
    const val NO_TEMPLATE = "none"
    private const val FAVORITES = "template_favorites"
    private const val RECENT = "template_recent"
    private const val RECENT_MAX = 8

    private fun prefs(context: Context) = context.getSharedPreferences("cangxia_preferences", Context.MODE_PRIVATE)
    private fun list(context: Context, key: String) =
        prefs(context).getString(key, "").orEmpty().split(',').filter { it in TemplateCatalog.ids }

    fun favorites(context: Context): List<String> = list(context, FAVORITES)
    fun recent(context: Context): List<String> = list(context, RECENT)

    fun toggleFavorite(context: Context, id: String): Boolean {
        val now = favorites(context)
        val next = if (id in now) now - id else listOf(id) + now
        prefs(context).edit().putString(FAVORITES, next.joinToString(",")).apply()
        return id in next
    }

    fun markUsed(context: Context, id: String) {
        val next = (listOf(id) + recent(context).filter { it != id }).take(RECENT_MAX)
        prefs(context).edit().putString(RECENT, next.joinToString(",")).apply()
    }
}

private val MarketBg = androidx.compose.ui.graphics.Color(0xFFF0EEE6)

/**
 * The market: 收藏 + 最近使用 on top, category tabs, then every template as a two-column grid of cards drawn
 * with its own example. A card opens its details ([TemplateDetailScreen]).
 */
@Composable
fun TemplateMarketScreen(
    onBack: () -> Unit,
    onOpen: (String) -> Unit,
    /** 换模板: also offers going back to plain paper. */
    picking: Boolean = false,
    onPickNone: () -> Unit = {},
) {
    val context = LocalContext.current
    val templates by produceState<Map<String, LetterTemplate>?>(null) { value = withContext(Dispatchers.IO) { TemplateCatalog.all(context) } }
    var tab by rememberSaveable { mutableIntStateOf(0) }
    val favorites = remember { TemplateMarketPrefs.favorites(context) }
    val recent = remember { TemplateMarketPrefs.recent(context) }
    Column(Modifier.fillMaxSize().background(MarketBg)) {
        Row(Modifier.fillMaxWidth().padding(horizontal = 4.dp, vertical = 4.dp), verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = tr(R.string.back), tint = CangxiaInk) }
            Text(tr(if (picking) R.string.template_change_title else R.string.template_market_title), style = MaterialTheme.typography.titleLarge, color = CangxiaInk, modifier = Modifier.weight(1f))
            if (picking) TextButton(onClick = onPickNone) { Text(tr(R.string.template_none), color = CangxiaInk) }
        }
        ScrollableTabRow(selectedTabIndex = tab, containerColor = MarketBg, contentColor = CangxiaInk, edgePadding = 12.dp, divider = {}) {
            TemplateCatalog.categories.forEachIndexed { i, (_, res) ->
                Tab(selected = tab == i, onClick = { tab = i }, text = { Text(tr(res)) })
            }
        }
        val all = templates ?: return@Column
        val category = TemplateCatalog.categories[tab].first
        val shown = TemplateCatalog.ids.filter { category == "all" || all[it]?.category == category }
        val pinned = (favorites + recent.filter { it !in favorites }).filter { it in all }
        LazyVerticalGrid(
            columns = GridCells.Fixed(2),
            modifier = Modifier.fillMaxSize(),
            contentPadding = androidx.compose.foundation.layout.PaddingValues(12.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            if (category == "all" && pinned.isNotEmpty()) {
                item(key = "pinned", span = { GridItemSpan(2) }) {
                    Column {
                        Text(tr(R.string.template_favorites_recent), style = MaterialTheme.typography.labelLarge, color = CangxiaMuted)
                        Spacer(Modifier.height(8.dp))
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            items(pinned, key = { "p$it" }) { id ->
                                val t = all.getValue(id)
                                Column(Modifier.width(76.dp).clickable { onOpen(id) }) {
                                    TemplateThumb(t, Modifier.fillMaxWidth())
                                    Text(templateName(id), fontSize = 11.sp, color = CangxiaInk, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.padding(top = 4.dp))
                                }
                            }
                        }
                    }
                }
            }
            items(shown, key = { it }) { id ->
                val t = all.getValue(id)
                Column(Modifier.clickable { onOpen(id) }) {
                    TemplateThumb(t, Modifier.fillMaxWidth())
                    Text(templateName(id), style = MaterialTheme.typography.bodyMedium, color = CangxiaInk, modifier = Modifier.padding(top = 6.dp))
                }
            }
            item(key = "end", span = { GridItemSpan(2) }) { Spacer(Modifier.navigationBarsPadding()) }
        }
    }
}

fun templateName(id: String): String = TemplateCatalog.entry(id)?.let { tr(it.nameRes) }.orEmpty()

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
            Text(templateName(id), style = MaterialTheme.typography.titleLarge, color = CangxiaInk, modifier = Modifier.weight(1f))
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
            Text(TemplateCatalog.entry(id)?.let { tr(it.descRes) }.orEmpty(), style = MaterialTheme.typography.bodyMedium, color = CangxiaMuted)
            Spacer(Modifier.height(16.dp))
        }
        Button(
            onClick = { onUse(id) },
            colors = ButtonDefaults.buttonColors(containerColor = CangxiaAccent, contentColor = CangxiaInk),
            modifier = Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 12.dp).navigationBarsPadding(),
        ) {
            Text(tr(if (picking) R.string.template_use_for_letter else R.string.template_use), fontWeight = FontWeight.Medium)
        }
    }
}
