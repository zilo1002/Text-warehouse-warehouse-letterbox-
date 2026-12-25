package com.zilo1002.cangxia.ui.theme

import com.zilo1002.cangxia.R

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb

/** 2.4.9.5: SOLID = 纯色 group, SERIES = 系列主题 group; GLOBAL = 全局主题, EYE = 护眼主题. */
enum class PaletteCategory { NORMAL, SOLID, SERIES, EYE, GLOBAL }

/**
 * 2.5.1.5 自定义主题: how a home letter card is filled. SOLID = the theme paper (the old look),
 * GLASS = the paper gone translucent over the (possibly blurred) home backdrop, TRANSPARENT =
 * no fill at all, lettering floating on the backdrop. Stored in a custom theme as the fixed
 * strings "solid"/"glass"/"transparent" (never an enum name — release obfuscation renames those).
 */
enum class ThemeCardMaterial { SOLID, GLASS, TRANSPARENT }

data class CangxiaPaletteOption(
    val key: String,
    /** 2.4.0: eye-protection palettes are listed in their own group in 主题. */
    val category: PaletteCategory = PaletteCategory.NORMAL,
    @androidx.annotation.StringRes val nameRes: Int,
    val background: Color,
    val paper: Color,
    val ink: Color,
    val muted: Color,
    val accent: Color,
    val accentDark: Color,
    val accentSoft: Color,
    val border: Color,
    val isDark: Boolean = false,
    /** 1.9.0 主题: the backdrop pattern the home screen draws over [background]. */
    val pattern: ThemePattern = ThemePattern.NONE,
    /** 2.0.5 主题: how home cards, the selected chip and the + button look in this theme. */
    val card: ThemeCardStyle = ThemeCardStyle(),
    /** 2.4.9.8 自定义主题: font key chosen for this theme ("" = follow the built-in typography; only "user" sets it). */
    val themeFontKey: String = "",
    /** 2.4.9.8 自定义主题: text colour chosen for this theme (null = follow [ink] of the base; also stored into [ink]).
     *  Interface text only — editor/reader note content must never take this colour. */
    val themeTextColor: Color? = null,
    /** The base palette's own ink, preserved when a custom theme stores its chosen interface
     *  colour into [ink]. Note paper/content fallbacks use this, never [themeTextColor]. */
    val baseInk: Color = ink,
    /** 2.5.1.5 自定义主题: 毛玻璃背景开关 (only a saved custom theme sets it; built-ins stay false). */
    val glassEnabled: Boolean = false,
    /** 2.5.1.5 自定义主题: 毛玻璃浓度 0..1 — drives the backdrop blur radius, the frosted wash over the
     *  backdrop and the fill alpha of a GLASS card. Built-ins keep the default. */
    val glassIntensity: Float = .5f,
    /** 2.5.1.5 自定义主题: the writer's chosen outline colour for theme text (null = automatic:
     *  a dark outline on a light ground, a light outline on a dark ground). */
    val outlineColor: Color? = null,
    /** 2.5.1.9: master switch for conditional theme outlines; true preserves legacy behavior. */
    val outlineEnabled: Boolean = true,
    /** 2.5.1.8 自定义主题卡片颜色: the writer's chosen card face colour (custom themes only);
     *  null = the base paper. Consumed only through [themeCardSurfaceColor], so home cards,
     *  Moments, table rows and the editor preview all share the one field. */
    val cardColor: Color? = null,
    /** 2.5.6.7 自定义主题卡片浓度: the card fill's own glass strength; null = follow [glassIntensity]
     *  (the pre-2.5.6.7 behaviour, so saved themes render exactly as before until the slider moves). */
    val cardGlassIntensity: Float? = null,
    /** Optional custom-theme menu styling; null values inherit the legacy card surface. */
    val menuSurface: ThemeSurfaceOverride? = null,
    /** Optional custom-theme toolbar styling; null values inherit the legacy card surface. */
    val toolbarSurface: ThemeSurfaceOverride? = null,
    /**
     * 2.5.2.8 可下载全局主题: text drawn directly on [background] when it differs from the
     * paper/card ink. The Christmas theme is two-tone (dark ink on cream cards, light ink on
     * the pine backdrop); null keeps the old single-ink behaviour for every other palette.
     */
    val backdropInk: Color? = null,
    /** 2.5.2.8: downloadable global themes must be downloaded once before they can be selected. */
    val requiresDownload: Boolean = false,
    /** 2.5.2.8: after this instant (epoch ms) the theme can no longer be newly downloaded.
     *  Already-downloaded copies stay usable forever; the deadline never clears them. */
    val downloadDeadlineEpochMs: Long? = null,
) {
    /** The ink for text/icons sitting on the theme backdrop; [ink] when the theme is single-tone. */
    val effectiveBackdropInk: Color get() = backdropInk ?: ink

    /** True while a fresh download is still allowed. Non-deadline themes never expire. */
    fun canDownloadAt(nowMs: Long): Boolean = downloadDeadlineEpochMs == null || nowMs < downloadDeadlineEpochMs

    /** True when this palette may be shown for a user with the given downloaded theme keys. */
    fun isUsable(downloadedKeys: Set<String>): Boolean = !requiresDownload || key in downloadedKeys
}

/**
 * 2.0.5 主题: a theme's card style (interface only; a letter's own paper colour and picture never change).
 * [stripe] empty = no left stripe; several colours alternate. [onAccent] null = the old ink-on-accent.
 */
data class ThemeCardStyle(
    val cornerDp: Int = 12,
    val edge: Color? = null,
    val stripe: List<Color> = emptyList(),
    val echoIcon: Boolean = false,
    val warmShadow: Boolean = false,
    val glass: Boolean = false,
    val onAccent: Color? = null,
    /** 2.4.9.6 小猫主题: draw the small paw mark on home cards so the cat identity shows on every letter. */
    val pawMark: Boolean = false,
    /** 2.5.1.5 自定义主题: the card fill the writer picked; null = legacy resolution via [glass]
     *  (the built-in frosted theme's glass=true, every other built-in solid) so themes saved
     *  before this field existed keep exactly their old look. */
    val material: ThemeCardMaterial? = null,
) {
    /** The fill actually shown: an explicit [material], else the legacy [glass] flag. */
    val effectiveMaterial: ThemeCardMaterial
        get() = material ?: if (glass) ThemeCardMaterial.GLASS else ThemeCardMaterial.SOLID
}

