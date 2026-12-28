package com.zilo1002.cangxia.ui.editor

import androidx.compose.ui.graphics.Color
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.ui.platform.LocalDensity
import com.zilo1002.cangxia.util.tr
import com.zilo1002.cangxia.ui.theme.CangxiaMuted

import android.net.Uri
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.outlined.Palette
import androidx.compose.material.icons.outlined.Visibility
import com.zilo1002.cangxia.ui.theme.LighthouseMint
import androidx.compose.ui.unit.sp
import com.zilo1002.cangxia.R
import com.zilo1002.cangxia.ui.editor.features.MediaPickerButton
import com.zilo1002.cangxia.ui.editor.features.moodEmoji
import com.zilo1002.cangxia.ui.theme.CangxiaAccentDark
import com.zilo1002.cangxia.ui.theme.CangxiaBorder
import com.zilo1002.cangxia.ui.theme.CangxiaInk
import com.zilo1002.cangxia.ui.theme.CangxiaPaper
import com.zilo1002.cangxia.ui.theme.CangxiaPalettes
import com.zilo1002.cangxia.ui.theme.isPaperMinimal
import com.zilo1002.cangxia.ui.theme.OutlinedThemeIcon
import com.zilo1002.cangxia.ui.theme.ThemeText
import com.zilo1002.cangxia.ui.theme.themeEditorToolbarSurfaceColor
import com.zilo1002.cangxia.ui.theme.isLighthouseLetter
import com.zilo1002.cangxia.ui.theme.isChristmasB
import com.zilo1002.cangxia.ui.theme.isSunsetPostbox
import com.zilo1002.cangxia.ui.theme.LighthouseSaveBg
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.draw.clip


