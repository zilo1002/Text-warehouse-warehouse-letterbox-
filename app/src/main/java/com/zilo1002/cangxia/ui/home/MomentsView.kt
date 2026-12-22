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
import android.widget.Toast
import com.zilo1002.cangxia.data.MediaFiles
import com.zilo1002.cangxia.data.MediaKinds
import com.zilo1002.cangxia.data.Note
import com.zilo1002.cangxia.data.NoteComment
import com.zilo1002.cangxia.ui.adaptive.readableWidth
import com.zilo1002.cangxia.ui.editor.features.backgroundColors
import com.zilo1002.cangxia.ui.editor.features.rememberFontFamily
import com.zilo1002.cangxia.ui.photo.cardPhoto
import com.zilo1002.cangxia.ui.photo.rememberCardPhoto
import com.zilo1002.cangxia.ui.theme.CangxiaAccent
import com.zilo1002.cangxia.ui.theme.CangxiaBorder
import com.zilo1002.cangxia.ui.theme.CangxiaMuted
import com.zilo1002.cangxia.ui.theme.CangxiaPalettes
import com.zilo1002.cangxia.ui.theme.ThemeText
import com.zilo1002.cangxia.ui.theme.ThemeOutlinedTextField
import com.zilo1002.cangxia.ui.theme.UserTheme
import com.zilo1002.cangxia.ui.theme.homeCardColors
import com.zilo1002.cangxia.ui.theme.opaqueOver
import com.zilo1002.cangxia.ui.theme.readableInk
import com.zilo1002.cangxia.ui.theme.readingCardFontKey
import com.zilo1002.cangxia.util.formatDateTime
import com.zilo1002.cangxia.util.tr
import kotlinx.coroutines.launch

/** Atomic synchronous gate: protects the interval before the coroutine reaches its first suspension. */
internal class CommentSendGuard {
    private val busy = java.util.concurrent.atomic.AtomicBoolean(false)
    fun begin(): Boolean = busy.compareAndSet(false, true)
    fun finish() { busy.set(false) }
}