/** 2.4.9.7 方案 A · 纸笺极简: the envelope-pile page ground, the wax seal and the small date tone carried only by this theme. */
val PaperMinimalEnvelopeBackground = Color(0xFFF3EEE4)
val PaperMinimalWaxSeal = Color(0xFF9C4A2E)
val PaperMinimalDate = Color(0xFFA79F92)

/** True only for the 纸笺极简 palette; every layout change for scheme A is gated on this so other themes stay untouched. */
val CangxiaPaletteOption.isPaperMinimal: Boolean get() = key == "paper_minimal"

/**
 * 2.5.2.8 圣诞「夜雪松金」下载截止: 2027-01-05 00:00 (Asia/Shanghai).
 * From this instant the theme can no longer be newly downloaded; copies downloaded before
 * it stay installed, selectable and backed up (the user's "1月5号下架" rule).
 */
const val CHRISTMAS_B_DOWNLOAD_DEADLINE_EPOCH_MS = 1799078400000L

/** Appearance is a local preference; all record data remains unchanged. */
object CangxiaPalettes {
    val options = listOf(
        CangxiaPaletteOption(
            key = "warm", category = PaletteCategory.SOLID, nameRes = R.string.palette_warm,
            background = Color(0xFFF0EEE6), paper = Color(0xFFFBFAF6), ink = Color(0xFF1F1E1D),
            muted = Color(0xFF6B675E), accent = Color(0xFFD97757), accentDark = Color(0xFF9C4A2E),
            accentSoft = Color(0xFFF2C7B5), border = Color(0xFFE5E0D3), pattern = ThemePattern.LINES,
        ),
        CangxiaPaletteOption(
            key = "silver", category = PaletteCategory.SOLID, nameRes = R.string.palette_silver,
            background = Color(0xFFE9EDF2), paper = Color(0xFFFAFBFD), ink = Color(0xFF202630),
            muted = Color(0xFF596575), accent = Color(0xFF587397), accentDark = Color(0xFF3E5A7B),
            accentSoft = Color(0xFFD6E0EB), border = Color(0xFFD4DAE2), pattern = ThemePattern.GRID,
        ),
        CangxiaPaletteOption(
            key = "night", category = PaletteCategory.SOLID, nameRes = R.string.palette_night,
            background = Color(0xFF171A20), paper = Color(0xFF242832), ink = Color(0xFFF2F0E9),
            muted = Color(0xFFB9BECA), accent = Color(0xFFE6BD7A), accentDark = Color(0xFFE6BD7A),
            accentSoft = Color(0xFF49402F), border = Color(0xFF3C414D), isDark = true, pattern = ThemePattern.STARS,
        ),
        // 1.6.0 stationery palettes. Ids are stored in preferences ("interface_palette"): never rename them.
        // Body text (ink / muted on background and paper) and on-accent text are all >= 4.5:1 (PalettesTest).
        CangxiaPaletteOption(
            key = "sakura", category = PaletteCategory.SOLID, nameRes = R.string.palette_sakura,
            background = Color(0xFFF8ECEE), paper = Color(0xFFFFF9FA), ink = Color(0xFF2B2124),
            muted = Color(0xFF6E575D), accent = Color(0xFFE0909F), accentDark = Color(0xFF9B4558),
            accentSoft = Color(0xFFF5D2D9), border = Color(0xFFEDD9DD), pattern = ThemePattern.PETALS,
        ),
        CangxiaPaletteOption(
            key = "haze", category = PaletteCategory.SOLID, nameRes = R.string.palette_haze,
            background = Color(0xFFDEE7EF), paper = Color(0xFFF5F9FC), ink = Color(0xFF1B2835),
            muted = Color(0xFF4E6073), accent = Color(0xFF7EA6C8), accentDark = Color(0xFF2E5D88),
            accentSoft = Color(0xFFC8DBEB), border = Color(0xFFCCD9E4), pattern = ThemePattern.WAVES,
        ),
        CangxiaPaletteOption(
            key = "matcha", category = PaletteCategory.SOLID, nameRes = R.string.palette_matcha,
            background = Color(0xFFECF0E3), paper = Color(0xFFFAFCF5), ink = Color(0xFF1E261A),
            muted = Color(0xFF56634E), accent = Color(0xFF9FBA7E), accentDark = Color(0xFF4A6833),
            accentSoft = Color(0xFFDAE6C8), border = Color(0xFFD6DFC8), pattern = ThemePattern.DOTS,
        ),
        CangxiaPaletteOption(
            key = "kraft", category = PaletteCategory.SERIES, nameRes = R.string.palette_kraft,
            background = Color(0xFFE8D9BF), paper = Color(0xFFF6EDDB), ink = Color(0xFF2E2417),
            muted = Color(0xFF62513A), accent = Color(0xFFC08E55), accentDark = Color(0xFF7A4F22),
            accentSoft = Color(0xFFE7CDA3), border = Color(0xFFD6C19C), pattern = ThemePattern.CROSS,
        ),
        CangxiaPaletteOption(
            key = "moye", category = PaletteCategory.SERIES, nameRes = R.string.palette_moye,
            background = Color(0xFF111519), paper = Color(0xFF1B2127), ink = Color(0xFFE8ECEF),
            muted = Color(0xFFA7B2BC), accent = Color(0xFF7CC6B7), accentDark = Color(0xFF7CC6B7),
            accentSoft = Color(0xFF21403B), border = Color(0xFF2E3840), isDark = true, pattern = ThemePattern.GRID,
        ),
        // 1.9.0 主题: colour plus a backdrop pattern.
        CangxiaPaletteOption(
            key = "galaxy", category = PaletteCategory.SERIES, nameRes = R.string.palette_galaxy,
            background = Color(0xFF0F1026), paper = Color(0xFF1B1C3A), ink = Color(0xFFEDEBFF),
            muted = Color(0xFFB3B0D6), accent = Color(0xFFB79CFF), accentDark = Color(0xFFB79CFF),
            accentSoft = Color(0xFF3A3166), border = Color(0xFF2E2F55), isDark = true, pattern = ThemePattern.GALAXY,
        ),
        CangxiaPaletteOption(
            key = "lemon", category = PaletteCategory.SERIES, nameRes = R.string.palette_lemon,
            background = Color(0xFFFBF4D5), paper = Color(0xFFFFFCEE), ink = Color(0xFF2A2614),
            muted = Color(0xFF5F5838), accent = Color(0xFFE2C044), accentDark = Color(0xFF7A6410),
            accentSoft = Color(0xFFF3E39E), border = Color(0xFFEADFAE), pattern = ThemePattern.GINGHAM,
        ),
        CangxiaPaletteOption(
            key = "mint", category = PaletteCategory.SERIES, nameRes = R.string.palette_mint,
            background = Color(0xFFDFF1EC), paper = Color(0xFFF5FBF9), ink = Color(0xFF15302A),
            muted = Color(0xFF47625B), accent = Color(0xFF6CC3AE), accentDark = Color(0xFF22695A),
            accentSoft = Color(0xFFBFE6DC), border = Color(0xFFC9E3DC), pattern = ThemePattern.WAVES,
        ),
        // 2.0.5 主题: six themes with their own card styles. Muted tones are the user's own spec.
        CangxiaPaletteOption(
            key = "airmail", category = PaletteCategory.SERIES, nameRes = R.string.palette_airmail,
            background = Color(0xFFF6F0E2), paper = Color(0xFFFFFDF7), ink = Color(0xFF2B2B33),
            muted = Color(0xFF8A8172), accent = Color(0xFFC8323C), accentDark = Color(0xFF1F4E9C),
            accentSoft = Color(0xFFF3D6D3), border = Color(0xFFE8DCC8), pattern = ThemePattern.AIRMAIL,
            card = ThemeCardStyle(14, Color(0x55C8323C), listOf(Color(0xFFC8323C), Color(0xFF1F4E9C)), onAccent = Color.White),
        ),
        CangxiaPaletteOption(
            key = "cinnabar", category = PaletteCategory.SERIES, nameRes = R.string.palette_cinnabar,
            background = Color(0xFFEFE5CE), paper = Color(0xFFF8F1E0), ink = Color(0xFF3A2E24),
            muted = Color(0xFF8E7D66), accent = Color(0xFFB8322A), accentDark = Color(0xFFB8322A),
            accentSoft = Color(0xFFEBCFC2), border = Color(0xFFDCCDAE), pattern = ThemePattern.FIBER,
            card = ThemeCardStyle(14, Color(0x55B8322A), listOf(Color(0xFFB8322A)), onAccent = Color.White),
        ),
        CangxiaPaletteOption(
            key = "newsprint", category = PaletteCategory.SERIES, nameRes = R.string.palette_newsprint,
            background = Color(0xFFE4DDCB), paper = Color(0xFFEEE8D8), ink = Color(0xFF1E1E1E),
            muted = Color(0xFF6E6858), accent = Color(0xFF1E1E1E), accentDark = Color(0xFF7A2A20),
            accentSoft = Color(0xFFD3CBB6), border = Color(0xFFCFC6B0), pattern = ThemePattern.NEWSPRINT,
            card = ThemeCardStyle(14, Color(0x441E1E1E), listOf(Color(0xFF1E1E1E), Color(0xFF7A2A20)), onAccent = Color.White),
        ),
        CangxiaPaletteOption(
            key = "terminal", category = PaletteCategory.SERIES, nameRes = R.string.palette_terminal,
            background = Color(0xFF070B07), paper = Color(0xFF0E160E), ink = Color(0xFF7CFF8A),
            muted = Color(0xFF3E8F48), accent = Color(0xFF39FF5A), accentDark = Color(0xFF39FF5A),
            accentSoft = Color(0xFF123A18), border = Color(0xFF1B3A1F), isDark = true, pattern = ThemePattern.SCANLINES,
            card = ThemeCardStyle(14, Color(0x6639FF5A), onAccent = Color(0xFF041004)),
        ),
        CangxiaPaletteOption(
            key = "frosted", category = PaletteCategory.SERIES, nameRes = R.string.palette_frosted,
            background = Color(0xFFE9E4F7), paper = Color(0xFFF7F5FD), ink = Color(0xFF22203A),
            muted = Color(0xFF5E5A7A), accent = Color(0xFF6C5CE7), accentDark = Color(0xFF5B4BD6),
            accentSoft = Color(0xFFD9D3F7), border = Color(0xFFD6D0EE), pattern = ThemePattern.GLASS_BLOBS,
            card = ThemeCardStyle(18, Color(0x99FFFFFF), glass = true, onAccent = Color.White),
        ),
        CangxiaPaletteOption(
            key = "hark_echo", category = PaletteCategory.SERIES, nameRes = R.string.palette_hark_echo,
            background = Color(0xFFF3EEE6), paper = Color(0xFFFFFDF9), ink = Color(0xFF1F1C18),
            muted = Color(0xFF8A8175), accent = Color(0xFFD98A3D), accentDark = Color(0xFF587664),
            accentSoft = Color(0xFFF3D9BC), border = Color(0xFFE6DDD0), pattern = ThemePattern.RIPPLE,
            card = ThemeCardStyle(16, Color(0x33A08C74), echoIcon = true, warmShadow = true, onAccent = Color.White),
        ),
        // 2.4.9.5 系列主题 · 小猫手绘: 白日咪信 is white sketch paper with a black cat and yellow-green eyes;
        // 夜里咪信 is the same chalk cat on charcoal. Relaxed hand-drawn fibres, no poster polish.
        CangxiaPaletteOption(
            key = "cat_day", category = PaletteCategory.SERIES, nameRes = R.string.palette_cat_day,
            background = Color(0xFFFAF7EF), paper = Color(0xFFFFFEFA), ink = Color(0xFF1D1D1B),
            muted = Color(0xFF655F55), accent = Color(0xFFD3D92B), accentDark = Color(0xFF4C5A18),
            accentSoft = Color(0xFFEEF0CE), border = Color(0xFFDDD7C8), pattern = ThemePattern.CATS,
            card = ThemeCardStyle(cornerDp = 16, edge = Color(0x331D1D1B), stripe = listOf(Color(0xFFD3D92B)), warmShadow = true, onAccent = Color(0xFF1D1D1B), pawMark = true),
        ),
        CangxiaPaletteOption(
            key = "cat_night", category = PaletteCategory.SERIES, nameRes = R.string.palette_cat_night,
            background = Color(0xFF222124), paper = Color(0xFF2E2D30), ink = Color(0xFFF5EDDC),
            muted = Color(0xFFC9BFA9), accent = Color(0xFFDCE33A), accentDark = Color(0xFFB7BE2A),
            accentSoft = Color(0xFF3C3C28), border = Color(0xFF48443E), isDark = true, pattern = ThemePattern.CATS,
            card = ThemeCardStyle(cornerDp = 16, edge = Color(0x33F5EDDC), stripe = listOf(Color(0xFFDCE33A)), onAccent = Color(0xFF211C12), pawMark = true),
        ),
        // 2.5.5.2 按效果图采样色值建成深海灯塔信 / 落日邮筒；2.5.5.3 按本人纠正改为可下载全局主题
        // （与圣诞等同一口径：下载一次离线可用、进备份；2.5.5.2 已在用者由 GlobalThemeStore 迁移保住）。
        // B 是深靛夜底、板岩蓝卡面、珊瑚强调与奶油字；D 是桃奶油纸底、沙粉/暖沙卡面、焦橙强调与深酒红棕字。
        // 两套的左侧菜单都落主题底色（menuSurface），选中项/弹窗跟主题色走，不再停在默认色。
        CangxiaPaletteOption(
            key = "lighthouse_letter", category = PaletteCategory.GLOBAL, nameRes = R.string.palette_lighthouse_letter, requiresDownload = true,
            background = Color(0xFF0E1A37), paper = Color(0xFF29385C), ink = Color(0xFFF5E9CB),
            muted = Color(0xFFA9BBDD), accent = Color(0xFFE77E72), accentDark = Color(0xFFF09284),
            accentSoft = Color(0xFF3A4A6E), border = Color(0xFF3D5178), isDark = true, pattern = ThemePattern.LIGHTHOUSE,
            menuSurface = ThemeSurfaceOverride(color = Color(0xFF0E1A37)),
            toolbarSurface = ThemeSurfaceOverride(color = Color(0xFF16264A)),
            card = ThemeCardStyle(cornerDp = 16, edge = Color(0x55E77E72), stripe = listOf(Color(0xFFF5E9CB), Color(0xFFE77E72)), onAccent = Color(0xFF211C12)),
        ),
        CangxiaPaletteOption(
            key = "sunset_postbox", category = PaletteCategory.GLOBAL, nameRes = R.string.palette_sunset_postbox, requiresDownload = true,
            background = Color(0xFFF7C489), paper = Color(0xFFFCE8C4), ink = Color(0xFF521E2E),
            muted = Color(0xFF96603A), accent = Color(0xFFC04F20), accentDark = Color(0xFF8F3A17),
            accentSoft = Color(0xFFF5CF9E), border = Color(0xFFE0AA72), pattern = ThemePattern.SUNSET,
            menuSurface = ThemeSurfaceOverride(color = Color(0xFFF7C489)),
            toolbarSurface = ThemeSurfaceOverride(color = Color(0xFFFFF3D8)),
            card = ThemeCardStyle(cornerDp = 18, edge = Color(0x55C04F20), warmShadow = true, onAccent = Color(0xFFFFFFFF)),
        ),
        // 2.4.9.4 全局主题 · 纸笺极简 (UI scheme A): warm paper white, ink, one caramel accent,
        // soft shadows instead of outlines, larger corners, faint letter lines.
        CangxiaPaletteOption(
            key = "paper_minimal", category = PaletteCategory.GLOBAL, nameRes = R.string.palette_paper_minimal,
            background = Color(0xFFFBF8F1), paper = Color(0xFFFBF8F1), ink = Color(0xFF2E2723),
            muted = Color(0xFF7A7266), accent = Color(0xFF9C6B3E), accentDark = Color(0xFF7E5330),
            accentSoft = Color(0xFFEBDDC8), border = Color(0xFFE6DFD2), pattern = ThemePattern.LINES,
            card = ThemeCardStyle(16, warmShadow = true, onAccent = Color(0xFFFBF8F1)),
        ),
        // 2.5.2.8 可下载全局主题: downloaded once, then kept offline forever (also through backups).
        // The Christmas deadline only stops NEW downloads; it never removes a downloaded copy.
        CangxiaPaletteOption(
            key = "christmas_b", category = PaletteCategory.GLOBAL, nameRes = R.string.palette_christmas_b,
            background = Color(0xFF14342A), paper = Color(0xFFFFF6E0), ink = Color(0xFF33241A),
            muted = Color(0xFF8F7D58), accent = Color(0xFFD9A83C), accentDark = Color(0xFF7A5510),
            accentSoft = Color(0xFFEFE0B8), border = Color(0xFFD9CBA6), isDark = true, pattern = ThemePattern.CHRISTMAS,
            backdropInk = Color(0xFFF3E7C8), requiresDownload = true,
            // 2.5.5.5: 圣诞最终组合版左菜单/编辑托盘落深松绿（此前无覆盖落奶油 paper，菜单没换色）。
            menuSurface = ThemeSurfaceOverride(color = Color(0xFF14342A)),
            toolbarSurface = ThemeSurfaceOverride(color = Color(0xFF14342A)),
            downloadDeadlineEpochMs = CHRISTMAS_B_DOWNLOAD_DEADLINE_EPOCH_MS,
            card = ThemeCardStyle(cornerDp = 18, warmShadow = true, edge = Color(0x55D9A83C), stripe = listOf(Color(0xFFD9A83C)), onAccent = Color(0xFF2E2110)),
        ),
        CangxiaPaletteOption(
            key = "desk_cream_pink", category = PaletteCategory.GLOBAL, nameRes = R.string.palette_desk_cream_pink,
            background = Color(0xFFFDF8EE), paper = Color(0xFFFFFDF7), ink = Color(0xFF2B3A4D),
            muted = Color(0xFF5B6B7E), accent = Color(0xFFD87884), accentDark = Color(0xFFA63C4E),
            accentSoft = Color(0xFFF3D3D8), border = Color(0xFFEFDCC8), pattern = ThemePattern.PETALS,
            requiresDownload = true,
            card = ThemeCardStyle(cornerDp = 16, edge = Color(0x55E8AEB4), stripe = listOf(Color(0xFFD87884), Color(0xFFF8ECC3)), onAccent = Color(0xFF1F2D42)),
        ),
        CangxiaPaletteOption(
            key = "plush_star_blue", category = PaletteCategory.GLOBAL, nameRes = R.string.palette_plush_star_blue,
            background = Color(0xFF9CC9F5), paper = Color(0xFFE3F1FD), ink = Color(0xFF14224A),
            muted = Color(0xFF3E5484), accent = Color(0xFF3070D8), accentDark = Color(0xFF1E3478),
            accentSoft = Color(0xFFF8CFDF), border = Color(0xFFAFD2F0), pattern = ThemePattern.FIBER,
            requiresDownload = true,
            card = ThemeCardStyle(cornerDp = 24, edge = Color(0x55F598B8), stripe = listOf(Color(0xFFF598B8)), onAccent = Color.White),
        ),
        CangxiaPaletteOption(
            key = "neo_brutalism", category = PaletteCategory.GLOBAL, nameRes = R.string.palette_neo_brutalism,
            background = Color(0xFFF2F0EA), paper = Color(0xFFFFFFFF), ink = Color(0xFF141414),
            muted = Color(0xFF57534A), accent = Color(0xFFFFD23F), accentDark = Color(0xFFC23A1D),
            accentSoft = Color(0xFFF6E7B2), border = Color(0xFFC9C2B0), pattern = ThemePattern.GRID,
            requiresDownload = true,
            card = ThemeCardStyle(cornerDp = 2, edge = Color(0xFF141414), stripe = listOf(Color(0xFFFFD23F)), onAccent = Color(0xFF141414)),
        ),
        // 2.4.0 护眼色主题: amber anti-blue-light themes, grouped separately in the appearance settings.
        CangxiaPaletteOption(
            key = "eye_amber", category = PaletteCategory.EYE, nameRes = R.string.palette_eye_amber,
            background = Color(0xFFF7E8C8), paper = Color(0xFFFFF6E0), ink = Color(0xFF2E1F0E),
            muted = Color(0xFF6E5636), accent = Color(0xFFD98A2B), accentDark = Color(0xFF8A5310),
            accentSoft = Color(0xFFF3D9A3), border = Color(0xFFEAD9B0), pattern = ThemePattern.LINES,
        ),
        CangxiaPaletteOption(
            key = "eye_amber_dark", category = PaletteCategory.EYE, nameRes = R.string.palette_eye_amber_dark,
            background = Color(0xFF241A0E), paper = Color(0xFF332412), ink = Color(0xFFFFEBC2),
            muted = Color(0xFFD8BC8A), accent = Color(0xFFF2A93B), accentDark = Color(0xFFF2A93B),
            accentSoft = Color(0xFF4A3517), border = Color(0xFF57401F), isDark = true, pattern = ThemePattern.LINES,
        ),
    )

