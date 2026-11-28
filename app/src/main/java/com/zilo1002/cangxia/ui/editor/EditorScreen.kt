package com.zilo1002.cangxia.ui.editor

import android.Manifest
import android.content.pm.PackageManager
import android.net.Uri
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.result.PickVisualMediaRequest
import androidx.compose.foundation.background
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.ui.draw.clip
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.Brush
import androidx.compose.material.icons.filled.EmojiEmotions
import androidx.compose.material.icons.filled.FormatListBulleted
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.Tag
import androidx.compose.material.icons.filled.TextFields
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.Preview
import androidx.compose.material.icons.filled.LightMode
import androidx.compose.material.icons.filled.DarkMode
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.SentimentSatisfiedAlt
import androidx.compose.material.icons.filled.Collections
import androidx.compose.material.icons.filled.Videocam
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TextField
import androidx.compose.material3.TextFieldDefaults
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import com.zilo1002.cangxia.R
import com.zilo1002.cangxia.data.Attachment
import com.zilo1002.cangxia.data.MediaFiles
import com.zilo1002.cangxia.data.PendingAttachment
import com.zilo1002.cangxia.data.InlineMediaAnchors
import com.zilo1002.cangxia.ui.CangxiaViewModel
import com.zilo1002.cangxia.ui.draftKey
import com.zilo1002.cangxia.ui.editor.features.BackgroundPickerSheet
import com.zilo1002.cangxia.ui.editor.EnvelopeTexturePickerSheet
import com.zilo1002.cangxia.ui.editor.NoteBackgroundPickerSheet
import com.zilo1002.cangxia.ui.editor.features.BulletPickerSheet
import com.zilo1002.cangxia.ui.editor.features.BulletStyles
import com.zilo1002.cangxia.ui.editor.features.nextBulletForLine
import com.zilo1002.cangxia.ui.editor.features.DrawingPad
import com.zilo1002.cangxia.ui.editor.features.EmojiPickerSheet
import com.zilo1002.cangxia.ui.editor.features.FoldPanel
import com.zilo1002.cangxia.ui.editor.features.PlantBorderDecoration
import com.zilo1002.cangxia.ui.editor.features.PaperPatternDecoration
import com.zilo1002.cangxia.ui.editor.features.FontPanel
import com.zilo1002.cangxia.ui.editor.features.MediaPickerButton
import com.zilo1002.cangxia.ui.editor.features.MoodPickerSheet
import com.zilo1002.cangxia.ui.editor.features.MovableBlock
import com.zilo1002.cangxia.ui.editor.features.PhotoBlock
import com.zilo1002.cangxia.ui.editor.features.StickerPickerSheet
import com.zilo1002.cangxia.ui.editor.features.TagEditor
import com.zilo1002.cangxia.ui.editor.features.VideoBlock
import com.zilo1002.cangxia.ui.editor.features.VoicePlayer
import com.zilo1002.cangxia.ui.editor.features.VoiceRecorderSheet
import com.zilo1002.cangxia.ui.editor.features.backgroundColors
import com.zilo1002.cangxia.util.formatDateTime
import com.zilo1002.cangxia.ui.editor.features.bulletForLine
import com.zilo1002.cangxia.ui.editor.features.fontFamilyFor
import com.zilo1002.cangxia.ui.editor.features.moodEmoji
import com.zilo1002.cangxia.ui.theme.CangxiaAccent
import com.zilo1002.cangxia.ui.theme.CangxiaAccentDark
import com.zilo1002.cangxia.ui.theme.CangxiaBorder
import com.zilo1002.cangxia.ui.theme.CangxiaEyeProtectBackground
import com.zilo1002.cangxia.ui.theme.CangxiaInk
import com.zilo1002.cangxia.ui.theme.CangxiaMuted
import com.zilo1002.cangxia.ui.theme.CangxiaPaper
import com.zilo1002.cangxia.util.formatDate
import com.zilo1002.cangxia.util.applyClockTime
import kotlinx.coroutines.Dispatchers
import org.json.JSONArray
import org.json.JSONObject
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.util.UUID
import java.time.Instant
import java.time.LocalDateTime
import java.time.ZoneId
import java.time.ZoneOffset
import java.time.format.DateTimeFormatter
import java.util.Locale
import kotlinx.coroutines.withContext

/**
 * One attachment in the editor, saved or not yet saved.
 * [saved] is the stored row when the item came from the database.
 * Voice extra is duration seconds as digits; drawing extra is its mode
 * ("sticker" | "picture"); sticker emoji lives in [stickerEmoji] and is
 * written back as the attachment extra on save.
 */
private data class EditorAttachment(
    val kind: String,
    val path: String,
    val extra: String = "",
    val stickerEmoji: String = "",
    val saved: Attachment? = null,
    val anchorId: String? = null,
    val scale: Float = 1f,
    val rotation: Float = 0f,
    val offsetX: Float = 0f,
    val offsetY: Float = 0f,
) {
    fun toPending(position: Int): PendingAttachment {
        val base = if (kind == "sticker") stickerEmoji else InlineMediaAnchors.semanticExtra(extra)
        val anchored = anchorId?.let { "$base|anchor=$it" } ?: base
        val metadata = if (kind == "voice") anchored else "$anchored|xfm=$scale,$rotation,$offsetX,$offsetY"
        return PendingAttachment(kind = kind, path = path, extra = metadata, position = position)
    }

    companion object {
        fun fromAttachment(attachment: Attachment): EditorAttachment {
            val base = InlineMediaAnchors.semanticExtra(attachment.extra)
            val transform = attachment.extra.substringAfter("|xfm=", "")
            val values = transform.takeIf { it.isNotBlank() }?.split(",")?.mapNotNull { it.toFloatOrNull() }.orEmpty()
            val transformed = attachment.kind != "voice" && values.size == 4
            return EditorAttachment(
                kind = attachment.kind,
                path = attachment.path,
                extra = base,
                stickerEmoji = if (attachment.kind == "sticker") base.substringBefore("|") else "",
                saved = attachment,
                anchorId = InlineMediaAnchors.anchorIdFromExtra(attachment.extra),
                scale = if (transformed) values[0].coerceIn(0.5f, 3f) else 1f,
                rotation = if (transformed) values[1] else 0f,
                offsetX = if (transformed) values[2] else 0f,
                offsetY = if (transformed) values[3] else 0f,
            )
        }
    }
}

