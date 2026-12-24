package com.zilo1002.cangxia.ui.home

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.zilo1002.cangxia.R
import com.zilo1002.cangxia.ui.theme.CangxiaPalettes
import com.zilo1002.cangxia.ui.theme.UserTheme
import com.zilo1002.cangxia.ui.theme.UserThemeConfig
import com.zilo1002.cangxia.ui.theme.ThemeCardMaterial
import com.zilo1002.cangxia.ui.theme.ThemeText
import com.zilo1002.cangxia.ui.theme.glassWashAlpha
import com.zilo1002.cangxia.ui.theme.opaqueOver
import com.zilo1002.cangxia.ui.theme.themeBackdrop
import com.zilo1002.cangxia.ui.theme.themeCardSurfaceColor
import com.zilo1002.cangxia.ui.theme.themeEffectiveBackdropColor
import com.zilo1002.cangxia.ui.theme.themeGlassBlur
import com.zilo1002.cangxia.ui.theme.themeGlassWash
import com.zilo1002.cangxia.ui.theme.backdropOutlineGrounds
import com.zilo1002.cangxia.ui.theme.themePicture
import com.zilo1002.cangxia.ui.theme.toHexRgb
import com.zilo1002.cangxia.ui.editor.features.CustomFontColor
import com.zilo1002.cangxia.ui.editor.features.FONT_COLOR_ROW
import com.zilo1002.cangxia.ui.editor.features.FontColors
import com.zilo1002.cangxia.ui.editor.features.FontPicker
import com.zilo1002.cangxia.ui.editor.features.fontChoiceLabel
import com.zilo1002.cangxia.ui.editor.features.rememberFontFamily
import com.zilo1002.cangxia.util.tr
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File

/**
 * 2.2.9 自定义主题: pick a background picture and its transparency, the button colours (one colour → the
 * whole group), the font and the text colour, with a live preview at the top. 保存 makes it the current
 * theme ("user"). 2.5.1.3: the 基础配色 (base theme) picker row is gone — entering custom theme uses the
 * individual controls directly. A saved config's base is kept untouched as the hidden rendering
 * foundation (see UserThemeConfig), and a brand-new config still seeds it from the current built-in
 * palette, so no saved colour changes and no built-in theme is affected.
 */