    private var selected by mutableStateOf(options.first())
    val current: CangxiaPaletteOption get() = selected

    /** 2.2.9 自定义主题 ("user"), or null while none was made. */
    var userPalette by mutableStateOf<CangxiaPaletteOption?>(null)

    /**
     * 2.5.2.8: keys of downloadable global themes already on this device. Loaded from the
     * global-theme store before the saved palette is selected; a deadline passing never
     * removes a key from this set, so downloaded themes never expire or fall back.
     */
    var downloadedGlobalThemes by mutableStateOf<Set<String>>(emptySet())

    /** Mark downloadable global themes as downloaded (known keys only). */
    fun markGlobalThemesDownloaded(keys: Collection<String>) {
        val known = keys.filter { key -> options.any { it.key == key && it.requiresDownload } }.toSet()
        if (known.isNotEmpty()) downloadedGlobalThemes = downloadedGlobalThemes + known
    }

    fun select(key: String) {
        val found = options.firstOrNull { it.key == key }
        val target = if (key == UserTheme.KEY) {
            userPalette ?: options.first()
        } else if (found == null || !found.isUsable(downloadedGlobalThemes)) {
            // Unknown key, or a downloadable theme that has not been downloaded on this
            // device yet: fall back to the first (built-in) palette. A downloaded theme
            // stays selectable after its download deadline — no expiry fallback here.
            options.first()
        } else {
            found
        }
        // 2.4.9.5: ignore a redundant switch to the palette already showing, so a tap cannot
        // recompose the whole app twice and flash. A rebuilt user palette is a new object and still applies.
        if (target !== selected) selected = target
    }
}

