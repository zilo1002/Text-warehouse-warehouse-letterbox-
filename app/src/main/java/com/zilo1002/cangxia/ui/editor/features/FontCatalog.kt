package com.zilo1002.cangxia.ui.editor.features

import com.zilo1002.cangxia.util.tr

import android.graphics.Typeface as AndroidTypeface
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import com.zilo1002.cangxia.R
import com.zilo1002.cangxia.data.UserFontStore

/** Which tab of the font picker a font belongs to. */
enum class FontGroup { Chinese, English }

/**
 * A font shipped inside the APK (res/font). [file] is the resource file name and [licence] the
 * licence file in assets/licenses/fonts; both are checked by FontChoicesTest.
 */
data class BundledFont(
    val key: String,
    /** Canonical name (Chinese fonts: the Chinese name; English fonts: their own name). */
    val label: String,
    @androidx.annotation.StringRes val styleRes: Int,
    /** Localised display name for Chinese fonts; null = [label] in every language. */
    @androidx.annotation.StringRes val nameRes: Int?,
    val res: Int,
    val file: String,
    val licence: String,
    val group: FontGroup,
)

/**
 * Bundled fonts in the order they were added. Keys are stored per note: never rename one,
 * never remove one, new fonts only ever append.
 */
val BundledFonts: List<BundledFont> = listOf(
    // 1.6.0: SIL OFL 1.1 Chinese fonts from google/fonts, unmodified.
    BundledFont("maShanZheng", "马善政楷书", R.string.font_style_ma_shan_zheng, R.string.font_name_ma_shan_zheng, R.font.cx_ma_shan_zheng, "cx_ma_shan_zheng.ttf", "MaShanZheng-OFL.txt", FontGroup.Chinese),
    BundledFont("zhiMangXing", "志莽行书", R.string.font_style_zhi_mang_xing, R.string.font_name_zhi_mang_xing, R.font.cx_zhi_mang_xing, "cx_zhi_mang_xing.ttf", "ZhiMangXing-OFL.txt", FontGroup.Chinese),
    BundledFont("longCang", "龙藏手书", R.string.font_style_long_cang, R.string.font_name_long_cang, R.font.cx_long_cang, "cx_long_cang.ttf", "LongCang-OFL.txt", FontGroup.Chinese),
    BundledFont("liuJianMaoCao", "刘建毛草", R.string.font_style_liu_jian_mao_cao, R.string.font_name_liu_jian_mao_cao, R.font.cx_liu_jian_mao_cao, "cx_liu_jian_mao_cao.ttf", "LiuJianMaoCao-OFL.txt", FontGroup.Chinese),
    BundledFont("zcoolKuaiLe", "站酷快乐体", R.string.font_style_zcool_kuai_le, R.string.font_name_zcool_kuai_le, R.font.cx_zcool_kuaile, "cx_zcool_kuaile.ttf", "ZCOOLKuaiLe-OFL.txt", FontGroup.Chinese),
    BundledFont("zcoolXiaoWei", "站酷小薇", R.string.font_style_zcool_xiao_wei, R.string.font_name_zcool_xiao_wei, R.font.cx_zcool_xiaowei, "cx_zcool_xiaowei.ttf", "ZCOOLXiaoWei-OFL.txt", FontGroup.Chinese),
    // 1.6.1: more Chinese styles.
    BundledFont("lxgwWenKai", "霞鹜文楷 Lite", R.string.font_style_lxgw_wen_kai, R.string.font_name_lxgw_wen_kai, R.font.cx_lxgw_wenkai_lite, "cx_lxgw_wenkai_lite.ttf", "LXGWWenKaiLite-OFL.txt", FontGroup.Chinese),
    BundledFont("notoSerifSc", "思源宋体", R.string.font_style_noto_serif_sc, R.string.font_name_noto_serif_sc, R.font.cx_noto_serif_sc, "cx_noto_serif_sc.ttf", "NotoSerifSC-OFL.txt", FontGroup.Chinese),
    BundledFont("xiaolai", "小赖手写", R.string.font_style_xiaolai, R.string.font_name_xiaolai, R.font.cx_xiaolai, "cx_xiaolai.ttf", "Xiaolai-OFL.txt", FontGroup.Chinese),
    BundledFont("zcoolQingKe", "站酷庆科黄油体", R.string.font_style_zcool_qing_ke, R.string.font_name_zcool_qing_ke, R.font.cx_zcool_qingke_huangyou, "cx_zcool_qingke_huangyou.ttf", "ZCOOLQingKeHuangYou-OFL.txt", FontGroup.Chinese),
    BundledFont("smileySans", "得意黑", R.string.font_style_smiley_sans, R.string.font_name_smiley_sans, R.font.cx_smiley_sans, "cx_smiley_sans.ttf", "SmileySans-OFL.txt", FontGroup.Chinese),
    // 1.6.1: English fonts from google/fonts, unmodified (SIL OFL 1.1 or Apache 2.0).
    BundledFont("enDancingScript", "Dancing Script", R.string.font_style_en_dancing_script, null, R.font.cx_en_dancing_script, "cx_en_dancing_script.ttf", "DancingScript-OFL.txt", FontGroup.English),
    BundledFont("enGreatVibes", "Great Vibes", R.string.font_style_en_great_vibes, null, R.font.cx_en_great_vibes, "cx_en_great_vibes.ttf", "GreatVibes-OFL.txt", FontGroup.English),
    BundledFont("enSacramento", "Sacramento", R.string.font_style_en_sacramento, null, R.font.cx_en_sacramento, "cx_en_sacramento.ttf", "Sacramento-OFL.txt", FontGroup.English),
    BundledFont("enParisienne", "Parisienne", R.string.font_style_en_parisienne, null, R.font.cx_en_parisienne, "cx_en_parisienne.ttf", "Parisienne-OFL.txt", FontGroup.English),
    BundledFont("enHomemadeApple", "Homemade Apple", R.string.font_style_en_homemade_apple, null, R.font.cx_en_homemade_apple, "cx_en_homemade_apple.ttf", "HomemadeApple-Apache-2.0.txt", FontGroup.English),
    BundledFont("enCaveat", "Caveat", R.string.font_style_en_caveat, null, R.font.cx_en_caveat, "cx_en_caveat.ttf", "Caveat-OFL.txt", FontGroup.English),
    BundledFont("enIndieFlower", "Indie Flower", R.string.font_style_en_indie_flower, null, R.font.cx_en_indie_flower, "cx_en_indie_flower.ttf", "IndieFlower-OFL.txt", FontGroup.English),
    BundledFont("enShadowsIntoLight", "Shadows Into Light", R.string.font_style_en_shadows_into_light, null, R.font.cx_en_shadows_into_light, "cx_en_shadows_into_light.ttf", "ShadowsIntoLight-OFL.txt", FontGroup.English),
    BundledFont("enPatrickHand", "Patrick Hand", R.string.font_style_en_patrick_hand, null, R.font.cx_en_patrick_hand, "cx_en_patrick_hand.ttf", "PatrickHand-OFL.txt", FontGroup.English),
    BundledFont("enPlayfairDisplay", "Playfair Display", R.string.font_style_en_playfair_display, null, R.font.cx_en_playfair_display, "cx_en_playfair_display.ttf", "PlayfairDisplay-OFL.txt", FontGroup.English),
    BundledFont("enEbGaramond", "EB Garamond", R.string.font_style_en_eb_garamond, null, R.font.cx_en_eb_garamond, "cx_en_eb_garamond.ttf", "EBGaramond-OFL.txt", FontGroup.English),
    BundledFont("enLora", "Lora", R.string.font_style_en_lora, null, R.font.cx_en_lora, "cx_en_lora.ttf", "Lora-OFL.txt", FontGroup.English),
    BundledFont("enLibreBaskerville", "Libre Baskerville", R.string.font_style_en_libre_baskerville, null, R.font.cx_en_libre_baskerville, "cx_en_libre_baskerville.ttf", "LibreBaskerville-OFL.txt", FontGroup.English),
    BundledFont("enSpecialElite", "Special Elite", R.string.font_style_en_special_elite, null, R.font.cx_en_special_elite, "cx_en_special_elite.ttf", "SpecialElite-Apache-2.0.txt", FontGroup.English),
    BundledFont("enCourierPrime", "Courier Prime", R.string.font_style_en_courier_prime, null, R.font.cx_en_courier_prime, "cx_en_courier_prime.ttf", "CourierPrime-OFL.txt", FontGroup.English),
    BundledFont("enQuicksand", "Quicksand", R.string.font_style_en_quicksand, null, R.font.cx_en_quicksand, "cx_en_quicksand.ttf", "Quicksand-OFL.txt", FontGroup.English),
    BundledFont("enComfortaa", "Comfortaa", R.string.font_style_en_comfortaa, null, R.font.cx_en_comfortaa, "cx_en_comfortaa.ttf", "Comfortaa-OFL.txt", FontGroup.English),
)

