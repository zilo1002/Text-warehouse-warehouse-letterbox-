package com.zilo1002.cangxia.ui.editor

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Redo
import androidx.compose.material.icons.automirrored.filled.Undo
import androidx.compose.material.icons.filled.Brush
import androidx.compose.material.icons.filled.EmojiEmotions
import androidx.compose.material.icons.filled.FormatListBulleted
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.Tag
import androidx.compose.material.icons.filled.TextFields
import androidx.compose.material.icons.filled.FormatLineSpacing
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.Preview
import androidx.compose.material.icons.filled.LightMode
import androidx.compose.material.icons.filled.DarkMode
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.SentimentSatisfiedAlt
import androidx.compose.material.icons.filled.Collections
import androidx.compose.material.icons.filled.Videocam
import androidx.compose.material.icons.filled.HorizontalSplit
import androidx.compose.material.icons.filled.LocalOffer
import androidx.compose.material.icons.filled.PhotoLibrary
import androidx.compose.material.icons.filled.Dashboard
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.zilo1002.cangxia.ui.theme.CangxiaInk

/** Unique icons for each editor action; tied to rendered controls so collisions are testable. */
internal object EditorActionIcons {
    val mood = Icons.Default.SentimentSatisfiedAlt
    val preview = Icons.Default.Preview
    fun eyeProtection(enabled: Boolean) = if (enabled) Icons.Default.DarkMode else Icons.Default.LightMode
    val voice = Icons.Default.Mic
    val draw = Icons.Default.Brush
    // 1.8.8: one icon for 媒体库 (was two side by side), and fuller glyphs for 标签 / 分割线 so the bar looks even.
    val media = Icons.Default.PhotoLibrary
    val video = Icons.Default.Videocam
    val background = Icons.Default.Palette
    val paper = Icons.Default.Description
    /** 2.2.0 换模板. */
    val template = Icons.Default.Dashboard
    val fold = Icons.Default.Star
    val bullet = Icons.Default.FormatListBulleted
    val emoji = Icons.Default.EmojiEmotions
    val tag = Icons.Default.LocalOffer
    val font = Icons.Default.TextFields
    val paragraph = Icons.Default.FormatLineSpacing
    val sticker = Icons.Default.AutoAwesome
    val divider = Icons.Default.HorizontalSplit
    val undo = Icons.AutoMirrored.Filled.Undo
    val redo = Icons.AutoMirrored.Filled.Redo

    fun all(eyeProtectionEnabled: Boolean) = listOf(
        mood, preview, eyeProtection(eyeProtectionEnabled), voice, draw, media, video,
        background, paper, fold, bullet, emoji, tag, font, paragraph, sticker, divider, undo, redo,
    )
}

/** One toolbar tool: an icon over a small label, every tool in the same size cell (1.8.8). */
@Composable
internal fun EditorToolButton(
    icon: ImageVector,
    label: String,
    onClick: () -> Unit,
    tint: androidx.compose.ui.graphics.Color = CangxiaInk,
    enabled: Boolean = true,
) {
    // 1.8.9: a tool that can't be used right now (上一步 / 下一步 with nothing to undo or redo) is greyed out.
    val shown = if (enabled) tint else tint.copy(alpha = tint.alpha * .32f)
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier
            .widthIn(min = 56.dp)
            .clickable(enabled = enabled, onClick = onClick)
            .padding(horizontal = 8.dp, vertical = 6.dp),
    ) {
        Icon(
            icon,
            contentDescription = label,
            tint = shown,
            modifier = Modifier.size(24.dp),
        )
        Spacer(modifier = Modifier.height(2.dp))
        Text(
            text = label,
            fontSize = 11.sp,
            color = shown,
            maxLines = 1,
        )
    }
}