// These getters read snapshot state, so existing screens recompose using the chosen palette.
val CangxiaBackground get() = CangxiaPalettes.current.background
val CangxiaPaper get() = CangxiaPalettes.current.paper
/**
 * 2.5.1.4: the theme ink exactly as chosen (or as the base derives it) — displayed as-is on every
 * surface outside note content: home, cards, menus, settings, dialogs and previews show the saved
 * colour literal, even when it barely reads on its ground (the user's explicit new rule). The saved
 * choice is never rewritten here either. Note content keeps its readability flip on [CangxiaNoteInk].
 */
val CangxiaInk get() = CangxiaPalettes.current.ink
/**
 * 2.4.9.8, narrowed in 2.5.1.4 to note content only: the ink as displayed inside a note (editor,
 * reader, and the exports that render the note itself). A colour that cannot be read on the theme
 * paper (light on light, dark on dark) flips to the readable side for display only; the palette's
 * stored [CangxiaPaletteOption.ink] (and the user's saved choice) never changes. Built-in palettes
 * are far past the threshold, so they display exactly as before.
 */
val CangxiaNoteInk get() = readableInk(CangxiaPalettes.current.ink, CangxiaPalettes.current.paper)
/**
 * 2.5.1.4: home top bar, group headers and the empty state sit on the theme backdrop (+ user
 * picture), but the theme font no longer follows the ground — it shows the chosen ink literal,
 * exactly like [CangxiaInk] (2.4.9.9's backdrop judgement now applies only inside notes, via
 * [UserTheme.backdropInk] / [themeBackdropInk] where note content itself is concerned).
 */
