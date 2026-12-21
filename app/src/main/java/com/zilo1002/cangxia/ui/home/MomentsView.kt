package com.zilo1002.cangxia.ui.home

import android.content.Intent
import android.graphics.BitmapFactory
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Image
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Send
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.FileProvider
import com.zilo1002.cangxia.R
import com.zilo1002.cangxia.data.Attachment
import com.zilo1002.cangxia.data.MediaFiles
import com.zilo1002.cangxia.data.Note
import com.zilo1002.cangxia.data.NoteComment
import com.zilo1002.cangxia.ui.adaptive.readableWidth
import com.zilo1002.cangxia.ui.theme.CangxiaAccent
import com.zilo1002.cangxia.ui.theme.CangxiaBorder
import com.zilo1002.cangxia.ui.theme.CangxiaInk
import com.zilo1002.cangxia.ui.theme.CangxiaMuted
import com.zilo1002.cangxia.ui.theme.CangxiaPalettes
import com.zilo1002.cangxia.ui.theme.ThemeText
import com.zilo1002.cangxia.ui.theme.themeCardSurfaceColor
import com.zilo1002.cangxia.util.formatDateTime
import com.zilo1002.cangxia.util.tr

/**
 * 2.5.1.7 朋友圈视图：每篇笔记是一条动态，正文材质跟主题卡片三档走
 * ([themeCardSurfaceColor]，透明/不透明由主题决定)，毛玻璃仍在首页底层。
 * 碎碎念评论只在这一视图出现（其它视图与阅读页都不显示，阅读页没有评论入口）；
 * 评论带时间，可只发文字、文字带图片/表情包(GIF)/视频、或只发媒体，
 * 媒体在写入时已复制进应用自有存储。带锁且未解锁的笔记不显示评论区。
 */
@OptIn(ExperimentalFoundationApi::class)
@Composable
internal fun MomentsView(
    notes: List<Note>,
    attachmentsByNote: Map<Long, List<Attachment>>,
    commentsByNote: Map<Long, List<NoteComment>>,
    lockedIds: Set<Long>,
    author: String,
    selectedIds: Set<Long>,
    onClick: (Note) -> Unit,
    onLongClick: (Note) -> Unit,
    onAddComment: (Long, String, Uri?) -> Unit,
    onDeleteComment: (Long) -> Unit,
    modifier: Modifier = Modifier,
) {
    val now = remember(notes) { System.currentTimeMillis() }
    val initial = remember(author) { avatarInitial(author) }
    // 正文材质跟主题卡片三档走: GLASS 半透纸色 / TRANSPARENT 透明 / SOLID 纸色.
    val fill = themeCardSurfaceColor(CangxiaPalettes.current)
    LazyColumn(modifier.fillMaxSize().readableWidth()) {
        if (notes.isEmpty()) {
            item(key = "moments-empty") {
                Box(Modifier.fillMaxWidth().padding(32.dp), contentAlignment = Alignment.Center) {
                    ThemeText(tr(R.string.moments_empty), color = CangxiaMuted)
                }
            }
        }
        items(notes, key = { it.id }) { note ->
            MomentsItem(
                note = note,
                author = author,
                initial = initial,
                now = now,
                isSelected = note.id in selectedIds,
                fill = fill,
                comments = commentsByNote[note.id].orEmpty(),
                locked = note.id in lockedIds,
                onClick = { onClick(note) },
                onLongClick = { onLongClick(note) },
                onAddComment = onAddComment,
                onDeleteComment = onDeleteComment,
            )
            HorizontalDivider(Modifier.padding(horizontal = 20.dp), color = CangxiaBorder, thickness = .6.dp)
        }
        item(key = "moments-bottom") { Spacer(Modifier.height(88.dp)) }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun MomentsItem(
    note: Note,
    author: String,
    initial: String,
    now: Long,
    isSelected: Boolean,
    fill: Color,
    comments: List<NoteComment>,
    locked: Boolean,
    onClick: () -> Unit,
    onLongClick: () -> Unit,
    onAddComment: (Long, String, Uri?) -> Unit,
    onDeleteComment: (Long) -> Unit,
) {
    val context = LocalContext.current
    var draft by remember(note.id) { mutableStateOf("") }
    var pickedUri by remember(note.id) { mutableStateOf<Uri?>(null) }
    val mediaLauncher = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) pickedUri = uri
    }
    val onCard = fill.alpha > 0.05f
    val bodyInk = if (onCard) CangxiaInk else com.zilo1002.cangxia.ui.theme.CangxiaInkOnThemeBackdrop
    val muted = if (onCard) CangxiaMuted else com.zilo1002.cangxia.ui.theme.CangxiaInkOnThemeBackdrop.copy(alpha = .75f)
    Column(
        Modifier
            .padding(horizontal = 12.dp, vertical = 8.dp)
            .clip(RoundedCornerShape(16.dp))
            .background(fill)
            .background(if (isSelected) CangxiaAccent.copy(alpha = .14f) else Color.Transparent)
            .border(1.dp, CangxiaBorder, RoundedCornerShape(16.dp))
            .combinedClickable(onClick = onClick, onLongClick = onLongClick, role = Role.Button)
            .padding(16.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(
                Modifier.size(40.dp).clip(CircleShape).border(1.dp, CangxiaBorder, CircleShape),
                contentAlignment = Alignment.Center,
            ) {
                Text(initial, color = bodyInk, fontSize = 17.sp, fontWeight = FontWeight.Medium)
            }
            Spacer(Modifier.size(12.dp))
            Column(Modifier.weight(1f)) {
                Text(author, color = bodyInk, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Text(feedDateLabel(note.createdAt, now), color = muted, style = MaterialTheme.typography.bodySmall, maxLines = 1)
            }
        }
        if (note.title.isNotBlank()) {
            Spacer(Modifier.height(10.dp))
            Text(note.title, color = bodyInk, fontSize = 17.sp, fontWeight = FontWeight.Bold, lineHeight = 24.sp, maxLines = 2, overflow = TextOverflow.Ellipsis)
        }
        val preview = previewBody(note.body)
        if (preview.isNotBlank()) {
            Spacer(Modifier.height(8.dp))
            Text(preview, color = bodyInk, fontSize = 15.sp, lineHeight = 22.sp, maxLines = 6, overflow = TextOverflow.Ellipsis)
        }
        if (!locked) {
            Spacer(Modifier.height(12.dp))
            HorizontalDivider(color = CangxiaBorder.copy(alpha = .6f), thickness = .6.dp)
            comments.forEach { comment ->
                MomentCommentRow(comment, bodyInk, muted) { onDeleteComment(comment.id) }
            }
            Spacer(Modifier.height(4.dp))
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                OutlinedTextField(
                    value = draft,
                    onValueChange = { draft = it },
                    placeholder = { Text(tr(R.string.comment_hint)) },
                    modifier = Modifier.weight(1f),
                    maxLines = 2,
                )
                IconButton(onClick = { mediaLauncher.launch(arrayOf("image/*", "video/*")) }) {
                    Icon(Icons.Default.Image, contentDescription = tr(R.string.comment_add_media), tint = muted)
                }
                val canSend = draft.isNotBlank() || pickedUri != null
                IconButton(
                    onClick = {
                        onAddComment(note.id, draft.trim(), pickedUri)
                        draft = ""
                        pickedUri = null
                    },
                    enabled = canSend,
                ) {
                    Icon(Icons.Default.Send, contentDescription = tr(R.string.comment_send), tint = if (canSend) CangxiaAccent else muted)
                }
            }
            if (pickedUri != null) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(tr(R.string.comment_add_media), color = muted, fontSize = 12.sp, modifier = Modifier.weight(1f))
                    TextButton(onClick = { pickedUri = null }) { Text(tr(R.string.remove), color = muted, fontSize = 12.sp) }
                }
            }
        }
    }
}