/** Platform families available since before 1.6.0; they read Chinese through the system fallback. */
val SystemFontChoices: List<Pair<String, Int>> = listOf(
    "default" to R.string.font_sys_default,
    "sans" to R.string.font_sys_sans,
    "sansLight" to R.string.font_sys_sans_light,
    "sansMedium" to R.string.font_sys_sans_medium,
    "sansCondensed" to R.string.font_sys_sans_condensed,
    "sansBlack" to R.string.font_sys_sans_black,
    "serif" to R.string.font_sys_serif,
    "serifMono" to R.string.font_sys_serif_mono,
    "cursive" to R.string.font_sys_cursive,
    "casual" to R.string.font_sys_casual,
    "monospace" to R.string.font_sys_monospace,
    "bold" to R.string.font_sys_bold,
)

/** Every built-in font key. System families first, bundled fonts appended. */
val FontChoiceKeys: List<String> = SystemFontChoices.map { it.first } + BundledFonts.map { it.key }

/** Name shown in the picker, in the UI language. */
fun BundledFont.displayName(): String = nameRes?.let { tr(it) } ?: label

fun BundledFont.displayStyle(): String = tr(styleRes)

/** Keys of the bundled fonts (each needs its own licence in assets/licenses/fonts). */
val BundledFontKeys: Set<String> = BundledFonts.mapTo(LinkedHashSet()) { it.key }