val CangxiaInkOnThemeBackdrop get() = CangxiaPalettes.current.effectiveBackdropInk
val CangxiaMuted get() = CangxiaPalettes.current.muted
val CangxiaAccent get() = CangxiaPalettes.current.accent
val CangxiaAccentDark get() = CangxiaPalettes.current.accentDark
val CangxiaAccentSoft get() = CangxiaPalettes.current.accentSoft
val CangxiaBorder get() = CangxiaPalettes.current.border

/** Eye-protection is intentionally independent of the selected interface palette. */
val CangxiaEyeProtectBackground = Color(0xFFF6C177)

/** Soft rose tones for the lace envelope's satin rose (decorative only). */
val CangxiaRoseLight = Color(0xFFF3E2E2)
val CangxiaRose = Color(0xFFEAD3D3)
val CangxiaRoseDeep = Color(0xFFD9AFAF)

/** #RRGGBB for handing a palette colour to the letter-pile page. */
fun Color.toHexRgb(): String = "#%06X".format(toArgb() and 0xFFFFFF)

/** WCAG 2 contrast ratio between two opaque colours (1.0–21.0). */
fun contrastRatio(a: Color, b: Color): Double {
    fun channel(c: Float): Double = if (c <= 0.03928f) c / 12.92 else Math.pow((c + 0.055) / 1.055, 2.4)
    fun lum(c: Color): Double = 0.2126 * channel(c.red) + 0.7152 * channel(c.green) + 0.0722 * channel(c.blue)
    val la = lum(a)
    val lb = lum(b)
    return (maxOf(la, lb) + 0.05) / (minOf(la, lb) + 0.05)
}

