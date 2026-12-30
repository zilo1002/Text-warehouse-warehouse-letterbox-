package com.zilo1002.cangxia.ui.home

import com.zilo1002.cangxia.ui.theme.CleanDialogWindow

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.KeyboardArrowLeft
import androidx.compose.material.icons.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
import androidx.compose.material3.Switch
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.zIndex
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.zilo1002.cangxia.R
import com.zilo1002.cangxia.ui.theme.CangxiaPaletteOption
import com.zilo1002.cangxia.ui.theme.CangxiaPalettes
import com.zilo1002.cangxia.ui.theme.ThemeCardMaterial
import com.zilo1002.cangxia.ui.theme.ThemeText
import com.zilo1002.cangxia.ui.theme.UserTheme
import com.zilo1002.cangxia.ui.theme.UserThemeConfig
import com.zilo1002.cangxia.ui.theme.ToolbarStyle
import com.zilo1002.cangxia.ui.theme.SelectionStyle
import com.zilo1002.cangxia.ui.theme.SelectionPosition
import com.zilo1002.cangxia.ui.theme.SelectionSideCorner
import com.zilo1002.cangxia.ui.theme.ReaderMenuStyle
import com.zilo1002.cangxia.ui.theme.backdropOutlineGrounds
import com.zilo1002.cangxia.ui.theme.glassWashAlpha
import com.zilo1002.cangxia.ui.theme.opaqueOver
import com.zilo1002.cangxia.ui.theme.readableInk
import com.zilo1002.cangxia.ui.theme.referenceTones
import com.zilo1002.cangxia.ui.theme.themeBackdrop
import com.zilo1002.cangxia.ui.theme.themeCardSurfaceColor
import com.zilo1002.cangxia.ui.theme.themeEditorToolbarSurfaceColor
import com.zilo1002.cangxia.ui.theme.themeGlassBlur
import com.zilo1002.cangxia.ui.theme.themeGlassWash
import com.zilo1002.cangxia.ui.theme.themeMenuSurfaceColor
import com.zilo1002.cangxia.ui.theme.themePicture
import com.zilo1002.cangxia.ui.theme.toHexRgb
import com.zilo1002.cangxia.ui.editor.EditorToolGlyph
import com.zilo1002.cangxia.ui.editor.EditorToolGlyphIcon
import com.zilo1002.cangxia.ui.editor.styledToolGroupOf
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
 *
 * 2.5.6.7: the controls are grouped （背景 / 卡片 / 菜单 / 工具栏 / 按钮 / 字体） with a divider between
 * groups and one uniform 10dp row spacing throughout (the colour rows' spacing). The preview pages
 * left/right between home, menu and toolbar, scaled to the preview width so the + button and the
 * toolbar fit the picture instead of rendering at full phone size. Every group ends with three
 * tappable reference tones of its colour. The outline switch previews live: on shows an outline in
 * the preview, off shows none, regardless of the saved theme.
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
    // First frame carries the picture (process cache / the live theme's own decode), so
    // entering the editor never flashes an empty preview that pops the picture in later.
    val seedPicture = remember(savedThemeId) {
        val name = (editingSaved?.config ?: UserTheme.config)?.image.orEmpty()
        UserTheme.peekPicture(name)
            ?: if (name.isNotEmpty() && name == UserTheme.config?.image && UserTheme.image != null)
                Triple(UserTheme.image!!, UserTheme.imageAverageColor ?: Color.Gray,
                    (UserTheme.imageLightColor ?: Color.Gray) to (UserTheme.imageDarkColor ?: Color.Gray))
            else null
    }
    var picture by remember(savedThemeId) { mutableStateOf<ImageBitmap?>(seedPicture?.first) }
    // 2.4.9.9: the preview title sits on backdrop + picture, so it is judged against the picture's
    // average colour blended over the base background — a dark photo keeps a chosen white white.
    var pictureAverage by remember(savedThemeId) { mutableStateOf(seedPicture?.second) }
    var pictureLight by remember(savedThemeId) { mutableStateOf(seedPicture?.third?.first) }
    var pictureDark by remember(savedThemeId) { mutableStateOf(seedPicture?.third?.second) }
    var fontPickerOpen by remember { mutableStateOf(false) }
    var saveAsNotice by remember { mutableStateOf<String?>(null) }
    // Preview pages: 0 home, 1 menu, 2 toolbar, 3 selection actions, 4 reader menu.
    var previewPage by remember { mutableIntStateOf(0) }
    // Staged entry (frame-skip fix): stage 0 is the entry frame - header plus
    // the preview shell only (same 224dp box, flat palette background, border),
    // so tapping 编辑 paints immediately. Stage 1 (next frame) fills the
    // preview: pattern path build, picture draw, glass blur layer and the
    // page's outlined texts all land there instead of the entry frame.
    // Stage 2 (frame after) composes the control groups. Nothing moves:
    // every stage occupies the final layout, only the paint fills in.
    var entryStage by remember { mutableIntStateOf(0) }
    LaunchedEffect(Unit) {
        withFrameNanos { }; entryStage = 1
        withFrameNanos { }; entryStage = 2
    }
    LaunchedEffect(cfg.image) {
        val peeked = if (cfg.image.isEmpty()) null else UserTheme.peekPicture(cfg.image)
        if (cfg.image.isEmpty()) { picture = null; pictureAverage = null; pictureLight = null; pictureDark = null }
        else if (peeked != null) {
            val decoded = peeked
            picture = decoded?.first; pictureAverage = decoded?.second
            pictureLight = decoded?.third?.first; pictureDark = decoded?.third?.second
        } else withContext(Dispatchers.IO) {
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
    // hasImage follows the config, not the decode state, so the preview pattern
    // does not swap a frame after entry while the picture is still decoding.
    val palette = remember(cfg) { UserTheme.palette(cfg) }
    // 2.5.1.4: 预览与首页同口径——主题字体在笔记外不再按背景/纸色翻色，预览里选中色原样显示，
    // 哪怕白字落在浅底上看不清（用户新取舍）；保存值不受影响。
    val previewInkOnBackground = palette.ink
    // 样例笔记是笔记内容，不是界面文字：字体和字色都不跟主题走，只按笔记默认墨色再做可读翻色。
    val previewNoteInk = Color(0xFF1F1E1D)
    val previewNoteMuted = Color(0xFF6B6259)
    val (previewFontFamily, _) = rememberFontFamily(palette.themeFontKey.ifBlank { "default" })
    // 主题字体只管界面文字；预览里的样例笔记不是界面文字，保持编辑默认字体，不跟主题走。
    val (previewNoteFontFamily, _) = rememberFontFamily("default")
    // 2.5.1.5: 预览实际底色与首页一致——毛玻璃开关时先把纸色洗在底色上，再叠背景图平均色(按透明度)；
    // 样例卡底色按所选卡片材质取，描边只按实际可见底判定，选中色本身不翻。
    // 2.5.1.6: the preview title is judged against EVERY ground it can cross — the picture's
    // average plus its lightest/darkest extremes blended at the real transparency (the average
    // alone passed a white title over a dark photo while it vanished on a light cookie corner).
    // With glass on, the wash sits over background+picture (the new bottom stack), so it is
    // composited over each blended ground, exactly like the home backdrop grounds.
    val previewGrounds = remember(palette, pictureAverage, pictureLight, pictureDark, cfg.transparency) {
        backdropOutlineGrounds(palette.background, pictureAverage, pictureLight, pictureDark, cfg.transparency).let { grounds ->
            if (palette.glassEnabled) grounds.map { opaqueOver(palette.paper.copy(alpha = glassWashAlpha(palette.glassIntensity)), it) }.distinct() else grounds
        }
    }
    val previewCardSurface = remember(palette) { themeCardSurfaceColor(palette) }
    val previewCardGrounds = remember(previewGrounds, previewCardSurface) { previewGrounds.map { opaqueOver(previewCardSurface, it) } }
    // 2.5.6.7: menu/toolbar preview surfaces resolve through the same functions the real drawer
    // and editor toolbar use, so material, colour and strength all show as they will render.
    val previewMenuSurface = remember(palette) { themeMenuSurfaceColor(palette) }
    val previewToolbarSurface = remember(palette) { themeEditorToolbarSurfaceColor(palette) }
    val previewMenuGrounds = remember(previewGrounds, previewMenuSurface) { previewGrounds.map { opaqueOver(previewMenuSurface, it) } }
    val previewToolbarGrounds = remember(previewGrounds, previewToolbarSurface) { previewGrounds.map { opaqueOver(previewToolbarSurface, it) } }
    val surface = MaterialTheme.colorScheme.surface.copy(alpha = 1f)
    // Full-screen overlay in the SAME window, not a platform Dialog: a second
    // dialog window over the settings dialog stacked dimming + window animation
    // = ghost overlap and stutter on entry. Same-window overlay appears clean
    // in one frame; Back dismisses like the dialog did.
    androidx.activity.compose.BackHandler { onDismiss() }
    Box(
        Modifier.fillMaxSize().zIndex(10f).background(surface)
            // Consume every touch on the overlay itself: background() alone is not a
            // hit target, so taps on the preview fell through to the home note below.
            .pointerInput(Unit) {
                awaitPointerEventScope {
                    while (true) awaitPointerEvent().changes.forEach { it.consume() }
                }
            }
    ) {
        Column(
            Modifier.fillMaxSize().background(surface).statusBarsPadding().navigationBarsPadding(),
        ) {
            Row(Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 4.dp), verticalAlignment = Alignment.CenterVertically) {
                TextButton(onClick = onDismiss) { ThemeText(tr(R.string.cancel), backgroundForOutline = surface, chosenOutline = palette.outlineColor ?: palette.accentDark) }
                ThemeText(tr(R.string.user_theme_title), style = MaterialTheme.typography.titleMedium, backgroundForOutline = surface, chosenOutline = palette.outlineColor ?: palette.accentDark, maxLines = 1)
                // The saved copy's name lives compactly in the header — right of the title,
                // left of 保存 — instead of a full-width field pushing the preview down.
                if (savedThemeId != null) {
                    Box(
                        Modifier.weight(1f).padding(horizontal = 10.dp).height(38.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .border(1.dp, palette.border, RoundedCornerShape(10.dp))
                            .padding(horizontal = 10.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        if (savedName.isEmpty()) {
                            ThemeText(tr(R.string.user_theme_name), fontSize = 13.sp, color = MaterialTheme.colorScheme.onSurfaceVariant, backgroundForOutline = surface, chosenOutline = palette.outlineColor ?: palette.accentDark, maxLines = 1)
                        }
                        androidx.compose.foundation.text.BasicTextField(
                            value = savedName,
                            onValueChange = { savedName = it },
                            singleLine = true,
                            textStyle = MaterialTheme.typography.bodyMedium.copy(color = MaterialTheme.colorScheme.onSurface, textAlign = androidx.compose.ui.text.style.TextAlign.Center),
                            modifier = Modifier.fillMaxWidth(),
                        )
                    }
                } else {
                    Spacer(Modifier.weight(1f))
                }
                TextButton(onClick = {
                    if (savedThemeId != null) UserTheme.updateSavedTheme(context, savedThemeId, savedName, cfg) else UserTheme.save(context, cfg)
                    onSaved()
                }) { ThemeText(tr(R.string.save), backgroundForOutline = surface, chosenOutline = palette.outlineColor ?: palette.accentDark) }
            }
            // 2.5.5.7: 「另存」整行显眼按钮：整套存成新副本自动编号（自定义主题1、2…），存下后按钮下留持久提示，
            // 不再只有一闪而过的 Toast；编辑器不关，继续改不影响已存的副本。
            OutlinedButton(onClick = {
                val created = UserTheme.saveAs(context, cfg)
                saveAsNotice = created.name
                android.widget.Toast.makeText(context, context.getString(R.string.user_theme_saved_as, created.name), android.widget.Toast.LENGTH_LONG).show()
            }, modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 2.dp).height(38.dp)) {
                ThemeText(tr(R.string.user_theme_save_as_full), backgroundForOutline = surface, chosenOutline = palette.outlineColor ?: palette.accentDark)
            }
            saveAsNotice?.let { notice ->
                ThemeText(
                    text = context.getString(R.string.user_theme_saved_as_hint, notice),
                    fontSize = 12.sp,
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 2.dp),
                    backgroundForOutline = surface,
                    chosenOutline = palette.outlineColor ?: palette.accentDark,
                )
            }
            // 2.5.6.7 live preview, three pages (home / menu / toolbar) switched with the side
            // arrows; everything inside scales with the preview width (a 360dp phone is 1.0), so
            // the + button and toolbar fit the picture on narrow screens instead of overflowing.
            BoxWithConstraints(
                Modifier.padding(horizontal = 16.dp, vertical = 6.dp).fillMaxWidth().height(224.dp).clip(RoundedCornerShape(16.dp))
                    .border(1.dp, palette.border, RoundedCornerShape(16.dp)),
            ) {
                val scale = (maxWidth / 360.dp).coerceIn(.78f, 1.05f)
                if (entryStage == 0) {
                    // Entry-frame shell: flat background in the final box - no
                    // pattern path, no picture upload, no blur layer yet.
                    Box(Modifier.fillMaxSize().background(opaqueOver(palette.background, surface)))
                } else {
                // 2.5.1.6 毛玻璃置底: background-only sibling layer (pattern -> picture -> frosted
                // wash, blur over this empty layer only); the preview content below is a sibling
                // drawn above it and stays sharp.
                Box(
                    Modifier.fillMaxSize()
                        .themeGlassBlur(palette).themeBackdrop(palette, drawGlassWash = false)
                        .themePicture(picture, cfg.transparency).themeGlassWash(palette),
                )
                when (previewPage) {
                    1 -> {
                        // Menu preview: the drawer panel in the menu surface, one selected entry.
                        Column(
                            Modifier.fillMaxHeight().fillMaxWidth(.62f)
                                .background(previewMenuSurface)
                                .padding(horizontal = (16 * scale).dp, vertical = (14 * scale).dp),
                            verticalArrangement = Arrangement.spacedBy((6 * scale).dp),
                        ) {
                            ThemeText(tr(R.string.drawer_title), color = previewInkOnBackground, fontFamily = previewFontFamily, fontSize = (17 * scale).sp, backgroundsForOutline = previewMenuGrounds, chosenOutline = palette.outlineColor ?: palette.accentDark, outlineEnabledOverride = cfg.outlineEnabled, forceOutline = true, maxLines = 1)
                            Spacer(Modifier.height((4 * scale).dp))
                            val entries = listOf(R.string.drawer_all, R.string.calendar_title, R.string.settings_appearance, R.string.backup_title, R.string.about_title)
                            entries.forEachIndexed { index, labelRes ->
                                val selected = index == 0
                                ThemeText(
                                    tr(labelRes),
                                    color = if (selected) palette.card.onAccent ?: palette.ink else previewInkOnBackground,
                                    fontFamily = previewFontFamily, fontSize = (14 * scale).sp, maxLines = 1,
                                    backgroundsForOutline = if (selected) listOf(palette.accent) else previewMenuGrounds,
                                    chosenOutline = palette.outlineColor ?: palette.accentDark, outlineEnabledOverride = cfg.outlineEnabled, forceOutline = true,
                                    modifier = Modifier.fillMaxWidth()
                                        .clip(RoundedCornerShape((10 * scale).dp))
                                        .background(if (selected) palette.accent else Color.Transparent)
                                        .padding(horizontal = (12 * scale).dp, vertical = (7 * scale).dp),
                                )
                            }
                        }
                    }
                    2 -> {
                        // Toolbar preview: letter page over the backdrop, and the toolbar
                        // drawn in full for the chosen style (all ten), as it really looks.
                        Column(Modifier.fillMaxSize()) {
                            Column(
                                Modifier.weight(1f).fillMaxWidth()
                                    .padding(horizontal = (18 * scale).dp, vertical = (12 * scale).dp),
                                verticalArrangement = Arrangement.spacedBy((6 * scale).dp),
                            ) {
                                ThemeText(tr(R.string.user_theme_sample_title), color = readableInk(previewNoteInk, previewGrounds.first()), fontFamily = previewNoteFontFamily, fontSize = (16 * scale).sp, backgroundsForOutline = previewGrounds, chosenOutline = palette.outlineColor ?: palette.accentDark, outlineEnabledOverride = false)
                                ThemeText(tr(R.string.user_theme_sample_body), color = readableInk(previewNoteMuted, previewGrounds.first()), fontFamily = previewNoteFontFamily, fontSize = (13 * scale).sp, backgroundsForOutline = previewGrounds, chosenOutline = palette.outlineColor ?: palette.accentDark, outlineEnabledOverride = false)
                            }
                            ToolbarStylePreview(
                                style = cfg.toolbarStyleEnum, palette = palette, scale = scale,
                                ink = previewInkOnBackground, toolbarSurface = previewToolbarSurface,
                                grounds = previewToolbarGrounds, outlineEnabled = cfg.outlineEnabled,
                            )
                        }
                    }
                    3 -> {
                        // Selection-actions preview: home backdrop, a selected card, and the
                        // four buttons in their chosen style at their chosen corner.
                        // Card sits lower so the selection bar (top-right or bottom)
                        // is fully shown, never clipped by the preview edge.
                        Column(Modifier.padding(horizontal = (14 * scale).dp).padding(top = (52 * scale).dp), verticalArrangement = Arrangement.spacedBy((8 * scale).dp)) {
                            ThemeText(tr(R.string.drawer_title), color = previewInkOnBackground, fontFamily = previewFontFamily, fontSize = (18 * scale).sp, backgroundsForOutline = previewGrounds, chosenOutline = palette.outlineColor ?: palette.accentDark, outlineEnabledOverride = cfg.outlineEnabled, forceOutline = true, maxLines = 1)
                            Column(
                                Modifier.fillMaxWidth(.78f).clip(RoundedCornerShape(palette.card.cornerDp.dp)).background(previewCardSurface)
                                    .border((2 * scale).dp, palette.accent, RoundedCornerShape(palette.card.cornerDp.dp))
                                    .padding((12 * scale).dp),
                                verticalArrangement = Arrangement.spacedBy((4 * scale).dp),
                            ) {
                                ThemeText(tr(R.string.user_theme_sample_title), color = readableInk(previewNoteInk, opaqueOver(previewCardSurface, previewGrounds.first())), fontFamily = previewNoteFontFamily, fontSize = (15 * scale).sp, backgroundsForOutline = previewCardGrounds, chosenOutline = palette.outlineColor ?: palette.accentDark, outlineEnabledOverride = false)
                                ThemeText(tr(R.string.export_selected_count, 1), color = readableInk(previewNoteMuted, opaqueOver(previewCardSurface, previewGrounds.first())), fontFamily = previewNoteFontFamily, fontSize = (12 * scale).sp, backgroundsForOutline = previewCardGrounds, chosenOutline = palette.outlineColor ?: palette.accentDark, outlineEnabledOverride = false)
                            }
                        }
                        val selAlign = when {
                            cfg.selectionStyleEnum == SelectionStyle.SIDE &&
                                cfg.selectionSideCornerEnum == SelectionSideCorner.BOTTOM_LEFT -> Alignment.BottomStart
                            cfg.selectionStyleEnum == SelectionStyle.SIDE -> Alignment.BottomEnd
                            cfg.selectionPositionEnum == SelectionPosition.BOTTOM_LEFT -> Alignment.BottomStart
                            else -> Alignment.TopEnd
                        }
                        Box(Modifier.align(selAlign).padding((12 * scale).dp)) {
                            StyledSelectionActions(
                                cfg = cfg, paletteOverride = palette,
                                onBulkTags = {}, onBulkLock = {}, onMoveSelected = {}, onDeleteSelected = {},
                                preview = true,
                            )
                        }
                        if (cfg.selectionStyleEnum != SelectionStyle.SIDE &&
                            cfg.selectionPositionEnum != SelectionPosition.BOTTOM_LEFT
                        ) {
                            Box(
                                Modifier.align(Alignment.BottomEnd).padding((14 * scale).dp).size((48 * scale).dp).clip(CircleShape).background(palette.accent),
                                contentAlignment = Alignment.Center,
                            ) {
                                ThemeText("+", color = palette.card.onAccent ?: palette.ink, fontSize = (24 * scale).sp, backgroundForOutline = palette.accent, chosenOutline = palette.outlineColor ?: palette.accentDark, outlineEnabledOverride = cfg.outlineEnabled, forceOutline = true)
                            }
                        }
                    }
                    4 -> {
                        // Reader-menu preview: reader page with the top-right menu open —
                        // 上下滑动 shows five items and scrolls, 全显 shows every item.
                        Column(Modifier.fillMaxSize()) {
                            Row(
                                Modifier.fillMaxWidth().padding(horizontal = (14 * scale).dp, vertical = (10 * scale).dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                ThemeText(tr(R.string.user_theme_sample_title), color = readableInk(previewNoteInk, previewGrounds.first()), fontFamily = previewNoteFontFamily, fontSize = (16 * scale).sp, backgroundsForOutline = previewGrounds, chosenOutline = palette.outlineColor ?: palette.accentDark, outlineEnabledOverride = false, modifier = Modifier.weight(1f), maxLines = 1)
                                Icon(Icons.Default.MoreVert, contentDescription = null, tint = previewInkOnBackground, modifier = Modifier.size((22 * scale).dp))
                            }
                            Column(
                                Modifier.padding(horizontal = (18 * scale).dp),
                                verticalArrangement = Arrangement.spacedBy((6 * scale).dp),
                            ) {
                                ThemeText(tr(R.string.user_theme_sample_body), color = readableInk(previewNoteMuted, previewGrounds.first()), fontFamily = previewNoteFontFamily, fontSize = (13 * scale).sp, backgroundsForOutline = previewGrounds, chosenOutline = palette.outlineColor ?: palette.accentDark, outlineEnabledOverride = false)
                            }
                        }
                        ReaderMenuPreview(
                            style = cfg.readerMenuStyleEnum, palette = palette, scale = scale,
                            menuSurface = previewMenuSurface, grounds = previewMenuGrounds,
                            ink = previewInkOnBackground, fontFamily = previewFontFamily,
                            outlineEnabled = cfg.outlineEnabled,
                            modifier = Modifier.align(Alignment.TopEnd)
                                .padding(top = (40 * scale).dp, end = (12 * scale).dp),
                        )
                    }
                    else -> {
                        Column(Modifier.padding((14 * scale).dp), verticalArrangement = Arrangement.spacedBy((8 * scale).dp)) {
                            ThemeText(tr(R.string.drawer_title), color = previewInkOnBackground, fontFamily = previewFontFamily, fontSize = (18 * scale).sp, backgroundsForOutline = previewGrounds, chosenOutline = palette.outlineColor ?: palette.accentDark, outlineEnabledOverride = cfg.outlineEnabled, forceOutline = true, maxLines = 1)
                            ThemeText(
                                tr(R.string.user_theme_chip), color = palette.card.onAccent ?: palette.ink, fontFamily = previewFontFamily, fontSize = (12 * scale).sp, backgroundForOutline = palette.accent, chosenOutline = palette.outlineColor ?: palette.accentDark,
                                outlineEnabledOverride = cfg.outlineEnabled, forceOutline = true,
                                modifier = Modifier.clip(RoundedCornerShape((12 * scale).dp)).background(palette.accent).padding(horizontal = (10 * scale).dp, vertical = (4 * scale).dp),
                            )
                            Column(
                                Modifier.fillMaxWidth(.78f).clip(RoundedCornerShape(palette.card.cornerDp.dp)).background(previewCardSurface)
                                    .padding((12 * scale).dp),
                                verticalArrangement = Arrangement.spacedBy((4 * scale).dp),
                            ) {
                                ThemeText(tr(R.string.user_theme_sample_title), color = readableInk(previewNoteInk, opaqueOver(previewCardSurface, previewGrounds.first())), fontFamily = previewNoteFontFamily, fontSize = (15 * scale).sp, backgroundsForOutline = previewCardGrounds, chosenOutline = palette.outlineColor ?: palette.accentDark, outlineEnabledOverride = false)
                                ThemeText(tr(R.string.user_theme_sample_body), color = readableInk(previewNoteMuted, opaqueOver(previewCardSurface, previewGrounds.first())), fontFamily = previewNoteFontFamily, fontSize = (12 * scale).sp, backgroundsForOutline = previewCardGrounds, chosenOutline = palette.outlineColor ?: palette.accentDark, outlineEnabledOverride = false)
                            }
                        }
                        Box(
                            Modifier.align(Alignment.BottomEnd).padding((14 * scale).dp).size((48 * scale).dp).clip(CircleShape).background(palette.accent),
                            contentAlignment = Alignment.Center,
                        ) {
                            ThemeText("+", color = palette.card.onAccent ?: palette.ink, fontSize = (24 * scale).sp, backgroundForOutline = palette.accent, chosenOutline = palette.outlineColor ?: palette.accentDark, outlineEnabledOverride = cfg.outlineEnabled, forceOutline = true)
                        }
                    }
                }
                // Page label, side arrows and dots: the switcher the writer asked for — the
                // right-hand button pages forward, the left-hand one back, wrapping around.
                ThemeText(
                    tr(when (previewPage) { 1 -> R.string.user_theme_preview_menu; 2 -> R.string.user_theme_preview_toolbar; 3 -> R.string.user_theme_preview_selection; 4 -> R.string.user_theme_preview_reader; else -> R.string.user_theme_preview_home }),
                    fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurface,
                    backgroundForOutline = surface.copy(alpha = .88f), chosenOutline = palette.outlineColor ?: palette.accentDark,
                    modifier = Modifier.align(Alignment.TopEnd).padding(8.dp)
                        .clip(RoundedCornerShape(10.dp)).background(surface.copy(alpha = .88f))
                        .padding(horizontal = 8.dp, vertical = 3.dp),
                )
                Box(
                    Modifier.align(Alignment.CenterStart).padding(start = 6.dp).size(32.dp).clip(CircleShape)
                        .background(surface.copy(alpha = .85f))
                        .clickable { previewPage = (previewPage + 4) % 5 },
                    contentAlignment = Alignment.Center,
                ) { Icon(Icons.Default.KeyboardArrowLeft, contentDescription = null, tint = MaterialTheme.colorScheme.onSurface, modifier = Modifier.size(20.dp)) }
                Box(
                    Modifier.align(Alignment.CenterEnd).padding(end = 6.dp).size(32.dp).clip(CircleShape)
                        .background(surface.copy(alpha = .85f))
                        .clickable { previewPage = (previewPage + 1) % 5 },
                    contentAlignment = Alignment.Center,
                ) { Icon(Icons.Default.KeyboardArrowRight, contentDescription = null, tint = MaterialTheme.colorScheme.onSurface, modifier = Modifier.size(20.dp)) }
                Row(
                    Modifier.align(Alignment.BottomCenter).padding(bottom = 7.dp),
                    horizontalArrangement = Arrangement.spacedBy(5.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    repeat(5) { index ->
                        Box(
                            Modifier.height(6.dp).width(if (index == previewPage) 16.dp else 6.dp)
                                .clip(RoundedCornerShape(3.dp))
                                .background(if (index == previewPage) palette.accent else surface.copy(alpha = .75f)),
                        )
                    }
                }
                }
            }
            // Controls compose at entry stage 2 (see entryStage above), after
            // the preview has filled in, and only the visible groups then
            // (LazyColumn items) - composing all eight groups (swatch grids,
            // sliders, chips) in the entry frame was the jank on tapping edit,
            // and landing them in the same frame as the preview fill was the
            // frame-skip that remained after that first deferral.
            if (entryStage < 2) {
                Spacer(Modifier.weight(1f))
            } else {
            LazyColumn(Modifier.weight(1f).padding(horizontal = 20.dp)) {
                item(key = "theme-group-background") {
                // ---- 背景组: 背景颜色 / 背景图片 / 透明度 / 玻璃效果 / 浓度 ----
                ThemeGroup(title = tr(R.string.user_theme_group_background), palette = palette, first = true) {
                    ThemeText(tr(R.string.user_theme_background_color), fontSize = 13.sp, backgroundForOutline = surface, chosenOutline = palette.outlineColor ?: palette.accentDark)
                    ThemeText(tr(R.string.user_theme_background_color_hint), fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant, backgroundForOutline = surface, chosenOutline = palette.outlineColor ?: palette.accentDark)
                    val chosenBackgroundHex = cfg.backgroundColor?.let { Color(it).toHexRgb() }
                    ColorSwatchGrid(selectedHex = chosenBackgroundHex, palette = palette) { argb -> cfg = cfg.copy(backgroundColor = argb) }
                    CustomFontColor(
                        currentColorHex = chosenBackgroundHex ?: palette.background.toHexRgb(),
                        onColor = { hex -> cfg = cfg.copy(backgroundColor = runCatching { android.graphics.Color.parseColor(hex) }.getOrNull()) },
                    )
                    if (cfg.backgroundColor != null) {
                        TextButton(onClick = { cfg = cfg.copy(backgroundColor = null) }) { ThemeText(tr(R.string.user_theme_background_follow_base), backgroundForOutline = surface, chosenOutline = palette.outlineColor ?: palette.accentDark) }
                    }
                    ThemeText(tr(R.string.user_theme_picture), fontSize = 13.sp, backgroundForOutline = surface, chosenOutline = palette.outlineColor ?: palette.accentDark)
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        OutlinedButton(onClick = { picker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)) }) {
                            ThemeText(tr(if (cfg.image.isEmpty()) R.string.user_theme_upload else R.string.user_theme_replace), backgroundForOutline = surface, chosenOutline = palette.outlineColor ?: palette.accentDark)
                        }
                        if (cfg.image.isNotEmpty()) TextButton(onClick = { cfg = cfg.copy(image = "") }) { ThemeText(tr(R.string.user_theme_remove_picture), backgroundForOutline = surface, chosenOutline = palette.outlineColor ?: palette.accentDark) }
                    }
                    if (cfg.image.isNotEmpty()) {
                        LabeledSlider(
                            label = tr(R.string.user_theme_transparency, (cfg.transparency * 100).toInt()),
                            value = cfg.transparency, palette = palette,
                        ) { cfg = cfg.copy(transparency = it) }
                    }
                    ThemeText(tr(R.string.user_theme_glass), fontSize = 13.sp, backgroundForOutline = surface, chosenOutline = palette.outlineColor ?: palette.accentDark)
                    ThemeText(tr(R.string.user_theme_glass_hint), fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant, backgroundForOutline = surface, chosenOutline = palette.outlineColor ?: palette.accentDark)
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        Switch(checked = cfg.glassEnabled, onCheckedChange = { cfg = cfg.copy(glassEnabled = it) })
                        ThemeText(tr(R.string.user_theme_glass_background), backgroundForOutline = surface, chosenOutline = palette.outlineColor ?: palette.accentDark)
                    }
                    LabeledSlider(
                        label = tr(R.string.user_theme_glass_intensity, (cfg.glassIntensity * 100).toInt()),
                        value = cfg.glassIntensity, palette = palette,
                    ) { cfg = cfg.copy(glassIntensity = it) }
                    ReferenceColorsRow(main = palette.background, palette = palette) { tone -> cfg = cfg.copy(backgroundColor = tone.toArgb()) }
                }
                }
                item(key = "theme-group-card") {
                // ---- 卡片组: 材质 / 卡片颜色 / 卡片浓度 ----
                ThemeGroup(title = tr(R.string.user_theme_group_card), palette = palette) {
                    ThemeText(tr(R.string.user_theme_card_material), fontSize = 13.sp, backgroundForOutline = surface, chosenOutline = palette.outlineColor ?: palette.accentDark)
                    ThemeText(tr(R.string.user_theme_card_material_hint), fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant, backgroundForOutline = surface, chosenOutline = palette.outlineColor ?: palette.accentDark)
                    MaterialChips(
                        material = when (palette.card.effectiveMaterial) {
                            ThemeCardMaterial.SOLID -> "solid"
                            ThemeCardMaterial.GLASS -> "glass"
                            ThemeCardMaterial.TRANSPARENT -> "transparent"
                        },
                        palette = palette,
                    ) { cfg = cfg.copy(cardMaterial = it, cardGlassIntensity = cfg.cardGlassIntensity ?: cfg.glassIntensity) }
                    ThemeText(tr(R.string.user_theme_card_color), fontSize = 13.sp, backgroundForOutline = surface, chosenOutline = palette.outlineColor ?: palette.accentDark)
                    ThemeText(tr(R.string.user_theme_card_color_hint), fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant, backgroundForOutline = surface, chosenOutline = palette.outlineColor ?: palette.accentDark)
                    val chosenCardHex = cfg.cardColor?.let { Color(it).toHexRgb() }
                    ColorSwatchGrid(selectedHex = chosenCardHex, palette = palette) { argb -> cfg = cfg.copy(cardColor = argb) }
                    CustomFontColor(
                        currentColorHex = chosenCardHex ?: palette.paper.toHexRgb(),
                        onColor = { hex -> cfg = cfg.copy(cardColor = runCatching { android.graphics.Color.parseColor(hex) }.getOrNull()) },
                    )
                    if (cfg.cardColor != null) {
                        TextButton(onClick = { cfg = cfg.copy(cardColor = null) }) { ThemeText(tr(R.string.user_theme_card_follow_base), backgroundForOutline = surface, chosenOutline = palette.outlineColor ?: palette.accentDark) }
                    }
                    // 2.5.6.7 卡片浓度: the card's own glass strength (was shared with the backdrop).
                    val cardIntensity = cfg.cardGlassIntensity ?: cfg.glassIntensity
                    LabeledSlider(
                        label = tr(R.string.user_theme_glass_intensity, (cardIntensity * 100).toInt()),
                        value = cardIntensity, palette = palette,
                        glassOnly = palette.card.effectiveMaterial != ThemeCardMaterial.GLASS,
                    ) { cfg = cfg.copy(cardGlassIntensity = it) }
                    ReferenceColorsRow(main = cfg.cardColor?.let { Color(it) } ?: palette.paper, palette = palette) { tone -> cfg = cfg.copy(cardColor = tone.toArgb()) }
                }
                }
                item(key = "theme-group-menu") {
                // ---- 菜单组 / 工具栏组 ----
                ThemeGroup(title = tr(R.string.user_theme_group_menu), palette = palette) {
                    SurfaceOverrideControls(
                        colorTitle = tr(R.string.user_theme_menu_color),
                        material = cfg.menuMaterial.ifBlank { palette.card.effectiveMaterial.name.lowercase() },
                        color = cfg.menuColor ?: cfg.cardColor,
                        fallbackColor = palette.paper,
                        intensity = cfg.menuGlassIntensity ?: cfg.glassIntensity,
                        palette = palette,
                        onMaterial = { cfg = cfg.copy(menuMaterial = it, menuGlassIntensity = cfg.menuGlassIntensity ?: cfg.glassIntensity) },
                        onColor = { cfg = cfg.copy(menuColor = it) },
                        onResetColor = { cfg = cfg.copy(menuColor = null) },
                        onIntensity = { cfg = cfg.copy(menuGlassIntensity = it) },
                    )
                }
                }
                item(key = "theme-group-toolbar") {
                ThemeGroup(title = tr(R.string.user_theme_group_toolbar), palette = palette) {
                    SurfaceOverrideControls(
                        colorTitle = tr(R.string.user_theme_toolbar_color),
                        material = cfg.toolbarMaterial.ifBlank { palette.card.effectiveMaterial.name.lowercase() },
                        color = cfg.toolbarColor ?: cfg.cardColor,
                        fallbackColor = palette.paper,
                        intensity = cfg.toolbarGlassIntensity ?: cfg.glassIntensity,
                        palette = palette,
                        onMaterial = { cfg = cfg.copy(toolbarMaterial = it, toolbarGlassIntensity = cfg.toolbarGlassIntensity ?: cfg.glassIntensity) },
                        onColor = { cfg = cfg.copy(toolbarColor = it) },
                        onResetColor = { cfg = cfg.copy(toolbarColor = null) },
                        onIntensity = { cfg = cfg.copy(toolbarGlassIntensity = it) },
                    )
                    // 2.6.0 自定义工具栏样式
                    ThemeText(tr(R.string.user_theme_toolbar_style), fontSize = 13.sp, backgroundForOutline = surface, chosenOutline = palette.outlineColor ?: palette.accentDark)
                    ThemeText(tr(R.string.user_theme_toolbar_style_hint), fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant, backgroundForOutline = surface, chosenOutline = palette.outlineColor ?: palette.accentDark)
                    StyleChips(
                        options = listOf(
                            ToolbarStyle.NORMAL.stored to R.string.user_theme_toolbar_normal,
                            ToolbarStyle.CAPSULE.stored to R.string.user_theme_toolbar_capsule,
                            ToolbarStyle.TWO_ROW.stored to R.string.user_theme_toolbar_two_row,
                            ToolbarStyle.TABS.stored to R.string.user_theme_toolbar_tabs,
                            ToolbarStyle.PANEL.stored to R.string.user_theme_toolbar_panel,
                            ToolbarStyle.DOCK.stored to R.string.user_theme_toolbar_dock,
                            ToolbarStyle.SIDE.stored to R.string.user_theme_toolbar_side,
                            ToolbarStyle.FAN.stored to R.string.user_theme_toolbar_fan,
                            ToolbarStyle.DRAG.stored to R.string.user_theme_toolbar_drag,
                            ToolbarStyle.DUAL.stored to R.string.user_theme_toolbar_dual,
                        ),
                        selected = cfg.toolbarStyle, palette = palette,
                    ) { cfg = cfg.copy(toolbarStyle = it); previewPage = 2 }
                    if (cfg.toolbarStyleEnum == ToolbarStyle.DRAG) {
                        ThemeText(tr(R.string.user_theme_toolbar_drag_hint), fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant, backgroundForOutline = surface, chosenOutline = palette.outlineColor ?: palette.accentDark)
                    }
                }
                }
                item(key = "theme-group-selection") {
                // ---- 选中操作组 (2.6.0) ----
                ThemeGroup(title = tr(R.string.user_theme_selection_group), palette = palette) {
                    ThemeText(tr(R.string.user_theme_selection_hint), fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant, backgroundForOutline = surface, chosenOutline = palette.outlineColor ?: palette.accentDark)
                    ThemeText(tr(R.string.user_theme_selection_position), fontSize = 13.sp, backgroundForOutline = surface, chosenOutline = palette.outlineColor ?: palette.accentDark)
                    StyleChips(
                        options = listOf(
                            SelectionPosition.TOP_RIGHT.stored to R.string.user_theme_selection_top_right,
                            SelectionPosition.BOTTOM_LEFT.stored to R.string.user_theme_selection_bottom_left,
                        ),
                        selected = cfg.selectionPosition, palette = palette,
                    ) { cfg = cfg.copy(selectionPosition = it); previewPage = 3 }
                    ThemeText(tr(R.string.user_theme_selection_style), fontSize = 13.sp, backgroundForOutline = surface, chosenOutline = palette.outlineColor ?: palette.accentDark)
                    StyleChips(
                        options = listOf(
                            SelectionStyle.NORMAL.stored to R.string.user_theme_selection_normal,
                            SelectionStyle.CAPSULE.stored to R.string.user_theme_selection_capsule,
                            SelectionStyle.BUBBLE.stored to R.string.user_theme_selection_bubble,
                            SelectionStyle.PANEL.stored to R.string.user_theme_selection_panel,
                            SelectionStyle.SIDE.stored to R.string.user_theme_selection_side,
                        ),
                        selected = cfg.selectionStyle, palette = palette,
                    ) { cfg = cfg.copy(selectionStyle = it); previewPage = 3 }
                    if (cfg.selectionStyleEnum == SelectionStyle.SIDE) {
                        ThemeText(tr(R.string.user_theme_selection_side_corner), fontSize = 13.sp, backgroundForOutline = surface, chosenOutline = palette.outlineColor ?: palette.accentDark)
                        StyleChips(
                            options = listOf(
                                SelectionSideCorner.BOTTOM_RIGHT.stored to R.string.user_theme_selection_bottom_right,
                                SelectionSideCorner.BOTTOM_LEFT.stored to R.string.user_theme_selection_bottom_left,
                            ),
                            selected = cfg.selectionSideCorner, palette = palette,
                        ) { cfg = cfg.copy(selectionSideCorner = it); previewPage = 3 }
                    }
                    // The four-button preview is preview page 4 at the top, with the others.
                    if (cfg.selectionStyleEnum != SelectionStyle.NORMAL) {
                        ThemeText(tr(R.string.user_theme_selection_bg_material), fontSize = 13.sp, backgroundForOutline = surface, chosenOutline = palette.outlineColor ?: palette.accentDark)
                        MaterialChips(
                            material = cfg.selectionBgMaterial.ifBlank { "solid" },
                            palette = palette,
                        ) { cfg = cfg.copy(selectionBgMaterial = it); previewPage = 3 }
                        if (cfg.selectionBgMaterial == "transparent") {
                            val opacity = cfg.selectionBgOpacity ?: .35f
                            LabeledSlider(
                                label = tr(R.string.user_theme_selection_bg_opacity, (opacity * 100).toInt()),
                                value = opacity, palette = palette,
                            ) { cfg = cfg.copy(selectionBgOpacity = it) }
                        }
                        SelectionColorRow(tr(R.string.user_theme_selection_bg_color), cfg.selectionBgColor, palette) { cfg = cfg.copy(selectionBgColor = it) }
                        SelectionColorRow(tr(R.string.user_theme_selection_tag_color), cfg.selectionTagColor, palette) { cfg = cfg.copy(selectionTagColor = it) }
                        SelectionColorRow(tr(R.string.user_theme_selection_lock_color), cfg.selectionLockColor, palette) { cfg = cfg.copy(selectionLockColor = it) }
                        SelectionColorRow(tr(R.string.user_theme_selection_move_color), cfg.selectionMoveColor, palette) { cfg = cfg.copy(selectionMoveColor = it) }
                        SelectionColorRow(tr(R.string.user_theme_selection_delete_color), cfg.selectionDeleteColor, palette) { cfg = cfg.copy(selectionDeleteColor = it) }
                    }
                }
                }
                item(key = "theme-group-reader") {
                // ---- 阅读菜单组 (2.6.0) ----
                ThemeGroup(title = tr(R.string.user_theme_reader_menu), palette = palette) {
                    StyleChips(
                        options = listOf(
                            ReaderMenuStyle.SCROLL.stored to R.string.user_theme_reader_menu_scroll,
                            ReaderMenuStyle.FULL.stored to R.string.user_theme_reader_menu_full,
                        ),
                        selected = cfg.readerMenuStyle, palette = palette,
                    ) { cfg = cfg.copy(readerMenuStyle = it); previewPage = 4 }
                }
                }
                item(key = "theme-group-buttons") {
                // ---- 按钮组 ----
                ThemeGroup(title = tr(R.string.user_theme_buttons), palette = palette) {
                    ThemeText(tr(R.string.user_theme_buttons_hint), fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant, backgroundForOutline = surface, chosenOutline = palette.outlineColor ?: palette.accentDark)
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.horizontalScroll(rememberScrollState())) {
                        UserTheme.PRESETS.forEach { c ->
                            Box(
                                Modifier.size(36.dp).clip(CircleShape).background(Color(c))
                                    .border(if (cfg.accent == c) 3.dp else 1.dp, if (cfg.accent == c) palette.ink else palette.border, CircleShape)
                                    .clickable { cfg = cfg.copy(accent = c) },
                            )
                        }
                    }
                    // Any colour: hue and lightness.
                    val hsl = remember(cfg.accent) { FloatArray(3).also { androidx.core.graphics.ColorUtils.colorToHSL(cfg.accent, it) } }
                    LabeledSlider(label = tr(R.string.user_theme_hue), value = hsl[0], valueRange = 0f..360f, palette = palette) { h ->
                        cfg = cfg.copy(accent = androidx.core.graphics.ColorUtils.HSLToColor(floatArrayOf(h, hsl[1].coerceAtLeast(.35f), hsl[2])))
                    }
                    LabeledSlider(label = tr(R.string.user_theme_lightness), value = hsl[2], valueRange = .2f..0.75f, palette = palette) { l ->
                        cfg = cfg.copy(accent = androidx.core.graphics.ColorUtils.HSLToColor(floatArrayOf(hsl[0], hsl[1], l)))
                    }
                    // 2.5.6.7: the three reference tones under the button colour are choices now,
                    // not just a readout — tapping one makes it the button colour.
                    val set = UserTheme.buttonSet(Color(cfg.accent), CangxiaPalettes.options.firstOrNull { it.key == cfg.base } ?: CangxiaPalettes.options.first())
                    ReferenceColorsRow(
                        tones = listOf(set.accent, set.accentDark, set.accentSoft),
                        main = Color(cfg.accent), palette = palette,
                    ) { tone -> cfg = cfg.copy(accent = tone.toArgb()) }
                }
                }
                item(key = "theme-group-font") {
                // ---- 字体组: 字体 / 字色 / 描边 ----
                ThemeGroup(title = tr(R.string.user_theme_font), palette = palette, last = true) {
                    ThemeText(tr(R.string.user_theme_font_hint), fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant, backgroundForOutline = surface, chosenOutline = palette.outlineColor ?: palette.accentDark)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                        OutlinedButton(onClick = { fontPickerOpen = true }) { ThemeText(tr(R.string.user_theme_font_choose), backgroundForOutline = surface, chosenOutline = palette.outlineColor ?: palette.accentDark) }
                        ThemeText(fontChoiceLabel(cfg.fontFamily), fontFamily = previewFontFamily, fontSize = 14.sp, backgroundForOutline = surface, chosenOutline = palette.outlineColor ?: palette.accentDark)
                    }
                    if (cfg.fontFamily.isNotBlank() && cfg.fontFamily != "default") {
                        TextButton(onClick = { cfg = cfg.copy(fontFamily = "") }) { ThemeText(tr(R.string.user_theme_font_follow_base), backgroundForOutline = surface, chosenOutline = palette.outlineColor ?: palette.accentDark) }
                    }
                    ThemeText(tr(R.string.user_theme_text_color), fontSize = 13.sp, backgroundForOutline = surface, chosenOutline = palette.outlineColor ?: palette.accentDark)
                    ThemeText(tr(R.string.user_theme_text_color_hint), fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant, backgroundForOutline = surface, chosenOutline = palette.outlineColor ?: palette.accentDark)
                    val chosenHex = cfg.textColor?.let { Color(it).toHexRgb() }
                    ColorSwatchGrid(selectedHex = chosenHex, palette = palette) { argb -> cfg = cfg.copy(textColor = argb) }
                    CustomFontColor(
                        currentColorHex = chosenHex ?: palette.ink.toHexRgb(),
                        onColor = { hex -> cfg = cfg.copy(textColor = runCatching { android.graphics.Color.parseColor(hex) }.getOrNull()) },
                    )
                    if (cfg.textColor != null) {
                        TextButton(onClick = { cfg = cfg.copy(textColor = null) }) { ThemeText(tr(R.string.user_theme_text_follow_base), backgroundForOutline = surface, chosenOutline = palette.outlineColor ?: palette.accentDark) }
                    }
                    // 2.5.1.5 描边颜色自选 + 2.5.6.7 实时预览: the sample under the switch (and
                    // every preview page above) follows the switch immediately — on draws the
                    // outline, off draws none — instead of waiting for a save.
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        ThemeText(tr(R.string.user_theme_outline), fontSize = 13.sp, modifier = Modifier.weight(1f), backgroundForOutline = surface, chosenOutline = palette.outlineColor ?: palette.accentDark)
                        ThemeText(tr(R.string.user_theme_outline_toggle), modifier = Modifier.padding(end = 8.dp), backgroundForOutline = surface, chosenOutline = palette.outlineColor ?: palette.accentDark)
                        Switch(checked = cfg.outlineEnabled, onCheckedChange = { cfg = cfg.copy(outlineEnabled = it) })
                    }
                    ThemeText(tr(R.string.user_theme_outline_hint), fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant, backgroundForOutline = surface, chosenOutline = palette.outlineColor ?: palette.accentDark)
                    Box(
                        Modifier.fillMaxWidth().clip(RoundedCornerShape(10.dp))
                            .background(previewGrounds.first())
                            .border(1.dp, palette.border, RoundedCornerShape(10.dp))
                            .padding(horizontal = 14.dp, vertical = 10.dp),
                    ) {
                        ThemeText(
                            tr(R.string.user_theme_sample_title), color = palette.ink, fontFamily = previewFontFamily, fontSize = 16.sp,
                            backgroundsForOutline = previewGrounds, chosenOutline = palette.outlineColor ?: palette.accentDark,
                            outlineEnabledOverride = cfg.outlineEnabled, forceOutline = true,
                        )
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.horizontalScroll(rememberScrollState())) {
                        val outlinePresets = listOf(
                            0xFF1F1E1D.toInt(), 0xFFFFFFFF.toInt(), 0xFFD64541.toInt(), 0xFFD97757.toInt(),
                            0xFFD9A13D.toInt(), 0xFF3F7D5C.toInt(), 0xFF587397.toInt(), 0xFF7B5EA7.toInt(),
                        )
                        outlinePresets.forEach { c ->
                            val isChosen = cfg.outlineColor != null && (cfg.outlineColor!! and 0xFFFFFF) == (c and 0xFFFFFF)
                            Box(
                                Modifier.size(36.dp).clip(CircleShape).background(Color(c))
                                    .border(if (isChosen) 3.dp else 1.dp, if (isChosen) palette.ink else palette.border, CircleShape)
                                    .clickable { cfg = cfg.copy(outlineColor = c) },
                            )
                        }
                    }
                    val outlineHsl = remember(cfg.outlineColor) { FloatArray(3).also { androidx.core.graphics.ColorUtils.colorToHSL(cfg.outlineColor ?: 0xFF1F1E1D.toInt(), it) } }
                    LabeledSlider(label = tr(R.string.user_theme_hue), value = outlineHsl[0], valueRange = 0f..360f, palette = palette) { h ->
                        cfg = cfg.copy(outlineColor = androidx.core.graphics.ColorUtils.HSLToColor(floatArrayOf(h, outlineHsl[1].coerceAtLeast(.35f), outlineHsl[2])))
                    }
                    LabeledSlider(label = tr(R.string.user_theme_lightness), value = outlineHsl[2], valueRange = .2f..0.75f, palette = palette) { l ->
                        cfg = cfg.copy(outlineColor = androidx.core.graphics.ColorUtils.HSLToColor(floatArrayOf(outlineHsl[0], outlineHsl[1], l)))
                    }
                    if (cfg.outlineColor != null) {
                        TextButton(onClick = { cfg = cfg.copy(outlineColor = null) }) { ThemeText(tr(R.string.user_theme_outline_auto), backgroundForOutline = surface, chosenOutline = palette.outlineColor ?: palette.accentDark) }
                    }
                    ReferenceColorsRow(main = cfg.textColor?.let { Color(it) } ?: palette.ink, palette = palette) { tone -> cfg = cfg.copy(textColor = tone.toArgb()) }
                }
                }
            }
            }
        }
    }
    // 2.4.9.8: 同笔记 / 开屏那套字体选择器，单独一层全屏 Dialog；选中即存进 cfg，选系统默认存 ""（跟随基础）。
    if (fontPickerOpen) {
        Dialog(onDismissRequest = { fontPickerOpen = false }, properties = DialogProperties(usePlatformDefaultWidth = false)) {
            CleanDialogWindow()
            Box(Modifier.fillMaxSize().background(surface)) {
                FontPicker(
                    currentFamily = cfg.fontFamily.ifBlank { "default" },
                    onFamily = { key -> cfg = cfg.copy(fontFamily = if (key == "default") "" else key); fontPickerOpen = false },
                    modifier = Modifier.fillMaxSize(),
                )
            }
        }
    }
}

