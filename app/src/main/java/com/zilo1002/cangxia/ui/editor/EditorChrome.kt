package com.zilo1002.cangxia.ui.editor

import androidx.compose.ui.graphics.Color
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.union
import androidx.compose.foundation.layout.windowInsetsPadding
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
    /** 1.6.4: icon and title colour; over an uploaded picture it follows the picture (light or ink). */
    contentColor: Color = CangxiaInk,
    modifier: Modifier = Modifier,
) {
    // 2.4.9.7 方案 A: 纸笺极简时顶栏只留返回与焦糖「完成」，其余动作收进右上角菜单（不丢入口）。
    val paperMinimal = CangxiaPalettes.current.isPaperMinimal
    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 8.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        IconButton(onClick = onBack) {
            Icon(
                Icons.Default.ArrowBack,
                contentDescription = stringResource(R.string.back),
                tint = contentColor,
            )
        }
        if (!paperMinimal) Text(
            text = if (isEditing) {
                stringResource(R.string.edit)
            } else {
                stringResource(R.string.create_note)
            },
            style = MaterialTheme.typography.titleLarge,
            color = contentColor,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f, fill = false),
        )
        Spacer(modifier = Modifier.weight(1f))
        if (!paperMinimal) {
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
                Icon(
                    EditorActionIcons.mood,
                    contentDescription = stringResource(R.string.m2_mood_button),
                    tint = contentColor,
                )
            }
        }
        IconButton(onClick = onPreviewClick) {
            Icon(EditorActionIcons.preview, contentDescription = tr(R.string.preview_saved_look), tint = contentColor)
        }
        IconButton(onClick = onToggleEyeProtection) {
            Icon(
                EditorActionIcons.eyeProtection(eyeProtection),
                contentDescription = stringResource(R.string.eye_protection),
                tint = contentColor,
            )
        }
        }
        TextButton(onClick = onSave) {
            Text(
                text = stringResource(if (paperMinimal) R.string.done else R.string.save),
                style = MaterialTheme.typography.titleMedium,
                color = if (paperMinimal) CangxiaPalettes.current.accent else CangxiaAccentDark,
            )
        }
        var menuOpen by androidx.compose.runtime.remember { androidx.compose.runtime.mutableStateOf(false) }
        Box {
            IconButton(onClick = { menuOpen = true }) {
                Icon(Icons.Default.MoreVert, contentDescription = tr(R.string.media_tool_more), tint = contentColor)
            }
            androidx.compose.material3.DropdownMenu(expanded = menuOpen, onDismissRequest = { menuOpen = false }) {
                // 纸笺极简：顶栏上收起的心情 / 预览保存效果 / 护眼都收进这张现有菜单，入口不丢。
                if (paperMinimal) {
                    androidx.compose.material3.DropdownMenuItem(
                        text = { Text(stringResource(R.string.m2_mood_button)) },
                        onClick = { menuOpen = false; onMoodClick() },
                    )
                    androidx.compose.material3.DropdownMenuItem(
                        text = { Text(tr(R.string.preview_saved_look)) },
                        onClick = { menuOpen = false; onPreviewClick() },
                    )
                    androidx.compose.material3.DropdownMenuItem(
                        text = { Text(stringResource(R.string.eye_protection)) },
                        onClick = { menuOpen = false; onToggleEyeProtection() },
                    )
                }
                androidx.compose.material3.DropdownMenuItem(
                    text = { Text(stringResource(if (showTitle) R.string.editor_remove_title else R.string.editor_add_title)) },
                    onClick = { menuOpen = false; onToggleTitle() },
                )
            }
        }
    }
}