/**
 * 2.5.1.7 朋友圈视图：每篇笔记是一条动态，正文材质跟主题卡片三档走
 * ([com.zilo1002.cangxia.ui.theme.themeCardSurfaceColor]，透明/不透明由主题决定)，毛玻璃仍在首页底层。
 * 碎碎念可在朋友圈视图新增，评论文字/媒体与时间也复用到单篇阅读页正文之后显示；
 * 评论带时间，可只发文字、文字带图片/表情包(GIF)/视频、或只发媒体，
 * 媒体在写入时已复制进应用自有存储。带锁且未解锁的笔记不显示评论区。
 *
 * 2.5.1.8 卡片颜色/字体同步修复：每张动态卡与首页列表卡走同一条解析
 * ([homeCardColors] + [readingCardFontKey])——卡面按该篇自己的门控取主题卡色或自有纸色/
 * 照片，标题正文用该篇镜像阅读模式的有效色与阅读字体（不跟主题字色、无描边），作者/头像/日期
 * 等界面元素与首页同类元素同走 meta ink 并只在主题面路径上按实际底色判定描边。此前这里给所有
 * 笔记套同一张主题面、且标题正文直接用主题墨色，自定义了白字主题时白字压近白卡面看不见，
 * 同卡日期却走主题 muted 才显得一深一白。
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
    onAddComment: suspend (Long, String, Uri?) -> Boolean,
    onDeleteComment: (Long) -> Unit,
    modifier: Modifier = Modifier,
) {
    val now = remember(notes) { System.currentTimeMillis() }
    val initial = remember(author) { avatarInitial(author) }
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
    comments: List<NoteComment>,
    locked: Boolean,
    onClick: () -> Unit,
    onLongClick: () -> Unit,
    onAddComment: suspend (Long, String, Uri?) -> Boolean,
    onDeleteComment: (Long) -> Unit,
) {
    val context = LocalContext.current
    val sendScope = androidx.compose.runtime.rememberCoroutineScope()
    var draft by remember(note.id) { mutableStateOf("") }
    var pickedUri by remember(note.id) { mutableStateOf<Uri?>(null) }
    var sending by remember(note.id) { mutableStateOf(false) }
    val sendGuard = remember(note.id) { CommentSendGuard() }
    val mediaLauncher = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) pickedUri = uri
    }
    // 2.5.1.8: 与首页卡共用同一解析。照片篇由 rememberCardPhoto 给出照片 palette 字色，
    // 普通篇按该篇纸色/主题卡面门控取面，内容色镜像阅读模式（见 homeCardColors）。
    val palette = CangxiaPalettes.current
    val (noteSurface, paperText) = backgroundColors(note.backgroundKey)
    val photo = rememberCardPhoto(note.backgroundKey, note.envelopeBackgroundPath, note.envelopeCropX, note.envelopeCropY)
    val colors = homeCardColors(palette, note.backgroundKey, noteSurface, paperText, note.fontColorHex, photo?.palette?.text)
    val surface = colors.surface
    val (readingFamily, readingWeight) = rememberFontFamily(readingCardFontKey(note.fontFamily))
    // 界面元素（作者/头像字/日期/评论行）只在主题面路径上按实际可见底色判定描边，与首页卡同类元素一致；
    // 照片/自有纸色篇不加描边，底色本身即该篇阅读面。评论输入字保留界面主题墨色，
    // 只在实际面上低对比时叠细描边，不把描边色替换为字形填充。
    val metaGrounds = if (colors.themedSurface && photo == null) {
        UserTheme.currentBackdropOutlineGrounds().map { opaqueOver(surface, it) }
    } else {
        emptyList()
    }
    val effectiveGround = metaGrounds.firstOrNull() ?: surface.copy(alpha = 1f)
    val fieldInk = colors.metaInk
    val metaMuted = if (photo != null) colors.metaInk.copy(alpha = .75f) else readableInk(palette.muted, effectiveGround)
    Column(
        Modifier
            .padding(horizontal = 12.dp, vertical = 8.dp)
            .clip(RoundedCornerShape(16.dp))
            .background(surface)
            .cardPhoto(photo)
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
                ThemeText(initial, color = colors.metaInk, fontSize = 17.sp, fontWeight = FontWeight.Medium, backgroundsForOutline = metaGrounds, chosenOutline = palette.outlineColor)
            }
            Spacer(Modifier.size(12.dp))
            Column(Modifier.weight(1f)) {
                ThemeText(author, color = colors.metaInk, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis, backgroundsForOutline = metaGrounds, chosenOutline = palette.outlineColor, modifier = Modifier.fillMaxWidth())
                ThemeText(feedDateLabel(note.createdAt, now), color = colors.metaInk.copy(alpha = .78f), style = MaterialTheme.typography.bodySmall, maxLines = 1, backgroundsForOutline = metaGrounds, chosenOutline = palette.outlineColor)
            }
        }
        if (note.title.isNotBlank()) {
            Spacer(Modifier.height(10.dp))
            // 笔记内容：镜像阅读字体与有效色，不跟主题、不用描边（与首页卡完全同一口径）。
            Text(note.title, color = colors.contentInk, fontFamily = readingFamily, fontWeight = if (readingWeight == FontWeight.Normal) FontWeight.SemiBold else readingWeight, fontSize = 17.sp, lineHeight = 24.sp, maxLines = 2, overflow = TextOverflow.Ellipsis)
        }
        val preview = previewBody(note.body)
        if (preview.isNotBlank()) {
            Spacer(Modifier.height(8.dp))
            Text(preview, color = colors.contentInk, fontFamily = readingFamily, fontWeight = readingWeight, fontSize = 15.sp, lineHeight = 22.sp, maxLines = 6, overflow = TextOverflow.Ellipsis)
        }
        if (!locked) {
            Spacer(Modifier.height(12.dp))
            HorizontalDivider(color = CangxiaBorder.copy(alpha = .6f), thickness = .6.dp)
            comments.forEach { comment ->
                MomentCommentRow(comment, fieldInk, metaMuted, metaGrounds, palette.outlineColor, onDelete = { onDeleteComment(comment.id) })
            }
            Spacer(Modifier.height(4.dp))
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                ThemeOutlinedTextField(
                    value = draft,
                    onValueChange = { draft = it },
                    ink = fieldInk,
                    background = effectiveGround,
                    backgroundsForOutline = metaGrounds,
                    chosenOutline = palette.outlineColor,
                    enabled = !sending,
                    placeholder = { ThemeText(tr(R.string.comment_hint), color = fieldInk.copy(alpha = .6f), backgroundForOutline = effectiveGround, chosenOutline = palette.outlineColor) },
                    modifier = Modifier.weight(1f),
                    singleLine = false,
                    maxLines = 2,
                )
                IconButton(enabled = !sending, onClick = { mediaLauncher.launch(arrayOf("image/*", "video/*")) }) {
                    Icon(Icons.Default.Image, contentDescription = tr(R.string.comment_add_media), tint = metaMuted)
                }
                val canSend = (draft.isNotBlank() || pickedUri != null) && !sending
                IconButton(
                    onClick = {
                        // Set the guard synchronously before launching, so repeated taps in the same
                        // frame cannot enqueue duplicate writes. Failure preserves the draft/media.
                        if (!sendGuard.begin()) return@IconButton
                        sending = true
                        val sendText = draft.trim()
                        val sendUri = pickedUri
                        sendScope.launch {
                            try {
                                if (onAddComment(note.id, sendText, sendUri)) {
                                    draft = ""
                                    pickedUri = null
                                } else {
                                    Toast.makeText(context, tr(R.string.comment_media_failed), Toast.LENGTH_LONG).show()
                                }
                            } catch (_: Exception) {
                                Toast.makeText(context, tr(R.string.comment_media_failed), Toast.LENGTH_LONG).show()
                            } finally {
                                sending = false
                                sendGuard.finish()
                            }
                        }
                    },
                    enabled = canSend,
                ) {
                    Icon(Icons.Default.Send, contentDescription = tr(R.string.comment_send), tint = if (canSend) CangxiaAccent else metaMuted)
                }
            }
            if (sending) {
                Text(tr(R.string.comment_sending), color = metaMuted, fontSize = 12.sp)
            }
            if (pickedUri != null) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(tr(R.string.comment_add_media), color = metaMuted, fontSize = 12.sp, modifier = Modifier.weight(1f))
                    TextButton(onClick = { pickedUri = null }) { Text(tr(R.string.remove), color = metaMuted, fontSize = 12.sp) }
                }
            }
        }
    }
}

@Composable
internal fun MomentCommentRow(comment: NoteComment, ink: Color, muted: Color, backgroundsForOutline: List<Color>, chosenOutline: Color?, onDelete: () -> Unit, showDelete: Boolean = true) {
    val context = LocalContext.current
    Column(Modifier.fillMaxWidth().padding(vertical = 6.dp)) {
        if (comment.text.isNotBlank()) {
            ThemeText(comment.text, color = ink, fontSize = 14.sp, lineHeight = 20.sp, backgroundsForOutline = backgroundsForOutline, chosenOutline = chosenOutline)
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
            } else if (comment.mediaKind == "gif" || MediaKinds.isGifPath(comment.mediaPath)) {
                // 2.5.1.8: 评论里的 GIF 复用笔记内同一条动画路径 (GifBlock), 不再按静态图显示。
                com.zilo1002.cangxia.ui.editor.features.GifBlock(fileName = comment.mediaPath, onDelete = null)
            } else {
                CommentImage(comment.mediaPath)
            }
        }
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            ThemeText(formatDateTime(comment.createdAt), color = muted, fontSize = 11.sp, modifier = Modifier.weight(1f), backgroundsForOutline = backgroundsForOutline, chosenOutline = chosenOutline)
            if (showDelete) {
                IconButton(onClick = onDelete, modifier = Modifier.size(28.dp)) {
                    Icon(Icons.Default.Delete, contentDescription = tr(R.string.comment_delete), tint = muted, modifier = Modifier.size(16.dp))
                }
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
