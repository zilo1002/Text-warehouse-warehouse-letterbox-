package com.zilo1002.cangxia.ui.editor.features
import com.zilo1002.cangxia.ui.theme.ThemeText
import androidx.compose.material3.MaterialTheme

import com.zilo1002.cangxia.util.tr
import com.zilo1002.cangxia.ui.theme.CangxiaPaletteOption
import com.zilo1002.cangxia.ui.theme.ThemePattern
import com.zilo1002.cangxia.ui.theme.isChristmasB
import com.zilo1002.cangxia.ui.theme.isPaperMinimal
import com.zilo1002.cangxia.ui.theme.hasGlobalThemeChrome

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.zilo1002.cangxia.R
import com.zilo1002.cangxia.ui.theme.CangxiaAccentDark
import com.zilo1002.cangxia.ui.theme.CangxiaBorder
import com.zilo1002.cangxia.ui.theme.CangxiaInk
import com.zilo1002.cangxia.ui.theme.CangxiaMuted

/** One background option: its key, display name, tab category and page colour. */
data class BackgroundOption(
    val key: String,
    @androidx.annotation.StringRes val labelRes: Int,
    val category: String,
    val background: Color,
) {
    val label: String get() = tr(labelRes)
}

/** Dark backgrounds, whose text must be light (paper #FBFAF6). */
private val DarkBackgroundKeys = setOf("dark", "green", "navy", "blackgold", "code", "blueprint", "starry")

/** All background options. Categories: "simple" / "classic" / "cute". */
val BackgroundOptions: List<BackgroundOption> = listOf(
    BackgroundOption("paper", R.string.bg_paper, "simple", Color(0xFFFBFAF6)),
    BackgroundOption("cream", R.string.bg_cream, "simple", Color(0xFFF7ECD4)),
    BackgroundOption("sage", R.string.bg_sage, "simple", Color(0xFFE4EBE0)),
    BackgroundOption("sky", R.string.bg_sky, "simple", Color(0xFFE4EDF2)),
    BackgroundOption("rose", R.string.bg_rose, "simple", Color(0xFFF6E8E8)),
    BackgroundOption("plantBorder", R.string.bg_plant_border, "simple", Color(0xFFF4F7EE)),
    BackgroundOption("dark", R.string.bg_dark, "classic", Color(0xFF26251E)),
    BackgroundOption("green", R.string.bg_green, "classic", Color(0xFF2E4038)),
    BackgroundOption("navy", R.string.bg_navy, "classic", Color(0xFF26324A)),
    BackgroundOption("blackgold", R.string.bg_blackgold, "classic", Color(0xFF191714)),
    BackgroundOption("silver", R.string.bg_silver, "classic", Color(0xFFE2E4E6)),
    BackgroundOption("vintagePaper", R.string.bg_vintage_paper, "classic", Color(0xFFE9D9B8)),
    BackgroundOption("code", R.string.bg_code, "classic", Color(0xFF14231D)),
    BackgroundOption("pink", R.string.bg_pink, "cute", Color(0xFFFBEFF3)),
    BackgroundOption("mint", R.string.bg_mint, "cute", Color(0xFFEAF6EF)),
    BackgroundOption("lavender", R.string.bg_lavender, "cute", Color(0xFFF0EAF7)),
    BackgroundOption("lemon", R.string.bg_lemon, "cute", Color(0xFFFBF6DF)),
    BackgroundOption("lined", R.string.bg_lined, "simple", Color(0xFFFFFEFA)),
    BackgroundOption("dottedPaper", R.string.bg_dotted_paper, "simple", Color(0xFFFFFEFA)),
    BackgroundOption("kraft", R.string.bg_kraft, "classic", Color(0xFFE6D0AD)),
    BackgroundOption("watercolor", R.string.bg_watercolor, "classic", Color(0xFFF4EDE3)),
    BackgroundOption("marble", R.string.bg_marble, "classic", Color(0xFFF0F0EC)),
    BackgroundOption("blueprint", R.string.bg_blueprint, "classic", Color(0xFF243B59)),
    BackgroundOption("starry", R.string.bg_starry, "classic", Color(0xFF26304A)),
    BackgroundOption("floralPaper", R.string.bg_floral_paper, "cute", Color(0xFFF8F1EA)),
    // 2.2.5: two more rulings and six paper materials (textures drawn by PaperArt).
    BackgroundOption("narrowLined", R.string.bg_narrow_lined, "simple", Color(0xFFFFFEFA)),
    BackgroundOption("newsprint", R.string.bg_newsprint, "classic", Color(0xFFECE8DD)),
    BackgroundOption("coldPress", R.string.bg_cold_press, "classic", Color(0xFFF8F5EE)),
    BackgroundOption("washi", R.string.bg_washi, "classic", Color(0xFFF4EFE4)),
    BackgroundOption("matte", R.string.bg_matte, "simple", Color(0xFFF3F2EE)),
    BackgroundOption("xuan", R.string.bg_xuan, "classic", Color(0xFFF3EAD6)),
    BackgroundOption("parchment", R.string.bg_parchment, "classic", Color(0xFFEBDAB5)),
)