@Composable
fun UserThemeDialog(onSaved: () -> Unit, onDismiss: () -> Unit, savedThemeId: String? = null) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    // 2.5.5.6: opening one saved「另存」copy seeds the editor from that copy (its picture decoded by
    // the cfg.image effect below); without an id it is the plain working custom theme, as before.
    val editingSaved = remember(savedThemeId) { savedThemeId?.let { id -> UserTheme.savedThemes.firstOrNull { it.id == id } } }
    var cfg by remember(savedThemeId) { mutableStateOf(editingSaved?.config ?: UserTheme.config ?: UserThemeConfig(base = CangxiaPalettes.current.key.takeIf { k -> CangxiaPalettes.options.any { it.key == k } } ?: "warm")) }
    var savedName by remember(savedThemeId) { mutableStateOf(editingSaved?.name ?: "") }
    var picture by remember(savedThemeId) { mutableStateOf<ImageBitmap?>(if (editingSaved == null) UserTheme.image else null) }
    // 2.4.9.9: the preview title sits on backdrop + picture, so it is judged against the picture's
    // average colour blended over the base background — a dark photo keeps a chosen white white.
    var pictureAverage by remember(savedThemeId) { mutableStateOf(if (editingSaved == null) UserTheme.imageAverageColor else null) }
    var pictureLight by remember(savedThemeId) { mutableStateOf(if (editingSaved == null) UserTheme.imageLightColor else null) }
    var pictureDark by remember(savedThemeId) { mutableStateOf(if (editingSaved == null) UserTheme.imageDarkColor else null) }
    var fontPickerOpen by remember { mutableStateOf(false) }
    var saveAsNotice by remember { mutableStateOf<String?>(null) }
    LaunchedEffect(cfg.image) {
        if (cfg.image.isEmpty()) { picture = null; pictureAverage = null; pictureLight = null; pictureDark = null } else withContext(Dispatchers.IO) {
            val decoded = UserTheme.decodeDetailedExtremes(File(UserTheme.dir(context), cfg.image))
            picture = decoded?.first
            pictureAverage = decoded?.second
            pictureLight = decoded?.third?.first
            pictureDark = decoded?.third?.second
        }
    }
    val picker = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        if (uri != null) scope.launch {
            val name = withContext(Dispatchers.IO) { UserTheme.importImage(context, uri) }
            if (name != null) cfg = cfg.copy(image = name)
        }
    }
    val palette = UserTheme.palette(cfg, hasImage = picture != null)
    // 2.4.9.8: the preview already wears the theme's own font and its ink flipped for display
    // (a light ink on a light ground shows dark here, while the saved choice stays as picked).
    // 2.5.1.4: 预览与首页同口径——主题字体在笔记外不再按背景/纸色翻色，预览里选中色原样显示，
    // 哪怕白字落在浅底上看不清（用户新取舍）；保存值不受影响。
    val previewInkOnBackground = palette.ink
    val previewInkOnPaper = palette.ink
    val (previewFontFamily, _) = rememberFontFamily(palette.themeFontKey.ifBlank { "default" })
    // 2.5.1.5: 预览实际底色与首页一致——毛玻璃开关时先把纸色洗在底色上，再叠背景图平均色(按透明度)；
    // 样例卡底色按所选卡片材质取，描边只按实际可见底判定，选中色本身不翻。
    // 2.5.1.6: the preview title is judged against EVERY ground it can cross — the picture's
    // average plus its lightest/darkest extremes blended at the real transparency (the average
    // alone passed a white title over a dark photo while it vanished on a light cookie corner).
    // With glass on, the wash sits over background+picture (the new bottom stack), so it is
    // composited over each blended ground, exactly like the home backdrop grounds.
    val previewGrounds = backdropOutlineGrounds(palette.background, pictureAverage, pictureLight, pictureDark, cfg.transparency).let { grounds ->
        if (palette.glassEnabled) grounds.map { opaqueOver(palette.paper.copy(alpha = glassWashAlpha(palette.glassIntensity)), it) }.distinct() else grounds
    }
    val previewCardSurface = themeCardSurfaceColor(palette)
    val previewCardGrounds = previewGrounds.map { opaqueOver(previewCardSurface, it) }
    Dialog(onDismissRequest = onDismiss, properties = DialogProperties(usePlatformDefaultWidth = false)) {
        Column(
            Modifier.fillMaxSize().background(MaterialTheme.colorScheme.surface).statusBarsPadding().navigationBarsPadding(),
        ) {
            Row(Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 4.dp), verticalAlignment = Alignment.CenterVertically) {
                TextButton(onClick = onDismiss) { ThemeText(tr(R.string.cancel), backgroundForOutline = MaterialTheme.colorScheme.surface, chosenOutline = palette.outlineColor) }
                ThemeText(tr(R.string.user_theme_title), style = MaterialTheme.typography.titleMedium, modifier = Modifier.weight(1f), textAlign = androidx.compose.ui.text.style.TextAlign.Center, backgroundForOutline = MaterialTheme.colorScheme.surface, chosenOutline = palette.outlineColor)
                // 2.5.5.7「另存」移到顶栏下方整行按钮（旧顶栏小字按钮真机上找不到）。
                TextButton(onClick = {
                    if (savedThemeId != null) UserTheme.updateSavedTheme(context, savedThemeId, savedName, cfg) else UserTheme.save(context, cfg)
                    onSaved()
                }) { ThemeText(tr(R.string.save), backgroundForOutline = MaterialTheme.colorScheme.surface, chosenOutline = palette.outlineColor) }
            }
            // 2.5.5.7: 「另存」整行显眼按钮：整套存成新副本自动编号（自定义主题1、2…），存下后按钮下留持久提示，
            // 不再只有一闪而过的 Toast；编辑器不关，继续改不影响已存的副本。
            androidx.compose.material3.OutlinedButton(onClick = {
                val created = UserTheme.saveAs(context, cfg)
                saveAsNotice = created.name
                android.widget.Toast.makeText(context, context.getString(R.string.user_theme_saved_as, created.name), android.widget.Toast.LENGTH_LONG).show()
            }, modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 6.dp)) {
                ThemeText(tr(R.string.user_theme_save_as_full), backgroundForOutline = MaterialTheme.colorScheme.surface, chosenOutline = palette.outlineColor)
            }
            saveAsNotice?.let { notice ->
                ThemeText(
                    text = context.getString(R.string.user_theme_saved_as_hint, notice),
                    fontSize = 12.sp,
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 2.dp),
                    backgroundForOutline = MaterialTheme.colorScheme.surface,
                    chosenOutline = palette.outlineColor,
                )
            }
            if (savedThemeId != null) {
                androidx.compose.material3.OutlinedTextField(
                    value = savedName,
                    onValueChange = { savedName = it },
                    label = { ThemeText(tr(R.string.user_theme_name), backgroundForOutline = MaterialTheme.colorScheme.surface, chosenOutline = palette.outlineColor) },
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 4.dp),
                    singleLine = true,
                )
            }
            // Live preview: the home backdrop, the picture, a letter card, a chip and the + button in the chosen colours.
            Box(
                Modifier.padding(16.dp).fillMaxWidth().height(200.dp).clip(RoundedCornerShape(16.dp))
                    .border(1.dp, palette.border, RoundedCornerShape(16.dp)),
            ) {
                // 2.5.1.6 毛玻璃置底: background-only sibling layer (pattern -> picture -> frosted
                // wash, blur over this empty layer only); the preview Column and "+" below are
                // siblings drawn above it and stay sharp. Before, blur+wash wrapped the whole
                // preview Box incl. its content — the "glass on top" bug.
                Box(
                    Modifier.fillMaxSize()
                        .themeGlassBlur(palette).themeBackdrop(palette, drawGlassWash = false)
                        .themePicture(picture, cfg.transparency).themeGlassWash(palette),
                )
                Column(Modifier.padding(14.dp)) {
                    ThemeText(tr(R.string.drawer_title), color = previewInkOnBackground, fontFamily = previewFontFamily, fontSize = 18.sp, backgroundsForOutline = previewGrounds, chosenOutline = palette.outlineColor)
                    Spacer(Modifier.height(8.dp))
                    ThemeText(
                        tr(R.string.user_theme_chip), color = palette.card.onAccent ?: palette.ink, fontSize = 12.sp, backgroundForOutline = palette.accent, chosenOutline = palette.outlineColor,
                        modifier = Modifier.clip(RoundedCornerShape(12.dp)).background(palette.accent).padding(horizontal = 10.dp, vertical = 4.dp),
                    )
                    Spacer(Modifier.height(10.dp))
                    Column(Modifier.fillMaxWidth(.78f).clip(RoundedCornerShape(palette.card.cornerDp.dp)).background(previewCardSurface).padding(12.dp)) {
                        ThemeText(tr(R.string.user_theme_sample_title), color = previewInkOnPaper, fontFamily = previewFontFamily, fontSize = 15.sp, backgroundsForOutline = previewCardGrounds, chosenOutline = palette.outlineColor)
                        ThemeText(tr(R.string.user_theme_sample_body), color = palette.muted, fontFamily = previewFontFamily, fontSize = 12.sp, backgroundsForOutline = previewCardGrounds, chosenOutline = palette.outlineColor)
                    }
                }
                Box(
                    Modifier.align(Alignment.BottomEnd).padding(14.dp).size(48.dp).clip(CircleShape).background(palette.accent),
                    contentAlignment = Alignment.Center,
                ) { ThemeText("+", color = palette.card.onAccent ?: palette.ink, fontSize = 24.sp, backgroundForOutline = palette.accent, chosenOutline = palette.outlineColor) }
            }
            Column(Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(horizontal = 20.dp)) {
                Spacer(Modifier.height(16.dp))
                ThemeText(tr(R.string.user_theme_picture), style = MaterialTheme.typography.titleSmall, backgroundForOutline = MaterialTheme.colorScheme.surface, chosenOutline = palette.outlineColor)
                Row(verticalAlignment = Alignment.CenterVertically) {
                    OutlinedButton(onClick = { picker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)) }) {
                        ThemeText(tr(if (cfg.image.isEmpty()) R.string.user_theme_upload else R.string.user_theme_replace), backgroundForOutline = MaterialTheme.colorScheme.surface, chosenOutline = palette.outlineColor)
                    }
                    if (cfg.image.isNotEmpty()) TextButton(onClick = { cfg = cfg.copy(image = "") }) { ThemeText(tr(R.string.user_theme_remove_picture), backgroundForOutline = MaterialTheme.colorScheme.surface, chosenOutline = palette.outlineColor) }
                }
                if (cfg.image.isNotEmpty()) {
                    ThemeText(tr(R.string.user_theme_transparency, (cfg.transparency * 100).toInt()), fontSize = 13.sp, backgroundForOutline = MaterialTheme.colorScheme.surface, chosenOutline = palette.outlineColor)
                    Slider(value = cfg.transparency, onValueChange = { cfg = cfg.copy(transparency = it) }, valueRange = 0f..1f)
                }
                Spacer(Modifier.height(16.dp))
                // 2.5.1.5 毛玻璃: 背景开关 + 浓度(始终可调,玻璃卡也用它定填充透明度);只改显示不改已存图片/透明度值。
                ThemeText(tr(R.string.user_theme_glass), style = MaterialTheme.typography.titleSmall, backgroundForOutline = MaterialTheme.colorScheme.surface, chosenOutline = palette.outlineColor)
                ThemeText(tr(R.string.user_theme_glass_hint), fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant, backgroundForOutline = MaterialTheme.colorScheme.surface, chosenOutline = palette.outlineColor)
                Spacer(Modifier.height(6.dp))
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    Switch(checked = cfg.glassEnabled, onCheckedChange = { cfg = cfg.copy(glassEnabled = it) })
                    ThemeText(tr(R.string.user_theme_glass_background), backgroundForOutline = MaterialTheme.colorScheme.surface, chosenOutline = palette.outlineColor)
                }
                ThemeText(tr(R.string.user_theme_glass_intensity, (cfg.glassIntensity * 100).toInt()), fontSize = 13.sp, backgroundForOutline = MaterialTheme.colorScheme.surface, chosenOutline = palette.outlineColor)
                Slider(value = cfg.glassIntensity, onValueChange = { cfg = cfg.copy(glassIntensity = it) }, valueRange = 0f..1f)
                Spacer(Modifier.height(12.dp))
                // 2.5.1.5 卡片材质: 实色/毛玻璃/透明三选一; 未选过的新字段为空时按解析后的实际材质高亮(旧存档样子不变),点选才写入显式值。
                ThemeText(tr(R.string.user_theme_card_material), style = MaterialTheme.typography.titleSmall, backgroundForOutline = MaterialTheme.colorScheme.surface, chosenOutline = palette.outlineColor)
                ThemeText(tr(R.string.user_theme_card_material_hint), fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant, backgroundForOutline = MaterialTheme.colorScheme.surface, chosenOutline = palette.outlineColor)
                Spacer(Modifier.height(8.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    val materialOptions = listOf(
                        ThemeCardMaterial.SOLID to R.string.user_theme_card_solid,
                        ThemeCardMaterial.GLASS to R.string.user_theme_card_glass,
                        ThemeCardMaterial.TRANSPARENT to R.string.user_theme_card_transparent,
                    )
                    for ((material, labelRes) in materialOptions) {
                        val selected = palette.card.effectiveMaterial == material
                        Box(
                            Modifier.clip(RoundedCornerShape(10.dp))
                                .background(if (selected) palette.accent else MaterialTheme.colorScheme.surfaceVariant)
                                .clickable {
                                    cfg = cfg.copy(cardMaterial = when (material) {
                                        ThemeCardMaterial.SOLID -> "solid"
                                        ThemeCardMaterial.GLASS -> "glass"
                                        ThemeCardMaterial.TRANSPARENT -> "transparent"
                                    })
                                }
                                .padding(horizontal = 12.dp, vertical = 8.dp),
                        ) {
                            ThemeText(tr(labelRes), fontSize = 13.sp, color = if (selected) palette.card.onAccent ?: palette.ink else MaterialTheme.colorScheme.onSurface, backgroundForOutline = if (selected) palette.accent else MaterialTheme.colorScheme.surfaceVariant, chosenOutline = palette.outlineColor)
                        }
                    }
                }
                Spacer(Modifier.height(12.dp))
                // 2.5.1.8 卡片颜色: the writer's own card face colour, stored in the one global
                // cardColor field — home cards, Moments and table rows all resolve it through
                // themeCardSurfaceColor, and this preview card already wears it live. Not picked
                // (null) keeps the base paper exactly as saved themes rendered before.
                ThemeText(tr(R.string.user_theme_card_color), style = MaterialTheme.typography.titleSmall, backgroundForOutline = MaterialTheme.colorScheme.surface, chosenOutline = palette.outlineColor)
                ThemeText(tr(R.string.user_theme_card_color_hint), fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant, backgroundForOutline = MaterialTheme.colorScheme.surface, chosenOutline = palette.outlineColor)
                Spacer(Modifier.height(8.dp))
                val chosenCardHex = cfg.cardColor?.let { Color(it).toHexRgb() }
                for ((rowIndex, rowColors) in FontColors.chunked(FONT_COLOR_ROW).withIndex()) {
                    if (rowIndex > 0) Spacer(Modifier.height(10.dp))
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        for ((hex, color) in rowColors) {
                            val isChosen = chosenCardHex?.equals(hex, ignoreCase = true) == true
                            Box(
                                modifier = Modifier.size(36.dp).clip(CircleShape).background(color)
                                    .border(if (isChosen) 2.dp else 1.dp, if (isChosen) palette.accentDark else palette.border, CircleShape)
                                    .clickable { cfg = cfg.copy(cardColor = android.graphics.Color.parseColor(hex)) },
                                contentAlignment = Alignment.Center,
                            ) {
                                if (isChosen) {
                                    Icon(
                                        Icons.Default.Check, contentDescription = hex,
                                        tint = if (color.luminance() > 0.5f) Color(0xFF1F1E1D) else Color.White,
                                        modifier = Modifier.size(18.dp),
                                    )
                                }
                            }
                        }
                    }
                }
                Spacer(Modifier.height(10.dp))
                CustomFontColor(
                    currentColorHex = chosenCardHex ?: "#1F1E1D",
                    onColor = { hex -> cfg = cfg.copy(cardColor = runCatching { android.graphics.Color.parseColor(hex) }.getOrNull()) },
                )
                if (cfg.cardColor != null) {
                    TextButton(onClick = { cfg = cfg.copy(cardColor = null) }) { ThemeText(tr(R.string.user_theme_card_follow_base), backgroundForOutline = MaterialTheme.colorScheme.surface, chosenOutline = palette.outlineColor) }
                }
                Spacer(Modifier.height(16.dp))
                SurfaceOverrideControls(
                    title = tr(R.string.user_theme_menu_surface),
                    material = cfg.menuMaterial.ifBlank { palette.card.effectiveMaterial.name.lowercase() },
                    color = cfg.menuColor ?: cfg.cardColor,
                    intensity = cfg.menuGlassIntensity ?: cfg.glassIntensity,
                    palette = palette,
                    onMaterial = { cfg = cfg.copy(menuMaterial = it, menuGlassIntensity = cfg.menuGlassIntensity ?: cfg.glassIntensity) },
                    onColor = { cfg = cfg.copy(menuColor = it) },
                    onResetColor = { cfg = cfg.copy(menuColor = null) },
                    onIntensity = { cfg = cfg.copy(menuGlassIntensity = it) },
                )
                Spacer(Modifier.height(16.dp))
                SurfaceOverrideControls(
                    title = tr(R.string.user_theme_toolbar_surface),
                    material = cfg.toolbarMaterial.ifBlank { palette.card.effectiveMaterial.name.lowercase() },
                    color = cfg.toolbarColor ?: cfg.cardColor,
                    intensity = cfg.toolbarGlassIntensity ?: cfg.glassIntensity,
                    palette = palette,
                    onMaterial = { cfg = cfg.copy(toolbarMaterial = it, toolbarGlassIntensity = cfg.toolbarGlassIntensity ?: cfg.glassIntensity) },
                    onColor = { cfg = cfg.copy(toolbarColor = it) },
                    onResetColor = { cfg = cfg.copy(toolbarColor = null) },
                    onIntensity = { cfg = cfg.copy(toolbarGlassIntensity = it) },
                )
                Spacer(Modifier.height(12.dp))
                ThemeText(tr(R.string.user_theme_buttons), style = MaterialTheme.typography.titleSmall, backgroundForOutline = MaterialTheme.colorScheme.surface, chosenOutline = palette.outlineColor)
                ThemeText(tr(R.string.user_theme_buttons_hint), fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant, backgroundForOutline = MaterialTheme.colorScheme.surface, chosenOutline = palette.outlineColor)
                Spacer(Modifier.height(6.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.horizontalScroll(rememberScrollState())) {
                    UserTheme.PRESETS.forEach { c ->
                        Box(
                            Modifier.size(34.dp).clip(CircleShape).background(Color(c))
                                .border(if (cfg.accent == c) 3.dp else 0.dp, palette.ink, CircleShape)
                                .clickable { cfg = cfg.copy(accent = c) },
                        )
                    }
                }
                // Any colour: hue and lightness.
                val hsl = remember(cfg.accent) { FloatArray(3).also { androidx.core.graphics.ColorUtils.colorToHSL(cfg.accent, it) } }
                ThemeText(tr(R.string.user_theme_hue), fontSize = 13.sp, backgroundForOutline = MaterialTheme.colorScheme.surface, chosenOutline = palette.outlineColor)
                Slider(value = hsl[0], valueRange = 0f..360f, onValueChange = { h ->
                    cfg = cfg.copy(accent = androidx.core.graphics.ColorUtils.HSLToColor(floatArrayOf(h, hsl[1].coerceAtLeast(.35f), hsl[2])))
                })
                ThemeText(tr(R.string.user_theme_lightness), fontSize = 13.sp, backgroundForOutline = MaterialTheme.colorScheme.surface, chosenOutline = palette.outlineColor)
                Slider(value = hsl[2], valueRange = .2f..0.75f, onValueChange = { l ->
                    cfg = cfg.copy(accent = androidx.core.graphics.ColorUtils.HSLToColor(floatArrayOf(hsl[0], hsl[1], l)))
                })
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                    val set = UserTheme.buttonSet(Color(cfg.accent), CangxiaPalettes.options.firstOrNull { it.key == cfg.base } ?: CangxiaPalettes.options.first())
                    listOf(set.accent, set.accentDark, set.accentSoft).forEach { Box(Modifier.size(width = 40.dp, height = 22.dp).clip(RoundedCornerShape(6.dp)).background(it)) }
                    ThemeText("#%06X".format(Color(cfg.accent).toArgb() and 0xFFFFFF), fontSize = 12.sp, backgroundForOutline = MaterialTheme.colorScheme.surface, chosenOutline = palette.outlineColor)
                }
                Spacer(Modifier.height(16.dp))
                // 2.4.9.8 自定义主题字体: 同一套字体列表，单独开一层全屏选择器（LazyColumn 不能嵌进滚动列）。
                ThemeText(tr(R.string.user_theme_font), style = MaterialTheme.typography.titleSmall, backgroundForOutline = MaterialTheme.colorScheme.surface, chosenOutline = palette.outlineColor)
                ThemeText(tr(R.string.user_theme_font_hint), fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant, backgroundForOutline = MaterialTheme.colorScheme.surface, chosenOutline = palette.outlineColor)
                Spacer(Modifier.height(6.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                    OutlinedButton(onClick = { fontPickerOpen = true }) { ThemeText(tr(R.string.user_theme_font_choose), backgroundForOutline = MaterialTheme.colorScheme.surface, chosenOutline = palette.outlineColor) }
                    ThemeText(fontChoiceLabel(cfg.fontFamily), fontFamily = previewFontFamily, fontSize = 14.sp, backgroundForOutline = MaterialTheme.colorScheme.surface, chosenOutline = palette.outlineColor)
                }
                if (cfg.fontFamily.isNotBlank() && cfg.fontFamily != "default") {
                    TextButton(onClick = { cfg = cfg.copy(fontFamily = "") }) { ThemeText(tr(R.string.user_theme_font_follow_base), backgroundForOutline = MaterialTheme.colorScheme.surface, chosenOutline = palette.outlineColor) }
                }
                Spacer(Modifier.height(12.dp))
                // 2.4.9.8 自定义主题字色: 笔记同款 21 色色板 + 自由取色；不选（null）= 跟随基础墨色。
                ThemeText(tr(R.string.user_theme_text_color), style = MaterialTheme.typography.titleSmall, backgroundForOutline = MaterialTheme.colorScheme.surface, chosenOutline = palette.outlineColor)
                ThemeText(tr(R.string.user_theme_text_color_hint), fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant, backgroundForOutline = MaterialTheme.colorScheme.surface, chosenOutline = palette.outlineColor)
                Spacer(Modifier.height(8.dp))
                val chosenHex = cfg.textColor?.let { Color(it).toHexRgb() }
                for ((rowIndex, rowColors) in FontColors.chunked(FONT_COLOR_ROW).withIndex()) {
                    if (rowIndex > 0) Spacer(Modifier.height(10.dp))
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        for ((hex, color) in rowColors) {
                            val isChosen = chosenHex?.equals(hex, ignoreCase = true) == true
                            Box(
                                modifier = Modifier.size(36.dp).clip(CircleShape).background(color)
                                    .border(if (isChosen) 2.dp else 1.dp, if (isChosen) palette.accentDark else palette.border, CircleShape)
                                    .clickable { cfg = cfg.copy(textColor = android.graphics.Color.parseColor(hex)) },
                                contentAlignment = Alignment.Center,
                            ) {
                                if (isChosen) {
                                    Icon(
                                        Icons.Default.Check, contentDescription = hex,
                                        tint = if (color.luminance() > 0.5f) Color(0xFF1F1E1D) else Color.White,
                                        modifier = Modifier.size(18.dp),
                                    )
                                }
                            }
                        }
                    }
                }
                Spacer(Modifier.height(10.dp))
                CustomFontColor(
                    currentColorHex = chosenHex ?: "#1F1E1D",
                    onColor = { hex -> cfg = cfg.copy(textColor = runCatching { android.graphics.Color.parseColor(hex) }.getOrNull()) },
                )
                if (cfg.textColor != null) {
                    TextButton(onClick = { cfg = cfg.copy(textColor = null) }) { ThemeText(tr(R.string.user_theme_text_follow_base), backgroundForOutline = MaterialTheme.colorScheme.surface, chosenOutline = palette.outlineColor) }
                }
                Spacer(Modifier.height(16.dp))
                // 2.5.1.5 描边颜色自选: 只在主题字体与实际底色对比不足时才画(自动黑/白随底色,或这里选的颜色);
                // 不改字体颜色本身,也不进笔记内(笔记内仍是 2.5.1.4 自动翻色)。从没选过 = 自动。
                Row(verticalAlignment = Alignment.CenterVertically) {
                    ThemeText(tr(R.string.user_theme_outline), style = MaterialTheme.typography.titleSmall, modifier = Modifier.weight(1f), backgroundForOutline = MaterialTheme.colorScheme.surface, chosenOutline = palette.outlineColor)
                    ThemeText(tr(R.string.user_theme_outline_toggle), modifier = Modifier.padding(end = 8.dp), backgroundForOutline = MaterialTheme.colorScheme.surface, chosenOutline = palette.outlineColor)
                    Switch(checked = cfg.outlineEnabled, onCheckedChange = { cfg = cfg.copy(outlineEnabled = it) })
                }
                ThemeText(tr(R.string.user_theme_outline_hint), fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant, backgroundForOutline = MaterialTheme.colorScheme.surface, chosenOutline = palette.outlineColor)
                Spacer(Modifier.height(8.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.horizontalScroll(rememberScrollState())) {
                    val outlinePresets = listOf(
                        0xFF1F1E1D.toInt(), 0xFFFFFFFF.toInt(), 0xFFD64541.toInt(), 0xFFD97757.toInt(),
                        0xFFD9A13D.toInt(), 0xFF3F7D5C.toInt(), 0xFF587397.toInt(), 0xFF7B5EA7.toInt(),
                    )
                    outlinePresets.forEach { c ->
                        val isChosen = cfg.outlineColor != null && (cfg.outlineColor!! and 0xFFFFFF) == (c and 0xFFFFFF)
                        Box(
                            Modifier.size(34.dp).clip(CircleShape).background(Color(c))
                                .border(if (isChosen) 3.dp else 0.dp, palette.ink, CircleShape)
                                .clickable { cfg = cfg.copy(outlineColor = c) },
                        )
                    }
                }
                val outlineHsl = remember(cfg.outlineColor) { FloatArray(3).also { androidx.core.graphics.ColorUtils.colorToHSL(cfg.outlineColor ?: 0xFF1F1E1D.toInt(), it) } }
                ThemeText(tr(R.string.user_theme_hue), fontSize = 13.sp, backgroundForOutline = MaterialTheme.colorScheme.surface, chosenOutline = palette.outlineColor)
                Slider(value = outlineHsl[0], valueRange = 0f..360f, onValueChange = { h ->
                    cfg = cfg.copy(outlineColor = androidx.core.graphics.ColorUtils.HSLToColor(floatArrayOf(h, outlineHsl[1].coerceAtLeast(.35f), outlineHsl[2])))
                })
                ThemeText(tr(R.string.user_theme_lightness), fontSize = 13.sp, backgroundForOutline = MaterialTheme.colorScheme.surface, chosenOutline = palette.outlineColor)
                Slider(value = outlineHsl[2], valueRange = .2f..0.75f, onValueChange = { l ->
                    cfg = cfg.copy(outlineColor = androidx.core.graphics.ColorUtils.HSLToColor(floatArrayOf(outlineHsl[0], outlineHsl[1], l)))
                })
                if (cfg.outlineColor != null) {
                    TextButton(onClick = { cfg = cfg.copy(outlineColor = null) }) { ThemeText(tr(R.string.user_theme_outline_auto), backgroundForOutline = MaterialTheme.colorScheme.surface, chosenOutline = palette.outlineColor) }
                }
                Spacer(Modifier.height(24.dp))
            }
        }
    }
    // 2.4.9.8: 同笔记 / 开屏那套字体选择器，单独一层全屏 Dialog；选中即存进 cfg，选系统默认存 ""（跟随基础）。
    if (fontPickerOpen) {
        Dialog(onDismissRequest = { fontPickerOpen = false }, properties = DialogProperties(usePlatformDefaultWidth = false)) {
            Box(Modifier.fillMaxSize().background(MaterialTheme.colorScheme.surface)) {
                FontPicker(
                    currentFamily = cfg.fontFamily.ifBlank { "default" },
                    onFamily = { key -> cfg = cfg.copy(fontFamily = if (key == "default") "" else key); fontPickerOpen = false },
                    modifier = Modifier.fillMaxSize(),
                )
            }
        }
    }

}