/**
 * 2.2.9 深色背景自动浅色字: the colour text is drawn in on [background] — [chosen] while it reads (contrast ≥ 3:1),
 * else whichever of [light] / [dark] stands out more. So a dark colour or a dark picture turns the text light.
 */
/** 2.4.9.8: the one contrast threshold shared by text auto-flip and icon outlining (WCAG ratio). */
const val READABLE_CONTRAST_MIN = 3.0

fun readableInk(chosen: Color, background: Color, light: Color = Color(0xFFFBFAF6), dark: Color = Color(0xFF1F1E1D)): Color =
    if (contrastRatio(chosen.copy(alpha = 1f), background.copy(alpha = 1f)) >= READABLE_CONTRAST_MIN) chosen
    else if (contrastRatio(light, background.copy(alpha = 1f)) >= contrastRatio(dark, background.copy(alpha = 1f))) light else dark

/**
 * 2.4.9.8 图标细描边: the outline colour for an icon drawn in [foreground] on [background], or null
 * when the icon already reads (contrast >= [READABLE_CONTRAST_MIN]) and must stay untouched. The original
 * icon colour is never changed — callers draw thin offset copies in this colour underneath it. The
 * outline is black on light backgrounds and white on dark ones (whichever of black/white contrasts
 * more with the background; the crossover is a background luminance of about 0.179).
 */
fun iconOutlineColor(foreground: Color, background: Color, chosen: Color? = null): Color? {
    val bg = background.copy(alpha = 1f)
    if (contrastRatio(foreground.copy(alpha = 1f), bg) >= READABLE_CONTRAST_MIN) return null
    // 2.5.1.8: a writer-chosen outline colour wins (same rule as theme text); the icon's own
    // colour is still never changed — [chosen] only colours the thin underlay copies.
    chosen?.let { return it.copy(alpha = 1f) }
    val black = Color.Black
    val white = Color.White
    return if (contrastRatio(black, bg) >= contrastRatio(white, bg)) black else white
}

/** True when an icon in [foreground] on [background] needs the thin outline from [iconOutlineColor]. */
fun iconNeedsOutline(foreground: Color, background: Color): Boolean = iconOutlineColor(foreground, background) != null

/**
 * 2.5.1.5 毛玻璃浓度 (0..1, coerced): how translucent a GLASS surface's fill is.
 * 2.5.6.7: the range is widened (.12–.95, midpoint unchanged) — the old .30–.75 span made the
 * menu/toolbar/card strength sliders barely visible, especially over a ground close to the fill.
 * Even at full strength a little backdrop shows through, so the glass read never turns solid.
 */
fun glassFillAlpha(intensity: Float): Float = .12f + .83f * intensity.coerceIn(0f, 1f)

/** 2.5.1.5: backdrop blur radius in dp for [enabled] at [intensity] (0 when off). Real blur needs
 *  API 31+ (see Modifier.themeGlassBlur); below that the frosted wash in themeBackdrop is the
 *  fallback and the radius is simply not applied. */
fun glassBlurRadiusDp(enabled: Boolean, intensity: Float): Float =
    if (enabled) 2f + 16f * intensity.coerceIn(0f, 1f) else 0f

/** 2.5.1.5: alpha of the paper-toned wash drawn over the home backdrop when 毛玻璃 is on — the
 *  frosted look itself on API < 31, a soft veil over the real blur on API 31+. */
