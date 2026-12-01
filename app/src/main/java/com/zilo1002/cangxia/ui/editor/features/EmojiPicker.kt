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
import androidx.compose.material3.TabRow
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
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
import com.zilo1002.cangxia.ui.theme.CangxiaAccentDark
import com.zilo1002.cangxia.ui.theme.CangxiaInk
import com.zilo1002.cangxia.ui.theme.CangxiaMuted

/** One emoji tab: its label and the emoji in it. 44 emoji in total. */
val EmojiTabs: List<Pair<Int, List<String>>> = listOf(
    R.string.emoji_faces to listOf("😊", "🙂", "😄", "😢", "😠", "😴", "🤩", "🥰", "😍", "😭", "😮", "😌"),
    R.string.emoji_animals to listOf("🐶", "🐱", "🐰", "🦊", "🐼", "🐨", "🐷", "🐸", "🦁", "🐵"),
    R.string.emoji_food to listOf("🍎", "🍓", "🍰", "🍜", "☕", "🍵", "🍩", "🍇"),
    R.string.emoji_hearts to listOf("❤️", "🧡", "💛", "💚", "💙", "💜"),
    R.string.emoji_nature to listOf("🌸", "🌻", "🌲", "☀", "🌈", "🌙", "⭐", "⚡"),
)

/**
 * Bottom sheet with emoji in tabs (faces / animals / food / hearts /
 * nature). Tapping an emoji calls [onPicked]; the caller inserts it
 * inline at the cursor.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun EmojiPickerSheet(
    onPicked: (emoji: String) -> Unit,
    onDismiss: () -> Unit,
) {
    var tab by remember { mutableIntStateOf(0) }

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
            TabRow(selectedTabIndex = tab) {
                EmojiTabs.forEachIndexed { index, (label, _) ->
                    Tab(
                        selected = tab == index,
                        onClick = { tab = index },
                        text = {
                            Text(
                                text = tr(label),
                                color = if (tab == index) CangxiaAccentDark else CangxiaMuted,
                            )
                        },
                    )
                }
            }
            Spacer(modifier = Modifier.height(8.dp))
            LazyVerticalGrid(
                columns = GridCells.Fixed(6),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp),
            ) {
                items(EmojiTabs[tab].second, key = { it }) { emoji ->
                    Text(
                        text = emoji,
                        fontSize = 30.sp,
                        textAlign = TextAlign.Center,
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { onPicked(emoji) }
                            .padding(vertical = 10.dp),
                    )
                }
            }
        }
    }
}
