package com.zilo1002.cangxia.ui.theme

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.graphics.Color

data class CangxiaPaletteOption(
    val key: String,
    val name: String,
    val background: Color,
    val paper: Color,
    val ink: Color,
    val muted: Color,
    val accent: Color,
    val accentDark: Color,
    val accentSoft: Color,
    val border: Color,
    val isDark: Boolean = false,
)

/** Appearance is a local preference; all record data remains unchanged. */
object CangxiaPalettes {
    val options = listOf(
        CangxiaPaletteOption(
            key = "warm", name = "橙光白",
            background = Color(0xFFF0EEE6), paper = Color(0xFFFBFAF6), ink = Color(0xFF1F1E1D),
            muted = Color(0xFF6B675E), accent = Color(0xFFD97757), accentDark = Color(0xFF9C4A2E),
            accentSoft = Color(0xFFF2C7B5), border = Color(0xFFE5E0D3),
        ),
        CangxiaPaletteOption(
            key = "silver", name = "雾银灰",
            background = Color(0xFFE9EDF2), paper = Color(0xFFFAFBFD), ink = Color(0xFF202630),
            muted = Color(0xFF596575), accent = Color(0xFF587397), accentDark = Color(0xFF3E5A7B),
            accentSoft = Color(0xFFD6E0EB), border = Color(0xFFD4DAE2),
        ),
        CangxiaPaletteOption(
            key = "night", name = "夜墨金",
            background = Color(0xFF171A20), paper = Color(0xFF242832), ink = Color(0xFFF2F0E9),
            muted = Color(0xFFB9BECA), accent = Color(0xFFE6BD7A), accentDark = Color(0xFFE6BD7A),
            accentSoft = Color(0xFF49402F), border = Color(0xFF3C414D), isDark = true,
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
