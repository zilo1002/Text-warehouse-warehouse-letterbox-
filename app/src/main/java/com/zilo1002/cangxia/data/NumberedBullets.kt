package com.zilo1002.cangxia.data

/** Picker key of the 一、二、三、 list style (stored as the bullet symbol). */
const val CHINESE_NUMBERED_BULLET = "一二三"

/** 2.2.2: picker keys of the Chinese numbering styles 甲、乙、 / 壹、贰、 / 第一、 / ㊀㊁. */
const val STEMS_NUMBERED_BULLET = "甲乙丙"
const val FINANCIAL_NUMBERED_BULLET = "壹贰叁"
const val ORDINAL_NUMBERED_BULLET = "第一"
const val CIRCLED_IDEOGRAPH_BULLET = "㊀㊁㊂"

/** 2.2.9: picker key of the （一）（二） style. */
const val PAREN_CHINESE_BULLET = "（一）"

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

// ———————————————— 2.2.2: more numbering styles ————————————————

private val ROMAN = listOf(1000 to "M", 900 to "CM", 500 to "D", 400 to "CD", 100 to "C", 90 to "XC", 50 to "L", 40 to "XL", 10 to "X", 9 to "IX", 5 to "V", 4 to "IV", 1 to "I")

/** 1..3999 in Roman numerals (I, IV, XII); other numbers as digits. */
fun romanNumber(n: Int): String {
    if (n !in 1..3999) return n.toString()
    var k = n
    val sb = StringBuilder()
    for ((v, r) in ROMAN) while (k >= v) { sb.append(r); k -= v }
    return sb.toString()
}

/** The value of a Roman numeral written the usual way (either case); null for anything else ("IIII", "VX"). */
fun romanValue(s: String): Int? {
    if (s.isEmpty() || s.length > 15) return null
    val up = s.uppercase()
    val digit = mapOf('I' to 1, 'V' to 5, 'X' to 10, 'L' to 50, 'C' to 100, 'D' to 500, 'M' to 1000)
    var total = 0
    for (i in up.indices) {
        val v = digit[up[i]] ?: return null
        val next = up.getOrNull(i + 1)?.let { digit[it] ?: return null } ?: 0
        total += if (v < next) -v else v
    }
    return total.takeIf { romanNumber(it) == up }
}

/** ⑴–⒇; past 20 the number is written as (21). */
fun parenthesizedNumber(n: Int): String = if (n in 1..20) (0x2474 + n - 1).toChar().toString() else "($n)"

/** ❶–❿, ⓫–⓴; past 20 the number is written as (21). */
fun negativeCircledNumber(n: Int): String = when (n) {
    in 1..10 -> (0x2776 + n - 1).toChar().toString()
    in 11..20 -> (0x24EB + n - 11).toChar().toString()
    else -> "($n)"
}

fun negativeCircledValue(c: Char): Int? = when (c.code) {
    in 0x2776..0x277F -> c.code - 0x2776 + 1
    in 0x24EB..0x24F4 -> c.code - 0x24EB + 11
    else -> null
}

/** The ten heavenly stems, used as 甲、乙、丙、 list markers. */
private const val STEMS = "甲乙丙丁戊己庚辛壬癸"

/** The financial numerals (大写数字) used as 壹、贰、 list markers, in the order of 零一二三四五六七八九. */
private const val FINANCIAL_DIGITS = "零壹贰叁肆伍陆柒捌玖"

/** 1..99 in financial numerals (壹, 拾, 拾壹, 贰拾); larger numbers as digits. */
fun financialNumber(n: Int): String =
    if (n in 1..99) chineseNumber(n).map { c -> if (c == '十') '拾' else CN_DIGITS.indexOf(c).takeIf { it >= 0 }?.let { FINANCIAL_DIGITS[it] } ?: c }.joinToString("") else n.toString()

fun financialValue(s: String): Int? =
    chineseValue(s.map { c -> if (c == '拾') '十' else FINANCIAL_DIGITS.indexOf(c).takeIf { it >= 0 }?.let { CN_DIGITS[it] } ?: c }.joinToString(""))