/**
 * 2.5.6.7: one control group — a title, then rows at one uniform 10dp spacing (the colour rows'
 * spacing, so every row in the editor breathes the same), with a divider above every group but
 * the first and roomier padding around the group so the panel no longer feels cramped.
 */
@Composable
private fun ThemeGroup(
    title: String,
    palette: CangxiaPaletteOption,
    first: Boolean = false,
    last: Boolean = false,
    content: @Composable () -> Unit,
) {
    val surface = MaterialTheme.colorScheme.surface
    if (!first) {
        Box(Modifier.fillMaxWidth().padding(top = 6.dp).height(1.dp).background(palette.border.copy(alpha = .8f)))
    }
    Column(
        Modifier.fillMaxWidth().padding(top = if (first) 10.dp else 16.dp, bottom = if (last) 28.dp else 16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        ThemeText(title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold, backgroundForOutline = surface, chosenOutline = palette.outlineColor ?: palette.accentDark)
        content()
    }
}

/** A slider with its label kept tight above it; [glassOnly] explains a strength slider that the current material ignores. */
@Composable
private fun LabeledSlider(
    label: String,
    value: Float,
    palette: CangxiaPaletteOption,
    valueRange: ClosedFloatingPointRange<Float> = 0f..1f,
    glassOnly: Boolean = false,
    onValueChange: (Float) -> Unit,
) {
    val surface = MaterialTheme.colorScheme.surface
    Column {
        ThemeText(label, fontSize = 13.sp, backgroundForOutline = surface, chosenOutline = palette.outlineColor ?: palette.accentDark)
        Slider(value = value, onValueChange = onValueChange, valueRange = valueRange, enabled = !glassOnly)
        if (glassOnly) {
            ThemeText(tr(R.string.user_theme_intensity_glass_only), fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant, backgroundForOutline = surface, chosenOutline = palette.outlineColor ?: palette.accentDark)
        }
    }
}

/** The shared 21-colour swatch grid (three rows of seven, 10dp between rows and swatches). */
@Composable
private fun ColorSwatchGrid(selectedHex: String?, palette: CangxiaPaletteOption, onPick: (Int) -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        for (rowColors in FontColors.chunked(FONT_COLOR_ROW)) {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                for ((hex, color) in rowColors) {
                    val isChosen = selectedHex?.equals(hex, ignoreCase = true) == true
                    Box(
                        modifier = Modifier.size(36.dp).clip(CircleShape).background(color)
                            .border(if (isChosen) 2.dp else 1.dp, if (isChosen) palette.accentDark else palette.border, CircleShape)
                            .clickable { onPick(android.graphics.Color.parseColor(hex)) },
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
    }
}

/** 实色 / 毛玻璃 / 透明 chips, shared by the card, menu and toolbar groups. */
@Composable
private fun MaterialChips(material: String, palette: CangxiaPaletteOption, onPick: (String) -> Unit) {
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        listOf(
            "solid" to R.string.user_theme_card_solid,
            "glass" to R.string.user_theme_card_glass,
            "transparent" to R.string.user_theme_card_transparent,
        ).forEach { (key, labelRes) ->
            val selected = material == key
            Box(
                Modifier.clip(RoundedCornerShape(10.dp))
                    .background(if (selected) palette.accent else MaterialTheme.colorScheme.surfaceVariant)
                    .clickable { onPick(key) }
                    .padding(horizontal = 14.dp, vertical = 9.dp),
            ) {
                ThemeText(
                    tr(labelRes), fontSize = 13.sp,
                    color = if (selected) palette.card.onAccent ?: palette.ink else MaterialTheme.colorScheme.onSurface,
                    backgroundForOutline = if (selected) palette.accent else MaterialTheme.colorScheme.surfaceVariant,
                    chosenOutline = palette.outlineColor ?: palette.accentDark,
                )
            }
        }
    }
}

/**
 * 2.5.6.7 参考色: three reference tones of a group's colour at the bottom of the group, each one
 * tappable to become the group's colour, with the current colour's hex beside them (the layout
 * the button group already had, now in every group and actually selectable).
 */
@Composable
private fun ReferenceColorsRow(
    main: Color,
    palette: CangxiaPaletteOption,
    tones: List<Color> = referenceTones(main, palette.paper, palette.isDark),
    onPick: (Color) -> Unit,
) {
    val surface = MaterialTheme.colorScheme.surface
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        ThemeText(tr(R.string.user_theme_reference_colors), fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant, backgroundForOutline = surface, chosenOutline = palette.outlineColor ?: palette.accentDark)
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
            tones.forEach { tone ->
                val isCurrent = (tone.toArgb() and 0xFFFFFF) == (main.toArgb() and 0xFFFFFF)
                Box(
                    Modifier.size(width = 52.dp, height = 28.dp).clip(RoundedCornerShape(8.dp)).background(tone)
                        .border(if (isCurrent) 2.dp else 1.dp, if (isCurrent) palette.accentDark else palette.border, RoundedCornerShape(8.dp))
                        .clickable { onPick(tone) },
                )
            }
            ThemeText(main.toHexRgb(), fontSize = 12.sp, backgroundForOutline = surface, chosenOutline = palette.outlineColor ?: palette.accentDark)
        }
    }
}

