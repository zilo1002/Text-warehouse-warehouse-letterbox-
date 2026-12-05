package com.zilo1002.cangxia.ui.editor.features

import com.zilo1002.cangxia.util.tr

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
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
 * 1.8.9 表情 panel, docked where the toolbar is (not a sheet over the letter, so an emoji can be dragged out onto
 * it). Emoji the phone's font can't show are hidden. A tap inserts the emoji at the cursor ([onPicked]); a long
 * press picks it up and dropping it on the letter makes it a sticker ([drag]).
 */
@Composable
fun EmojiPanel(
    onPicked: (emoji: String) -> Unit,
    drag: StickerDragState,
    onClose: () -> Unit,
) {
    var tab by remember { mutableIntStateOf(0) }
    val lists by produceState<List<List<String>>?>(initialValue = null) { value = DrawableEmoji.lists() }
    InlinePanelFrame(
        tabs = EmojiCatalog.map { tr(it.label) },
        selected = tab,
        onTab = { tab = it },
        hint = tr(R.string.emoji_drag_hint),
        onClose = onClose,
    ) {
        LazyVerticalGrid(
            columns = GridCells.Fixed(8),
            modifier = Modifier.fillMaxSize().padding(horizontal = 8.dp),
        ) {
            items(lists?.getOrNull(tab).orEmpty(), key = { it }) { emoji ->
                Text(
                    text = emoji,
                    fontSize = 27.sp,
                    textAlign = TextAlign.Center,
                    modifier = Modifier
                        .fillMaxWidth()
                        .stickerDragSource(com.zilo1002.cangxia.data.PlacedSticker.KIND_EMOJI, emoji, drag) { onPicked(emoji) }
                        .padding(vertical = 8.dp),
                )
            }
        }
    }
}