/**
 * 2.2.5 纸张背景: the picker lists the papers under headings. 2.2.6: the papers whose lines / grid the text lines up
 * with (版面适配纸) come first in their own fixed group; the texture and colour papers follow two by two.
 */
data class PaperGroup(
    @androidx.annotation.StringRes val titleRes: Int,
    val keys: List<String>,
    /** 2.2.6: the 版面适配纸 group (ruled / grid papers with adjustable line colour and thickness). */
    val layoutPapers: Boolean = false,
) {
    constructor(@androidx.annotation.StringRes titleRes: Int, first: String, second: String) : this(titleRes, listOf(first, second))
}

/** 2.2.6 版面适配纸: 横线, 窄横线, 点阵 and 牛皮横线 — the text lines up with their rules (2.2.9: 方格 / 田字格 removed). */
val LayoutPaperGroup = PaperGroup(
    R.string.paper_group_layout,
    listOf("lined", "narrowLined", "dottedPaper", "kraft"),
    layoutPapers = true,
)

val PaperGroups: List<PaperGroup> = listOf(
    LayoutPaperGroup,
    PaperGroup(R.string.paper_group_plain, "paper", "cream"),
    PaperGroup(R.string.paper_group_print, "newsprint", "matte"),
    PaperGroup(R.string.paper_group_art, "coldPress", "watercolor"),
    PaperGroup(R.string.paper_group_east, "xuan", "washi"),
    PaperGroup(R.string.paper_group_craft, "parchment", "vintagePaper"),
    PaperGroup(R.string.paper_group_pattern, "marble", "floralPaper"),
    PaperGroup(R.string.paper_group_pastel, "sage", "sky"),
    PaperGroup(R.string.paper_group_rosy, "rose", "pink"),
    PaperGroup(R.string.paper_group_fresh, "mint", "lavender"),
    PaperGroup(R.string.paper_group_bright, "lemon", "silver"),
    PaperGroup(R.string.paper_group_dark, "dark", "green"),
    PaperGroup(R.string.paper_group_night, "navy", "starry"),
    PaperGroup(R.string.paper_group_special, "blackgold", "code"),
    PaperGroup(R.string.paper_group_drafting, "blueprint", "plantBorder"),
)

/**
 * Returns (pageBackground, textColor) for a background [key].
 * Dark keys return light paper text; light keys return ink text.
 * Unknown keys fall back to paper + ink.
 */
fun backgroundColors(key: String): Pair<Color, Color> {
    val custom = key.removePrefix("custom:").takeIf { key.startsWith("custom:") }
    val customColor = custom?.let { raw -> runCatching {
        val hex = raw.removePrefix("#")
        require(hex.length == 6)
        Color(0xFF000000L or hex.toLong(16))
    }.getOrNull() }
    val option = BackgroundOptions.firstOrNull { it.key == com.zilo1002.cangxia.data.PaperWriting.resolveKey(key) }
    val background = customColor ?: option?.background ?: Color(0xFFFBFAF6)
    val text = when {
        customColor != null -> {
            val luminance = .2126f * customColor.red + .7152f * customColor.green + .0722f * customColor.blue
            if (luminance < .45f) Color(0xFFFFFCF5) else Color(0xFF1F1E1D)
        }
        key == "code" -> Color(0xFFB5E6C8)
        key == "blackgold" -> Color(0xFFE3C980)
        key in DarkBackgroundKeys -> Color(0xFFFBFAF6)
        else -> Color(0xFF1F1E1D)
    }
    return background to text
}

// 2.4.9.6 sheets replication: cat theme + default paper -> theme ground/panel + ink.
// panel=true: editor panel colour; false: reader ground. Other papers keep their own colours.
fun catThemePaperColors(key: String, palette: CangxiaPaletteOption, panel: Boolean): Pair<Color, Color>? =
    if (palette.pattern == ThemePattern.CATS &&
        com.zilo1002.cangxia.data.PaperWriting.resolveKey(key) in setOf("paper", "")
    ) {
        (if (panel) palette.paper else palette.background) to palette.baseInk
    } else null