private val bundledByKey: Map<String, BundledFont> = BundledFonts.associateBy { it.key }

fun bundledFont(key: String): BundledFont? = bundledByKey[key]

/** Bundled font resource for [key], or null for the system families and imported fonts. */
fun bundledFontRes(key: String): Int? = bundledByKey[key]?.res

// One FontFamily per bundled font, created once so Compose's typeface cache is reused across screens.
// FontFamily(Font(res)) is lazy: the file is only read the first time text is laid out with it.
private val bundledFamilies = HashMap<Int, FontFamily>()

private fun bundledFamily(res: Int): FontFamily = synchronized(bundledFamilies) {
    bundledFamilies.getOrPut(res) { FontFamily(Font(res)) }
}

private val userFamilies = HashMap<String, Pair<AndroidTypeface, FontFamily>>()

/** Compose family for an imported font, or null when it was deleted / cannot be read. */
fun userFontFamily(id: String): FontFamily? {
    val typeface = UserFontStore.typefaceFor(id) ?: return null
    synchronized(userFamilies) {
        val cached = userFamilies[id]
        if (cached != null && cached.first === typeface) return cached.second
        val family = FontFamily(typeface)
        userFamilies[id] = typeface to family
        return family
    }
}

/**
 * Maps a font key to the (family, weight) the caller applies to the text:
 * - system keys ("default", "bold", "serif", ...) -> platform families
 * - bundled keys -> the font in res/font
 * - "user:<uuid>" -> a font the user imported; if it was deleted, the default family
 *
 * Unknown keys fall back to default.
 */
fun fontFamilyFor(key: String): Pair<FontFamily, FontWeight> {
    bundledFontRes(key)?.let { return bundledFamily(it) to FontWeight.Normal }
    if (UserFontStore.isUserFontId(key)) {
        return (userFontFamily(key) ?: FontFamily.Default) to FontWeight.Normal
    }
    return when (key) {
        // These Android system families stay lightweight and use the platform's
        // glyph fallback for scripts not present in the selected Latin typeface.
        "sansLight" -> FontFamily(AndroidTypeface.create("sans-serif-light", AndroidTypeface.NORMAL)) to FontWeight.Normal
        "sansMedium" -> FontFamily(AndroidTypeface.create("sans-serif-medium", AndroidTypeface.NORMAL)) to FontWeight.Normal
        "sansCondensed" -> FontFamily(AndroidTypeface.create("sans-serif-condensed", AndroidTypeface.NORMAL)) to FontWeight.Normal
        "sansBlack" -> FontFamily(AndroidTypeface.create("sans-serif-black", AndroidTypeface.NORMAL)) to FontWeight.Normal
        "serifMono" -> FontFamily(AndroidTypeface.create("serif-monospace", AndroidTypeface.NORMAL)) to FontWeight.Normal
        "casual" -> FontFamily(AndroidTypeface.create("casual", AndroidTypeface.NORMAL)) to FontWeight.Normal
        "bold" -> FontFamily.Default to FontWeight.Bold
        "sans" -> FontFamily.SansSerif to FontWeight.Normal
        "serif" -> FontFamily.Serif to FontWeight.Normal
        "cursive" -> FontFamily.Cursive to FontWeight.Normal
        "monospace" -> FontFamily.Monospace to FontWeight.Normal
        else -> FontFamily.Default to FontWeight.Normal
    }
}

/** Which tab a stored font key opens on: imported -> 我的字体, bundled English -> English, else 中文. */
internal fun fontPickerTabFor(key: String): Int = when {
    UserFontStore.isUserFontId(key) -> 2
    bundledFont(key)?.group == FontGroup.English -> 1
    else -> 0
}
