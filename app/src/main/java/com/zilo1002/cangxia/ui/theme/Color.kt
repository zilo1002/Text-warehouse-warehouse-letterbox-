package com.zilo1002.cangxia.ui.theme

import com.zilo1002.cangxia.R

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb

/** 2.4.9.5: SOLID = 纯色 group, SERIES = 系列主题 group; GLOBAL = 全局主题, EYE = 护眼主题. */
enum class PaletteCategory { NORMAL, SOLID, SERIES, EYE, GLOBAL }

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
    /** 2.4.9.8 自定义主题: text colour chosen for this theme (null = follow [ink] of the base; also stored into [ink]). */
    val themeTextColor: Color? = null,
)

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
)

/** 2.4.9.7 方案 A · 纸笺极简: the envelope-pile page ground, the wax seal and the small date tone carried only by this theme. */
val PaperMinimalEnvelopeBackground = Color(0xFFF3EEE4)
val PaperMinimalWaxSeal = Color(0xFF9C4A2E)
val PaperMinimalDate = Color(0xFFA79F92)

/** True only for the 纸笺极简 palette; every layout change for scheme A is gated on this so other themes stay untouched. */
val CangxiaPaletteOption.isPaperMinimal: Boolean get() = key == "paper_minimal"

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
        // 2.4.9.4 全局主题 · 纸笺极简 (UI scheme A): warm paper white, ink, one caramel accent,
        // soft shadows instead of outlines, larger corners, faint letter lines.
        CangxiaPaletteOption(
            key = "paper_minimal", category = PaletteCategory.GLOBAL, nameRes = R.string.palette_paper_minimal,
            background = Color(0xFFFBF8F1), paper = Color(0xFFFBF8F1), ink = Color(0xFF2E2723),
            muted = Color(0xFF7A7266), accent = Color(0xFF9C6B3E), accentDark = Color(0xFF7E5330),
            accentSoft = Color(0xFFEBDDC8), border = Color(0xFFE6DFD2), pattern = ThemePattern.LINES,
            card = ThemeCardStyle(16, warmShadow = true, onAccent = Color(0xFFFBF8F1)),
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

    fun select(key: String) {
        val target = if (key == UserTheme.KEY) userPalette ?: options.first() else options.firstOrNull { it.key == key } ?: options.first()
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
val CangxiaInkOnThemeBackdrop get() = CangxiaPalettes.current.ink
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
fun iconOutlineColor(foreground: Color, background: Color): Color? {
    val bg = background.copy(alpha = 1f)
    if (contrastRatio(foreground.copy(alpha = 1f), bg) >= READABLE_CONTRAST_MIN) return null
    val black = Color.Black
    val white = Color.White
    return if (contrastRatio(black, bg) >= contrastRatio(white, bg)) black else white
}

/** True when an icon in [foreground] on [background] needs the thin outline from [iconOutlineColor]. */
fun iconNeedsOutline(foreground: Color, background: Color): Boolean = iconOutlineColor(foreground, background) != null

/**
 * 2.4.9.8: width of the icon outline in density-independent units — one thin step. Offset copies of the
 * glyph at this distance (diagonals scaled by 0.7071) leave roughly a 1dp line showing around the
 * original strokes at real toolbar sizes: thin, but still visible. The glyph itself is never thickened.
 */
const val ICON_OUTLINE_STEP_DP = 1f