/** Editor top bar: back, title, mood, preview, eye protection and save. */
@Composable
internal fun EditorTopBar(
    isEditing: Boolean,
    mood: String,
    eyeProtection: Boolean,
    onBack: () -> Unit,
    onMoodClick: () -> Unit,
    onPreviewClick: () -> Unit,
    onToggleEyeProtection: () -> Unit,
    onSave: () -> Unit,
    /** 1.6.8: the ⋮ menu offers to drop the title (or bring it back). */
    showTitle: Boolean = true,
    onToggleTitle: () -> Unit = {},
    /** 2.5.5.8: the ⋮ menu also offers switching this letter's warehouse. */
    onSwitchWarehouse: () -> Unit = {},
    /** 1.6.4: icon and title colour; over an uploaded picture it follows the picture (light or ink). */
    contentColor: Color = CangxiaInk,
    /** 2.4.9.8: 顶栏实际底色——标题/保存文字看不清时自动翻色显示，图标原色看不清时细描边。照片时传 scrim 近似色。 */
    background: Color = CangxiaPaper,
    modifier: Modifier = Modifier,
    /** 2.5.5.8: 深海灯塔信 / 落日邮筒 / 夜雪松金（非照片）按设计稿排顶栏。 */
    sceneChrome: Boolean = false,
    /** 2.5.5.8: 落日邮筒顶栏调色盘（打开信纸背景）。 */
    onPalette: () -> Unit = {},
) {
    // 2.4.9.7 方案 A: 纸笺极简时顶栏只留返回与焦糖「完成」，其余动作收进右上角菜单（不丢入口）。
    val paperMinimal = CangxiaPalettes.current.isPaperMinimal
    // 2.5.1.4: 编辑页顶栏是界面外表面（非笔记内容），主题字体不再按底色翻色，原样显示;
    // 图标细描边仍按 background 判定（OutlinedThemeIcon），不受影响。
    val displayContentColor = contentColor
    val saveColor = if (paperMinimal) CangxiaPalettes.current.accent else CangxiaAccentDark
    // 2.5.5.4: B/D 全局主题 Save 按图改胶囊——B深珊瑚白字（达对比）、D焦橙白字（效果图大胶囊）。
    val sceneSavePalette = CangxiaPalettes.current
    val sceneSaveBg: Color? = when {
        sceneSavePalette.isLighthouseLetter -> LighthouseSaveBg
        sceneSavePalette.isSunsetPostbox -> sceneSavePalette.accent
        // 2.5.5.5 圣诞最终组合版：Save 金胶囊（效果图编辑页金色 Save），配深字见下方文字色。
        sceneSavePalette.isChristmasB -> sceneSavePalette.accent
        else -> null
    }
    // 2.5.5.8 设计稿顶栏：灯塔 ✕ / 薄荷眼睛 / 珊瑚 Save 胶囊；落日 返回 / 调色盘 / ⋮（Save 在底部宽钮）；
    // 圣诞 返回 / 居中「写信」/ 保存字。心情、护眼等收进 ⋮ 菜单，入口不丢。
    val sceneLighthouse = sceneChrome && sceneSavePalette.isLighthouseLetter
    val sceneSunset = sceneChrome && sceneSavePalette.isSunsetPostbox
    val sceneChristmas = sceneChrome && sceneSavePalette.isChristmasB
    val sceneAny = sceneLighthouse || sceneSunset || sceneChristmas
    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 8.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        IconButton(onClick = onBack) {
            OutlinedThemeIcon(
                if (sceneLighthouse) Icons.Default.Close else Icons.Default.ArrowBack,
                contentDescription = stringResource(R.string.back),
                tint = contentColor,
                background = background,
            )
        }
        if (sceneChristmas) ThemeText(
            text = stringResource(if (isEditing) R.string.edit else R.string.create_note),
            style = MaterialTheme.typography.titleLarge,
            color = displayContentColor,
            backgroundForOutline = background,
            chosenOutline = CangxiaPalettes.current.outlineColor,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            textAlign = androidx.compose.ui.text.style.TextAlign.Center,
            modifier = Modifier.weight(1f),
        )
        if (!paperMinimal && !sceneAny) ThemeText(
            text = if (isEditing) {
                stringResource(R.string.edit)
            } else {
                stringResource(R.string.create_note)
            },
            style = MaterialTheme.typography.titleLarge,
            color = displayContentColor,
            backgroundForOutline = background,
            chosenOutline = CangxiaPalettes.current.outlineColor,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f, fill = false),
        )
        if (!sceneChristmas) Spacer(modifier = Modifier.weight(1f))
        if (sceneLighthouse) {
            IconButton(onClick = onPreviewClick) {
                OutlinedThemeIcon(Icons.Outlined.Visibility, contentDescription = tr(R.string.preview_saved_look), tint = LighthouseMint, background = background)
            }
        }
        if (sceneSunset) {
            IconButton(onClick = onPalette) {
                OutlinedThemeIcon(Icons.Outlined.Palette, contentDescription = tr(R.string.tool_background), tint = contentColor, background = background)
            }
        }
        if (!paperMinimal && !sceneAny) {
        val moodIcon = moodEmoji(mood)
        if (moodIcon.isNotEmpty()) {
            Text(
                text = moodIcon,
                fontSize = 24.sp,
                modifier = Modifier
                    .clickable(onClick = onMoodClick)
                    .padding(8.dp),
            )
        } else {
            IconButton(onClick = onMoodClick) {
                OutlinedThemeIcon(
                    EditorActionIcons.mood,
                    contentDescription = stringResource(R.string.m2_mood_button),
                    tint = contentColor,
                    background = background,
                )
            }
        }
        IconButton(onClick = onPreviewClick) {
            OutlinedThemeIcon(EditorActionIcons.preview, contentDescription = tr(R.string.preview_saved_look), tint = contentColor, background = background)
        }
        IconButton(onClick = onToggleEyeProtection) {
            OutlinedThemeIcon(
                EditorActionIcons.eyeProtection(eyeProtection),
                contentDescription = stringResource(R.string.eye_protection),
                tint = contentColor,
                background = background,
            )
        }
        }
        if (!sceneSunset) TextButton(
            onClick = onSave,
            modifier = if (sceneSaveBg != null && !sceneChristmas) Modifier.clip(RoundedCornerShape(50.dp)).background(sceneSaveBg) else Modifier,
        ) {
            ThemeText(
                text = stringResource(if (paperMinimal) R.string.done else R.string.save),
                style = MaterialTheme.typography.titleMedium,
                color = when {
                    sceneChristmas -> displayContentColor
                    sceneSavePalette.isChristmasB && sceneSaveBg != null -> sceneSavePalette.card.onAccent ?: Color.White
                    sceneSaveBg != null -> Color.White
                    else -> saveColor
                },
                backgroundForOutline = if (sceneChristmas) background else sceneSaveBg ?: background,
                chosenOutline = CangxiaPalettes.current.outlineColor,
            )
        }
        var menuOpen by androidx.compose.runtime.remember { androidx.compose.runtime.mutableStateOf(false) }
        Box {
            IconButton(onClick = { menuOpen = true }) {
                OutlinedThemeIcon(Icons.Default.MoreVert, contentDescription = tr(R.string.media_tool_more), tint = contentColor, background = background)
            }
            // 2.5.5.9 三套场景主题：⋮ 菜单落弹窗统一面板色与描边，菜单项跟主题字色。
            val menuSurface = com.zilo1002.cangxia.ui.theme.scenePopupPanelColor()
                ?: com.zilo1002.cangxia.ui.theme.themeMenuSurfaceColor(com.zilo1002.cangxia.ui.theme.CangxiaPalettes.current)
            com.zilo1002.cangxia.ui.theme.ScenePopupTheme {
            androidx.compose.material3.DropdownMenu(expanded = menuOpen, onDismissRequest = { menuOpen = false },
                                containerColor = menuSurface,
                                tonalElevation = 0.dp,
                                border = com.zilo1002.cangxia.ui.theme.scenePopupBorder(),
                    ) {
                // 纸笺极简：顶栏上收起的心情 / 预览保存效果 / 护眼都收进这张现有菜单，入口不丢。
                // 2.5.5.8 三套场景主题同样收进来（灯塔顶栏已有眼睛预览，菜单里不重复）。
                if (paperMinimal || sceneAny) {
                    androidx.compose.material3.DropdownMenuItem(
                        text = { ThemeText(stringResource(R.string.m2_mood_button), backgroundForOutline = menuSurface, chosenOutline = CangxiaPalettes.current.outlineColor) },
                        onClick = { menuOpen = false; onMoodClick() },
                    )
                    if (!sceneLighthouse) androidx.compose.material3.DropdownMenuItem(
                        text = { ThemeText(tr(R.string.preview_saved_look), backgroundForOutline = menuSurface, chosenOutline = CangxiaPalettes.current.outlineColor) },
                        onClick = { menuOpen = false; onPreviewClick() },
                    )
                    androidx.compose.material3.DropdownMenuItem(
                        text = { ThemeText(stringResource(R.string.eye_protection), backgroundForOutline = menuSurface, chosenOutline = CangxiaPalettes.current.outlineColor) },
                        onClick = { menuOpen = false; onToggleEyeProtection() },
                    )
                }
                androidx.compose.material3.DropdownMenuItem(
                    text = { ThemeText(stringResource(if (showTitle) R.string.editor_remove_title else R.string.editor_add_title), backgroundForOutline = menuSurface, chosenOutline = CangxiaPalettes.current.outlineColor) },
                    onClick = { menuOpen = false; onToggleTitle() },
                )
                androidx.compose.material3.DropdownMenuItem(
                    text = { ThemeText(stringResource(R.string.editor_switch_warehouse), backgroundForOutline = com.zilo1002.cangxia.ui.theme.themeMenuSurfaceColor(com.zilo1002.cangxia.ui.theme.CangxiaPalettes.current), chosenOutline = CangxiaPalettes.current.outlineColor) },
                    onClick = { menuOpen = false; onSwitchWarehouse() },
                )
            }
            }
        }
    }
}

