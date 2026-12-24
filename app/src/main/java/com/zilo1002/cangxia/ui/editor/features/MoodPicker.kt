package com.zilo1002.cangxia.ui.editor.features
import com.zilo1002.cangxia.ui.theme.ThemeText
import androidx.compose.material3.MaterialTheme

import com.zilo1002.cangxia.util.tr

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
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
    MoodOption("kiss", "😘", R.string.mood_kiss),
    MoodOption("smirk", "😏", R.string.mood_smirk),
    MoodOption("determined", "😤", R.string.mood_determined),
    MoodOption("sniffle", "🤧", R.string.mood_sniffle),
    MoodOption("devil", "😈", R.string.mood_devil),
    MoodOption("shocked", "😮", R.string.mood_shocked),
    MoodOption("meh", "😐", R.string.mood_meh),
    MoodOption("side_eye", "😒", R.string.mood_side_eye),
    MoodOption("eye_roll", "🙄", R.string.mood_eye_roll),
    MoodOption("grimace", "😬", R.string.mood_grimace),
    MoodOption("puzzled", "🤨", R.string.mood_puzzled),
    MoodOption("speechless", "😑", R.string.mood_speechless),
    MoodOption("sweat", "😅", R.string.mood_sweat),
    MoodOption("zip", "🤐", R.string.mood_zip),
    MoodOption("sleepy", "🥱", R.string.mood_sleepy),
    MoodOption("dizzy", "🥴", R.string.mood_dizzy),
    MoodOption("dying", "😵", R.string.mood_dying),
    MoodOption("furious", "😡", R.string.mood_furious),
    MoodOption("scared", "😱", R.string.mood_scared),
    MoodOption("mask", "😷", R.string.mood_mask),
    MoodOption("hurt", "🤕", R.string.mood_hurt),
    MoodOption("unlucky", "😩", R.string.mood_unlucky),
    MoodOption("heartbroken", "💔", R.string.mood_heartbroken),
    MoodOption("crying", "😭", R.string.mood_crying),
    MoodOption("dunno", "🤷", R.string.mood_dunno),
    MoodOption("drool", "🤤", R.string.mood_drool),
    MoodOption("thinking", "🤔", R.string.mood_thinking),
    MoodOption("proud", "😎", R.string.mood_proud),
    MoodOption("shy", "😳", R.string.mood_shy),
    MoodOption("lol", "😂", R.string.mood_lol),
    MoodOption("hug", "🤗", R.string.mood_hug),
    MoodOption("party", "🥳", R.string.mood_party),
    MoodOption("yummy", "😋", R.string.mood_yummy),
    MoodOption("silly", "🤪", R.string.mood_silly),
    MoodOption("invisible", "🫥", R.string.mood_invisible),
    MoodOption("unsure", "🫤", R.string.mood_unsure),
    MoodOption("foggy", "😶‍🌫️", R.string.mood_foggy),
)

/** Maps a mood key to its emoji. Unknown keys (including "") map to "". */
fun moodEmoji(key: String): String =
    MoodOptions.firstOrNull { it.key == key }?.emoji ?: ""

/**
 * Bottom sheet asking "你今天怎么啦？" with 45 emoji faces (scrolls).
 * Tapping one calls [onPicked] with its key; the caller shows the mood
 * on the editor and the list card via [moodEmoji].
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MoodPickerSheet(
    onPicked: (moodKey: String) -> Unit,
    onDismiss: () -> Unit,
) {
    com.zilo1002.cangxia.ui.theme.ThemedModalBottomSheet(onDismissRequest = onDismiss) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
                .padding(bottom = 32.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            ThemeText(
                text = stringResource(R.string.m2_mood_title),
                fontSize = 18.sp,
                fontFamily = com.zilo1002.cangxia.ui.theme.CangxiaPopupTitleFamily,
                color = com.zilo1002.cangxia.ui.theme.CangxiaPopupTitleInk,
            backgroundForOutline = MaterialTheme.colorScheme.surface,)
            Spacer(modifier = Modifier.height(16.dp))
            LazyVerticalGrid(
                columns = GridCells.Fixed(5),
                modifier = Modifier.fillMaxWidth().heightIn(max = 460.dp),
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
                            fontSize = 32.sp,
                            textAlign = TextAlign.Center,
                        )
                        ThemeText(
                            text = mood.label,
                            fontSize = 12.sp,
                            color = CangxiaMuted,
                            textAlign = TextAlign.Center,
                            maxLines = 1,
                        backgroundForOutline = MaterialTheme.colorScheme.surface,)
                    }
                }
            }
        }
    }
}
