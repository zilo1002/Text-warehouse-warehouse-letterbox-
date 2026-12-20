package com.zilo1002.cangxia.ui.editor.features

import com.zilo1002.cangxia.util.tr

import android.graphics.Typeface as AndroidTypeface
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import com.zilo1002.cangxia.R
import com.zilo1002.cangxia.data.CloudFonts
import com.zilo1002.cangxia.data.UserFontStore
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.produceState
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/** Which tab of the font picker a font belongs to. */
enum class FontGroup { Chinese, English }

/**
 * A built-in font. English fonts ship inside the APK (res/font, [res]); since 1.7.1 the large Chinese fonts are
 * downloaded on first use ([cloud], from the Gitee release "fonts-1"; the files live in cloud-fonts/ of the repo).
 * [file] is the font file name and [licence] the licence file in assets/licenses/fonts; FontChoicesTest checks both.
 */
data class BundledFont(
    val key: String,
    /** Canonical name (Chinese fonts: the Chinese name; English fonts: their own name). */
    val label: String,
    @androidx.annotation.StringRes val styleRes: Int,
    /** Localised display name for Chinese fonts; null = [label] in every language. */
    @androidx.annotation.StringRes val nameRes: Int?,
    val res: Int?,
    val file: String,
    val licence: String,
    val group: FontGroup,
    val cloud: CloudFonts.Spec? = null,
)

/**
 * Bundled fonts in the order they were added. Keys are stored per note: never rename one,
 * never remove one, new fonts only ever append.
 */
