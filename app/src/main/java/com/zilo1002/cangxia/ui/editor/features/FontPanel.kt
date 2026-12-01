package com.zilo1002.cangxia.ui.editor.features

import android.graphics.Typeface as AndroidTypeface
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.FormatAlignCenter
import androidx.compose.material.icons.filled.FormatAlignLeft
import androidx.compose.material.icons.filled.FormatAlignRight
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Slider
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.zilo1002.cangxia.R
import com.zilo1002.cangxia.ui.theme.CangxiaAccentDark
import com.zilo1002.cangxia.ui.theme.CangxiaBorder
import com.zilo1002.cangxia.ui.theme.CangxiaInk
import com.zilo1002.cangxia.ui.theme.CangxiaMuted
import com.zilo1002.cangxia.ui.theme.CangxiaPaper

/** Colour swatches: the hex string handed back through [onColor], and its colour. */
val FontColors: List<Pair<String, Color>> = listOf(
    "#1F1E1D" to Color(0xFF1F1E1D),
    "#6B675E" to Color(0xFF6B675E),
    "#9C4A2E" to Color(0xFF9C4A2E),
    "#B3261E" to Color(0xFFB3261E),
    "#5F7A61" to Color(0xFF5F7A61),
    "#3E6B8A" to Color(0xFF3E6B8A),
    "#A8576B" to Color(0xFFA8576B),
)

/** Font choices: key, label, and the family/weight [fontFamilyFor] returns. */
val FontChoices: List<Pair<String, String>> = listOf(
    "default" to "系统默认",
    "sans" to "清爽无衬线",
    "sansLight" to "轻盈细黑体",
    "sansMedium" to "圆润中黑体",
    "sansCondensed" to "紧凑窄黑体",
    "sansBlack" to "厚重黑体",
    "serif" to "典雅衬线",
    "serifMono" to "衬线等宽",
    "cursive" to "手写风格",
    "casual" to "随性手写",
    "monospace" to "代码等宽",
    "bold" to "醒目粗体",
    // 1.6.0: bundled open-licensed (SIL OFL 1.1) Chinese fonts in res/font, offline. Keys are stored per note:
    // never rename or reorder-dependent; new fonts only ever append.
    "maShanZheng" to "马善政楷书",
    "zhiMangXing" to "志莽行书",
    "longCang" to "龙藏手书",
    "liuJianMaoCao" to "刘建毛草",
    "zcoolKuaiLe" to "站酷快乐体",
    "zcoolXiaoWei" to "站酷小薇",
)

/** Keys of the bundled Chinese fonts (each needs its own licence in assets/licenses/fonts). */
val BundledFontKeys: Set<String> = setOf("maShanZheng", "zhiMangXing", "longCang", "liuJianMaoCao", "zcoolKuaiLe", "zcoolXiaoWei")

/** Bundled font resource for [key], or null for the system families. */
fun bundledFontRes(key: String): Int? = when (key) {
    "maShanZheng" -> R.font.cx_ma_shan_zheng
    "zhiMangXing" -> R.font.cx_zhi_mang_xing
    "longCang" -> R.font.cx_long_cang
    "liuJianMaoCao" -> R.font.cx_liu_jian_mao_cao
    "zcoolKuaiLe" -> R.font.cx_zcool_kuaile
    "zcoolXiaoWei" -> R.font.cx_zcool_xiaowei
    else -> null
}

// One FontFamily per bundled font, created once so Compose's typeface cache is reused across screens.
private val bundledFamilies = HashMap<Int, FontFamily>()

private fun bundledFamily(res: Int): FontFamily = synchronized(bundledFamilies) {
    bundledFamilies.getOrPut(res) { FontFamily(Font(res)) }
}

/**
 * Maps a font key to the (family, weight) the caller applies to the text:
 * - "default" -> (Default, Normal)
 * - "bold" -> (Default, Bold)
 * - "serif" -> (Serif, Normal)
 * - "monospace" -> (Monospace, Normal)
 *
 * Unknown keys fall back to default.
 */