fun glassWashAlpha(intensity: Float): Float = .10f + .35f * intensity.coerceIn(0f, 1f)

/** Independent per-surface overrides; null fields preserve legacy base-theme rendering. */
data class ThemeSurfaceOverride(
    val material: ThemeCardMaterial? = null,
    val color: Color? = null,
    val intensity: Float? = null,
)

/** Resolved surface styling, with card styling retained as the compatibility fallback. */
data class SharedThemeSurfaceStyle(
    val color: Color,
    val material: ThemeCardMaterial,
    val glassIntensity: Float,
    /** Frosted tint is painted before the surface's labels/icons; never over content. */
    val glassLayerBelowContent: Boolean = true,
)

fun sharedThemeSurfaceStyle(palette: CangxiaPaletteOption, override: ThemeSurfaceOverride? = null): SharedThemeSurfaceStyle {
    val material = override?.material ?: palette.card.effectiveMaterial
    val face = override?.color ?: palette.cardColor ?: palette.paper
    // 2.5.6.7: the card (no override) has its own strength; menu/toolbar overrides keep theirs
    // and never inherit the card's — each surface's slider moves only its own surface.
    val intensity = (if (override == null) palette.cardGlassIntensity else override.intensity)
        ?.coerceIn(0f, 1f) ?: palette.glassIntensity.coerceIn(0f, 1f)
    val color = when (material) {
        ThemeCardMaterial.GLASS -> face.copy(alpha = glassFillAlpha(intensity))
        ThemeCardMaterial.TRANSPARENT -> Color.Transparent
        ThemeCardMaterial.SOLID -> face
    }
    return SharedThemeSurfaceStyle(color, material, intensity)
}

fun themeCardSurfaceColor(palette: CangxiaPaletteOption): Color = sharedThemeSurfaceStyle(palette).color
fun themeMenuSurfaceStyle(palette: CangxiaPaletteOption): SharedThemeSurfaceStyle = sharedThemeSurfaceStyle(palette, palette.menuSurface)
fun themeMenuSurfaceColor(palette: CangxiaPaletteOption): Color = themeMenuSurfaceStyle(palette).color
fun themeEditorToolbarSurfaceStyle(palette: CangxiaPaletteOption): SharedThemeSurfaceStyle = sharedThemeSurfaceStyle(palette, palette.toolbarSurface)
fun themeEditorToolbarSurfaceColor(palette: CangxiaPaletteOption): Color = themeEditorToolbarSurfaceStyle(palette).color

/** [foreground] composited over opaque [background] (both read as opaque colours). */
fun opaqueOver(foreground: Color, background: Color): Color {
    val a = foreground.alpha.coerceIn(0f, 1f)
    val bg = background.copy(alpha = 1f)
    return Color(
        foreground.red * a + bg.red * (1f - a),
        foreground.green * a + bg.green * (1f - a),
        foreground.blue * a + bg.blue * (1f - a),
        1f,
    )
}

/**
 * 2.5.1.5 笔记外主题字描边: true when the chosen ink cannot be read on its actual ground
 * (contrast below the shared [READABLE_CONTRAST_MIN], the same threshold the note-side flip
 * uses). This decides only whether an outline is drawn — the ink itself is never flipped or
 * rewritten outside notes.
 */
fun themeTextNeedsOutline(foreground: Color, background: Color): Boolean =
    contrastRatio(foreground.copy(alpha = 1f), background.copy(alpha = 1f)) < READABLE_CONTRAST_MIN

/**
 * 2.5.1.5: the outline colour for theme text, or null when no outline is needed. A writer-chosen
 * [chosen] outline colour wins; otherwise automatic — the dark ink on a light ground, the light
 * ink on a dark ground (whichever of black/white contrasts more with the ground), symmetric both
 * ways. The foreground colour is never changed by this.
 */
fun themeTextOutlineColor(foreground: Color, background: Color, chosen: Color? = null): Color? {
    if (!themeTextNeedsOutline(foreground, background)) return null
    chosen?.let { return it.copy(alpha = 1f) }
    val bg = background.copy(alpha = 1f)
    val dark = Color(0xFF1F1E1D)
    val light = Color(0xFFFBFAF6)
    return if (contrastRatio(dark, bg) >= contrastRatio(light, bg)) dark else light
}

/**
 * 2.5.1.8: input text always keeps the selected theme ink. Readability is handled separately
 * by drawing a thin outline under the glyphs when [themeTextOutlineColor] returns a colour;
 * a low-contrast outline must never replace the glyph fill.
 */
fun themeFieldTextColor(ink: Color, ground: Color, chosenOutline: Color? = null): Color = ink

/**
 * 2.5.1.6: multi-ground judgement — text over a picture/bottom layer can sit on several very
 * different local grounds (a whole-picture average can read fine while one light corner does
 * not). An outline is needed when ANY ground fails; the automatic colour is picked against the
 * worst failing ground (the one the ink contrasts least with). A chosen colour still wins.
 */
fun themeTextNeedsOutlineMulti(foreground: Color, backgrounds: List<Color>): Boolean =
    backgrounds.any { themeTextNeedsOutline(foreground, it) }

/** 2.5.1.6: [themeTextOutlineColor] over several grounds; null when every ground reads. */
fun themeTextOutlineColorMulti(foreground: Color, backgrounds: List<Color>, chosen: Color? = null): Color? {
    val failing = backgrounds.filter { themeTextNeedsOutline(foreground, it) }
    if (failing.isEmpty()) return null
    chosen?.let { return it.copy(alpha = 1f) }
    val worst = failing.minByOrNull { contrastRatio(foreground.copy(alpha = 1f), it.copy(alpha = 1f)) } ?: failing.first()
    val bg = worst.copy(alpha = 1f)
    val dark = Color(0xFF1F1E1D)
    val light = Color(0xFFFBFAF6)
    return if (contrastRatio(dark, bg) >= contrastRatio(light, bg)) dark else light
}