@Composable
private fun EditorAttachmentBlock(
    item: EditorAttachment,
    onDelete: () -> Unit,
    onTransformChange: (scale: Float, rotation: Float, offsetX: Float, offsetY: Float) -> Unit,
) {
    when (item.kind) {
        "voice" -> VoicePlayer(
            fileName = item.path,
            durationSec = item.extra.toIntOrNull() ?: 0,
            onDelete = onDelete,
        )
        "sticker" -> MovableBlock(
            content = {
                Text(text = item.stickerEmoji, fontSize = 48.sp, modifier = Modifier.padding(8.dp))
            },
            onDelete = onDelete,
            initialScale = item.scale,
            initialRotation = item.rotation,
            initialOffsetX = item.offsetX,
            initialOffsetY = item.offsetY,
            onTransformChange = onTransformChange,
            allowPan = false,
            allowRotation = false,
            nudgeControls = true,
        )
        "drawing", "photo", "video" -> MovableBlock(
            content = {
                Box(modifier = Modifier.padding(top = 40.dp).fillMaxWidth()) {
                    when (item.kind) {
                        "drawing", "photo" -> PhotoBlock(fileName = item.path, onDelete = onDelete)
                        else -> VideoBlock(fileName = item.path, onDelete = onDelete)
                    }
                }
            },
            fullScreenContent = {
                when (item.kind) {
                    "drawing", "photo" -> PhotoBlock(fileName = item.path, onDelete = onDelete, fullScreen = true)
                    else -> VideoBlock(fileName = item.path, onDelete = onDelete, fullScreen = true)
                }
            },
            onDelete = onDelete,
            initialScale = item.scale,
            initialRotation = item.rotation,
            initialOffsetX = item.offsetX,
            initialOffsetY = item.offsetY,
            onTransformChange = onTransformChange,
            allowPan = false,
            allowRotation = false,
            mediaControls = item.kind == "photo" || item.kind == "video",
            nudgeControls = item.kind == "drawing",
        )
    }
}

/** Parses "#RRGGBB" / "#AARRGGBB" (or the same without "#"); [fallback] on bad input. */
private fun parseHexColor(hex: String, fallback: Color): Color {
    return try {
        val clean = hex.trim().removePrefix("#")
        val argb = when (clean.length) {
            6 -> "FF$clean"
            8 -> clean
            else -> return fallback
        }
        Color(argb.toLong(16))
    } catch (_: Exception) {
        fallback
    }
}

/** Split a note's comma-joined tags into a clean list (no '#', no blanks). */
private fun parseTags(tags: String): List<String> =
    tags.split(",")
        .map { it.trim().removePrefix("#") }
        .filter { it.isNotEmpty() }

/**
 * Rich editor (milestone 2).
 * Title optional, body required. Rich drafts auto-save locally while typing,
 * including styling and attachment placement. Saving goes to preview as the LAST step — never
 * straight back to home. Editing never changes createdAt.
 *
 * Background precedence: an explicitly chosen background (any key other
 * than "paper") wins over eye protection; eye protection only recolors
 * the default paper background.
 */
/** Unique icons for each editor action; tied to rendered controls so collisions are testable. */
internal object EditorActionIcons {
    val mood = Icons.Default.SentimentSatisfiedAlt
    val preview = Icons.Default.Preview
    fun eyeProtection(enabled: Boolean) = if (enabled) Icons.Default.DarkMode else Icons.Default.LightMode
    val voice = Icons.Default.Mic
    val draw = Icons.Default.Brush
    val media = Icons.Default.Collections
    val video = Icons.Default.Videocam
    val background = Icons.Default.Palette
    val paper = Icons.Default.Description
    val fold = Icons.Default.Star
    val bullet = Icons.Default.FormatListBulleted
    val emoji = Icons.Default.EmojiEmotions
    val tag = Icons.Default.Tag
    val font = Icons.Default.TextFields
    val sticker = Icons.Default.AutoAwesome