fun fontFamilyFor(key: String): Pair<FontFamily, FontWeight> = bundledFontRes(key)?.let { bundledFamily(it) to FontWeight.Normal } ?: when (key) {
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

/**
 * Font panel: alignment (left / center / right), size slider (14–24sp),
 * colour swatches and a font list with a preview line in each font.
 * All state lives with the caller; every change reports through a callback.
 */
@Composable
fun FontPanel(
    currentFamily: String,
    currentSizeSp: Float,
    currentColorHex: String,
    currentAlign: String,
    onFamily: (String) -> Unit,
    onSize: (Float) -> Unit,
    onColor: (String) -> Unit,
    onAlign: (String) -> Unit,
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .background(CangxiaPaper)
            .padding(16.dp),
    ) {
        Text(
            text = stringResource(R.string.m2_font_title),
            fontSize = 18.sp,
            color = CangxiaInk,
        )
        Spacer(modifier = Modifier.height(16.dp))

        // Alignment.
        Text(text = stringResource(R.string.m2_font_align), fontSize = 14.sp, color = CangxiaMuted)
        Spacer(modifier = Modifier.height(8.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            for ((align, icon, description) in listOf(
                Triple("left", Icons.Default.FormatAlignLeft, "左对齐"),
                Triple("center", Icons.Default.FormatAlignCenter, "居中"),
                Triple("right", Icons.Default.FormatAlignRight, "右对齐"),
            )) {
                IconButton(
                    onClick = { onAlign(align) },
                    modifier = Modifier
                        .clip(RoundedCornerShape(8.dp))
                        .background(
                            if (currentAlign == align) CangxiaAccentDark else Color.Transparent,
                        )
                        .border(1.dp, CangxiaBorder, RoundedCornerShape(8.dp)),
                ) {
                    Icon(
                        icon,
                        contentDescription = description,
                        tint = if (currentAlign == align) CangxiaPaper else CangxiaInk,
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(16.dp))

        // Size slider, 14–24sp in 1sp steps.
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                text = stringResource(R.string.m2_font_size),
                fontSize = 14.sp,
                color = CangxiaMuted,
            )
            Slider(
                value = currentSizeSp,
                onValueChange = onSize,
                valueRange = 14f..24f,
                steps = 9,
                modifier = Modifier.weight(1f),
            )
            Text(
                text = "${currentSizeSp.toInt()}sp",
                fontSize = 14.sp,
                color = CangxiaInk,
            )
        }

        Spacer(modifier = Modifier.height(8.dp))

        // Colour swatches.
        Text(text = stringResource(R.string.m2_font_color), fontSize = 14.sp, color = CangxiaMuted)
        Spacer(modifier = Modifier.height(8.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            for ((hex, color) in FontColors) {
                Box(
                    modifier = Modifier
                        .size(36.dp)
                        .clip(CircleShape)
                        .background(color)
                        .border(
                            width = if (currentColorHex.equals(hex, ignoreCase = true)) 2.dp else 1.dp,
                            color = if (currentColorHex.equals(hex, ignoreCase = true)) {
                                CangxiaAccentDark
                            } else {
                                CangxiaBorder
                            },
                            shape = CircleShape,
                        )
                        .clickable { onColor(hex) },
                    contentAlignment = Alignment.Center,
                ) {
                    if (currentColorHex.equals(hex, ignoreCase = true)) {
                        Icon(
                            Icons.Default.Check,
                            contentDescription = hex,
                            tint = Color.White,
                            modifier = Modifier.size(18.dp),
                        )
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(16.dp))

        // Font list with a preview line in each font.
        for ((key, label) in FontChoices) {
            val (family, weight) = fontFamilyFor(key)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(8.dp))
                    .clickable { onFamily(key) }
                    .padding(vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = if (key in BundledFontKeys) "见字如面，展信佳" else "仓匣 · 你好 · Hello · नमस्ते · こんにちは · مرحباً",
                    fontFamily = family,
                    fontWeight = weight,
                    fontSize = 18.sp,
                    color = CangxiaInk,
                    maxLines = 1,
                    modifier = Modifier.weight(1f),
                )
                // Each font's name is shown in its own style.
                Text(text = label, fontFamily = family, fontWeight = weight, fontSize = 15.sp, color = CangxiaMuted)
                if (currentFamily == key) {
                    Spacer(modifier = Modifier.size(8.dp))
                    Icon(
                        Icons.Default.Check,
                        contentDescription = null,
                        tint = CangxiaAccentDark,
                        modifier = Modifier.size(18.dp),
                    )
                }
            }
        }
    }
}
