package com.zilo1002.cangxia.data

/** Picker key of the 一、二、三、 list style (stored as the bullet symbol). */
const val CHINESE_NUMBERED_BULLET = "一二三"

/** 2.1.0: a numbered bullet style: how item [n] (1-based) is written and how to read the number back. */
class NumberedBullet(val symbol: String, val format: (Int) -> String, private val pattern: Regex, private val parse: (String) -> Int?) {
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
fun chineseNumber(n: Int): String = when {
    n in 1..9 -> CN_DIGITS[n].toString()
    n == 10 -> "十"
    n in 11..19 -> "十" + CN_DIGITS[n - 10]
    n in 20..99 -> CN_DIGITS[n / 10] + "十" + (if (n % 10 == 0) "" else CN_DIGITS[n % 10].toString())
    else -> n.toString()
}

fun chineseValue(s: String): Int? {
    if (s.all { it.isDigit() }) return s.toIntOrNull()
    val i = s.indexOf('十')
    if (i < 0) return if (s.length == 1) CN_DIGITS.indexOf(s[0]).takeIf { it > 0 } else null
    val tens = if (i == 0) 1 else if (i == 1) CN_DIGITS.indexOf(s[0]).takeIf { it > 0 } ?: return null else return null
    val rest = s.substring(i + 1)
    val ones = when (rest.length) { 0 -> 0; 1 -> CN_DIGITS.indexOf(rest[0]).takeIf { it > 0 } ?: return null; else -> return null }
    return tens * 10 + ones
}

/** ①–⑳, ㉑–㉟, ㊱–㊿; past 50 the number is written as (51). */
fun circledNumber(n: Int): String = when (n) {
    in 1..20 -> (0x2460 + n - 1).toChar().toString()
    in 21..35 -> (0x3251 + n - 21).toChar().toString()
    in 36..50 -> (0x32B1 + n - 36).toChar().toString()
    else -> "($n)"
}

fun circledValue(c: Char): Int? = when (c.code) {
    in 0x2460..0x2473 -> c.code - 0x2460 + 1
    in 0x3251..0x325F -> c.code - 0x3251 + 21
    in 0x32B1..0x32BF -> c.code - 0x32B1 + 36
    else -> null
}

val NumberedBullets: List<NumberedBullet> = listOf(
    NumberedBullet("123", { "$it." }, Regex("^(\\d+)\\."), { it.toIntOrNull() }),
    // Letters only count as a list item when a space or the line end follows "a." (so "e.g." is not one).
    NumberedBullet("abc", { lettersOf(it, 'a') + "." }, Regex("^([a-z]{1,2})\\.(?=\\s|$)"), { lettersValue(it, 'a') }),
    NumberedBullet("ABC", { lettersOf(it, 'A') + "." }, Regex("^([A-Z]{1,2})\\.(?=\\s|$)"), { lettersValue(it, 'A') }),
    NumberedBullet(CHINESE_NUMBERED_BULLET, { chineseNumber(it) + "、" }, Regex("^([一二三四五六七八九十]{1,3}|\\d+)、"), { chineseValue(it) }),
    NumberedBullet("①②③", { circledNumber(it) }, Regex("^([\u2460-\u2473\u3251-\u325F\u32B1-\u32BF])"), { circledValue(it[0]) }),
    NumberedBullet("(1)", { "($it)" }, Regex("^\\((\\d+)\\)"), { it.toIntOrNull() }),
)