val BundledFonts: List<BundledFont> = listOf(
    // 1.6.0: SIL OFL 1.1 Chinese fonts from google/fonts, unmodified.
    BundledFont("maShanZheng", "马善政楷书", R.string.font_style_ma_shan_zheng, R.string.font_name_ma_shan_zheng, null, "cx_ma_shan_zheng.ttf", "MaShanZheng-OFL.txt", FontGroup.Chinese, CloudFonts.Spec("cx_ma_shan_zheng.ttf", 5857936L, "6d2546bb189c732a8ca29af9e22457b152387d158aa459e4ac2ce1e51788b7fb")),
    BundledFont("zhiMangXing", "志莽行书", R.string.font_style_zhi_mang_xing, R.string.font_name_zhi_mang_xing, null, "cx_zhi_mang_xing.ttf", "ZhiMangXing-OFL.txt", FontGroup.Chinese, CloudFonts.Spec("cx_zhi_mang_xing.ttf", 4063532L, "644e0cae9b40f0b10ab729a01bd32032e3973bac22be3dccae01bf6ae7fde969")),
    BundledFont("longCang", "龙藏手书", R.string.font_style_long_cang, R.string.font_name_long_cang, null, "cx_long_cang.ttf", "LongCang-OFL.txt", FontGroup.Chinese, CloudFonts.Spec("cx_long_cang.ttf", 5162508L, "e5bf2c3f24ef2327c6f136d8f73e2f9dfdf44896fdbeb35a9515f44777bb91bc")),
    BundledFont("liuJianMaoCao", "刘建毛草", R.string.font_style_liu_jian_mao_cao, R.string.font_name_liu_jian_mao_cao, null, "cx_liu_jian_mao_cao.ttf", "LiuJianMaoCao-OFL.txt", FontGroup.Chinese, CloudFonts.Spec("cx_liu_jian_mao_cao.ttf", 4951804L, "cab396b91a5b7c0b4005a35891180d06e6751f5ac261fe680aec65c1ae209033")),
    BundledFont("zcoolKuaiLe", "站酷快乐体", R.string.font_style_zcool_kuai_le, R.string.font_name_zcool_kuai_le, null, "cx_zcool_kuaile.ttf", "ZCOOLKuaiLe-OFL.txt", FontGroup.Chinese, CloudFonts.Spec("cx_zcool_kuaile.ttf", 1514968L, "812a6fc1fe54b6d73a419245c32dfeba8aa33104d5be90d1cf6af082007cb71d")),
    BundledFont("zcoolXiaoWei", "站酷小薇", R.string.font_style_zcool_xiao_wei, R.string.font_name_zcool_xiao_wei, null, "cx_zcool_xiaowei.ttf", "ZCOOLXiaoWei-OFL.txt", FontGroup.Chinese, CloudFonts.Spec("cx_zcool_xiaowei.ttf", 6313808L, "a42b620140f493db42f741351dfbf343c0936d58588ee8004b8b2a218d997ff1")),
    // 1.6.1: more Chinese styles.
    BundledFont("lxgwWenKai", "霞鹜文楷 Lite", R.string.font_style_lxgw_wen_kai, R.string.font_name_lxgw_wen_kai, null, "cx_lxgw_wenkai_lite.ttf", "LXGWWenKaiLite-OFL.txt", FontGroup.Chinese, CloudFonts.Spec("cx_lxgw_wenkai_lite.ttf", 13949472L, "f799a538a3355877e597a0ae04050e897932c9ae7689eb9227c2953c5dd549ea")),
    BundledFont("notoSerifSc", "思源宋体", R.string.font_style_noto_serif_sc, R.string.font_name_noto_serif_sc, null, "cx_noto_serif_sc.ttf", "NotoSerifSC-OFL.txt", FontGroup.Chinese, CloudFonts.Spec("cx_noto_serif_sc.ttf", 3380756L, "afeb892eb5786e12e2be5e72d823ea58789be827aba12d5bddd34204321a2e74")),
    BundledFont("xiaolai", "小赖手写", R.string.font_style_xiaolai, R.string.font_name_xiaolai, null, "cx_xiaolai.ttf", "Xiaolai-OFL.txt", FontGroup.Chinese, CloudFonts.Spec("cx_xiaolai.ttf", 3112628L, "f2ea7493fd100aa022196662f145a2ff73856ef702d22a8744e8947373b60ed8")),
    BundledFont("zcoolQingKe", "站酷庆科黄油体", R.string.font_style_zcool_qing_ke, R.string.font_name_zcool_qing_ke, null, "cx_zcool_qingke_huangyou.ttf", "ZCOOLQingKeHuangYou-OFL.txt", FontGroup.Chinese, CloudFonts.Spec("cx_zcool_qingke_huangyou.ttf", 3956640L, "24132cfaf2d395403ad02086abaad5d0e8433001eeb730cb23f56157161c2bec")),
    BundledFont("smileySans", "得意黑", R.string.font_style_smiley_sans, R.string.font_name_smiley_sans, null, "cx_smiley_sans.ttf", "SmileySans-OFL.txt", FontGroup.Chinese, CloudFonts.Spec("cx_smiley_sans.ttf", 2629764L, "b447d7e781f08bc95c4c9f23ba71ed2b8ebb639aa7184485c71c4ca5afcd25c4")),
    // 2.1.0: six more Chinese fonts (SIL OFL 1.1), downloaded on first use like the others.
    BundledFont("gensenRoundedHeavy", "源泉圆体 特粗", R.string.font_style_gensen_rounded_heavy, R.string.font_name_gensen_rounded_heavy, null, "cx_gensen_rounded_heavy.ttf", "GenSenRounded-OFL.txt", FontGroup.Chinese, CloudFonts.Spec("cx_gensen_rounded_heavy.ttf", 3158520L, "187cce00c4e696832bb621cd65bc6df3cb3cfb8354911eb74b4d248869733dba")),
    BundledFont("yozai", "悠哉手写", R.string.font_style_yozai, R.string.font_name_yozai, null, "cx_yozai.ttf", "Yozai-OFL.txt", FontGroup.Chinese, CloudFonts.Spec("cx_yozai.ttf", 15605374L, "25071998a0fe6a72f54c235e714986d259633e5ff670b1a2b5e264387f3316ac")),
    BundledFont("lxgwZhenKai", "霞鹜臻楷", R.string.font_style_lxgw_zhen_kai, R.string.font_name_lxgw_zhen_kai, null, "cx_lxgw_zhenkai.ttf", "LXGWZhenKai-OFL.txt", FontGroup.Chinese, CloudFonts.Spec("cx_lxgw_zhenkai.ttf", 17457748L, "0080f74d986f5f232bad9815c947fa68916edcf17c3ffbaf6a2f72021312034c")),
    BundledFont("notoSansScThin", "思源黑体 极细", R.string.font_style_noto_sans_sc_thin, R.string.font_name_noto_sans_sc_thin, null, "cx_noto_sans_sc_thin.ttf", "NotoSansSC-OFL.txt", FontGroup.Chinese, CloudFonts.Spec("cx_noto_sans_sc_thin.ttf", 2430288L, "43ab7e35d445030542fb10d807e2966f1a2b1e3ef22585f8666da567c5585793")),
    BundledFont("notoSerifScBlack", "思源宋体 特粗", R.string.font_style_noto_serif_sc_black, R.string.font_name_noto_serif_sc_black, null, "cx_noto_serif_sc_black.ttf", "NotoSerifSC-OFL.txt", FontGroup.Chinese, CloudFonts.Spec("cx_noto_serif_sc_black.ttf", 3376416L, "ceec1eb937a6947913342985221f8a6520534485a1a471a1ab4291dfdccb5dc1")),
    BundledFont("fusionPixel", "缝合像素", R.string.font_style_fusion_pixel, R.string.font_name_fusion_pixel, null, "cx_fusion_pixel.ttf", "FusionPixel-OFL.txt", FontGroup.Chinese, CloudFonts.Spec("cx_fusion_pixel.ttf", 7316996L, "7e93fedda2c55bb37badb2262aaf43b08e3cb5976a0e3de2d90986ce59fe902e")),
    // 2.1.0: pinyin above each character (多音字 follow the context).
    BundledFont("wingSansPinyin", "颖黑 拼音", R.string.font_style_wing_sans_pinyin, R.string.font_name_wing_sans_pinyin, null, "cx_wing_sans_pinyin.ttf", "WingSans-OFL.txt", FontGroup.Chinese, CloudFonts.Spec("cx_wing_sans_pinyin.ttf", 9642720L, "8b180f8ab6197d0e9511972332ffb370f04cceece38226a125800abbcaedfe85")),
    BundledFont("nanguoHeitiPinyin", "南国黑体 拼音", R.string.font_style_nanguo_heiti_pinyin, R.string.font_name_nanguo_heiti_pinyin, null, "cx_nanguo_heiti_pinyin.ttf", "NanGuo-OFL.txt", FontGroup.Chinese, CloudFonts.Spec("cx_nanguo_heiti_pinyin.ttf", 3791732L, "d40f0d937c9fa1a3de681218c585b53ac679579fbddab28288607c1157c13f2d")),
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

/** 2.4.9.8: the picker's display name for any stored font key ("" / "default" = the system default). */
fun fontChoiceLabel(key: String): String {
    if (key.isBlank() || key == "default") return tr(R.string.font_sys_default)
    bundledFont(key)?.let { return it.displayName() }
    SystemFontChoices.firstOrNull { it.first == key }?.let { return tr(it.second) }
    UserFontStore.fonts.value.firstOrNull { it.id == key }?.let { return it.name }
    return key
}

/** Keys of the bundled fonts (each needs its own licence in assets/licenses/fonts). */
val BundledFontKeys: Set<String> = BundledFonts.mapTo(LinkedHashSet()) { it.key }

private val bundledByKey: Map<String, BundledFont> = BundledFonts.associateBy { it.key }

fun bundledFont(key: String): BundledFont? = bundledByKey[key]

/** Bundled font resource for [key], or null for the system families, imported fonts and downloadable fonts. */
fun bundledFontRes(key: String): Int? = bundledByKey[key]?.res

/** Download spec for a Chinese font that is fetched on first use, or null. */
fun cloudFontSpec(key: String): CloudFonts.Spec? = bundledByKey[key]?.cloud

private val cloudFamilies = HashMap<String, FontFamily>()

/** Family of a downloadable font once its file is ready; otherwise starts the download and returns null. */
private fun cloudFamily(spec: CloudFonts.Spec): FontFamily? {
    val file = CloudFonts.fileFor(spec)
    if (file == null) {
        CloudFonts.request(spec)
        return null
    }
    return synchronized(cloudFamilies) {
        cloudFamilies[spec.file] ?: runCatching { FontFamily(AndroidTypeface.createFromFile(file)) }.getOrNull()?.also { cloudFamilies[spec.file] = it }
    }
}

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
 * - bundled keys -> the font in res/font, or the downloaded Chinese font (default family until it is ready)
 * - "user:<uuid>" -> a font the user imported; if it was deleted, the default family
 *
 * Unknown keys fall back to default.
 */
fun fontFamilyFor(key: String): Pair<FontFamily, FontWeight> {
    bundledFontRes(key)?.let { return bundledFamily(it) to FontWeight.Normal }
    cloudFontSpec(key)?.let { return (cloudFamily(it) ?: FontFamily.Default) to FontWeight.Normal }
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

/**
 * 1.8.1: [fontFamilyFor] without reading a font file on the calling thread; null when a downloaded or imported
 * font still has to be loaded from disk.
 */
fun fontFamilyIfLoaded(key: String): Pair<FontFamily, FontWeight>? {
    cloudFontSpec(key)?.let { spec ->
        if (CloudFonts.fileFor(spec) == null) {
            CloudFonts.request(spec)
            return FontFamily.Default to FontWeight.Normal
        }
        return synchronized(cloudFamilies) { cloudFamilies[spec.file] }?.let { it to FontWeight.Normal }
    }
    if (UserFontStore.isUserFontId(key) && UserFontStore.needsLoading(key)) return null
    return fontFamilyFor(key)
}

/**
 * [fontFamilyFor] for composables: switches to a downloadable font by itself once its file arrives. Since 1.8.1 a
 * downloaded or imported font is read on [Dispatchers.IO]; the text uses the default family until it is loaded.
 */
@Composable
fun rememberFontFamily(key: String): Pair<FontFamily, FontWeight> {
    val ready by CloudFonts.ready.collectAsState()
    val spec = cloudFontSpec(key)
    val isReady = spec != null && spec.file in ready
    val immediate = remember(key, isReady) { fontFamilyIfLoaded(key) }
    val loaded by produceState<Pair<String, Pair<FontFamily, FontWeight>>?>(initialValue = null, key, isReady, immediate) {
        if (immediate == null) value = key to withContext(Dispatchers.IO) { fontFamilyFor(key) }
    }
    return immediate ?: loaded?.takeIf { it.first == key }?.second ?: (FontFamily.Default to FontWeight.Normal)
}

private val canvasTypefaces = HashMap<String, AndroidTypeface>()

/**
 * 2.2.5: the android.graphics typeface of a font key, for drawing on a canvas (templates, share card, PDF). Reads
 * font files, so call it off the main thread. Null for the default font (the caller keeps its own), and for a
 * downloadable font that is not on the device yet (the download is started).
 */
fun androidTypefaceFor(context: android.content.Context, key: String): AndroidTypeface? {
    if (key.isEmpty() || key == "default") return null
    bundledFontRes(key)?.let { res -> return runCatching { androidx.core.content.res.ResourcesCompat.getFont(context, res) }.getOrNull() }
    cloudFontSpec(key)?.let { spec ->
        val file = CloudFonts.fileFor(spec)
        if (file == null) { CloudFonts.request(spec); return null }
        synchronized(canvasTypefaces) { canvasTypefaces[spec.file]?.let { return it } }
        return runCatching { AndroidTypeface.createFromFile(file) }.getOrNull()?.also { synchronized(canvasTypefaces) { canvasTypefaces[spec.file] = it } }
    }
    if (UserFontStore.isUserFontId(key)) return UserFontStore.typefaceFor(key)
    return when (key) {
        "sansLight" -> AndroidTypeface.create("sans-serif-light", AndroidTypeface.NORMAL)
        "sansMedium" -> AndroidTypeface.create("sans-serif-medium", AndroidTypeface.NORMAL)
        "sansCondensed" -> AndroidTypeface.create("sans-serif-condensed", AndroidTypeface.NORMAL)
        "sansBlack" -> AndroidTypeface.create("sans-serif-black", AndroidTypeface.NORMAL)
        "serifMono" -> AndroidTypeface.create("serif-monospace", AndroidTypeface.NORMAL)
        "casual" -> AndroidTypeface.create("casual", AndroidTypeface.NORMAL)
        "cursive" -> AndroidTypeface.create("cursive", AndroidTypeface.NORMAL)
        "bold" -> AndroidTypeface.create(AndroidTypeface.DEFAULT, AndroidTypeface.BOLD)
        "sans" -> AndroidTypeface.SANS_SERIF
        "serif" -> AndroidTypeface.SERIF
        "monospace" -> AndroidTypeface.MONOSPACE
        else -> null
    }
}
