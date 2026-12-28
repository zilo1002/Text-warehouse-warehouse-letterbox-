package com.zilo1002.cangxia.ui.editor.features
import com.zilo1002.cangxia.ui.theme.ThemeText
import androidx.compose.material3.MaterialTheme

import com.zilo1002.cangxia.data.CHINESE_NUMBERED_BULLET
import com.zilo1002.cangxia.data.CIRCLED_IDEOGRAPH_BULLET
import com.zilo1002.cangxia.data.FINANCIAL_NUMBERED_BULLET
import com.zilo1002.cangxia.data.ORDINAL_NUMBERED_BULLET
import com.zilo1002.cangxia.data.PAREN_CHINESE_BULLET
import com.zilo1002.cangxia.data.STEMS_NUMBERED_BULLET
import com.zilo1002.cangxia.data.NumberedBullet
import com.zilo1002.cangxia.data.NumberedBullets

import com.zilo1002.cangxia.util.tr

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.layout.heightIn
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
    // 2.2.2: more numbering styles (Roman, (a), 1), ⑴, ❶, ㊀, 甲乙丙, 壹贰叁, 第一、).
    BulletStyle("1)", R.string.bullet_numbers),
    BulletStyle("i.", R.string.bullet_numbers),
    BulletStyle("I.", R.string.bullet_numbers),
    BulletStyle("(a)", R.string.bullet_numbers),
    BulletStyle("(A)", R.string.bullet_numbers),
    BulletStyle("⑴⑵⑶", R.string.bullet_numbers),
    BulletStyle("❶❷❸", R.string.bullet_numbers),
    BulletStyle(CIRCLED_IDEOGRAPH_BULLET, R.string.bullet_numbers),
    BulletStyle(STEMS_NUMBERED_BULLET, R.string.bullet_numbers),
    BulletStyle(FINANCIAL_NUMBERED_BULLET, R.string.bullet_numbers),
    BulletStyle(ORDINAL_NUMBERED_BULLET, R.string.bullet_numbers),
    // 2.2.9: （一）（二）（三）.
    BulletStyle(PAREN_CHINESE_BULLET, R.string.bullet_numbers),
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

/**
 * Return the marker to append after Enter, or null when the line is not a list item. When a marker could be two
 * styles ("i." is Roman 1 or the letter i, "c." is the letter c or Roman 100), the style that counts on from the
 * [previous] line wins; without that, the one giving the smaller number (2.2.2).
 */
/** The numbered style [line] reads as (style, number, marker length), or null. Shared by Enter-continuation
 *  and by [numberedLineMarker] so both always agree which style a marker is. */
private fun pickNumberedMarker(line: String, previous: String?): Triple<NumberedBullet, Int, Int>? {
    val numbered = NumberedBullets.mapNotNull { style -> style.read(line)?.let { (n, len) -> Triple(style, n, len) } }
    if (numbered.isEmpty()) return null
    val continuing = previous?.let { p -> numbered.filter { (style, n, _) -> style.read(p)?.first == n - 1 } }.orEmpty()
    return continuing.firstOrNull() ?: numbered.minBy { it.second }
}

/** Where a line's numbered marker ends, and whether a separator (space / TAG) already follows it. */
data class NumberedLineMarker(val end: Int, val hasSeparator: Boolean)

/**
 * The numbered marker at the start of [line], or null. A hand-typed marker with no separator
 * ("1.22", "7.abc") is read here but NOT claimed by NumberedLists.items(), so the app-made next
 * item would renumber itself to 1; the editor inserts a plain space after such a marker on Enter
 * (items() then adopts the typed line, keeping its number as the list offset: 7.abc -> 8.).
 */
fun numberedLineMarker(line: String, previous: String? = null): NumberedLineMarker? {
    val (_, _, length) = pickNumberedMarker(line, previous) ?: return null
    val lead = line.length - line.trimStart().length
    val end = lead + length
    val hasSeparator = end >= line.length || line[end] == ' ' ||
        line[end] == com.zilo1002.cangxia.data.NumberedLists.TAG
    return NumberedLineMarker(end, hasSeparator)
}