/** Menu / toolbar controls: material, its own colour (labelled 菜单颜色 / 工具栏颜色）, strength, reference tones. */
@Composable
private fun SurfaceOverrideControls(
    colorTitle: String,
    material: String,
    color: Int?,
    fallbackColor: Color,
    intensity: Float,
    palette: CangxiaPaletteOption,
    onMaterial: (String) -> Unit,
    onColor: (Int) -> Unit,
    onResetColor: () -> Unit,
    onIntensity: (Float) -> Unit,
) {
    val surface = MaterialTheme.colorScheme.surface
    ThemeText(tr(R.string.user_theme_card_material), fontSize = 13.sp, backgroundForOutline = surface, chosenOutline = palette.outlineColor ?: palette.accentDark)
    MaterialChips(material = material, palette = palette, onPick = onMaterial)
    ThemeText(colorTitle, fontSize = 13.sp, backgroundForOutline = surface, chosenOutline = palette.outlineColor ?: palette.accentDark)
    val selectedHex = color?.let { Color(it).toHexRgb() }
    ColorSwatchGrid(selectedHex = selectedHex, palette = palette, onPick = onColor)
    CustomFontColor(currentColorHex = selectedHex ?: fallbackColor.toHexRgb(), onColor = { hex ->
        runCatching { android.graphics.Color.parseColor(hex) }.getOrNull()?.let(onColor)
    })
    if (color != null) TextButton(onClick = onResetColor) {
        ThemeText(tr(R.string.user_theme_card_follow_base), backgroundForOutline = surface, chosenOutline = palette.outlineColor ?: palette.accentDark)
    }
    LabeledSlider(
        label = tr(R.string.user_theme_glass_intensity, (intensity * 100).toInt()),
        value = intensity, palette = palette,
        glassOnly = material != "glass",
        onValueChange = onIntensity,
    )
    ReferenceColorsRow(main = color?.let { Color(it) } ?: fallbackColor, palette = palette) { tone -> onColor(tone.toArgb()) }
}

