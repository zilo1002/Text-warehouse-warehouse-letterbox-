package com.zilo1002.cangxia.ui.home

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.Image
import androidx.compose.runtime.produceState
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.semantics.contentDescription
import android.graphics.BitmapFactory
import android.media.MediaMetadataRetriever
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.zilo1002.cangxia.R
import com.zilo1002.cangxia.data.Note
import com.zilo1002.cangxia.data.Attachment
import com.zilo1002.cangxia.data.MediaFiles
import com.zilo1002.cangxia.ui.editor.EnvelopeStyle
import com.zilo1002.cangxia.ui.editor.displayName
import com.zilo1002.cangxia.ui.editor.features.moodEmoji
import com.zilo1002.cangxia.ui.theme.CangxiaAccent
import com.zilo1002.cangxia.ui.theme.CangxiaBackground
import com.zilo1002.cangxia.ui.theme.CangxiaBorder
import com.zilo1002.cangxia.ui.theme.CangxiaMuted
import com.zilo1002.cangxia.ui.theme.CangxiaPaper
import com.zilo1002.cangxia.ui.editor.NoteBackgroundImage
import com.zilo1002.cangxia.ui.editor.features.backgroundColors
import com.zilo1002.cangxia.util.formatDateTime
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.font.FontWeight

@Composable
internal fun MediaMiniThumbnail(attachment: Attachment, onClick: () -> Unit) {
    val context = LocalContext.current
    val thumbnail by produceState<ImageBitmap?>(initialValue = null, attachment.path, attachment.kind) {
        value = withContext(Dispatchers.IO) { loadAttachmentThumbnail(context, attachment) }
    }
    Box(Modifier.size(42.dp).clip(RoundedCornerShape(6.dp)).background(CangxiaBackground).clickable(onClick = onClick), contentAlignment = Alignment.Center) {
        thumbnail?.let { Image(bitmap = it, contentDescription = null, modifier = Modifier.fillMaxSize(), contentScale = ContentScale.Crop) }
            ?: Text(if (attachment.kind == "video") "▶" else "✎", color = CangxiaMuted, style = MaterialTheme.typography.labelSmall)
    }
}

internal fun loadAttachmentThumbnail(context: android.content.Context, attachment: Attachment): ImageBitmap? = runCatching {
    val file = MediaFiles.file(context, attachment.path)
    if (!file.isFile) return@runCatching null
    val bitmap = if (attachment.kind == "video") {
        val retriever = MediaMetadataRetriever()
        try {
            retriever.setDataSource(file.absolutePath)
            retriever.getFrameAtTime(0, MediaMetadataRetriever.OPTION_CLOSEST_SYNC)
        } finally {
            retriever.release()
        }
    } else {
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        BitmapFactory.decodeFile(file.absolutePath, bounds)
        var sample = 1
        while (maxOf(bounds.outWidth, bounds.outHeight) / sample > 512) sample *= 2
        BitmapFactory.decodeFile(file.absolutePath, BitmapFactory.Options().apply { inSampleSize = sample })
    }
    bitmap?.asImageBitmap()
}.getOrNull()