fun nextBulletForLine(line: String, previous: String? = null): String? {
    val trimmed = line.trimStart()
    val bare = line.trim()
    val picked = pickNumberedMarker(line, previous)
    if (picked != null) {
        val (style, number, length) = picked
        // 2.2.9 自动编号: the new item is app-made (no-break space after it); the editor numbers it by its place.
        return if (bare.length <= length) "" else style.format(number + 1) + com.zilo1002.cangxia.data.NumberedLists.TAG
    }
    for (style in BulletStyles) {
        if (style.symbol !in numberedBySymbol && trimmed.startsWith(style.symbol)) {
            return if (bare == style.symbol) "" else style.symbol + " "
        }
    }
    return null
}

/** 2.2.9: the picker's text size for a style: long numbered markers (第一、 / （一）) smaller so they fit a cell whole. */
fun bulletPreviewSizeSp(symbol: String): Int = when {
    !isNumberedBullet(symbol) -> 28
    bulletPreview(symbol).length >= 3 -> 15
    else -> 22
}

/** The picker's two groups: symbols, then numbering styles. */
val SymbolBulletStyles: List<BulletStyle> get() = BulletStyles.filter { !isNumberedBullet(it.symbol) }
val NumberedBulletStyles: List<BulletStyle> get() = BulletStyles.filter { isNumberedBullet(it.symbol) }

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
    com.zilo1002.cangxia.ui.theme.ThemedModalBottomSheet(onDismissRequest = onDismiss) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
                .padding(bottom = 32.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            ThemeText(
                text = stringResource(R.string.m2_bullet_title),
                fontSize = 18.sp,
                fontFamily = com.zilo1002.cangxia.ui.theme.CangxiaPopupTitleFamily,
                color = com.zilo1002.cangxia.ui.theme.CangxiaPopupTitleInk,
            backgroundForOutline = MaterialTheme.colorScheme.surface,)
            Spacer(modifier = Modifier.height(16.dp))
            LazyVerticalGrid(
                columns = GridCells.Fixed(5),
                modifier = Modifier.fillMaxWidth().heightIn(max = 480.dp),
            ) {
                for ((titleRes, group) in listOf(R.string.bullet_group_symbols to SymbolBulletStyles, R.string.bullet_group_numbers to NumberedBulletStyles)) {
                    item(key = "h$titleRes", span = { GridItemSpan(maxLineSpan) }) {
                        ThemeText(
                            text = stringResource(titleRes),
                            fontSize = 13.sp,
                            color = CangxiaMuted,
                            modifier = Modifier.fillMaxWidth().padding(top = 8.dp, bottom = 2.dp),
                        backgroundForOutline = MaterialTheme.colorScheme.surface,)
                    }
                    items(group, key = { it.symbol }) { style ->
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { onPicked(style.symbol) }
                                .padding(vertical = 12.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                        ) {
                            // 2.2.9: three-character markers (第一、 / （一）) shrink instead of wrapping (only 「第」 showed).
                            val preview = bulletPreview(style.symbol)
                            ThemeText(
                                text = preview,
                                maxLines = 1,
                                softWrap = false,
                                fontSize = bulletPreviewSizeSp(style.symbol).sp,
                                textAlign = TextAlign.Center,
                            backgroundForOutline = MaterialTheme.colorScheme.surface,)
                            if (shouldShowBulletStyleLabel(style.symbol)) {
                                ThemeText(
                                    text = style.label,
                                    fontSize = 12.sp,
                                    color = CangxiaMuted,
                                    textAlign = TextAlign.Center,
                                backgroundForOutline = MaterialTheme.colorScheme.surface,)
                            }
                        }
                    }
                }
            }
        }
    }
}