/** 2.6.0: selectable style chips (scrollable row), shared by toolbar/selection/reader-menu styles. */
@Composable
private fun StyleChips(
    options: List<Pair<String, Int>>,
    selected: String,
    palette: CangxiaPaletteOption,
    onPick: (String) -> Unit,
) {
    Row(
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        modifier = Modifier.horizontalScroll(rememberScrollState()),
    ) {
        options.forEach { (key, labelRes) ->
            val isSel = selected == key
            Box(
                Modifier.clip(RoundedCornerShape(10.dp))
                    .background(if (isSel) palette.accent else MaterialTheme.colorScheme.surfaceVariant)
                    .clickable { onPick(key) }
                    .padding(horizontal = 14.dp, vertical = 9.dp),
            ) {
                ThemeText(
                    tr(labelRes), fontSize = 13.sp,
                    color = if (isSel) palette.card.onAccent ?: palette.ink else MaterialTheme.colorScheme.onSurface,
                    backgroundForOutline = if (isSel) palette.accent else MaterialTheme.colorScheme.surfaceVariant,
                    chosenOutline = palette.outlineColor ?: palette.accentDark,
                )
            }
        }
    }
}

/** 2.6.0: one selection-action colour — preset circles plus the custom colour picker. */
@Composable
private fun SelectionColorRow(
    label: String,
    color: Int?,
    palette: CangxiaPaletteOption,
    onPick: (Int?) -> Unit,
) {
    val surface = MaterialTheme.colorScheme.surface
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        ThemeText(label, fontSize = 13.sp, backgroundForOutline = surface, chosenOutline = palette.outlineColor ?: palette.accentDark)
        Row(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.horizontalScroll(rememberScrollState()),
        ) {
            (UserTheme.PRESETS + listOf(0xFF1F1E1D.toInt(), 0xFFFFFFFF.toInt(), 0xFFD64541.toInt())).forEach { c ->
                Box(
                    Modifier.size(32.dp).clip(CircleShape).background(Color(c))
                        .border(if (color == c) 3.dp else 1.dp, if (color == c) palette.ink else palette.border, CircleShape)
                        .clickable { onPick(c) },
                )
            }
            CustomFontColor(
                currentColorHex = color?.let { Color(it).toHexRgb() } ?: palette.paper.toHexRgb(),
                onColor = { hex -> onPick(runCatching { android.graphics.Color.parseColor(hex) }.getOrNull()) },
            )
            if (color != null) {
                TextButton(onClick = { onPick(null) }) {
                    ThemeText(tr(R.string.user_theme_card_follow_base), backgroundForOutline = surface, chosenOutline = palette.outlineColor ?: palette.accentDark)
                }
            }
        }
    }
}