/** ㊀–㊉ (1–10); past 10 the Chinese numeral with 、. */
fun circledIdeograph(n: Int): String = if (n in 1..10) (0x3280 + n - 1).toChar().toString() else chineseNumber(n) + "、"

val NumberedBullets: List<NumberedBullet> = listOf(
    NumberedBullet("123", { "$it." }, Regex("^(\\d+)\\."), { it.toIntOrNull() }),
    // Letters only count as a list item when a space or the line end follows "a." (so "e.g." is not one).
    NumberedBullet("abc", { lettersOf(it, 'a') + "." }, Regex("^([a-z]{1,2})\\.(?=[\\s\\u00A0]|$)"), { lettersValue(it, 'a') }),
    NumberedBullet("ABC", { lettersOf(it, 'A') + "." }, Regex("^([A-Z]{1,2})\\.(?=[\\s\\u00A0]|$)"), { lettersValue(it, 'A') }),
    NumberedBullet(CHINESE_NUMBERED_BULLET, { chineseNumber(it) + "、" }, Regex("^([一二三四五六七八九十]{1,3}|\\d+)、"), { chineseValue(it) }),
    NumberedBullet("①②③", { circledNumber(it) }, Regex("^([\u2460-\u2473\u3251-\u325F\u32B1-\u32BF])"), { circledValue(it[0]) }),
    NumberedBullet("(1)", { "($it)" }, Regex("^\\((\\d+)\\)"), { it.toIntOrNull() }),
    // 2.2.2: more numbering styles; each counts up line by line and continues on Enter like the ones above.
    NumberedBullet("1)", { "$it)" }, Regex("^(\\d+)\\)"), { it.toIntOrNull() }),
    NumberedBullet("i.", { romanNumber(it).lowercase() + "." }, Regex("^([ivxlcdm]{1,15})\\.(?=[\\s\\u00A0]|$)"), { romanValue(it) }),
    NumberedBullet("I.", { romanNumber(it) + "." }, Regex("^([IVXLCDM]{1,15})\\.(?=[\\s\\u00A0]|$)"), { romanValue(it) }),
    NumberedBullet("(a)", { "(" + lettersOf(it, 'a') + ")" }, Regex("^\\(([a-z]{1,2})\\)"), { lettersValue(it, 'a') }),
    NumberedBullet("(A)", { "(" + lettersOf(it, 'A') + ")" }, Regex("^\\(([A-Z]{1,2})\\)"), { lettersValue(it, 'A') }),
    NumberedBullet("⑴⑵⑶", { parenthesizedNumber(it) }, Regex("^([\u2474-\u2487])"), { (it[0].code - 0x2474 + 1) }),
    NumberedBullet("❶❷❸", { negativeCircledNumber(it) }, Regex("^([\u2776-\u277F\u24EB-\u24F4])"), { negativeCircledValue(it[0]) }),
    NumberedBullet(CIRCLED_IDEOGRAPH_BULLET, { circledIdeograph(it) }, Regex("^([\u3280-\u3289])"), { (it[0].code - 0x3280 + 1) }),
    NumberedBullet(STEMS_NUMBERED_BULLET, { (STEMS.getOrNull(it - 1)?.toString() ?: it.toString()) + "、" }, Regex("^([甲乙丙丁戊己庚辛壬癸])、"), { STEMS.indexOf(it[0]).takeIf { i -> i >= 0 }?.plus(1) }),
    NumberedBullet(FINANCIAL_NUMBERED_BULLET, { financialNumber(it) + "、" }, Regex("^([零壹贰叁肆伍陆柒捌玖拾]{1,3})、"), { financialValue(it) }),
    NumberedBullet(ORDINAL_NUMBERED_BULLET, { "第" + chineseNumber(it) + "、" }, Regex("^第([一二三四五六七八九十]{1,3}|\\d+)、"), { chineseValue(it) }),
    // 2.2.9: （一）（二）（三）, the usual second level of Chinese documents.
    NumberedBullet(PAREN_CHINESE_BULLET, { "（" + chineseNumber(it) + "）" }, Regex("^（([一二三四五六七八九十]{1,3}|\\d+)）"), { chineseValue(it) }),
)

