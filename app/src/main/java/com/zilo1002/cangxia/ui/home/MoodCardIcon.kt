package com.zilo1002.cangxia.ui.home

import androidx.compose.foundation.layout.padding
import androidx.compose.ui.unit.dp
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.sp
import com.zilo1002.cangxia.ui.editor.features.MoodOptions
import com.zilo1002.cangxia.ui.editor.features.moodEmoji

/** Small mood marker used inside the five home card types that previously omitted it. */
@Composable
internal fun MoodCardIcon(moodKey: String, modifier: Modifier = Modifier, fontSize: TextUnit = 16.sp) {
    val emoji = moodEmoji(moodKey)
    if (emoji.isNotEmpty()) {
        val labelRes = MoodOptions.firstOrNull { it.key == moodKey }?.labelRes
        val label = labelRes?.let { stringResource(it) }.orEmpty()
        Text(
            text = emoji,
            fontSize = fontSize,
            modifier = modifier.padding(start = 4.dp).semantics { contentDescription = label },
            maxLines = 1,
        )
    }
}