/** One mini tool cell in the toolbar-style preview: the real glyph, real label, scaled. */
@Composable
private fun PreviewToolCell(
    glyph: EditorToolGlyph,
    label: String,
    scale: Float,
    ink: Color,
    detail: Color,
    ground: Color,
    palette: CangxiaPaletteOption,
    outlineEnabled: Boolean,
    cellWidth: Float = 40f,
) {
    Column(
        Modifier.width((cellWidth * scale).dp).padding(vertical = (3 * scale).dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        EditorToolGlyphIcon(
            glyph, ink, detail, Modifier.size((21 * scale).dp),
            outline = if (outlineEnabled) palette.outlineColor ?: palette.accentDark else null,
        )
        ThemeText(
            label, fontSize = (8.5f * scale).sp, color = ink, maxLines = 1,
            backgroundForOutline = ground, chosenOutline = palette.outlineColor ?: palette.accentDark,
            outlineEnabledOverride = outlineEnabled, forceOutline = true,
        )
    }
}

/**
 * The toolbar preview page's lower half: every one of the ten toolbar styles drawn as it
 * actually renders in the editor (same glyphs, same grouping, same containers), scaled to
 * the preview box — not just the style name over a generic row.
 */
@Composable
private fun ToolbarStylePreview(
    style: ToolbarStyle,
    palette: CangxiaPaletteOption,
    scale: Float,
    ink: Color,
    toolbarSurface: Color,
    grounds: List<Color>,
    outlineEnabled: Boolean,
) {
    val ground = grounds.first()
    val detail = palette.accentDark
    val tools = listOf(
        EditorToolGlyph.UNDO to R.string.tool_undo,
        EditorToolGlyph.REDO to R.string.tool_redo,
        EditorToolGlyph.VOICE to R.string.m2_tool_voice,
        EditorToolGlyph.DRAW to R.string.m2_tool_draw,
        EditorToolGlyph.IMAGE to R.string.media_library,
        EditorToolGlyph.TEMPLATE to R.string.tool_change_template,
        EditorToolGlyph.BACKGROUND to R.string.tool_background,
        EditorToolGlyph.PAPER to R.string.tool_paper,
        EditorToolGlyph.FOLD to R.string.tool_fold,
        EditorToolGlyph.BULLET to R.string.m2_tool_bullet,
        EditorToolGlyph.EMOJI to R.string.m2_tool_emoji,
        EditorToolGlyph.DIVIDER to R.string.tool_divider,
        EditorToolGlyph.TABLE to R.string.table_insert,
        EditorToolGlyph.TABLE_STYLE to R.string.table_style,
        EditorToolGlyph.TAG to R.string.m2_tool_tag,
        EditorToolGlyph.FONT to R.string.m2_tool_font,
        EditorToolGlyph.PARAGRAPH to R.string.para_title,
        EditorToolGlyph.STICKER to R.string.m2_tool_sticker,
    )
    @Composable
    fun cell(tool: Pair<EditorToolGlyph, Int>, cellWidth: Float = 40f) =
        PreviewToolCell(tool.first, tr(tool.second), scale, ink, detail, ground, palette, outlineEnabled, cellWidth)
    @Composable
    fun scrollRow(list: List<Pair<EditorToolGlyph, Int>>) {
        Row(
            Modifier.fillMaxWidth().horizontalScroll(rememberScrollState())
                .padding(horizontal = (6 * scale).dp, vertical = (4 * scale).dp),
            verticalAlignment = Alignment.CenterVertically,
        ) { list.forEach { cell(it, 44f) } }
    }
    @Composable
    fun grid(list: List<Pair<EditorToolGlyph, Int>>, columns: Int = 6) {
        Column(Modifier.fillMaxWidth().padding(vertical = (2 * scale).dp)) {
            list.chunked(columns).forEach { rowTools ->
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    rowTools.forEach { tool ->
                        Box(Modifier.weight(1f), contentAlignment = Alignment.Center) { cell(tool, 44f) }
                    }
                    repeat(columns - rowTools.size) { Spacer(Modifier.weight(1f)) }
                }
            }
        }
    }
    @Composable
    fun groupChips() {
        Row(
            Modifier.fillMaxWidth().padding(horizontal = (12 * scale).dp, vertical = (6 * scale).dp),
            horizontalArrangement = Arrangement.spacedBy((8 * scale).dp),
        ) {
            listOf(R.string.user_theme_tool_group_common, R.string.user_theme_tool_group_insert, R.string.user_theme_tool_group_style)
                .forEachIndexed { index, labelRes ->
                    val selected = index == 0
                    Box(
                        Modifier.clip(RoundedCornerShape(50.dp))
                            .background(if (selected) palette.accent else toolbarSurface)
                            .padding(horizontal = (16 * scale).dp, vertical = (6 * scale).dp),
                    ) {
                        ThemeText(
                            tr(labelRes), fontSize = (12 * scale).sp,
                            color = if (selected) palette.card.onAccent ?: palette.ink else ink,
                            backgroundForOutline = if (selected) palette.accent else ground,
                            chosenOutline = palette.outlineColor ?: palette.accentDark,
                            outlineEnabledOverride = outlineEnabled, forceOutline = true, maxLines = 1,
                        )
                    }
                }
        }
    }
    @Composable
    fun moreBar() {
        Row(
            Modifier.fillMaxWidth().padding(vertical = (8 * scale).dp),
            horizontalArrangement = Arrangement.Center,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            ThemeText(
                tr(R.string.media_tool_more), fontSize = (12 * scale).sp, color = ink,
                backgroundForOutline = ground, chosenOutline = palette.outlineColor ?: palette.accentDark,
                outlineEnabledOverride = outlineEnabled, forceOutline = true, maxLines = 1,
            )
        }
    }
    when (style) {
        ToolbarStyle.CAPSULE -> Box(Modifier.fillMaxWidth().padding(horizontal = (14 * scale).dp, vertical = (8 * scale).dp)) {
            Box(Modifier.fillMaxWidth().clip(RoundedCornerShape(50.dp)).background(toolbarSurface)) { scrollRow(tools) }
        }
        ToolbarStyle.TWO_ROW -> Column(Modifier.fillMaxWidth().background(toolbarSurface).padding(vertical = (2 * scale).dp)) {
            val half = (tools.size + 1) / 2
            listOf(tools.take(half), tools.drop(half)).forEach { rowTools ->
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    rowTools.forEach { tool ->
                        Box(Modifier.weight(1f), contentAlignment = Alignment.Center) { cell(tool, 36f) }
                    }
                }
            }
        }
        ToolbarStyle.TABS -> Column(Modifier.fillMaxWidth().background(toolbarSurface)) {
            groupChips()
            scrollRow(tools.filter { styledToolGroupOf(it.first) == 0 })
        }
        ToolbarStyle.PANEL -> Column(Modifier.fillMaxWidth().background(toolbarSurface)) {
            grid(tools)
            moreBar()
        }
        ToolbarStyle.DOCK -> {
            val dockGlyphs = setOf(
                EditorToolGlyph.UNDO, EditorToolGlyph.REDO, EditorToolGlyph.VOICE,
                EditorToolGlyph.IMAGE, EditorToolGlyph.EMOJI, EditorToolGlyph.FONT,
            )
            Column(Modifier.fillMaxWidth().background(toolbarSurface)) {
                grid(tools.filter { it.first !in dockGlyphs })
                Row(Modifier.fillMaxWidth().padding(vertical = (2 * scale).dp), verticalAlignment = Alignment.CenterVertically) {
                    tools.filter { it.first in dockGlyphs }.forEach { tool ->
                        Box(Modifier.weight(1f), contentAlignment = Alignment.Center) { cell(tool, 40f) }
                    }
                    Box(Modifier.weight(1f), contentAlignment = Alignment.Center) {
                        ThemeText(
                            tr(R.string.media_tool_more), fontSize = (12 * scale).sp, color = ink,
                            backgroundForOutline = ground, chosenOutline = palette.outlineColor ?: palette.accentDark,
                            outlineEnabledOverride = outlineEnabled, forceOutline = true, maxLines = 1,
                        )
                    }
                }
            }
        }
        ToolbarStyle.DUAL -> Column(Modifier.fillMaxWidth().background(toolbarSurface)) {
            groupChips()
            grid(tools.filter { styledToolGroupOf(it.first) == 0 }, columns = 7)
        }
        ToolbarStyle.SIDE -> Box(Modifier.fillMaxWidth().height((178 * scale).dp).padding(end = (8 * scale).dp), contentAlignment = Alignment.BottomEnd) {
            Column(
                Modifier.width((58 * scale).dp).height((178 * scale).dp)
                    .clip(RoundedCornerShape((22 * scale).dp)).background(toolbarSurface)
                    .verticalScroll(rememberScrollState()).padding(vertical = (6 * scale).dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) { tools.forEach { cell(it, 48f) } }
        }
        ToolbarStyle.FAN -> BoxWithConstraints(Modifier.fillMaxWidth().height((196 * scale).dp)) {
            // Same fan as the editor, scaled: two even arcs of round chips over
            // guide arcs, span stopping short of the horizontal, centre button.
            val w = maxWidth.value
            val cx = w / 2f
            val cy = 168f * scale
            val outerR = (w / 2f - 30f * scale).coerceIn(70f * scale, 150f * scale)
            val innerR = (outerR - 50f * scale).coerceAtLeast(44f * scale)
            androidx.compose.foundation.Canvas(Modifier.fillMaxSize()) {
                listOf(outerR, innerR).forEach { r ->
                    drawArc(
                        color = palette.border.copy(alpha = .5f),
                        startAngle = 198f, sweepAngle = 144f, useCenter = false,
                        topLeft = androidx.compose.ui.geometry.Offset((cx - r) * density, (cy - r) * density),
                        size = androidx.compose.ui.geometry.Size(r * 2 * density, r * 2 * density),
                        style = androidx.compose.ui.graphics.drawscope.Stroke(width = 1.1f * density),
                    )
                }
            }
            @Composable
            fun place(list: List<Pair<EditorToolGlyph, Int>>, radius: Float, chip: Float) {
                list.forEachIndexed { i, tool ->
                    val t = if (list.size == 1) .5f else i.toFloat() / (list.size - 1)
                    val angle = Math.toRadians(162.0 - 144.0 * t)
                    val x = (cx + radius * kotlin.math.cos(angle).toFloat() - chip * scale / 2f).dp
                    val y = (cy - radius * kotlin.math.sin(angle).toFloat() - chip * scale / 2f).dp
                    Box(
                        Modifier.offset(x = x, y = y).size((chip * scale).dp)
                            .clip(CircleShape).background(toolbarSurface)
                            .border(1.dp, palette.border.copy(alpha = .6f), CircleShape),
                        contentAlignment = Alignment.Center,
                    ) { cell(tool, chip - 4f) }
                }
            }
            place(tools.take(10), outerR, 42f)
            place(tools.drop(10), innerR, 38f)
            Box(
                Modifier.align(Alignment.BottomCenter).padding(bottom = (6 * scale).dp).size((46 * scale).dp)
                    .clip(CircleShape).background(palette.accent)
                    .border(2.dp, palette.border.copy(alpha = .5f), CircleShape),
                contentAlignment = Alignment.Center,
            ) {
                ThemeText(
                    "×", fontSize = (20 * scale).sp, color = palette.card.onAccent ?: palette.ink,
                    backgroundForOutline = palette.accent, chosenOutline = palette.outlineColor ?: palette.accentDark,
                    outlineEnabledOverride = outlineEnabled, forceOutline = true,
                )
            }
        }
        ToolbarStyle.DRAG -> Box(Modifier.fillMaxWidth().height((104 * scale).dp)) {
            Box(
                Modifier.align(Alignment.BottomCenter)
                    .padding(horizontal = (26 * scale).dp, vertical = (14 * scale).dp)
                    .fillMaxWidth().clip(RoundedCornerShape(50.dp)).background(toolbarSurface),
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(Modifier.size(width = (30 * scale).dp, height = (48 * scale).dp), contentAlignment = Alignment.Center) {
                        ThemeText(
                            "⠿", fontSize = (17 * scale).sp, color = ink,
                            backgroundForOutline = ground, chosenOutline = palette.outlineColor ?: palette.accentDark,
                            outlineEnabledOverride = outlineEnabled, forceOutline = true,
                        )
                    }
                    Box(Modifier.weight(1f)) { scrollRow(tools) }
                }
            }
        }
        else -> Column(Modifier.fillMaxWidth().background(toolbarSurface)) {
            Box(Modifier.fillMaxWidth().height(1.dp).background(palette.border))
            scrollRow(tools)
        }
    }
}