// 2.4.9.7 方案 A: 纸笺极简 + 默认纸 -> 纸白底 + 墨色字（编辑页用纸色、阅读页用底色，纸笺极简两者同为 #FBF8F1）。
// 用户自选纸色、照片与模板背景不走这里，保持原样。
// 2.5.2.8 四套全局可下载主题 + 默认纸: 编辑与阅读都落主题 paper 色面 + ink 字（圣诞阅读页是奶油信纸面，
// 不是深松绿底；ink 在深绿上不可读）。自选纸/照片/模板背景不走这里。
fun globalThemePaperColors(key: String, palette: CangxiaPaletteOption, panel: Boolean): Pair<Color, Color>? =
    if (palette.hasGlobalThemeChrome &&
        com.zilo1002.cangxia.data.PaperWriting.resolveKey(key) in setOf("paper", "")
    ) {
        // 2.5.5.8 夜雪松金：奶油信纸上正文按设计稿用酒红（编辑与阅读同字色）。
        palette.paper to (if (palette.isChristmasB) com.zilo1002.cangxia.ui.theme.ChristmasWineInk else palette.baseInk)
    } else null

// 2.5.5.2 场景系列主题 + 默认纸: 深海灯塔信的编辑/阅读都落深靛底 + 奶油字（对应效果图深底纸面），
// 落日邮筒两面都落桃奶油纸 + 深酒红棕字。只对默认纸生效，自选纸/照片/模板背景不变。
fun sceneThemePaperColors(key: String, palette: CangxiaPaletteOption, panel: Boolean): Pair<Color, Color>? =
    if (palette.pattern in setOf(ThemePattern.LIGHTHOUSE, ThemePattern.SUNSET) &&
        com.zilo1002.cangxia.data.PaperWriting.resolveKey(key) in setOf("paper", "")
    ) {
        (if (palette.pattern == ThemePattern.LIGHTHOUSE) palette.background else palette.paper) to palette.baseInk
    } else null

fun paperMinimalPaperColors(key: String, palette: CangxiaPaletteOption, panel: Boolean): Pair<Color, Color>? =
    if (palette.isPaperMinimal &&
        com.zilo1002.cangxia.data.PaperWriting.resolveKey(key) in setOf("paper", "")
    ) {
        (if (panel) palette.paper else palette.background) to palette.baseInk
    } else null