@Composable
@OptIn(ExperimentalFoundationApi::class)
internal fun MediaTile(attachment: Attachment, onClick: () -> Unit, onLongClick: () -> Unit, isSelected: Boolean) {
    val context = LocalContext.current
    val thumbnail by produceState<ImageBitmap?>(initialValue = null, attachment.path, attachment.kind) {
        value = withContext(Dispatchers.IO) { loadAttachmentThumbnail(context, attachment) }
    }
    Column(
        modifier = Modifier.width(100.dp).clip(RoundedCornerShape(10.dp))
            .background(CangxiaPaper).border(if (isSelected) 2.dp else 1.dp, if (isSelected) CangxiaAccent else CangxiaBorder, RoundedCornerShape(10.dp))
            .combinedClickable(onClick = onClick, onLongClick = onLongClick).padding(4.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Box(Modifier.fillMaxWidth().height(96.dp).clip(RoundedCornerShape(7.dp)).background(CangxiaBackground), contentAlignment = Alignment.Center) {
            thumbnail?.let { Image(bitmap = it, contentDescription = null, modifier = Modifier.fillMaxSize(), contentScale = ContentScale.Crop) }
                ?: Text(if (attachment.kind == "video") "▶ 视频" else "手绘", color = CangxiaMuted)
            if (attachment.kind == "video") {
                Text("▶", color = Color.White, modifier = Modifier.align(Alignment.Center).background(Color(0x77000000), RoundedCornerShape(20.dp)).padding(horizontal = 8.dp, vertical = 4.dp))
            }
        }
        Text(when (attachment.kind) { "photo" -> "照片"; "video" -> "视频"; else -> "手绘" }, style = MaterialTheme.typography.labelSmall, color = CangxiaMuted)
    }
}

/** Split a note's comma-joined tags into a clean list (no '#', no blanks). */
internal fun tagsOf(note: Note): List<String> =
    note.tags.split(",")
        .map { it.trim().removePrefix("#") }
        .filter { it.isNotEmpty() }

@OptIn(ExperimentalLayoutApi::class, ExperimentalFoundationApi::class)
@Composable
internal fun NoteCard(
    note: Note,
    attachments: List<Attachment>,
    onClick: () -> Unit,
    onLongClick: () -> Unit = {},
    isSelected: Boolean = false,
    searchTerms: List<String> = emptyList(),
) {
    val (noteSurfaceColor, noteTextColor) = backgroundColors(note.backgroundKey)
    val highlightStyle = SpanStyle(background = CangxiaAccent.copy(alpha = .38f), fontWeight = FontWeight.Bold)
    val untitled = stringResource(R.string.untitled)
    val titleText = remember(note.title, untitled, searchTerms) {
        highlightSearchMatches(note.title.ifBlank { untitled }, searchTerms, highlightStyle)
    }
    val bodyText = remember(note.body, searchTerms) {
        if (searchTerms.isEmpty()) AnnotatedString(note.body)
        else highlightSearchMatches(searchSnippet(searchableBody(note.body), searchTerms), searchTerms, highlightStyle)
    }
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(noteSurfaceColor)
            .border(if (isSelected) 2.dp else 1.dp, if (isSelected) CangxiaAccent else CangxiaBorder, RoundedCornerShape(12.dp))
            .combinedClickable(onClick = onClick, onLongClick = onLongClick),
    ) {
        if (note.backgroundKey == "photo" && note.envelopeBackgroundPath.isNotBlank()) {
            NoteBackgroundImage(note.envelopeBackgroundPath, Modifier.fillMaxSize(), ContentScale.Crop)
            Box(Modifier.fillMaxSize().background(Color(0xAAFFFFFF)))
        }
        Column(Modifier.fillMaxWidth().padding(16.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(modifier = Modifier.weight(1f)) {
                Text("创建：${formatDateTime(note.createdAt)}", style = MaterialTheme.typography.labelMedium, color = noteTextColor.copy(alpha = .78f))
                Text("修改：${formatDateTime(note.updatedAt)}", style = MaterialTheme.typography.labelSmall, color = noteTextColor.copy(alpha = .78f))
            }
            val moodIcon = moodEmoji(note.mood)
            if (moodIcon.isNotEmpty()) {
                Text(
                    text = moodIcon,
                    fontSize = 20.sp,
                )
            }
        }
        Spacer(modifier = Modifier.height(4.dp))
        Text(
            text = titleText,
            style = MaterialTheme.typography.titleMedium,
            color = noteTextColor,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
        Spacer(modifier = Modifier.height(4.dp))
        Text(
            text = bodyText,
            style = MaterialTheme.typography.bodyMedium,
            color = noteTextColor,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
        )
        val voices = attachments.filter { it.kind == "voice" }
        val media = attachments.filter { it.kind in setOf("drawing", "photo", "video") }.take(3)
        if (voices.isNotEmpty() || media.isNotEmpty()) {
            Spacer(modifier = Modifier.height(8.dp))
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                voices.forEach { voice ->
                    val seconds = voice.extra.substringBefore("|xfm=").toIntOrNull() ?: 0
                    Text("♫ ${seconds / 60}:${(seconds % 60).toString().padStart(2, '0')}", style = MaterialTheme.typography.labelSmall, color = noteTextColor.copy(alpha = .78f))
                }
                media.forEach { attachment ->
                    MediaMiniThumbnail(attachment = attachment, onClick = onClick)
                }
                if (attachments.count { it.kind in setOf("drawing", "photo", "video") } > media.size) {
                    Text("+${attachments.count { it.kind in setOf("drawing", "photo", "video") } - media.size}", style = MaterialTheme.typography.labelSmall, color = noteTextColor.copy(alpha = .78f))
                }
            }
        }
        val tags = tagsOf(note)
        if (tags.isNotEmpty()) {
            Spacer(modifier = Modifier.height(8.dp))
            FlowRow(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                for (tag in tags) {
                    Box(
                        modifier = Modifier
                            .border(1.dp, CangxiaBorder, RoundedCornerShape(12.dp))
                            .padding(horizontal = 8.dp, vertical = 4.dp),
                    ) {
                        Text(
                            text = if (searchTerms.isEmpty()) AnnotatedString("#$tag") else highlightSearchMatches("#$tag", searchTerms, highlightStyle),
                            style = MaterialTheme.typography.labelMedium,
                            color = noteTextColor.copy(alpha = .78f),
                        )
                    }
                }
            }
        }
        Spacer(modifier = Modifier.height(8.dp))
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(
                modifier = Modifier
                    .size(8.dp)
                    .clip(RoundedCornerShape(4.dp))
                    .background(CangxiaAccent),
            )
            Spacer(modifier = Modifier.size(6.dp))
            Text(
                text = EnvelopeStyle.fromKey(note.envelopeStyle).displayName(),
                style = MaterialTheme.typography.labelMedium,
                color = noteTextColor.copy(alpha = .78f),
            )
        }
        }
    }
}