/**
 * The reader-menu preview: the real top-right menu items in the menu surface —
 * 上下滑动 capped at five visible items with a scroll thumb, 全显 with every item shown.
 */
@Composable
private fun ReaderMenuPreview(
    style: ReaderMenuStyle,
    palette: CangxiaPaletteOption,
    scale: Float,
    menuSurface: Color,
    grounds: List<Color>,
    ink: Color,
    fontFamily: androidx.compose.ui.text.font.FontFamily,
    outlineEnabled: Boolean,
    modifier: Modifier = Modifier,
) {
    val items = listOf(
        R.string.search, R.string.reader_settings_title, R.string.note_info,
        R.string.note_reminder_set, R.string.pin_note, R.string.share_card,
        R.string.export_menu, R.string.note_lock_set, R.string.copy_all_text,
        R.string.delete_this_letter,
    )
    val full = style == ReaderMenuStyle.FULL
    Box(
        modifier.width((152 * scale).dp)
            .clip(RoundedCornerShape((12 * scale).dp)).background(menuSurface)
            .border(1.dp, palette.border, RoundedCornerShape((12 * scale).dp)),
    ) {
        Column(Modifier.padding(vertical = (6 * scale).dp)) {
            val shown = if (full) items else items.take(6)
            shown.forEachIndexed { index, labelRes ->
                val clipped = !full && index == 5
                Box(
                    Modifier.fillMaxWidth()
                        .height(if (clipped) (15 * scale).dp else if (full) (18.5f * scale).dp else (30 * scale).dp)
                        .clip(RoundedCornerShape(0.dp))
                        .padding(horizontal = (14 * scale).dp),
                    contentAlignment = Alignment.CenterStart,
                ) {
                    ThemeText(
                        tr(labelRes), fontSize = ((if (full) 11.5f else 13f) * scale).sp, color = ink,
                        fontFamily = fontFamily, maxLines = 1,
                        backgroundsForOutline = grounds,
                        chosenOutline = palette.outlineColor ?: palette.accentDark,
                        outlineEnabledOverride = outlineEnabled, forceOutline = true,
                    )
                }
            }
        }
        if (!full) {
            // Scroll thumb: five of ten items visible, slide for the rest.
            Box(
                Modifier.align(Alignment.CenterEnd).padding(end = (4 * scale).dp)
                    .width((3.5f * scale).dp).height((72 * scale).dp)
                    .clip(RoundedCornerShape(50.dp)).background(palette.accent),
            )
        }
    }
}