/** Editor bottom toolbar. Each tool opens its sheet through [onOpenSheet] with the sheet key. */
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
) {
    // 1.6.5: over an uploaded picture the bar is a translucent scrim (not an opaque slab) and its tint is
    // painted under the gesture / navigation bar too, so the picture still reads as full screen.
    val tint = photoPalette?.text ?: CangxiaInk
    val detailTint = editorToolbarDetailTint(CangxiaPalettes.current, photoPalette?.text)
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .background(if (photoPalette != null) com.zilo1002.cangxia.ui.photo.toolbarScrimOver(photoPalette) else CangxiaPaper)
            // Edge to edge (uploaded picture) the bar keeps clear of the navigation bar; otherwise these are zero.
            .windowInsetsPadding(WindowInsets.navigationBars.union(WindowInsets.ime)),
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
                enabled = canUndo,
            )
            EditorToolButton(
                glyph = EditorToolGlyph.REDO,
                label = tr(R.string.tool_redo),
                onClick = onRedo,
                tint = tint,
                detailTint = detailTint,
                enabled = canRedo,
            )
            EditorToolButton(
                glyph = EditorToolGlyph.VOICE,
                label = stringResource(R.string.m2_tool_voice),
                onClick = onVoice,
                tint = tint,
                detailTint = detailTint,
            )
            EditorToolButton(
                glyph = EditorToolGlyph.DRAW,
                label = stringResource(R.string.m2_tool_draw),
                onClick = { onOpenSheet("drawChooser") },
                tint = tint,
                detailTint = detailTint,
            )
            // The photo/video picker owns its own launcher, so the
            // button itself is the toolbar item (not a plain icon).
            MediaPickerButton(onPicked = onMediaPicked, tint = tint, detailTint = detailTint, labelColor = if (photoPalette != null) photoPalette.muted else CangxiaMuted)
            if (onChangeTemplate != null) EditorToolButton(
                glyph = EditorToolGlyph.TEMPLATE,
                label = tr(R.string.tool_change_template),
                onClick = onChangeTemplate,
                tint = tint,
                detailTint = detailTint,
            )
            EditorToolButton(
                glyph = EditorToolGlyph.BACKGROUND,
                label = tr(R.string.tool_background),
                onClick = { onOpenSheet("noteBackground") },
                tint = tint,
                detailTint = detailTint,
            )
            EditorToolButton(
                glyph = EditorToolGlyph.PAPER,
                label = tr(R.string.tool_paper),
                onClick = { onOpenSheet("paper") },
                tint = tint,
                detailTint = detailTint,
            )
            EditorToolButton(
                glyph = EditorToolGlyph.FOLD,
                label = tr(R.string.tool_fold),
                onClick = { onOpenSheet("fold") },
                tint = tint,
                detailTint = detailTint,
            )
            EditorToolButton(
                glyph = EditorToolGlyph.BULLET,
                label = stringResource(R.string.m2_tool_bullet),
                onClick = { onOpenSheet("bullet") },
                tint = tint,
                detailTint = detailTint,
            )
            EditorToolButton(
                glyph = EditorToolGlyph.EMOJI,
                label = stringResource(R.string.m2_tool_emoji),
                onClick = { onOpenSheet("emoji") },
                tint = tint,
                detailTint = detailTint,
            )
            EditorToolButton(
                glyph = EditorToolGlyph.DIVIDER,
                label = tr(R.string.tool_divider),
                onClick = { onOpenSheet("divider") },
                tint = tint,
                detailTint = detailTint,
            )
            EditorToolButton(
                glyph = EditorToolGlyph.TAG,
                label = stringResource(R.string.m2_tool_tag),
                onClick = onToggleTags,
                tint = tint,
                detailTint = detailTint,
            )
            EditorToolButton(
                glyph = EditorToolGlyph.FONT,
                label = stringResource(R.string.m2_tool_font),
                onClick = { onOpenSheet("font") },
                tint = tint,
                detailTint = detailTint,
            )
            // 2.0.0 段落, right of 字体.
            EditorToolButton(
                glyph = EditorToolGlyph.PARAGRAPH,
                label = tr(R.string.para_title),
                onClick = { onOpenSheet("paragraph") },
                tint = tint,
                detailTint = detailTint,
            )
            EditorToolButton(
                glyph = EditorToolGlyph.STICKER,
                label = stringResource(R.string.m2_tool_sticker),
                onClick = { onOpenSheet("sticker") },
                tint = tint,
                detailTint = detailTint,
            )
        }
    }
}