/**
 * Bottom sheet for picking the letter-paper background.
 * Tabs: 全部 / 简单的 / 经典的 / 可爱的. Tapping an option calls
 * [onSelected] with its key; the caller applies [backgroundColors].
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun BackgroundPickerSheet(
    selectedKey: String,
    selectedPaperSize: String = DEFAULT_PAPER_SIZE, // 原版输出 is the default for new letters
    onSelected: (key: String) -> Unit,
    onPaperSizeSelected: (String) -> Unit = {},
    onDismiss: () -> Unit,
    /** 2.2.6 版面适配纸: the letter's line colour (RRGGBB, null = the paper's) and thickness (× the paper's, null = 1). */
    ruleColor: String? = null,
    ruleWidth: Float? = null,
    onRuleStyleChange: (color: String?, width: Float?) -> Unit = { _, _ -> },
) {
    val byKey = remember { BackgroundOptions.associateBy { it.key } }
    // 2.2.5: opens at half the screen and drags up to two thirds; the papers come two by two under a heading.
    HalfScreenSheet(onDismissRequest = onDismiss, scroll = false, maxFraction = 2f / 3f) {
        Column(modifier = Modifier.fillMaxWidth()) {
            ThemeText(
                text = stringResource(R.string.m2_bg_title),
                fontSize = 18.sp,
                fontFamily = com.zilo1002.cangxia.ui.theme.CangxiaPopupTitleFamily,
                color = com.zilo1002.cangxia.ui.theme.CangxiaPopupTitleInk,
                modifier = Modifier.padding(horizontal = 20.dp),
            backgroundForOutline = MaterialTheme.colorScheme.surface,)
            Spacer(modifier = Modifier.height(12.dp))
            ThemeText(tr(R.string.paper_size_hint), fontSize = 13.sp, color = CangxiaMuted, modifier = Modifier.padding(horizontal = 20.dp), backgroundForOutline = MaterialTheme.colorScheme.surface)
            Row(
                modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()).padding(horizontal = 16.dp, vertical = 6.dp),
                horizontalArrangement = androidx.compose.foundation.layout.Arrangement.spacedBy(8.dp),
            ) {
                FoldPaperSizes.forEach { size ->
                    val selected = selectedPaperSize == size.key
                    ThemeText(
                        text = size.label,
                        color = if (selected) Color.White else CangxiaInk,
                        modifier = Modifier.clip(RoundedCornerShape(16.dp))
                            .background(if (selected) CangxiaAccentDark else Color.Transparent)
                            .border(1.dp, if (selected) CangxiaAccentDark else CangxiaBorder, RoundedCornerShape(16.dp))
                            .clickable { onPaperSizeSelected(size.key) }
                            .padding(horizontal = 12.dp, vertical = 7.dp),
                    backgroundForOutline = if (selected) CangxiaAccentDark else MaterialTheme.colorScheme.surface,)
                }
            }
            Spacer(modifier = Modifier.height(4.dp))
            LazyColumn(modifier = Modifier.fillMaxWidth().weight(1f, fill = false), contentPadding = androidx.compose.foundation.layout.PaddingValues(bottom = 32.dp)) {
                items(PaperGroups, key = { it.keys.first() }) { group ->
                    if (group.layoutPapers) {
                        LayoutPaperSection(group, byKey, selectedKey, ruleColor, ruleWidth, onSelected, onRuleStyleChange)
                        ThemeText(
                            tr(R.string.paper_section_texture), fontSize = 15.sp, color = CangxiaInk,
                            modifier = Modifier.padding(start = 20.dp, top = 14.dp, bottom = 2.dp),
                        backgroundForOutline = MaterialTheme.colorScheme.surface,)
                    } else Column(Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 6.dp)) {
                        ThemeText(stringResource(group.titleRes), fontSize = 13.sp, color = CangxiaMuted, modifier = Modifier.padding(start = 4.dp, bottom = 6.dp), backgroundForOutline = MaterialTheme.colorScheme.surface)
                        Row(horizontalArrangement = androidx.compose.foundation.layout.Arrangement.spacedBy(12.dp)) {
                            for (key in group.keys) {
                                val option = byKey[key] ?: continue
                                PaperTile(option, selected = selectedKey == key, modifier = Modifier.weight(1f)) { onSelected(key) }
                            }
                        }
                    }
                }
            }
        }
    }
}

private fun RuleStyleOf(color: String?, width: Float?) = com.zilo1002.cangxia.data.RuleStyle.of(color, width)

/**
 * 2.2.6 版面适配纸: its own framed group at the top — the six ruled / grid papers two by two and, while one of them is
 * the letter's paper, the line colour chips and the thickness slider (saved with the letter, used everywhere).
 */
