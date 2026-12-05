package com.zilo1002.cangxia.ui.editor.features

import com.zilo1002.cangxia.util.tr

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Tab
import androidx.compose.material3.ScrollableTabRow
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.produceState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.zilo1002.cangxia.R
import com.zilo1002.cangxia.data.EmojiCatalog
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import android.graphics.Paint
import com.zilo1002.cangxia.ui.theme.CangxiaAccentDark
import com.zilo1002.cangxia.ui.theme.CangxiaInk
import com.zilo1002.cangxia.ui.theme.CangxiaMuted

/** Emoji per tab with the ones this phone can't draw left out; worked out once. */
private object DrawableEmoji {
    @Volatile private var cache: List<List<String>>? = null

    suspend fun lists(): List<List<String>> = cache ?: withContext(Dispatchers.Default) {
        cache ?: run {
            val paint = Paint()
            EmojiCatalog.map { cat -> cat.emoji.filter { runCatching { paint.hasGlyph(it) }.getOrDefault(true) } }
                .also { cache = it }
        }
    }
}

/**
 * Bottom sheet with emoji in scrollable tabs (smileys, hearts, people,
 * animals, plants & sky, food, activities, travel, objects, symbols).
 * Emoji the phone's font can't show are hidden. Tapping one calls
 * [onPicked]; the caller inserts it inline at the cursor.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun EmojiPickerSheet(
    onPicked: (emoji: String) -> Unit,
    onDismiss: () -> Unit,
) {
    var tab by remember { mutableIntStateOf(0) }
    val lists by produceState<List<List<String>>?>(initialValue = null) { value = DrawableEmoji.lists() }

    ModalBottomSheet(onDismissRequest = onDismiss) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(bottom = 32.dp),
        ) {
            Text(
                text = stringResource(R.string.m2_emoji_title),
                fontSize = 18.sp,
                color = CangxiaInk,
                modifier = Modifier.padding(horizontal = 20.dp),
            )
            Spacer(modifier = Modifier.height(12.dp))
            ScrollableTabRow(selectedTabIndex = tab, edgePadding = 12.dp) {
                EmojiCatalog.forEachIndexed { index, cat ->
                    Tab(
                        selected = tab == index,
                        onClick = { tab = index },
                        text = {
                            Text(
                                text = tr(cat.label),
                                color = if (tab == index) CangxiaAccentDark else CangxiaMuted,
                            )
                        },
                    )
                }
            }
            Spacer(modifier = Modifier.height(8.dp))
            LazyVerticalGrid(
                columns = GridCells.Fixed(7),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(380.dp)
                    .padding(horizontal = 12.dp),
            ) {
                items(lists?.getOrNull(tab).orEmpty(), key = { it }) { emoji ->
                    Text(
                        text = emoji,
                        fontSize = 28.sp,
                        textAlign = TextAlign.Center,
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { onPicked(emoji) }
                            .padding(vertical = 8.dp),
                    )
                }
            }
        }
    }
}
