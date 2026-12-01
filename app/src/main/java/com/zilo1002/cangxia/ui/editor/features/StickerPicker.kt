package com.zilo1002.cangxia.ui.editor.features

import com.zilo1002.cangxia.util.tr

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.zilo1002.cangxia.R
import com.zilo1002.cangxia.ui.theme.CangxiaAccentDark
import com.zilo1002.cangxia.ui.theme.CangxiaBorder
import com.zilo1002.cangxia.ui.theme.CangxiaInk
import com.zilo1002.cangxia.ui.theme.CangxiaPaper

/**
 * Sticker categories. Stickers are emoji / text only — no image assets.
 * The sticker is rendered large wherever it is placed, e.g. inside a
 * [MovableBlock].
 */
val StickerCategories: List<Triple<String, Int, List<String>>> = listOf(
    Triple("time", R.string.sticker_time, listOf("⏰", "🕐", "⏳", "📅", "⏱️")),
    Triple("sport", R.string.sticker_sport, listOf("⚽", "🏀", "🎾", "🏸", "🏊")),
    Triple("travel", R.string.sticker_travel, listOf("✈️", "🚗", "🚂", "🏖️", "🗺️")),
    Triple("weather", R.string.sticker_weather, listOf("☀", "🌧️", "🌈", "❄️", "⛅")),
    Triple("flowers", R.string.sticker_flowers, listOf("🌸", "🌹", "🌻", "🌷", "💐")),
    Triple("animals", R.string.sticker_animals, listOf("🐶", "🐱", "🐰", "🦊", "🐼")),
)

/**
 * Bottom sheet for picking a floating sticker. Tapping one calls
 * [onPicked] with the sticker and its category key; the caller inserts
 * it as a large floating emoji (e.g. in a [MovableBlock]).
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun StickerPickerSheet(
    onPicked: (sticker: String, category: String) -> Unit,
    onDismiss: () -> Unit,
) {
    var category by remember { mutableStateOf(StickerCategories.first().first) }
    val stickers = StickerCategories.firstOrNull { it.first == category }?.third.orEmpty()

    ModalBottomSheet(onDismissRequest = onDismiss) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(bottom = 32.dp),
        ) {
            Text(
                text = stringResource(R.string.m2_sticker_title),
                fontSize = 18.sp,
                color = CangxiaInk,
                modifier = Modifier.padding(horizontal = 20.dp),
            )
            Spacer(modifier = Modifier.height(12.dp))
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState())
                    .padding(horizontal = 16.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                for ((key, label, _) in StickerCategories) {
                    val selected = category == key
                    Text(
                        text = tr(label),
                        fontSize = 14.sp,
                        color = if (selected) CangxiaPaper else CangxiaInk,
                        modifier = Modifier
                            .clip(RoundedCornerShape(16.dp))
                            .background(
                                if (selected) CangxiaAccentDark else Color.Transparent,
                            )
                            .border(1.dp, CangxiaBorder, RoundedCornerShape(16.dp))
                            .clickable { category = key }
                            .padding(horizontal = 14.dp, vertical = 8.dp),
                    )
                }
            }
            Spacer(modifier = Modifier.height(8.dp))
            LazyVerticalGrid(
                columns = GridCells.Fixed(5),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp),
            ) {
                items(stickers, key = { it }) { sticker ->
                    Text(
                        text = sticker,
                        fontSize = 36.sp,
                        textAlign = TextAlign.Center,
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { onPicked(sticker, category) }
                            .padding(vertical = 12.dp),
                    )
                }
            }
        }
    }
}