/**
 * 2.5.1.5: total stroke width (dp) of the theme-text outline for a font of [fontSizeSp] — a fine
 * line at every size, roughly half of it landing outside the glyph when overdrawn under the fill.
 * Small text gets the thinnest line that still shows, so glyphs are not thickened into糊字.
 */
fun themeTextOutlineWidthDp(fontSizeSp: Float): Float =
    (fontSizeSp.coerceIn(8f, 32f) * .07f).coerceIn(.7f, 1.6f)

/**
 * 笔记内容字体边界:主题字体只管界面/系统文字,绝不进入编辑、阅读或卡片里的笔记内容。
 * 笔记文字只认编辑里为该篇保存的字体键;没选过（空白或 "default"）就保持系统默认字体,
 * 不回落到主题字体(themeFontKey)。
 */
fun noteContentFontKey(noteFontKey: String): String = noteFontKey.ifBlank { "default" }

/**
 * 2.5.1.5 主页卡片内容字（纠正口径:跟阅读模式、不跟主题；上一「卡片跟主题」方向作废）:
 * 卡片标题/正文预览是笔记内容预览,字体取该篇笔记自身存的阅读字体键。调用方用
 * rememberFontFamily 拿到家族+字重,再套在卡片原有的字号层级上(卡片不照搬阅读页字号,
 * 字号 kb 仍是卡片排版)。
 */
fun readingCardFontKey(noteFontKey: String): String = noteContentFontKey(noteFontKey)

/**
 * 2.5.1.5: 主页卡片内容字的有效色,镜像阅读页普通笔记的取色,但排除两层主题兜底——
 * 没自选过字色(哨兵 #1F1E1D)时阅读页会先用自定义主题字色,卡片改用该篇纸自带字色
 * ([paperTextColor]);自选字色按 "#RRGGBB" 解析;最后按阅读页同一条笔记内翻色
 * (readableInk 对该篇阅读底色判定),保证在该篇纸面上可读。不读主题字体颜色字面值,
 * 不按卡片材质/首页底色翻色——透明卡上是否可读由用户选的材质与该篇阅读色决定,见回报冲突点。
 */
fun selectedReadingInk(fontColorHex: String, paperTextColor: Color): Color =
    if (fontColorHex.equals("#1F1E1D", ignoreCase = true)) {
        paperTextColor
    } else {
        try {
            val clean = fontColorHex.trim().removePrefix("#")
            val argb = when (clean.length) {
                6 -> "FF$clean"
                8 -> clean
                else -> null
            }
            if (argb == null) paperTextColor else Color(argb.toLong(16))
        } catch (_: Exception) {
            paperTextColor
        }
    }

fun readingCardTextColor(fontColorHex: String, paperTextColor: Color, readingGround: Color): Color =
    readableInk(selectedReadingInk(fontColorHex, paperTextColor), readingGround)

/**
 * 2.5.5.2: card content ink resolved against the card face actually shown (not the note's own
 * paper). The note's selected reading colour is kept whenever it reads on that face (a shallow
 * face keeps the original dark ink; a colour the writer picked stays). Only when it cannot be
 * read does it fall back to [themeInk] — callers pass the palette's base ink (never the custom
 * theme's chosen interface colour) — and only if that also fails does readableInk choose a side.
 */
fun cardContentInkOnGround(fontColorHex: String, paperTextColor: Color, displayedGround: Color, themeInk: Color): Color {
    val ground = displayedGround.copy(alpha = 1f)
    val selected = selectedReadingInk(fontColorHex, paperTextColor)
    if (contrastRatio(selected.copy(alpha = 1f), ground) >= READABLE_CONTRAST_MIN) return selected
    if (contrastRatio(themeInk.copy(alpha = 1f), ground) >= READABLE_CONTRAST_MIN) return themeInk
    return readableInk(selected, ground)
}

/**
 * 2.5.1.8: the one home-card resolution shared by the list card and the Moments card (the
 * big card keeps its own plain-paper gating, which predates this). Surface: a plain-paper
 * letter on a themed palette, or any non-photo letter under an explicitly picked material,
 * takes [themeCardSurfaceColor]; every other letter keeps its own paper colour. Content ink:
 * the note's reading colour ([readingCardTextColor], or the photo palette when the letter has
 * a picture) — never the theme ink. Meta ink (dates, author line): the literal theme ink on
 * the themed path, the paper's own text colour elsewhere; callers judge/out-line it against
 * the composited grounds. [plainThemed] is the plain-paper half of the surface gate alone.
 */
data class HomeCardColors(
    val surface: Color,
    val contentInk: Color,
    val metaInk: Color,
    val themedSurface: Boolean,
    val plainThemed: Boolean,
)

fun homeCardColors(
    palette: CangxiaPaletteOption,
    backgroundKey: String,
    noteSurface: Color,
    paperText: Color,
    fontColorHex: String,
    photoText: Color?,
): HomeCardColors {
    val hasPhoto = photoText != null
    val plainThemed = palette.card.onAccent != null && !hasPhoto && backgroundKey == "paper"
    val explicitSurface = palette.card.material != null && !hasPhoto
    val themed = plainThemed || explicitSurface
    val surface = if (themed) themeCardSurfaceColor(palette) else noteSurface
    return HomeCardColors(
        surface = surface,
        contentInk = photoText ?: if (themed) {
            cardContentInkOnGround(fontColorHex, paperText, opaqueOver(surface, palette.background), palette.baseInk)
        } else {
            readingCardTextColor(fontColorHex, paperText, noteSurface)
        },
        metaInk = photoText ?: if (themed) palette.ink else paperText,
        themedSurface = themed,
        plainThemed = plainThemed,
    )
}

/**
 * 2.4.9.8: width of the icon outline in density-independent units — one thin step. Offset copies of the
 * glyph at this distance (diagonals scaled by 0.7071) leave roughly a 1dp line showing around the
 * original strokes at real toolbar sizes: thin, but still visible. The glyph itself is never thickened.
 */
const val ICON_OUTLINE_STEP_DP = 1f
