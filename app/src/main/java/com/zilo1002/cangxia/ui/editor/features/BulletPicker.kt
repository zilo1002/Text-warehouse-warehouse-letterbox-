package com.zilo1002.cangxia.ui.editor.features

import com.zilo1002.cangxia.data.CHINESE_NUMBERED_BULLET
import com.zilo1002.cangxia.data.NumberedBullets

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
    // 2.1.0: more numbered styles; like "123" each one counts up line by line.
    BulletStyle("abc", R.string.bullet_numbers),
    BulletStyle("ABC", R.string.bullet_numbers),
    BulletStyle(CHINESE_NUMBERED_BULLET, R.string.bullet_numbers),
    BulletStyle("①②③", R.string.bullet_numbers),
    BulletStyle("(1)", R.string.bullet_numbers),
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

private val numberedBySymbol = NumberedBullets.associateBy { it.symbol }

/** Whether [symbol] is one of the numbered styles (1. a. A. 一、 ① (1)). */
fun isNumberedBullet(symbol: String): Boolean = symbol in numberedBySymbol

/**
 * Formats the bullet for one line. Numbered styles use the line index
 * (0-based, so line 0 is "1." / "a." / "一、" ...); every other symbol repeats as-is.
 */
fun bulletForLine(symbol: String, index: Int): String =
    numberedBySymbol[symbol]?.format?.invoke(index + 1) ?: symbol

/** How many lines of [text] already start with an item of the numbered style [symbol] (0 for other symbols). */
fun numberedItemCount(text: String, symbol: String): Int {
    val style = numberedBySymbol[symbol] ?: return 0
    return text.lines().count { style.read(it) != null }
}

/** Numbered-list choices are intentionally icon-only; other symbols keep their captions. */
fun shouldShowBulletStyleLabel(symbol: String): Boolean = !isNumberedBullet(symbol)

/** What the picker shows for a style: the first item for numbered styles, else the symbol. */
fun bulletPreview(symbol: String): String = if (isNumberedBullet(symbol)) bulletForLine(symbol, 0) else symbol

/** Return the marker to append after Enter, or null when the line is not a list item. */
fun nextBulletForLine(line: String): String? {
    val trimmed = line.trimStart()
    val bare = line.trim()
    for (style in BulletStyles) {
        val numbered = numberedBySymbol[style.symbol]
        if (numbered != null) {
            val (number, length) = numbered.read(line) ?: continue
            return if (bare.length <= length) "" else numbered.format(number + 1) + " "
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
                            text = bulletPreview(style.symbol),
                            maxLines = 1,
                            fontSize = if (isNumberedBullet(style.symbol)) 24.sp else 28.sp,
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