    fun all(eyeProtectionEnabled: Boolean) = listOf(
        mood, preview, eyeProtection(eyeProtectionEnabled), voice, draw, media, video,
        background, paper, fold, bullet, emoji, tag, font, sticker,
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun EditorScreen(
    noteId: Long?,
    envelopeStyleKey: String,
    viewModel: CangxiaViewModel,
    onSaved: (Long) -> Unit,
    onBack: () -> Unit,
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val key = draftKey(noteId)
    val eyeProtection by viewModel.eyeProtection.collectAsState()

    var title by remember { mutableStateOf("") }
    var bodyState by remember { mutableStateOf(TextFieldValue("")) }
    var envelopeStyle by remember { mutableStateOf(EnvelopeStyle.fromKey(envelopeStyleKey)) }
    var envelopeColorHex by remember { mutableStateOf("#FFFFFF") }
    var envelopeBackgroundPath by remember { mutableStateOf("") }
    var envelopeCropX by remember { mutableStateOf(0.5f) }
    var envelopeCropY by remember { mutableStateOf(0.5f) }
    var envelopePatternKey by remember { mutableStateOf("none") }
    var createdAt by remember { mutableStateOf(System.currentTimeMillis()) }
    var timestampEdited by remember { mutableStateOf(false) }
    var showCreatedDatePicker by remember { mutableStateOf(false) }
    var showCreatedTimeDialog by remember { mutableStateOf(false) }
    var timeInput by remember { mutableStateOf("") }
    var timeInputError by remember { mutableStateOf(false) }
    val localZone = remember { ZoneId.systemDefault() }
    var loaded by remember { mutableStateOf(false) }
    var draftSaved by remember { mutableStateOf(false) }
    var showBodyError by remember { mutableStateOf(false) }
    var showDraftPreview by remember { mutableStateOf(false) }

    var mood by remember { mutableStateOf("") }
    var tags by remember { mutableStateOf<List<String>>(emptyList()) }
    var showTags by remember { mutableStateOf(false) }
    var backgroundKey by remember { mutableStateOf("paper") }
    var fontFamily by remember { mutableStateOf("default") }
    var fontSizeSp by remember { mutableStateOf(18f) }
    var fontColorHex by remember { mutableStateOf("#1F1E1D") }
    var textAlign by remember { mutableStateOf("left") }
    var fold by remember { mutableStateOf("none") }
    var foldPaperSize by remember { mutableStateOf("a4") }
    val attachments = remember { mutableStateListOf<EditorAttachment>() }
    var sheet by remember { mutableStateOf<String?>(null) }
    var drawMode by remember { mutableStateOf("sticker") }
    val envelopeImagePicker = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        if (uri != null) scope.launch {
            val copied = withContext(Dispatchers.IO) { MediaFiles.copyUri(context, uri) }
            if (copied != null) {
                envelopeBackgroundPath = copied
                backgroundKey = "photo"
            } else Toast.makeText(context, "无法读取这张图片", Toast.LENGTH_SHORT).show()
        }
    }

    // Load the letter being edited, or a locally auto-saved draft if one
    // exists (a draft wins for the newest edits). Rich draft fields and
    // attachment placement are restored from richJson; saved media files
    // remain referenced from the existing note rows.
    LaunchedEffect(noteId) {
        val draft = viewModel.loadDraft(key)
        if (noteId != null && noteId > 0) {
            val (note, savedAttachments) = viewModel.loadNoteWithAttachments(noteId)
            note?.let {
                createdAt = it.createdAt
                timestampEdited = false
                mood = it.mood
                tags = parseTags(it.tags)
                backgroundKey = it.backgroundKey
                fontFamily = it.fontFamily
                fontSizeSp = it.fontSizeSp
                fontColorHex = it.fontColorHex
                textAlign = it.textAlign
                fold = it.fold
                foldPaperSize = it.foldPaperSize
                envelopeColorHex = it.envelopeColorHex
                envelopeBackgroundPath = it.envelopeBackgroundPath
                envelopeCropX = it.envelopeCropX
                envelopeCropY = it.envelopeCropY
                envelopePatternKey = it.envelopePatternKey
                attachments.clear()
                attachments.addAll(savedAttachments.map(EditorAttachment::fromAttachment))
                if (draft == null) {
                    title = it.title
                    bodyState = TextFieldValue(it.body)
                    envelopeStyle = EnvelopeStyle.fromKey(it.envelopeStyle)
                }
            }
        }
        if (draft != null) {
            title = draft.title
            bodyState = TextFieldValue(draft.body)
            envelopeStyle = EnvelopeStyle.fromKey(draft.envelopeStyle)
            runCatching {
                val rich = JSONObject(draft.richJson)
                mood = rich.optString("mood", mood)
                tags = parseTags(rich.optString("tags", tags.joinToString(",")))
                backgroundKey = rich.optString("backgroundKey", backgroundKey)
                fontFamily = rich.optString("fontFamily", fontFamily)
                fontSizeSp = rich.optDouble("fontSizeSp", fontSizeSp.toDouble()).toFloat()
                fontColorHex = rich.optString("fontColorHex", fontColorHex)
                textAlign = rich.optString("textAlign", textAlign)
                fold = rich.optString("fold", fold)
                foldPaperSize = rich.optString("foldPaperSize", foldPaperSize)
                envelopeColorHex = rich.optString("envelopeColorHex", envelopeColorHex)
                envelopeBackgroundPath = rich.optString("envelopeBackgroundPath", envelopeBackgroundPath)
                createdAt = rich.optLong("createdAt", createdAt)
                timestampEdited = rich.optBoolean("timestampEdited", false)
                envelopeCropX = rich.optDouble("envelopeCropX", envelopeCropX.toDouble()).toFloat().coerceIn(0f, 1f)
                envelopeCropY = rich.optDouble("envelopeCropY", envelopeCropY.toDouble()).toFloat().coerceIn(0f, 1f)
                envelopePatternKey = rich.optString("envelopePatternKey", envelopePatternKey)
                val savedAttachments = if (noteId != null && noteId > 0) viewModel.loadNoteWithAttachments(noteId).second else emptyList()
                val entries = rich.optJSONArray("attachments") ?: JSONArray()
                attachments.clear()
                for (i in 0 until entries.length()) {
                    val entry = entries.getJSONObject(i)
                    val item = EditorAttachment(
                        kind = entry.optString("kind"), path = entry.optString("path"),
                        extra = entry.optString("extra"), stickerEmoji = entry.optString("stickerEmoji"),
                        anchorId = entry.optString("anchorId").takeIf { it.isNotBlank() },
                        scale = entry.optDouble("scale", 1.0).toFloat(),
                        rotation = entry.optDouble("rotation", 0.0).toFloat(),
                        offsetX = entry.optDouble("offsetX", 0.0).toFloat(),
                        offsetY = entry.optDouble("offsetY", 0.0).toFloat(),
                        saved = savedAttachments.firstOrNull { saved -> saved.kind == entry.optString("kind") && saved.path == entry.optString("path") && (saved.kind != "sticker" || saved.extra.substringBefore("|") == entry.optString("stickerEmoji")) },
                    )
                    attachments.add(item)
                }
            }
        }
        loaded = true
    }

    // Rich local draft auto-save, including metadata and media placement.
    val attachmentSnapshot = attachments.toList()
    LaunchedEffect(title, bodyState.text, envelopeStyle, envelopeColorHex, envelopeBackgroundPath, envelopeCropX, envelopeCropY, envelopePatternKey, mood, tags, backgroundKey, fontFamily, fontSizeSp, fontColorHex, textAlign, fold, foldPaperSize, createdAt, timestampEdited, attachmentSnapshot) {
        if (!loaded) return@LaunchedEffect
        delay(600)
        if (title.isNotBlank() || bodyState.text.isNotBlank() || attachmentSnapshot.isNotEmpty() || timestampEdited) {
            val rich = JSONObject()
                .put("mood", mood).put("tags", tags.joinToString(","))
                .put("backgroundKey", backgroundKey).put("fontFamily", fontFamily)
                .put("fontSizeSp", fontSizeSp).put("fontColorHex", fontColorHex)
                .put("textAlign", textAlign).put("fold", fold).put("foldPaperSize", foldPaperSize).put("envelopeColorHex", envelopeColorHex).put("envelopeBackgroundPath", envelopeBackgroundPath)
                .put("envelopeCropX", envelopeCropX).put("envelopeCropY", envelopeCropY)
                .put("envelopePatternKey", envelopePatternKey)
                .put("createdAt", createdAt).put("timestampEdited", timestampEdited)
            val attachmentJson = JSONArray()
            attachmentSnapshot.forEach { item ->
                attachmentJson.put(JSONObject().put("kind", item.kind).put("path", item.path)
                    .put("extra", item.extra).put("stickerEmoji", item.stickerEmoji)
                    .put("anchorId", item.anchorId ?: "")
                    .put("scale", item.scale).put("rotation", item.rotation)
                    .put("offsetX", item.offsetX).put("offsetY", item.offsetY))
            }
            rich.put("attachments", attachmentJson)
            viewModel.saveDraft(key, title, bodyState.text, envelopeStyle.key, rich.toString())
            draftSaved = true
        }
    }

    /** Insert [insert] at the cursor (replacing any selection), cursor after it. */
    fun insertAtCursor(insert: String) {
        val cur = bodyState
        val start = minOf(cur.selection.start, cur.selection.end)
            .coerceIn(0, cur.text.length)
        val end = maxOf(cur.selection.start, cur.selection.end)
            .coerceIn(0, cur.text.length)
        val newText = cur.text.substring(0, start) + insert + cur.text.substring(end)
        bodyState = TextFieldValue(newText, TextRange(start + insert.length))
    }

    /** Place a durable, editable anchor in the body at the current cursor. */
    fun insertInlineAttachment(item: EditorAttachment) {
        var anchorId: String
        do {
            anchorId = UUID.randomUUID().toString().replace("-", "").take(12)
        } while (attachments.any { it.anchorId == anchorId })
        insertAtCursor(InlineMediaAnchors.token(item.kind, anchorId))
        attachments.add(item.copy(anchorId = anchorId))
    }

    /**
     * Body change handler: plain typing passes through, plus bullet
     * continuation — when the user presses Enter at the end of a bulleted
     * line, the next bullet starts the new line (numbers count up);
     * Enter on a line holding only a bullet removes that bullet.
     */
    fun onBodyChange(newValue: TextFieldValue) {
        val old = bodyState
        var value = newValue
        if (newValue.text.length == old.text.length + 1) {
            val cursor = newValue.selection.start
            if (cursor in 1..newValue.text.length && newValue.text[cursor - 1] == '\n') {
                val lineStart = if (cursor <= 1) {
                    0
                } else {
                    newValue.text.lastIndexOf('\n', startIndex = cursor - 2)
                        .let { if (it < 0) 0 else it + 1 }
                }
                val line = newValue.text.substring(lineStart, cursor - 1)
                val next = nextBulletForLine(line)
                if (next != null) {
                    value = if (next.isEmpty()) {
                        // Empty bullet line: drop the bullet, keep the newline.
                        val text = newValue.text.substring(0, lineStart) +
                            newValue.text.substring(cursor - 1)
                        TextFieldValue(text, TextRange(lineStart + 1))
                    } else {
                        val text = newValue.text.substring(0, cursor) +
                            next + newValue.text.substring(cursor)
                        TextFieldValue(text, TextRange(cursor + next.length))
                    }
                }
            }
        }
        bodyState = value
        showBodyError = false
    }

    fun insertBullet(symbol: String) {
        val index = if (symbol == "123") {
            bodyState.text.lines().count { it.trim().matches(Regex("\\d+\\..*")) }
        } else {
            0
        }
        insertAtCursor(bulletForLine(symbol, index) + " ")
        sheet = null
    }

    /** Remove an attachment: drop it from the editor, delete the stored row and the file. */
    fun removeAttachment(index: Int) {
        val item = attachments.getOrNull(index) ?: return
        item.anchorId?.let { anchor ->
            val text = InlineMediaAnchors.remove(bodyState.text, anchor)
            bodyState = bodyState.copy(text = text, selection = TextRange(bodyState.selection.start.coerceAtMost(text.length), bodyState.selection.end.coerceAtMost(text.length)))
        }
        attachments.removeAt(index)
        if (item.saved == null && item.path.isNotBlank()) {
            scope.launch { withContext(Dispatchers.IO) { MediaFiles.delete(context, item.path) } }
        }
    }

    /** Copy picked photo/video URIs into filesDir/media and attach them. */
    fun onMediaPicked(uris: List<Uri>) {
        scope.launch {
            var failed = 0
            for (uri in uris) {
                val mime = context.contentResolver.getType(uri).orEmpty()
                val name = withContext(Dispatchers.IO) { MediaFiles.copyUri(context, uri) }
                if (name == null) {
                    failed++
                    continue
                }
                insertInlineAttachment(
                    EditorAttachment(
                        kind = if (mime.startsWith("video")) "video" else "photo",
                        path = name,
                    ),
                )
            }
            if (failed > 0) {
                Toast.makeText(
                    context,
                    context.getString(R.string.m2_media_copy_failed),
                    Toast.LENGTH_SHORT,
                ).show()
            }
        }
    }

    val voicePermissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission(),
    ) { granted ->
        if (granted) {
            sheet = "voice"
        } else {
            Toast.makeText(
                context,
                context.getString(R.string.m2_voice_permission_denied),
                Toast.LENGTH_SHORT,
            ).show()
        }
    }

