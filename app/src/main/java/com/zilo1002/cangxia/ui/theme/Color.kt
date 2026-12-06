package com.zilo1002.cangxia.ui.theme

import com.zilo1002.cangxia.R

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb

data class CangxiaPaletteOption(
    val key: String,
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
)

/** Appearance is a local preference; all record data remains unchanged. */
object CangxiaPalettes {
    val options = listOf(
        CangxiaPaletteOption(
            key = "warm", nameRes = R.string.palette_warm,
            background = Color(0xFFF0EEE6), paper = Color(0xFFFBFAF6), ink = Color(0xFF1F1E1D),
            muted = Color(0xFF6B675E), accent = Color(0xFFD97757), accentDark = Color(0xFF9C4A2E),
            accentSoft = Color(0xFFF2C7B5), border = Color(0xFFE5E0D3), pattern = ThemePattern.LINES,
        ),
        CangxiaPaletteOption(
            key = "silver", nameRes = R.string.palette_silver,
            background = Color(0xFFE9EDF2), paper = Color(0xFFFAFBFD), ink = Color(0xFF202630),
            muted = Color(0xFF596575), accent = Color(0xFF587397), accentDark = Color(0xFF3E5A7B),
            accentSoft = Color(0xFFD6E0EB), border = Color(0xFFD4DAE2), pattern = ThemePattern.GRID,
        ),
        CangxiaPaletteOption(
            key = "night", nameRes = R.string.palette_night,
            background = Color(0xFF171A20), paper = Color(0xFF242832), ink = Color(0xFFF2F0E9),
            muted = Color(0xFFB9BECA), accent = Color(0xFFE6BD7A), accentDark = Color(0xFFE6BD7A),
            accentSoft = Color(0xFF49402F), border = Color(0xFF3C414D), isDark = true, pattern = ThemePattern.STARS,
        ),
        // 1.6.0 stationery palettes. Ids are stored in preferences ("interface_palette"): never rename them.
        // Body text (ink / muted on background and paper) and on-accent text are all >= 4.5:1 (PalettesTest).
        CangxiaPaletteOption(
            key = "sakura", nameRes = R.string.palette_sakura,
            background = Color(0xFFF8ECEE), paper = Color(0xFFFFF9FA), ink = Color(0xFF2B2124),
            muted = Color(0xFF6E575D), accent = Color(0xFFE0909F), accentDark = Color(0xFF9B4558),
            accentSoft = Color(0xFFF5D2D9), border = Color(0xFFEDD9DD), pattern = ThemePattern.PETALS,
        ),
        CangxiaPaletteOption(
            key = "haze", nameRes = R.string.palette_haze,
            background = Color(0xFFDEE7EF), paper = Color(0xFFF5F9FC), ink = Color(0xFF1B2835),
            muted = Color(0xFF4E6073), accent = Color(0xFF7EA6C8), accentDark = Color(0xFF2E5D88),
            accentSoft = Color(0xFFC8DBEB), border = Color(0xFFCCD9E4), pattern = ThemePattern.WAVES,
        ),
        CangxiaPaletteOption(
            key = "matcha", nameRes = R.string.palette_matcha,
            background = Color(0xFFECF0E3), paper = Color(0xFFFAFCF5), ink = Color(0xFF1E261A),
            muted = Color(0xFF56634E), accent = Color(0xFF9FBA7E), accentDark = Color(0xFF4A6833),
            accentSoft = Color(0xFFDAE6C8), border = Color(0xFFD6DFC8), pattern = ThemePattern.DOTS,
        ),
        CangxiaPaletteOption(
            key = "kraft", nameRes = R.string.palette_kraft,
            background = Color(0xFFE8D9BF), paper = Color(0xFFF6EDDB), ink = Color(0xFF2E2417),
            muted = Color(0xFF62513A), accent = Color(0xFFC08E55), accentDark = Color(0xFF7A4F22),
            accentSoft = Color(0xFFE7CDA3), border = Color(0xFFD6C19C), pattern = ThemePattern.CROSS,
        ),
        CangxiaPaletteOption(
            key = "moye", nameRes = R.string.palette_moye,
            background = Color(0xFF111519), paper = Color(0xFF1B2127), ink = Color(0xFFE8ECEF),
            muted = Color(0xFFA7B2BC), accent = Color(0xFF7CC6B7), accentDark = Color(0xFF7CC6B7),
            accentSoft = Color(0xFF21403B), border = Color(0xFF2E3840), isDark = true, pattern = ThemePattern.GRID,
        ),
        // 1.9.0 主题: colour plus a backdrop pattern.
        CangxiaPaletteOption(
            key = "galaxy", nameRes = R.string.palette_galaxy,
            background = Color(0xFF0F1026), paper = Color(0xFF1B1C3A), ink = Color(0xFFEDEBFF),
            muted = Color(0xFFB3B0D6), accent = Color(0xFFB79CFF), accentDark = Color(0xFFB79CFF),
            accentSoft = Color(0xFF3A3166), border = Color(0xFF2E2F55), isDark = true, pattern = ThemePattern.GALAXY,
        ),
        CangxiaPaletteOption(
            key = "lemon", nameRes = R.string.palette_lemon,
            background = Color(0xFFFBF4D5), paper = Color(0xFFFFFCEE), ink = Color(0xFF2A2614),
            muted = Color(0xFF5F5838), accent = Color(0xFFE2C044), accentDark = Color(0xFF7A6410),
            accentSoft = Color(0xFFF3E39E), border = Color(0xFFEADFAE), pattern = ThemePattern.GINGHAM,
        ),
        CangxiaPaletteOption(
            key = "mint", nameRes = R.string.palette_mint,
            background = Color(0xFFDFF1EC), paper = Color(0xFFF5FBF9), ink = Color(0xFF15302A),
            muted = Color(0xFF47625B), accent = Color(0xFF6CC3AE), accentDark = Color(0xFF22695A),
            accentSoft = Color(0xFFBFE6DC), border = Color(0xFFC9E3DC), pattern = ThemePattern.WAVES,
        ),
    )

    private var selected by mutableStateOf(options.first())
    val current: CangxiaPaletteOption get() = selected

    fun select(key: String) {
        selected = options.firstOrNull { it.key == key } ?: options.first()
    }
}

// These getters read snapshot state, so existing screens recompose using the chosen palette.
val CangxiaBackground get() = CangxiaPalettes.current.background
val CangxiaPaper get() = CangxiaPalettes.current.paper
val CangxiaInk get() = CangxiaPalettes.current.ink
val CangxiaMuted get() = CangxiaPalettes.current.muted
val CangxiaAccent get() = CangxiaPalettes.current.accent
val CangxiaAccentDark get() = CangxiaPalettes.current.accentDark
val CangxiaAccentSoft get() = CangxiaPalettes.current.accentSoft
val CangxiaBorder get() = CangxiaPalettes.current.border

/** Eye-protection is intentionally independent of the selected interface palette. */
val CangxiaEyeProtectBackground = Color(0xFFF7ECD4)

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