/** Editor bottom toolbar. Each tool opens its sheet through [onOpenSheet] with the sheet key. */
/**
 * Bottom padding for the editor toolbar: the IME inset (animated by the system) plus a fixed
 * navigation-bar reserve. The old navigationBars.union(ime) snapped at the crossover point
 * (IME shrinking past the nav bar, or the inset reporting 0 in one step on return / keyboard
 * exit), which made the toolbar jump; a sum only ever follows the IME animation.
 */
@Composable
private fun Modifier.toolbarBottomPadding(): Modifier {
    val density = LocalDensity.current
    val imeBottom = WindowInsets.ime.getBottom(density)
    val navBottom = WindowInsets.navigationBars.getBottom(density)
    // max(ime, nav) is where the bar belongs; animating toward it over 90ms absorbs the
    // one-frame inset snap some OEMs report at keyboard exit / app-switch return, without
    // leaving a nav-bar-sized gap floating above the keyboard.
    val target = maxOf(imeBottom, navBottom)
    val animated by androidx.compose.animation.core.animateIntAsState(
        targetValue = target,
        animationSpec = androidx.compose.animation.core.tween(90),
        label = "toolbarBottomPadding",
    )
    return this.padding(bottom = with(density) { animated.toDp() })
}

@Composable
internal fun EditorToolbar(
    onVoice: () -> Unit,
    onMediaPicked: (List<Uri>) -> Unit,
    onToggleTags: () -> Unit,
    onOpenSheet: (String) -> Unit,
    photoPalette: com.zilo1002.cangxia.ui.photo.PhotoPalette? = null,
    canUndo: Boolean = false,
    canRedo: Boolean = false,
    onUndo: () -> Unit = {},
    onRedo: () -> Unit = {},
    /** 2.2.0 换模板 (null hides the button). */
    onChangeTemplate: (() -> Unit)? = null,
    /** 2.5.2.8: 标签工具的选中态（四套全局主题键帽用）。 */
    tagsActive: Boolean = false,
    /** 2.5.5.8: 三套场景主题（非照片）按设计稿排底栏：设计稿那几样工具等宽排在最前，其余工具向右滑出。 */
    sceneChrome: Boolean = false,
    /** 2.5.5.8: 落日邮筒底部焦橙宽 Save 钮。 */
    onSave: () -> Unit = {},
) {
    val scenePalette = CangxiaPalettes.current
    if (sceneChrome && photoPalette == null && (scenePalette.isLighthouseLetter || scenePalette.isSunsetPostbox || scenePalette.isChristmasB)) {
        SceneEditorToolbar(
            onVoice = onVoice, onMediaPicked = onMediaPicked, onToggleTags = onToggleTags, onOpenSheet = onOpenSheet,
            canUndo = canUndo, canRedo = canRedo, onUndo = onUndo, onRedo = onRedo, onChangeTemplate = onChangeTemplate,
            tagsActive = tagsActive, onSave = onSave,
        )
        return
    }
    // 1.6.5: over an uploaded picture the bar is a translucent scrim (not an opaque slab) and its tint is
    // painted under the gesture / navigation bar too, so the picture still reads as full screen.
    val tint = photoPalette?.text ?: CangxiaInk
    val detailTint = editorToolbarDetailTint(CangxiaPalettes.current, photoPalette?.text)
    // The same global card material/color setting drives cards, menus and this toolbar surface.
    // Background is painted before the icons/text so translucent glass never veils its content.
    val toolbarBackground = themeEditorToolbarSurfaceColor(CangxiaPalettes.current)
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .background(toolbarBackground)
            // Edge to edge (uploaded picture) the bar keeps clear of the navigation bar; otherwise these are zero.
            .toolbarBottomPadding(),
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(1.dp)
                .background(if (photoPalette != null) tint.copy(alpha = .18f) else CangxiaBorder),
        )
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState())
                .padding(vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            // 1.8.9: 上一步 / 下一步, grey when there is nothing to undo / redo.
            EditorToolButton(
                glyph = EditorToolGlyph.UNDO,
                label = tr(R.string.tool_undo),
                onClick = onUndo,
                tint = tint,
                detailTint = detailTint,
                background = toolbarBackground,
                enabled = canUndo,
            )
            EditorToolButton(
                glyph = EditorToolGlyph.REDO,
                label = tr(R.string.tool_redo),
                onClick = onRedo,
                tint = tint,
                detailTint = detailTint,
                background = toolbarBackground,
                enabled = canRedo,
            )
            EditorToolButton(
                glyph = EditorToolGlyph.VOICE,
                label = stringResource(R.string.m2_tool_voice),
                onClick = onVoice,
                tint = tint,
                detailTint = detailTint,
                background = toolbarBackground,
            )
            EditorToolButton(
                glyph = EditorToolGlyph.DRAW,
                label = stringResource(R.string.m2_tool_draw),
                onClick = { onOpenSheet("drawChooser") },
                tint = tint,
                detailTint = detailTint,
                background = toolbarBackground,
            )
            // The photo/video picker owns its own launcher, so the
            // button itself is the toolbar item (not a plain icon).
            MediaPickerButton(onPicked = onMediaPicked, tint = tint, detailTint = detailTint, background = toolbarBackground, labelColor = if (photoPalette != null) photoPalette.muted else CangxiaMuted)
            if (onChangeTemplate != null) EditorToolButton(
                glyph = EditorToolGlyph.TEMPLATE,
                label = tr(R.string.tool_change_template),
                onClick = onChangeTemplate,
                tint = tint,
                detailTint = detailTint,
                background = toolbarBackground,
            )
            EditorToolButton(
                glyph = EditorToolGlyph.BACKGROUND,
                label = tr(R.string.tool_background),
                onClick = { onOpenSheet("noteBackground") },
                tint = tint,
                detailTint = detailTint,
                background = toolbarBackground,
            )
            EditorToolButton(
                glyph = EditorToolGlyph.PAPER,
                label = tr(R.string.tool_paper),
                onClick = { onOpenSheet("paper") },
                tint = tint,
                detailTint = detailTint,
                background = toolbarBackground,
            )
            EditorToolButton(
                glyph = EditorToolGlyph.FOLD,
                label = tr(R.string.tool_fold),
                onClick = { onOpenSheet("fold") },
                tint = tint,
                detailTint = detailTint,
                background = toolbarBackground,
            )
            EditorToolButton(
                glyph = EditorToolGlyph.BULLET,
                label = stringResource(R.string.m2_tool_bullet),
                onClick = { onOpenSheet("bullet") },
                tint = tint,
                detailTint = detailTint,
                background = toolbarBackground,
            )
            EditorToolButton(
                glyph = EditorToolGlyph.EMOJI,
                label = stringResource(R.string.m2_tool_emoji),
                onClick = { onOpenSheet("emoji") },
                tint = tint,
                detailTint = detailTint,
                background = toolbarBackground,
            )
            EditorToolButton(
                glyph = EditorToolGlyph.DIVIDER,
                label = tr(R.string.tool_divider),
                onClick = { onOpenSheet("divider") },
                tint = tint,
                detailTint = detailTint,
                background = toolbarBackground,
            )
            EditorToolButton(
                glyph = EditorToolGlyph.TABLE,
                label = tr(R.string.table_insert),
                onClick = { onOpenSheet("table") },
                tint = tint,
                detailTint = detailTint,
                background = toolbarBackground,
            )
            EditorToolButton(
                glyph = EditorToolGlyph.TAG,
                label = stringResource(R.string.m2_tool_tag),
                onClick = onToggleTags,
                active = tagsActive,
                tint = tint,
                detailTint = detailTint,
                background = toolbarBackground,
            )
            EditorToolButton(
                glyph = EditorToolGlyph.FONT,
                label = stringResource(R.string.m2_tool_font),
                onClick = { onOpenSheet("font") },
                tint = tint,
                detailTint = detailTint,
                background = toolbarBackground,
            )
            // 2.0.0 段落, right of 字体.
            EditorToolButton(
                glyph = EditorToolGlyph.PARAGRAPH,
                label = tr(R.string.para_title),
                onClick = { onOpenSheet("paragraph") },
                tint = tint,
                detailTint = detailTint,
                background = toolbarBackground,
            )
            EditorToolButton(
                glyph = EditorToolGlyph.STICKER,
                label = stringResource(R.string.m2_tool_sticker),
                onClick = { onOpenSheet("sticker") },
                tint = tint,
                detailTint = detailTint,
                background = toolbarBackground,
            )
        }
    }
}