    fun openVoiceRecorder() {
        if (ContextCompat.checkSelfPermission(context, Manifest.permission.RECORD_AUDIO) ==
            PackageManager.PERMISSION_GRANTED
        ) {
            sheet = "voice"
        } else {
            voicePermissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
        }
    }

    fun save() {
        if (bodyState.text.isBlank()) {
            showBodyError = true
            return
        }
        scope.launch {
            val savedEnvelopeColor = envelopeColorHex
            val id = viewModel.saveNoteFull(
                id = noteId?.takeIf { it > 0 },
                title = title.trim(),
                body = bodyState.text,
                envelopeStyle = envelopeStyle.key,
                mood = mood,
                tags = tags.joinToString(","),
                backgroundKey = backgroundKey,
                fontFamily = fontFamily,
                fontSizeSp = fontSizeSp,
                fontColorHex = fontColorHex,
                textAlign = textAlign,
                fold = fold,
                foldPaperSize = foldPaperSize,
                envelopeColorHex = savedEnvelopeColor,
                envelopeBackgroundPath = envelopeBackgroundPath,
                envelopeCropX = envelopeCropX,
                envelopeCropY = envelopeCropY,
                envelopePatternKey = envelopePatternKey,
                pendingAttachments = attachments.mapIndexed { index, item ->
                    item.toPending(index)
                },
                createdAt = if (noteId == null && !timestampEdited) System.currentTimeMillis() else createdAt,
            )
            viewModel.deleteDraft(key)
            onSaved(id)
        }
    }