@Composable
private fun SurfaceOverrideControls(
    title: String,
    material: String,
    color: Int?,
    intensity: Float,
    palette: com.zilo1002.cangxia.ui.theme.CangxiaPaletteOption,
    onMaterial: (String) -> Unit,
    onColor: (Int) -> Unit,
    onResetColor: () -> Unit,
    onIntensity: (Float) -> Unit,
) {
    ThemeText(title, style = MaterialTheme.typography.titleSmall, backgroundForOutline = MaterialTheme.colorScheme.surface, chosenOutline = palette.outlineColor)
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        listOf("solid" to R.string.user_theme_card_solid, "glass" to R.string.user_theme_card_glass, "transparent" to R.string.user_theme_card_transparent).forEach { (key, label) ->
            val selected = material == key
            Box(Modifier.clip(RoundedCornerShape(10.dp)).background(if (selected) palette.accent else MaterialTheme.colorScheme.surfaceVariant)
                .clickable { onMaterial(key) }.padding(horizontal = 10.dp, vertical = 8.dp)) {
                ThemeText(tr(label), fontSize = 12.sp, color = if (selected) palette.card.onAccent ?: palette.ink else MaterialTheme.colorScheme.onSurface,
                    backgroundForOutline = if (selected) palette.accent else MaterialTheme.colorScheme.surfaceVariant, chosenOutline = palette.outlineColor)
            }
        }
    }
    ThemeText(tr(R.string.user_theme_card_color), fontSize = 13.sp, backgroundForOutline = MaterialTheme.colorScheme.surface, chosenOutline = palette.outlineColor)
    val selectedHex = color?.let { Color(it).toHexRgb() }
    Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        FontColors.forEach { (hex, swatch) ->
            val selected = selectedHex?.equals(hex, ignoreCase = true) == true
            Box(Modifier.size(30.dp).clip(CircleShape).background(swatch)
                .border(if (selected) 2.dp else 1.dp, if (selected) palette.accentDark else palette.border, CircleShape)
                .clickable { onColor(android.graphics.Color.parseColor(hex)) })
        }
    }
    CustomFontColor(currentColorHex = selectedHex ?: "#1F1E1D", onColor = { hex ->
        runCatching { android.graphics.Color.parseColor(hex) }.getOrNull()?.let(onColor)
    })
    if (color != null) TextButton(onClick = onResetColor) {
        ThemeText(tr(R.string.user_theme_card_follow_base), backgroundForOutline = MaterialTheme.colorScheme.surface, chosenOutline = palette.outlineColor)
    }
    ThemeText(tr(R.string.user_theme_glass_intensity, (intensity * 100).toInt()), fontSize = 13.sp, backgroundForOutline = MaterialTheme.colorScheme.surface, chosenOutline = palette.outlineColor)
    Slider(value = intensity, onValueChange = onIntensity, valueRange = 0f..1f)
}