/** 2.5.5.9 场景底栏的一格工具。 */
private data class SceneBarTool(val glyph: SceneToolGlyph, val label: String, val onClick: () -> Unit, val enabled: Boolean = true, val active: Boolean = false)

/**
 * 2.5.5.8 三套场景主题编辑底栏（按设计稿）：
 * 深海灯塔信——浮起的深蓝圆角托盘，Aa / 图片 / 笑脸奶油色、调色盘薄荷色，竖细线分隔，不带字；
 * 落日邮筒——奶油底栏 Aa / 列表 / 图片（酒红棕细线），下面一条焦橙宽 Save 钮白字；
 * 夜雪松金——深松绿托盘金色顶线，铃铛 / 星 / 插入 / 装饰 / 礼物 五个金色细线图标带字。
 * 设计稿那几样等宽铺满一屏；其余原有工具（撤销、语音、画图、模板、纸张、标签、段落……）接在后面向右滑出，功能不丢。
 */
@Composable
private fun SceneEditorToolbar(
    onVoice: () -> Unit,
    onMediaPicked: (List<Uri>) -> Unit,
    onToggleTags: () -> Unit,
    onOpenSheet: (String) -> Unit,
    canUndo: Boolean,
    canRedo: Boolean,
    onUndo: () -> Unit,
    onRedo: () -> Unit,
    onChangeTemplate: (() -> Unit)?,
    tagsActive: Boolean,
    onSave: () -> Unit,
) {
    val palette = CangxiaPalettes.current
    val lighthouse = palette.isLighthouseLetter
    val sunset = palette.isSunsetPostbox
    val trayColor = when {
        lighthouse -> Color(0xFF1C2C52)
        else -> themeEditorToolbarSurfaceColor(palette)
    }
    val ink = when {
        palette.isChristmasB -> palette.effectiveBackdropInk
        else -> palette.ink
    }
    val leadInk = if (palette.isChristmasB) palette.accent else ink
    val launcher = androidx.activity.compose.rememberLauncherForActivityResult(
        androidx.activity.result.contract.ActivityResultContracts.PickMultipleVisualMedia(maxItems = 5),
    ) { uris -> if (uris.isNotEmpty()) onMediaPicked(uris) }
    val pickMedia = {
        launcher.launch(androidx.activity.result.PickVisualMediaRequest(androidx.activity.result.contract.ActivityResultContracts.PickVisualMedia.ImageAndVideo))
    }
    data class Lead(val glyph: SceneToolGlyph, val label: String, val tint: Color, val onClick: () -> Unit)
    val leads: List<Lead> = when {
        lighthouse -> listOf(
            Lead(SceneToolGlyph.AA, stringResource(R.string.m2_tool_font), ink) { onOpenSheet("font") },
            Lead(SceneToolGlyph.IMAGE, tr(R.string.media_library), ink, pickMedia),
            Lead(SceneToolGlyph.SMILE, stringResource(R.string.m2_tool_emoji), ink) { onOpenSheet("emoji") },
            Lead(SceneToolGlyph.PALETTE, tr(R.string.tool_background), LighthouseMint) { onOpenSheet("noteBackground") },
        )
        sunset -> listOf(
            Lead(SceneToolGlyph.AA, stringResource(R.string.m2_tool_font), ink) { onOpenSheet("font") },
            Lead(SceneToolGlyph.LIST, stringResource(R.string.m2_tool_bullet), ink) { onOpenSheet("bullet") },
            Lead(SceneToolGlyph.IMAGE, tr(R.string.media_library), ink, pickMedia),
        )
        else -> listOf(
            Lead(SceneToolGlyph.BELL, stringResource(R.string.m2_tool_voice), leadInk, onVoice),
            Lead(SceneToolGlyph.STAR, stringResource(R.string.m2_tool_emoji), leadInk) { onOpenSheet("emoji") },
            Lead(SceneToolGlyph.BAUBLE, tr(R.string.draw_insert), leadInk, pickMedia),
            Lead(SceneToolGlyph.HOLLY, tr(R.string.tool_decorate), leadInk) { onOpenSheet("sticker") },
            Lead(SceneToolGlyph.GIFT, tr(R.string.tool_paper), leadInk) { onOpenSheet("paper") },
        )
    }
    val showLabels = palette.isChristmasB
    val outer = if (lighthouse) palette.background else trayColor
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .background(outer)
            .toolbarBottomPadding(),
    ) {
        if (!lighthouse) Box(Modifier.fillMaxWidth().height(1.dp).background(if (palette.isChristmasB) palette.accent.copy(alpha = .7f) else CangxiaBorder))
        androidx.compose.foundation.layout.BoxWithConstraints(
            Modifier
                .fillMaxWidth()
                .then(if (lighthouse) Modifier.padding(horizontal = 14.dp, vertical = 8.dp).clip(RoundedCornerShape(22.dp)).background(trayColor) else Modifier),
        ) {
            val leadWidth = maxWidth / leads.size
            Row(
                modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()).padding(vertical = if (showLabels) 4.dp else 6.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                // 2.5.5.9 设计稿那几样之后的原有工具也按同一笔法补画字形、同宽同分隔，整条滑起来是一条连续的设计稿底栏。
                val isXmas = palette.isChristmasB
                val detailTint = when {
                    lighthouse -> LighthouseMint
                    isXmas -> palette.accent
                    else -> ink
                }
                val activeTint = palette.accent
                val more = buildList {
                    add(SceneBarTool(SceneToolGlyph.UNDO, tr(R.string.tool_undo), onUndo, enabled = canUndo))
                    add(SceneBarTool(SceneToolGlyph.REDO, tr(R.string.tool_redo), onRedo, enabled = canRedo))
                    if (!isXmas) add(SceneBarTool(SceneToolGlyph.MIC, stringResource(R.string.m2_tool_voice), onVoice))
                    add(SceneBarTool(SceneToolGlyph.PEN, stringResource(R.string.m2_tool_draw), { onOpenSheet("drawChooser") }))
                    if (onChangeTemplate != null) add(SceneBarTool(if (isXmas) SceneToolGlyph.WREATH else SceneToolGlyph.LAYOUT, tr(R.string.tool_change_template), onChangeTemplate))
                    if (!lighthouse) add(SceneBarTool(if (isXmas) SceneToolGlyph.TREE else SceneToolGlyph.DROP, tr(R.string.tool_background), { onOpenSheet("noteBackground") }))
                    if (!isXmas) add(SceneBarTool(SceneToolGlyph.SHEET, tr(R.string.tool_paper), { onOpenSheet("paper") }))
                    add(SceneBarTool(SceneToolGlyph.FOLD, tr(R.string.tool_fold), { onOpenSheet("fold") }))
                    if (!sunset) add(SceneBarTool(SceneToolGlyph.LIST, stringResource(R.string.m2_tool_bullet), { onOpenSheet("bullet") }))
                    if (sunset) add(SceneBarTool(SceneToolGlyph.SMILE, stringResource(R.string.m2_tool_emoji), { onOpenSheet("emoji") }))
                    add(SceneBarTool(if (isXmas) SceneToolGlyph.GARLAND else SceneToolGlyph.DIVIDER, tr(R.string.tool_divider), { onOpenSheet("divider") }))
                    add(SceneBarTool(SceneToolGlyph.TABLE, tr(R.string.table_insert), { onOpenSheet("table") }))
                    add(SceneBarTool(SceneToolGlyph.TAG, stringResource(R.string.m2_tool_tag), onToggleTags, active = tagsActive))
                    if (isXmas) add(SceneBarTool(SceneToolGlyph.AA, stringResource(R.string.m2_tool_font), { onOpenSheet("font") }))
                    add(SceneBarTool(SceneToolGlyph.PILCROW, tr(R.string.para_title), { onOpenSheet("paragraph") }))
                    if (!isXmas) add(SceneBarTool(SceneToolGlyph.SPARKLE, stringResource(R.string.m2_tool_sticker), { onOpenSheet("sticker") }))
                }
                val all = leads.map { SceneBarTool(it.glyph, it.label, it.onClick) to it.tint } + more.map { it to (if (isXmas) palette.accent else ink) }
                all.forEachIndexed { index, (tool, tint) ->
                    Box(Modifier.width(leadWidth), contentAlignment = Alignment.Center) {
                        SceneLeadToolButton(
                            glyph = tool.glyph, label = tool.label, ink = tint,
                            detail = if (isXmas) palette.accent else if (index < leads.size) tint else detailTint,
                            showLabel = showLabels, onClick = tool.onClick, enabled = tool.enabled,
                            activeColor = if (tool.active) activeTint else null,
                            labelColor = if (isXmas) palette.accent else tint,
                        )
                        if (index > 0 && !isXmas) Box(
                            Modifier.align(Alignment.CenterStart).width(1.dp).height(22.dp)
                                .background(ink.copy(alpha = if (lighthouse) .18f else .28f)),
                        )
                    }
                }
            }
        }
        if (sunset) {
            androidx.compose.material3.Button(
                onClick = onSave,
                shape = RoundedCornerShape(24.dp),
                colors = androidx.compose.material3.ButtonDefaults.buttonColors(containerColor = palette.accent, contentColor = Color.White),
                modifier = Modifier.fillMaxWidth().padding(start = 16.dp, end = 16.dp, bottom = 10.dp).height(46.dp),
            ) {
                ThemeText(stringResource(R.string.save), style = MaterialTheme.typography.titleMedium, color = Color.White, backgroundForOutline = palette.accent)
            }
        }
    }
}
