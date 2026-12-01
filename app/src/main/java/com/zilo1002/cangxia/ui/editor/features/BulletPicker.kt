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

/** One bullet style: the symbol passed to [onPicked] and its label. */
data class BulletStyle(
    val symbol: String,
    @androidx.annotation.StringRes val labelRes: Int,
) {
    val label: String get() = tr(labelRes)
}

/**
 * The bullet styles. "123" is the numbers style: [bulletForLine] turns it
 * into the line's number; every other symbol repeats as-is.
 */
val BulletStyles: List<BulletStyle> = listOf(
    BulletStyle("●", R.string.bullet_dot),
    BulletStyle("123", R.string.bullet_numbers),
    BulletStyle("★", R.string.bullet_star),
    BulletStyle("🌲", R.string.bullet_tree),
    BulletStyle("☁", R.string.bullet_cloud),
    BulletStyle("🌸", R.string.bullet_flower),
    BulletStyle("❤", R.string.bullet_heart),
    BulletStyle("🎁", R.string.bullet_gift),
    BulletStyle("🐾", R.string.bullet_paw),
    BulletStyle("🌈", R.string.bullet_rainbow),
    BulletStyle("🍀", R.string.bullet_clover),
    BulletStyle("🎀", R.string.bullet_bow),
    BulletStyle("☀", R.string.bullet_sun),
    BulletStyle("🍓", R.string.bullet_strawberry),
    BulletStyle("✓", R.string.bullet_check),
)

/**
 * Formats the bullet for one line. Numbers use the line index
 * (0-based, so line 0 is "1."); every other symbol repeats as-is.
 */
fun bulletForLine(symbol: String, index: Int): String =
    if (symbol == "123") "${index + 1}." else symbol

/** Numbered-list choices are intentionally icon-only; other symbols keep their captions. */
fun shouldShowBulletStyleLabel(symbol: String): Boolean = symbol != "123"

/** Return the marker to append after Enter, or null when the line is not a list item. */
fun nextBulletForLine(line: String): String? {
    val trimmed = line.trimStart()
    val bare = line.trim()
    for (style in BulletStyles) {
        if (style.symbol == "123") {
            val number = Regex("^(\\d+)\\.").find(trimmed)
                ?.groupValues?.getOrNull(1)?.toIntOrNull()
            if (number != null) {
                return if (bare.matches(Regex("\\d+\\."))) "" else "${number + 1}. "
            }
        } else if (trimmed.startsWith(style.symbol)) {
            return if (bare == style.symbol) "" else style.symbol + " "
        }
    }
    return null
}

/**
 * Bottom sheet with a grid of bullet styles. Tapping one calls [onPicked]
 * with its symbol; the caller inserts it at the cursor.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun BulletPickerSheet(
    onPicked: (symbol: String) -> Unit,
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
                text = stringResource(R.string.m2_bullet_title),
                fontSize = 18.sp,
                color = CangxiaInk,
            )
            Spacer(modifier = Modifier.height(16.dp))
            LazyVerticalGrid(
                columns = GridCells.Fixed(5),
                modifier = Modifier.fillMaxWidth(),
            ) {
                items(BulletStyles, key = { it.symbol }) { style ->
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { onPicked(style.symbol) }
                            .padding(vertical = 12.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                    ) {
                        Text(
                            text = if (style.symbol == "123") "1" else style.symbol,
                            fontSize = 28.sp,
                            textAlign = TextAlign.Center,
                        )
                        if (shouldShowBulletStyleLabel(style.symbol)) {
                            Text(
                                text = style.label,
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
}