@Composable
private fun LayoutPaperSection(
    group: PaperGroup,
    byKey: Map<String, BackgroundOption>,
    selectedKey: String,
    ruleColor: String?,
    ruleWidth: Float?,
    onSelected: (String) -> Unit,
    onRuleStyleChange: (String?, Float?) -> Unit,
) {
    Column(
        Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 6.dp)
            .clip(RoundedCornerShape(14.dp))
            .border(1.dp, CangxiaAccentDark.copy(alpha = .35f), RoundedCornerShape(14.dp))
            .background(CangxiaAccentDark.copy(alpha = .05f))
            .padding(10.dp),
    ) {
        ThemeText(stringResource(group.titleRes), fontSize = 15.sp, color = CangxiaInk, modifier = Modifier.padding(start = 4.dp), backgroundForOutline = MaterialTheme.colorScheme.surface)
        ThemeText(tr(R.string.paper_group_layout_desc), fontSize = 12.sp, color = CangxiaMuted, modifier = Modifier.padding(start = 4.dp, top = 2.dp, bottom = 8.dp), backgroundForOutline = MaterialTheme.colorScheme.surface)
        group.keys.chunked(2).forEach { pair ->
            Row(horizontalArrangement = androidx.compose.foundation.layout.Arrangement.spacedBy(12.dp), modifier = Modifier.padding(bottom = 6.dp)) {
                for (key in pair) {
                    val option = byKey[key] ?: continue
                    PaperTile(option, selected = selectedKey == key, modifier = Modifier.weight(1f), style = RuleStyleOf(ruleColor, ruleWidth)) { onSelected(key) }
                }
                if (pair.size == 1) Spacer(Modifier.weight(1f))
            }
        }
        if (selectedKey in group.keys) {
            ThemeText(tr(R.string.rule_color), fontSize = 13.sp, color = CangxiaMuted, modifier = Modifier.padding(start = 4.dp, top = 4.dp, bottom = 6.dp), backgroundForOutline = MaterialTheme.colorScheme.surface)
            Row(
                Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()).padding(horizontal = 4.dp),
                horizontalArrangement = androidx.compose.foundation.layout.Arrangement.spacedBy(10.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                for (hex in com.zilo1002.cangxia.data.RuleStyle.CHOICES) {
                    val on = (hex == null && ruleColor == null) || (hex != null && hex.equals(ruleColor, ignoreCase = true))
                    val swatch = hex?.let { Color(0xFF000000L or it.toLong(16)) } ?: Color(com.zilo1002.cangxia.ui.paper.PaperArt.ruleColor(selectedKey)).copy(alpha = 1f)
                    Box(
                        Modifier.size(30.dp).clip(RoundedCornerShape(15.dp))
                            .border(if (on) 2.dp else 1.dp, if (on) CangxiaAccentDark else CangxiaBorder, RoundedCornerShape(15.dp))
                            .clickable { onRuleStyleChange(hex, ruleWidth) }
                            .padding(5.dp).clip(RoundedCornerShape(10.dp)).background(swatch),
                        contentAlignment = Alignment.Center,
                    ) {
                        if (hex == null) ThemeText("A", fontSize = 11.sp, color = Color.White, backgroundForOutline = swatch)
                    }
                }
            }
            val width = ruleWidth ?: 1f
            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(start = 4.dp, top = 6.dp)) {
                ThemeText(tr(R.string.rule_width), fontSize = 13.sp, color = CangxiaMuted, backgroundForOutline = MaterialTheme.colorScheme.surface)
                Spacer(Modifier.width(8.dp))
                androidx.compose.material3.Slider(
                    value = width,
                    onValueChange = { v -> onRuleStyleChange(ruleColor, (Math.round(v * 10f) / 10f).takeIf { it != 1f }) },
                    valueRange = com.zilo1002.cangxia.data.ParaStyle.RULE_WIDTH_RANGE,
                    modifier = Modifier.weight(1f),
                )
                ThemeText(String.format(java.util.Locale.ROOT, "%.1f×", width), fontSize = 13.sp, color = CangxiaInk, modifier = Modifier.width(40.dp), backgroundForOutline = MaterialTheme.colorScheme.surface)
            }
            if (ruleColor != null || ruleWidth != null) {
                ThemeText(
                    tr(R.string.rule_reset), fontSize = 13.sp, color = CangxiaAccentDark,
                    modifier = Modifier.padding(start = 4.dp, top = 2.dp).clip(RoundedCornerShape(8.dp)).clickable { onRuleStyleChange(null, null) }.padding(6.dp),
                backgroundForOutline = MaterialTheme.colorScheme.surface,)
            }
        }
    }
}

/** One paper in the picker: a swatch of the paper itself with its name under it. */
@Composable
private fun PaperTile(
    option: BackgroundOption, selected: Boolean, modifier: Modifier = Modifier,
    style: com.zilo1002.cangxia.data.RuleStyle = com.zilo1002.cangxia.data.RuleStyle.DEFAULT, onClick: () -> Unit,
) {
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(12.dp))
            .clickable(onClick = onClick)
            .padding(4.dp),
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(72.dp)
                .clip(RoundedCornerShape(10.dp))
                .background(option.background)
                .border(if (selected) 2.dp else 1.dp, if (selected) CangxiaAccentDark else CangxiaBorder, RoundedCornerShape(10.dp)),
        ) {
            PaperSwatch(option.key, Modifier.matchParentSize(), style)
            if (option.key == "plantBorder") PlantBorderDecoration(Modifier.matchParentSize())
            if (selected) {
                Icon(
                    Icons.Default.Check,
                    contentDescription = null,
                    tint = CangxiaAccentDark,
                    modifier = Modifier.align(Alignment.TopEnd).padding(4.dp).size(18.dp).clip(RoundedCornerShape(9.dp)).background(Color.White.copy(alpha = .85f)),
                )
            }
        }
        Spacer(Modifier.height(6.dp))
        ThemeText(option.label, fontSize = 14.sp, color = CangxiaInk, maxLines = 1, modifier = Modifier.padding(start = 2.dp), backgroundForOutline = MaterialTheme.colorScheme.surface)
    }
}