    val fieldColors = TextFieldDefaults.colors(
        focusedContainerColor = Color.Transparent,
        unfocusedContainerColor = Color.Transparent,
        disabledContainerColor = Color.Transparent,
        focusedIndicatorColor = Color.Transparent,
        unfocusedIndicatorColor = Color.Transparent,
    )
    val bodySegments = remember(bodyState.text) { InlineMediaAnchors.parse(bodyState.text) }
    val attachmentsByAnchor = attachments.mapNotNull { item -> item.anchorId?.let { it to item } }.toMap()
    val inlineAttachmentIndexes = bodySegments.mapNotNull { segment ->
        segment.anchorId?.let { id -> attachments.indexOfFirst { it.anchorId == id }.takeIf { it >= 0 } }
    }.toSet()
    val fallbackAttachmentIndexes = attachments.indices.filterNot { it in inlineAttachmentIndexes }
    val hasRenderableInlineMedia = inlineAttachmentIndexes.isNotEmpty()

    // Page background + text colour (see the precedence note above).
    val (backgroundColor, backgroundTextColor) = backgroundColors(backgroundKey)
    // Eye protection applies to every selected paper, not just the default one.
    // Blend a warm paper tone underneath the chosen color so its texture and identity remain visible.
    val pageBackground = if (eyeProtection) {
        Color(
            red = backgroundColor.red * 0.64f + CangxiaEyeProtectBackground.red * 0.36f,
            green = backgroundColor.green * 0.64f + CangxiaEyeProtectBackground.green * 0.36f,
            blue = backgroundColor.blue * 0.64f + CangxiaEyeProtectBackground.blue * 0.36f,
            alpha = backgroundColor.alpha,
        )
    } else backgroundColor
    val fontColor = parseHexColor(fontColorHex, CangxiaInk)
    // On a dark background the default ink is unreadable, so fall back to
    // the background's own light text colour — unless the user picked a
    // font colour, in which case their choice stands.
    val effectiveTextColor =
        if (fontColorHex.equals("#1F1E1D", ignoreCase = true) &&
            backgroundTextColor != CangxiaInk
        ) {
            backgroundTextColor
        } else {
            fontColor
        }
    val hintColor = if (backgroundTextColor != CangxiaInk) {
        backgroundTextColor.copy(alpha = 0.6f)
    } else {
        CangxiaMuted
    }
    val (textFontFamily, textFontWeight) = fontFamilyFor(fontFamily)
    val textAlignment = when (textAlign) {
        "center" -> TextAlign.Center
        "right" -> TextAlign.End
        else -> TextAlign.Start
    }

