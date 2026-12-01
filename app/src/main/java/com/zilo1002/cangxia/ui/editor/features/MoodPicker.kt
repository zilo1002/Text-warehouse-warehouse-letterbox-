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
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.zilo1002.cangxia.R
import com.zilo1002.cangxia.ui.theme.CangxiaInk
import com.zilo1002.cangxia.ui.theme.CangxiaMuted

/** One mood: its key, emoji and label. */
data class MoodOption(
    val key: String,
    val emoji: String,
    @androidx.annotation.StringRes val labelRes: Int,
) {
    /** Shown in the UI language. */
    val label: String get() = tr(labelRes)
}

val MoodOptions: List<MoodOption> = listOf(
    MoodOption("happy", "😊", R.string.mood_happy),
    MoodOption("calm", "🙂", R.string.mood_calm),
    MoodOption("tired", "😴", R.string.mood_tired),
    MoodOption("sad", "😢", R.string.mood_sad),
    MoodOption("angry", "😠", R.string.mood_angry),
    MoodOption("excited", "🤩", R.string.mood_excited),
    MoodOption("loved", "🥰", R.string.mood_loved),
    MoodOption("sick", "🤒", R.string.mood_sick),
)

/** Maps a mood key to its emoji. Unknown keys (including "") map to "". */
fun moodEmoji(key: String): String =
    MoodOptions.firstOrNull { it.key == key }?.emoji ?: ""

/**
 * Bottom sheet asking "你今天怎么啦？" with eight emoji faces.
 * Tapping one calls [onPicked] with its key; the caller shows the mood
 * on the editor and the list card via [moodEmoji].
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MoodPickerSheet(
    onPicked: (moodKey: String) -> Unit,
    onDismiss: () -> Unit,
) {
    ModalBottomSheet(onDismissRequest = onDismiss) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
                .padding(bottom = 32.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Text(
                text = stringResource(R.string.m2_mood_title),
                fontSize = 18.sp,
                color = CangxiaInk,
            )
            Spacer(modifier = Modifier.height(16.dp))
            LazyVerticalGrid(
                columns = GridCells.Fixed(4),
                modifier = Modifier.fillMaxWidth(),
            ) {
                items(MoodOptions, key = { it.key }) { mood ->
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { onPicked(mood.key) }
                            .padding(vertical = 12.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                    ) {
                        Text(
                            text = mood.emoji,
                            fontSize = 36.sp,
                            textAlign = TextAlign.Center,
                        )
                        Text(
                            text = mood.label,
                            fontSize = 12.sp,
                            color = CangxiaMuted,
                            textAlign = TextAlign.Center,
                        )
                    }
                }
            }
        }
    }
}