/** 2.2.5: the paper as the picker shows it (PaperArt at swatch scale). */
@Composable
fun PaperSwatch(key: String, modifier: Modifier = Modifier, style: com.zilo1002.cangxia.data.RuleStyle = com.zilo1002.cangxia.data.RuleStyle.DEFAULT) {
    if (!com.zilo1002.cangxia.ui.paper.PaperArt.hasArt(key)) return
    Spacer(
        modifier = modifier.graphicsLayer { }.drawBehind {
            drawIntoCanvas { c -> com.zilo1002.cangxia.ui.paper.PaperArt.drawSwatch(c.nativeCanvas, key, size.width, size.height, density, style) }
        },
    )
}

/**
 * The paper's texture and pattern behind a page. 2.2.5: drawn by PaperArt (the same drawing the share card and PDF
 * use). With [textRules] the page leaves the rules out: the text draws them under its own lines ([paperRuling]).
 */
@Composable
fun PaperPatternDecoration(key: String, modifier: Modifier = Modifier, textRules: Boolean = false) {
    if (!com.zilo1002.cangxia.ui.paper.PaperArt.hasArt(key)) return
    // 1.8.1: kept in its own layer, so typing or scrolling the letter above it does not redraw every fibre and line.
    Spacer(
        modifier = modifier.graphicsLayer { }.drawBehind {
            drawIntoCanvas { c ->
                com.zilo1002.cangxia.ui.paper.PaperArt.drawPage(c.nativeCanvas, key, size.width, size.height, density, ruling = !textRules)
            }
        },
    )
}

/**
 * 2.2.5 纸张书写习惯: the paper's rules under a text field, one per text line. [lineHeightPx] is the text's line
 * height, [topPx] / [startPx] where its first line starts (the field's padding).
 */
fun Modifier.paperRuling(key: String, lineHeightPx: Float, textPx: Float, topPx: Float, startPx: Float): Modifier {
    if (!com.zilo1002.cangxia.data.PaperWriting.of(key).ruled || lineHeightPx <= 1f) return this
    return drawBehind {
        drawIntoCanvas { c ->
            com.zilo1002.cangxia.ui.paper.PaperArt.drawRuling(c.nativeCanvas, key, 0f, topPx, size.width, size.height - topPx, lineHeightPx, textPx, density, startPx)
        }
    }
}

/** Decorative botanical border for the dedicated plant-paper template. */
@Composable
fun PlantBorderDecoration(modifier: Modifier = Modifier) {
    Canvas(modifier = modifier) {
        val tone = Color(0xFF82966F).copy(alpha = 0.78f)
        val light = Color(0xFFADC09A).copy(alpha = 0.72f)
        val inset = 14.dp.toPx()
        val top = inset
        val bottom = size.height - inset
        val left = inset
        val right = size.width - inset
        // Fine stems around the edge leave a wide, clear writing area.
        drawLine(tone, Offset(left, top), Offset(left, bottom), 1.2.dp.toPx())
        drawLine(tone, Offset(right, top), Offset(right, bottom), 1.2.dp.toPx())
        drawLine(tone, Offset(left, top), Offset(right, top), 1.2.dp.toPx())
        drawLine(tone, Offset(left, bottom), Offset(right, bottom), 1.2.dp.toPx())
        val step = 36.dp.toPx()
        var y = top + step * 0.65f
        while (y < bottom - step * 0.35f) {
            rotate(-35f, pivot = Offset(left, y)) {
                drawOval(light, Offset(left - 1.dp.toPx(), y - 8.dp.toPx()), Size(15.dp.toPx(), 7.dp.toPx()))
            }
            rotate(35f, pivot = Offset(right, y + step * 0.45f)) {
                drawOval(light, Offset(right - 14.dp.toPx(), y + step * 0.45f - 3.dp.toPx()), Size(15.dp.toPx(), 7.dp.toPx()))
            }
            y += step
        }
        var x = left + step * 0.65f
        while (x < right - step * 0.35f) {
            rotate(25f, pivot = Offset(x, top)) {
                drawOval(light, Offset(x - 3.dp.toPx(), top - 1.dp.toPx()), Size(7.dp.toPx(), 15.dp.toPx()))
            }
            rotate(-25f, pivot = Offset(x + step * 0.45f, bottom)) {
                drawOval(light, Offset(x + step * 0.45f - 3.dp.toPx(), bottom - 14.dp.toPx()), Size(7.dp.toPx(), 15.dp.toPx()))
            }
            x += step
        }
    }
}