    Scaffold(
        containerColor = pageBackground,
        topBar = {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 8.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                IconButton(onClick = onBack) {
                    Icon(
                        Icons.Default.ArrowBack,
                        contentDescription = stringResource(R.string.back),
                        tint = CangxiaInk,
                    )
                }
                Text(
                    text = if (noteId != null && noteId > 0) {
                        stringResource(R.string.edit)
                    } else {
                        stringResource(R.string.create_note)
                    },
                    style = MaterialTheme.typography.titleLarge,
                    color = CangxiaInk,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f, fill = false),
                )
                Spacer(modifier = Modifier.weight(1f))
                val moodIcon = moodEmoji(mood)
                if (moodIcon.isNotEmpty()) {
                    Text(
                        text = moodIcon,
                        fontSize = 24.sp,
                        modifier = Modifier
                            .clickable { sheet = "mood" }
                            .padding(8.dp),
                    )
                } else {
                    IconButton(onClick = { sheet = "mood" }) {
                        Icon(
                            EditorActionIcons.mood,
                            contentDescription = stringResource(R.string.m2_mood_button),
                            tint = CangxiaInk,
                        )
                    }
                }
                IconButton(onClick = { showDraftPreview = true }) {
                    Icon(EditorActionIcons.preview, contentDescription = "预览保存后的效果", tint = CangxiaInk)
                }
                IconButton(
                    onClick = {
                        viewModel.toggleEyeProtection()
                        val msg = if (!eyeProtection) {
                            context.getString(R.string.eye_protection_on)
                        } else {
                            context.getString(R.string.eye_protection_off)
                        }
                        Toast.makeText(context, msg, Toast.LENGTH_SHORT).show()
                    },
                ) {
                    Icon(
                        EditorActionIcons.eyeProtection(eyeProtection),
                        contentDescription = stringResource(R.string.eye_protection),
                        tint = CangxiaInk,
                    )
                }
                TextButton(onClick = ::save) {
                    Text(
                        text = stringResource(R.string.save),
                        style = MaterialTheme.typography.titleMedium,
                        color = CangxiaAccentDark,
                    )
                }
            }
        },
        bottomBar = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(CangxiaPaper)
                    .imePadding(),
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(1.dp)
                        .background(CangxiaBorder),
                )
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState())
                        .padding(vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    EditorToolButton(
                        icon = EditorActionIcons.voice,
                        label = stringResource(R.string.m2_tool_voice),
                        onClick = ::openVoiceRecorder,
                    )
                    EditorToolButton(
                        icon = EditorActionIcons.draw,
                        label = stringResource(R.string.m2_tool_draw),
                        onClick = { sheet = "drawChooser" },
                    )
                    // The photo/video picker owns its own launcher, so the
                    // button itself is the toolbar item (not a plain icon).
                    MediaPickerButton(onPicked = ::onMediaPicked)
                    EditorToolButton(
                        icon = EditorActionIcons.background,
                        label = "背景",
                        onClick = { sheet = "noteBackground" },
                    )
                    EditorToolButton(
                        icon = EditorActionIcons.paper,
                        label = "纸张",
                        onClick = { sheet = "paper" },
                    )
                    EditorToolButton(
                        icon = EditorActionIcons.fold,
                        label = "折叠",
                        onClick = { sheet = "fold" },
                    )
                    EditorToolButton(
                        icon = EditorActionIcons.bullet,
                        label = stringResource(R.string.m2_tool_bullet),
                        onClick = { sheet = "bullet" },
                    )
                    EditorToolButton(
                        icon = EditorActionIcons.emoji,
                        label = stringResource(R.string.m2_tool_emoji),
                        onClick = { sheet = "emoji" },
                    )
                    EditorToolButton(
                        icon = EditorActionIcons.tag,
                        label = stringResource(R.string.m2_tool_tag),
                        onClick = { showTags = !showTags },
                    )
                    EditorToolButton(
                        icon = EditorActionIcons.font,
                        label = stringResource(R.string.m2_tool_font),
                        onClick = { sheet = "font" },
                    )
                    EditorToolButton(
                        icon = EditorActionIcons.sticker,
                        label = stringResource(R.string.m2_tool_sticker),
                        onClick = { sheet = "sticker" },
                    )
                }
            }
        },
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp),
        ) {
            Spacer(modifier = Modifier.height(8.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                TextButton(onClick = { showCreatedDatePicker = true }) {
                    Text(formatDate(createdAt), style = MaterialTheme.typography.labelMedium, color = CangxiaAccentDark)
                }
                TextButton(onClick = {
                    timeInput = java.time.Instant.ofEpochMilli(createdAt).atZone(localZone).toLocalTime()
                        .format(DateTimeFormatter.ofPattern("HH:mm", Locale.ROOT))
                    timeInputError = false
                    showCreatedTimeDialog = true
                }) {
                    Text(java.time.Instant.ofEpochMilli(createdAt).atZone(localZone).toLocalTime()
                        .format(DateTimeFormatter.ofPattern("HH:mm", Locale.ROOT)), style = MaterialTheme.typography.labelMedium, color = CangxiaAccentDark)
                }
                Spacer(modifier = Modifier.weight(1f))
                if (draftSaved) {
                    Text(
                        text = stringResource(R.string.editor_draft_saved),
                        style = MaterialTheme.typography.labelMedium,
                        color = hintColor,
                    )
                }
                val moodIcon = moodEmoji(mood)
                if (moodIcon.isNotEmpty()) {
                    Text(
                        text = moodIcon,
                        fontSize = 24.sp,
                        modifier = Modifier
                            .clickable { sheet = "mood" }
                            .padding(start = 8.dp),
                    )
                }
            }
            TextField(
                value = title,
                onValueChange = { title = it },
                placeholder = {
                    Text(
                        text = stringResource(R.string.editor_title_hint),
                        style = MaterialTheme.typography.titleLarge,
                        color = hintColor,
                    )
                },
                textStyle = MaterialTheme.typography.titleLarge.copy(
                    color = effectiveTextColor,
                    fontFamily = textFontFamily,
                    fontWeight = textFontWeight,
                    fontSize = (fontSizeSp + 4).sp,
                    textAlign = textAlignment,
                ),
                singleLine = true,
                colors = fieldColors,
                modifier = Modifier.fillMaxWidth(),
            )
            Spacer(modifier = Modifier.height(1.dp))
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(1.dp)
                    .background(CangxiaBorder),
            )
            if (showTags || tags.isNotEmpty()) {
                Spacer(modifier = Modifier.height(8.dp))
                TagEditor(tags = tags, onTagsChange = { tags = it })
            }
            Spacer(modifier = Modifier.height(8.dp))
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(640.dp)
                    .background(backgroundColors(backgroundKey).first),
            ) {
                if (backgroundKey == "photo" && envelopeBackgroundPath.isNotBlank()) {
                    NoteBackgroundImage(envelopeBackgroundPath, Modifier.matchParentSize())
                }
                if (!backgroundKey.startsWith("custom:") && backgroundKey != "photo") {
                    PaperPatternDecoration(backgroundKey, Modifier.matchParentSize())
                }
                if (!hasRenderableInlineMedia) {
                    TextField(
                        value = bodyState,
                        onValueChange = { onBodyChange(it) },
                        placeholder = {
                            Text(
                                text = stringResource(R.string.editor_body_hint),
                                style = MaterialTheme.typography.bodyLarge,
                                color = hintColor,
                            )
                        },
                        textStyle = MaterialTheme.typography.bodyLarge.copy(
                            color = effectiveTextColor,
                            fontFamily = textFontFamily,
                            fontWeight = textFontWeight,
                            fontSize = fontSizeSp.sp,
                            textAlign = textAlignment,
                        ),
                        colors = fieldColors,
                        modifier = Modifier.fillMaxSize().padding(if (backgroundKey == "plantBorder") 26.dp else 0.dp),
                    )
                } else {
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(if (backgroundKey == "plantBorder") 26.dp else 0.dp)
                            .verticalScroll(rememberScrollState()),
                    ) {
                        bodySegments.forEachIndexed { segmentIndex, segment ->
                            val inlineItem = segment.anchorId?.let { attachmentsByAnchor[it] }
                            if (inlineItem != null) {
                                val attachmentIndex = attachments.indexOfFirst { it.anchorId == inlineItem.anchorId }
                                EditorAttachmentBlock(
                                    item = inlineItem,
                                    onDelete = { removeAttachment(attachmentIndex) },
                                    onTransformChange = { scale, rotation, x, y ->
                                        attachments.getOrNull(attachmentIndex)?.let { current ->
                                            attachments[attachmentIndex] = current.copy(
                                                scale = scale, rotation = rotation, offsetX = x, offsetY = y,
                                            )
                                        }
                                    },
                                )
                            } else {
                                val shownText = segment.text ?: segment.token.orEmpty()
                                val sourceStart = segment.start.coerceIn(0, bodyState.text.length)
                                val sourceEnd = segment.endExclusive.coerceIn(sourceStart, bodyState.text.length)
                                val globalSelection = bodyState.selection
                                val localStart = (globalSelection.start - sourceStart).coerceIn(0, shownText.length)
                                val localEnd = (globalSelection.end - sourceStart).coerceIn(0, shownText.length)
                                val fieldKey = "text-${bodySegments.take(segmentIndex).lastOrNull { it.anchorId != null }?.anchorId.orEmpty()}-${bodySegments.drop(segmentIndex + 1).firstOrNull { it.anchorId != null }?.anchorId.orEmpty()}-$segmentIndex"
                                androidx.compose.runtime.key(fieldKey) {
                                    TextField(
                                        value = TextFieldValue(
                                            text = shownText,
                                            selection = TextRange(localStart, localEnd),
                                        ),
                                        onValueChange = { localValue ->
                                            val raw = bodyState.text
                                            val updated = raw.substring(0, sourceStart) + localValue.text + raw.substring(sourceEnd)
                                            val selection = TextRange(
                                                (sourceStart + localValue.selection.start).coerceIn(0, updated.length),
                                                (sourceStart + localValue.selection.end).coerceIn(0, updated.length),
                                            )
                                            val composition = localValue.composition?.let { range ->
                                                TextRange(
                                                    (sourceStart + range.start).coerceIn(0, updated.length),
                                                    (sourceStart + range.end).coerceIn(0, updated.length),
                                                )
                                            }
                                            onBodyChange(TextFieldValue(updated, selection, composition))
                                        },
                                        placeholder = if (segmentIndex == 0 && shownText.isEmpty()) {
                                            { Text(stringResource(R.string.editor_body_hint), style = MaterialTheme.typography.bodyLarge, color = hintColor) }
                                        } else null,
                                        textStyle = MaterialTheme.typography.bodyLarge.copy(
                                            color = effectiveTextColor,
                                            fontFamily = textFontFamily,
                                            fontWeight = textFontWeight,
                                            fontSize = fontSizeSp.sp,
                                            textAlign = textAlignment,
                                        ),
                                        colors = fieldColors,
                                        modifier = Modifier.fillMaxWidth(),
                                    )
                                }
                            }
                        }
                    }
                }
                if (backgroundKey == "plantBorder") PlantBorderDecoration(Modifier.matchParentSize())

            }
            if (showBodyError) {
                Text(
                    text = stringResource(R.string.editor_body_required),
                    style = MaterialTheme.typography.bodyMedium,
                    color = CangxiaAccentDark,
                    modifier = Modifier.padding(vertical = 8.dp),
                )
            }
            if (fallbackAttachmentIndexes.isNotEmpty()) {
                Spacer(modifier = Modifier.height(12.dp))
                Text(
                    text = "未放入正文锚点的附件",
                    style = MaterialTheme.typography.labelMedium,
                    color = hintColor,
                )
                Spacer(modifier = Modifier.height(8.dp))
                for (index in fallbackAttachmentIndexes) {
                    val item = attachments[index]
                    EditorAttachmentBlock(
                        item = item,
                        onDelete = { removeAttachment(index) },
                        onTransformChange = { scale, rotation, x, y ->
                            attachments.getOrNull(index)?.let { current ->
                                attachments[index] = current.copy(scale = scale, rotation = rotation, offsetX = x, offsetY = y)
                            }
                        },
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                }
            }
        }
    }

    if (showDraftPreview) {
        Dialog(onDismissRequest = { showDraftPreview = false }, properties = DialogProperties(usePlatformDefaultWidth = false)) {
            Column(Modifier.fillMaxSize().background(pageBackground)) {
                Row(Modifier.fillMaxWidth().padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                    Text("预览 · 保存后的样子", style = MaterialTheme.typography.titleMedium, color = CangxiaInk, modifier = Modifier.weight(1f))
                    TextButton(onClick = { showDraftPreview = false }) { Text("返回编辑") }
                }
                Box(Modifier.fillMaxSize().padding(horizontal = 16.dp, vertical = 8.dp).clip(RoundedCornerShape(14.dp)).background(backgroundColors(backgroundKey).first)) {
                    if (backgroundKey == "photo" && envelopeBackgroundPath.isNotBlank()) NoteBackgroundImage(envelopeBackgroundPath, Modifier.fillMaxSize())
                    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(20.dp)) {
                        Text(title.ifBlank { "未命名" }, style = MaterialTheme.typography.headlineSmall, color = effectiveTextColor)
                        Text("创建：${formatDateTime(createdAt)}", style = MaterialTheme.typography.labelMedium, color = hintColor)
                        Spacer(Modifier.height(16.dp))
                        Text(bodyState.text, style = MaterialTheme.typography.bodyLarge.copy(color = effectiveTextColor, fontFamily = textFontFamily, fontWeight = textFontWeight, fontSize = fontSizeSp.sp, textAlign = textAlignment))
                        Spacer(Modifier.height(16.dp))
                        attachments.forEach { item ->
                            when (item.kind) {
                                "voice" -> Text("♫ 录音 · ${item.extra} 秒", color = effectiveTextColor)
                                "sticker" -> Text(item.stickerEmoji, fontSize = 48.sp)
                                "photo", "drawing" -> PhotoBlock(fileName = item.path, onDelete = {})
                                "video" -> Text("▶ 视频附件", color = effectiveTextColor)
                            }
                            Spacer(Modifier.height(8.dp))
                        }
                    }
                }
            }
        }
    }

    if (showCreatedDatePicker) {
        val datePickerState = rememberDatePickerState(
            initialSelectedDateMillis = Instant.ofEpochMilli(createdAt).atZone(ZoneOffset.UTC)
                .toLocalDate().atStartOfDay(ZoneOffset.UTC).toInstant().toEpochMilli(),
        )
        DatePickerDialog(
            onDismissRequest = { showCreatedDatePicker = false },
            confirmButton = {
                TextButton(onClick = {
                    datePickerState.selectedDateMillis?.let { selectedMillis ->
                        val selectedDate = Instant.ofEpochMilli(selectedMillis).atZone(ZoneOffset.UTC).toLocalDate()
                        val localTime = Instant.ofEpochMilli(createdAt).atZone(localZone).toLocalTime()
                        createdAt = LocalDateTime.of(selectedDate, localTime).atZone(localZone).toInstant().toEpochMilli()
                        timestampEdited = true
                    }
                    showCreatedDatePicker = false
                }) { Text("确定") }
            },
            dismissButton = { TextButton(onClick = { showCreatedDatePicker = false }) { Text("取消") } },
        ) { DatePicker(state = datePickerState) }
    }
    if (showCreatedTimeDialog) {
        androidx.compose.material3.AlertDialog(
            onDismissRequest = { showCreatedTimeDialog = false },
            title = { Text("记录时间") },
            text = {
                Column {
                    Text("使用 24 小时制，格式为 时:分。")
                    TextField(
                        value = timeInput,
                        onValueChange = { timeInput = it.take(5); timeInputError = false },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Ascii),
                        isError = timeInputError,
                        placeholder = { Text("例如 09:30") },
                    )
                    if (timeInputError) Text("请输入有效时间，例如 09:30。", color = MaterialTheme.colorScheme.error)
                }
            },
            confirmButton = {
                TextButton(onClick = {
                    val updated = applyClockTime(timeInput, createdAt, localZone)
                    if (updated == null) timeInputError = true else {
                        createdAt = updated
                        timestampEdited = true
                        showCreatedTimeDialog = false
                    }
                }) { Text("确定") }
            },
            dismissButton = { TextButton(onClick = { showCreatedTimeDialog = false }) { Text("取消") } },
        )
    }

    when (sheet) {
        "voice" -> VoiceRecorderSheet(
            onVoiceSaved = { fileName, durationSec ->
                insertInlineAttachment(
                    EditorAttachment(
                        kind = "voice",
                        path = fileName,
                        extra = durationSec.toString(),
                    ),
                )
                sheet = null
            },
            onDismiss = { sheet = null },
        )
        "drawChooser" -> ModalBottomSheet(onDismissRequest = { sheet = null }) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp)
                    .padding(bottom = 32.dp),
            ) {
                Text(
                    text = stringResource(R.string.m2_draw_choose_title),
                    fontSize = 18.sp,
                    color = CangxiaInk,
                )
                Spacer(modifier = Modifier.height(16.dp))
                Button(
                    onClick = {
                        drawMode = "sticker"
                        sheet = "drawing"
                    },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = CangxiaAccent,
                        contentColor = CangxiaInk,
                    ),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Text(text = stringResource(R.string.m2_draw_sticker))
                }
                Spacer(modifier = Modifier.height(12.dp))
                Button(
                    onClick = {
                        drawMode = "picture"
                        sheet = "drawing"
                    },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = CangxiaAccent,
                        contentColor = CangxiaInk,
                    ),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Text(text = stringResource(R.string.m2_draw_picture))
                }
            }
        }
        "drawing" -> ModalBottomSheet(onDismissRequest = { sheet = null }) {
            DrawingPad(
                initialMode = drawMode,
                onDrawingSaved = { fileName, mode ->
                    insertInlineAttachment(
                        EditorAttachment(kind = "drawing", path = fileName, extra = mode),
                    )
                    sheet = null
                },
                onDismiss = { sheet = null },
            )
        }
        "paper" -> BackgroundPickerSheet(
            selectedKey = backgroundKey,
            selectedPaperSize = foldPaperSize,
            onSelected = { backgroundKey = it },
            onPaperSizeSelected = { foldPaperSize = it },
            onDismiss = { sheet = null },
        )
        "noteBackground" -> NoteBackgroundPickerSheet(
            colorHex = runCatching { android.graphics.Color.parseColor(backgroundKey.removePrefix("custom:")) }.fold(
                onSuccess = { "#%06X".format(it and 0xFFFFFF) }, onFailure = { "#FBFAF6" },
            ),
            imageSelected = backgroundKey == "photo" && envelopeBackgroundPath.isNotBlank(),
            onColorChanged = { backgroundKey = "custom:$it" },
            onUploadImage = {
                sheet = null
                envelopeImagePicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
            },
            onRemoveImage = {
                envelopeBackgroundPath = ""
                backgroundKey = "paper"
            },
            onDismiss = { sheet = null },
        )
        "fold" -> ModalBottomSheet(onDismissRequest = { sheet = null }) {
            FoldPanel(
                selected = fold,
                onSelected = { fold = it },
            )
        }
        "bullet" -> BulletPickerSheet(
            onPicked = { insertBullet(it) },
            onDismiss = { sheet = null },
        )
        "emoji" -> EmojiPickerSheet(
            onPicked = {
                insertAtCursor(it)
                sheet = null
            },
            onDismiss = { sheet = null },
        )
        "font" -> ModalBottomSheet(onDismissRequest = { sheet = null }) {
            FontPanel(
                currentFamily = fontFamily,
                currentSizeSp = fontSizeSp,
                currentColorHex = fontColorHex,
                currentAlign = textAlign,
                onFamily = { fontFamily = it },
                onSize = { fontSizeSp = it },
                onColor = { fontColorHex = it },
                onAlign = { textAlign = it },
            )
        }
        "sticker" -> StickerPickerSheet(
            onPicked = { sticker, _ ->
                insertInlineAttachment(
                    EditorAttachment(kind = "sticker", path = "", stickerEmoji = sticker),
                )
                sheet = null
            },
            onDismiss = { sheet = null },
        )
        "mood" -> MoodPickerSheet(
            onPicked = {
                mood = it
                sheet = null
            },
            onDismiss = { sheet = null },
        )
    }
}

/** One toolbar tool: an icon over a small label. */
@Composable
private fun EditorToolButton(
    icon: ImageVector,
    label: String,
    onClick: () -> Unit,
) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier
            .clickable(onClick = onClick)
            .padding(horizontal = 10.dp, vertical = 6.dp),
    ) {
        Icon(
            icon,
            contentDescription = label,
            tint = CangxiaInk,
            modifier = Modifier.size(24.dp),
        )
        Spacer(modifier = Modifier.height(2.dp))
        Text(
            text = label,
            fontSize = 11.sp,
            color = CangxiaInk,
            maxLines = 1,
        )
    }
}
