package com.zilo1002.cangxia.ui.theme

import androidx.compose.ui.graphics.Color

/**
 * 橙光白 (claude-light) — warm paper + terracotta orange,
 * "like a printed letter". One theme, applied everywhere.
 *
 * Contrast, measured (WCAG 2.2):
 * - Ink #1F1E1D on Paper #FBFAF6 — 15.94:1 (AAA)
 * - Ink #1F1E1D on Background #F0EEE6 — 14.33:1 (AAA)
 * - Muted #6B675E on Paper #FBFAF6 — 5.40:1 (AA, normal text)
 * - AccentDark #9C4A2E on Paper #FBFAF6 — 5.86:1 (AA, normal text)
 * - Ink #1F1E1D on EyeProtect #F7ECD4 — 14.19:1 (AAA)
 * - Muted #6B675E on EyeProtect #F7ECD4 — 4.80:1 (AA, normal text)
 *
 * Accent #D97757 on Paper is only 2.99:1, so it is NEVER used for text.
 * It is only a fill for large surfaces (e.g. the + button) with an ink
 * icon on top (Ink on Accent — 5.33:1, AA). Accent text uses AccentDark.
 */
val CangxiaBackground = Color(0xFFF0EEE6)
val CangxiaPaper = Color(0xFFFBFAF6)
val CangxiaInk = Color(0xFF1F1E1D)
val CangxiaMuted = Color(0xFF6B675E)
val CangxiaAccent = Color(0xFFD97757)
val CangxiaAccentDark = Color(0xFF9C4A2E)
val CangxiaAccentSoft = Color(0xFFF2C7B5)
val CangxiaBorder = Color(0xFFE5E0D3)
val CangxiaEyeProtectBackground = Color(0xFFF7ECD4)

/** Soft rose tones for the lace envelope's satin rose (decorative only). */
val CangxiaRoseLight = Color(0xFFF3E2E2)
val CangxiaRose = Color(0xFFEAD3D3)
val CangxiaRoseDeep = Color(0xFFD9AFAF)
