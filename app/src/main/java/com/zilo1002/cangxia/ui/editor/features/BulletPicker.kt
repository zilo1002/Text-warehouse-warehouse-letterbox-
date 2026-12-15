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
    // 2.1.0: more numbered styles; like "123" each one counts up line by line.
    BulletStyle("abc", R.string.bullet_numbers),
    BulletStyle("ABC", R.string.bullet_numbers),
    BulletStyle("一二三", R.string.bullet_numbers),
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

/** 2.1.0: a numbered bullet style: how item [n] (1-based) is written and how to read the number back. */
internal class NumberedBullet(val symbol: String, val format: (Int) -> String, private val pattern: Regex, private val parse: (String) -> Int?) {
    /** The item number at the start of [line] (after leading spaces), the marker's length, or null. */
    fun read(line: String): Pair<Int, Int>? {
        val m = pattern.find(line.trimStart()) ?: return null
        val n = parse(m.groupValues[1]) ?: return null
        return n to m.groupValues[0].trimEnd().length
    }
}

private fun lettersOf(n: Int, base: Char): String {
    var k = n
    val sb = StringBuilder()
    while (k > 0) { k--; sb.append(base + k % 26); k /= 26 }
    return sb.reverse().toString()
}

private fun lettersValue(s: String, base: Char): Int? =
    s.fold(0) { acc, c -> if (c - base !in 0..25) return null else acc * 26 + (c - base + 1) }

private const val CN_DIGITS = "零一二三四五六七八九"

/** 1..99 in Chinese numerals (一, 十, 十一, 二十, 九十九); larger numbers fall back to digits. */
internal fun chineseNumber(n: Int): String = when {
    n in 1..9 -> CN_DIGITS[n].toString()
    n == 10 -> "十"
    n in 11..19 -> "十" + CN_DIGITS[n - 10]
    n in 20..99 -> CN_DIGITS[n / 10] + "十" + (if (n % 10 == 0) "" else CN_DIGITS[n % 10].toString())
    else -> n.toString()
}

internal fun chineseValue(s: String): Int? {
    if (s.all { it.isDigit() }) return s.toIntOrNull()
    val i = s.indexOf('十')
    if (i < 0) return if (s.length == 1) CN_DIGITS.indexOf(s[0]).takeIf { it > 0 } else null
    val tens = if (i == 0) 1 else if (i == 1) CN_DIGITS.indexOf(s[0]).takeIf { it > 0 } ?: return null else return null
    val rest = s.substring(i + 1)
    val ones = when (rest.length) { 0 -> 0; 1 -> CN_DIGITS.indexOf(rest[0]).takeIf { it > 0 } ?: return null; else -> return null }
    return tens * 10 + ones
}

/** ①–⑳, ㉑–㉟, ㊱–㊿; past 50 the number is written as (51). */
internal fun circledNumber(n: Int): String = when (n) {
    in 1..20 -> (0x2460 + n - 1).toChar().toString()
    in 21..35 -> (0x3251 + n - 21).toChar().toString()
    in 36..50 -> (0x32B1 + n - 36).toChar().toString()
    else -> "($n)"
}

internal fun circledValue(c: Char): Int? = when (c.code) {
    in 0x2460..0x2473 -> c.code - 0x2460 + 1
    in 0x3251..0x325F -> c.code - 0x3251 + 21
    in 0x32B1..0x32BF -> c.code - 0x32B1 + 36
    else -> null
}

internal val NumberedBullets: List<NumberedBullet> = listOf(
    NumberedBullet("123", { "$it." }, Regex("^(\\d+)\\."), { it.toIntOrNull() }),
    // Letters only count as a list item when a space or the line end follows "a." (so "e.g." is not one).
    NumberedBullet("abc", { lettersOf(it, 'a') + "." }, Regex("^([a-z]{1,2})\\.(?=\\s|$)"), { lettersValue(it, 'a') }),
    NumberedBullet("ABC", { lettersOf(it, 'A') + "." }, Regex("^([A-Z]{1,2})\\.(?=\\s|$)"), { lettersValue(it, 'A') }),
    NumberedBullet("一二三", { chineseNumber(it) + "、" }, Regex("^([一二三四五六七八九十]{1,3}|\\d+)、"), { chineseValue(it) }),
    NumberedBullet("①②③", { circledNumber(it) }, Regex("^([\u2460-\u2473\u3251-\u325F\u32B1-\u32BF])"), { circledValue(it[0]) }),
    NumberedBullet("(1)", { "($it)" }, Regex("^\\((\\d+)\\)"), { it.toIntOrNull() }),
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