@Composable
private fun MomentCommentRow(comment: NoteComment, ink: Color, muted: Color, onDelete: () -> Unit) {
    val context = LocalContext.current
    Column(Modifier.fillMaxWidth().padding(vertical = 6.dp)) {
        if (comment.text.isNotBlank()) {
            Text(comment.text, color = ink, fontSize = 14.sp, lineHeight = 20.sp)
        }
        if (comment.mediaPath.isNotBlank()) {
            Spacer(Modifier.height(6.dp))
            if (comment.mediaKind == "video") {
                Box(
                    Modifier.fillMaxWidth().height(140.dp).clip(RoundedCornerShape(12.dp)).background(Color.Black)
                        .clickable {
                            runCatching {
                                val file = MediaFiles.file(context, comment.mediaPath)
                                val uri = FileProvider.getUriForFile(context, context.packageName + ".fileprovider", file)
                                val intent = Intent(Intent.ACTION_VIEW)
                                    .setDataAndType(uri, "video/*")
                                    .addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                                context.startActivity(intent)
                            }
                        },
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(Icons.Default.PlayArrow, contentDescription = null, tint = Color.White, modifier = Modifier.size(44.dp))
                }
            } else {
                CommentImage(comment.mediaPath)
            }
        }
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Text(formatDateTime(comment.createdAt), color = muted, fontSize = 11.sp, modifier = Modifier.weight(1f))
            IconButton(onClick = onDelete, modifier = Modifier.size(28.dp)) {
                Icon(Icons.Default.Delete, contentDescription = tr(R.string.comment_delete), tint = muted, modifier = Modifier.size(16.dp))
            }
        }
    }
}

@Composable
private fun CommentImage(path: String) {
    val context = LocalContext.current
    val bitmap = remember(path) {
        val file = MediaFiles.file(context, path)
        val bounds = BitmapFactory.Options().also { it.inJustDecodeBounds = true }
        BitmapFactory.decodeFile(file.absolutePath, bounds)
        var sample = 1
        while (bounds.outWidth / (sample * 2) >= 800 && bounds.outHeight / (sample * 2) >= 800) sample *= 2
        val opts = BitmapFactory.Options().also { it.inSampleSize = sample }
        runCatching { BitmapFactory.decodeFile(file.absolutePath, opts) }.getOrNull()
    }
    if (bitmap != null) {
        Image(
            bitmap.asImageBitmap(), contentDescription = null,
            modifier = Modifier.fillMaxWidth().height(180.dp).clip(RoundedCornerShape(12.dp)),
            contentScale = ContentScale.Crop,
        )
    }
}
