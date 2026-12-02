package com.zilo1002.cangxia.ui.editor

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.zilo1002.cangxia.data.Attachment
import com.zilo1002.cangxia.data.PendingAttachment
import com.zilo1002.cangxia.data.InlineMediaAnchors
import com.zilo1002.cangxia.data.MediaLayout
import com.zilo1002.cangxia.ui.editor.features.MovableBlock
import com.zilo1002.cangxia.ui.editor.features.LaidOutMedia
import com.zilo1002.cangxia.ui.editor.features.MediaLayoutSheet
import com.zilo1002.cangxia.ui.editor.features.mediaShape
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import com.zilo1002.cangxia.ui.editor.features.PhotoBlock
import com.zilo1002.cangxia.ui.editor.features.VideoBlock
import com.zilo1002.cangxia.ui.editor.features.VoicePlayer

/**
 * One attachment in the editor, saved or not yet saved.
 * [saved] is the stored row when the item came from the database.
 * Voice extra is duration seconds as digits; drawing extra is its mode
 * ("sticker" | "picture"); sticker emoji lives in [stickerEmoji] and is
 * written back as the attachment extra on save.
 */
internal data class EditorAttachment(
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
    /** 1.6.6: alignment, size, corners, frame and caption (photos and videos only; default = the old look). */
    val layout: MediaLayout = MediaLayout.DEFAULT,
) {
    fun toPending(position: Int): PendingAttachment {
        val base = if (kind == "sticker") stickerEmoji else InlineMediaAnchors.semanticExtra(extra)
        val anchored = anchorId?.let { "$base|anchor=$it" } ?: base
        val transformed = if (kind == "voice") anchored else "$anchored|xfm=$scale,$rotation,$offsetX,$offsetY"
        val metadata = if (kind in LAYOUT_KINDS) transformed + layout.encode() else transformed
        return PendingAttachment(kind = kind, path = path, extra = metadata, position = position)
    }

    companion object {
        fun fromAttachment(attachment: Attachment): EditorAttachment {
            val base = InlineMediaAnchors.semanticExtra(attachment.extra)
            val transform = attachment.extra.substringAfter("|xfm=", "").substringBefore("|")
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
                layout = if (attachment.kind in LAYOUT_KINDS) MediaLayout.parse(attachment.extra) else MediaLayout.DEFAULT,
            )
        }

        /** Inserted pictures and videos get the layout options. */
        val LAYOUT_KINDS = setOf("photo", "video")
    }
}

@Composable
internal fun EditorAttachmentBlock(
    item: EditorAttachment,
    onDelete: () -> Unit,
    onTransformChange: (scale: Float, rotation: Float, offsetX: Float, offsetY: Float) -> Unit,
    /** 1.6.6: a picture's / video's new layout (alignment, size, corners, frame, caption). */
    onLayoutChange: (MediaLayout) -> Unit = {},
    captionColor: Color = com.zilo1002.cangxia.ui.theme.CangxiaMuted,
) {
    when (item.kind) {
        "voice" -> VoicePlayer(
            fileName = item.path,
            durationSec = com.zilo1002.cangxia.ui.editor.features.voiceDurationFromExtra(item.extra),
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
        "drawing", "photo", "video" -> {
            val hasLayout = item.kind in EditorAttachment.LAYOUT_KINDS
            var showLayout by remember { mutableStateOf(false) }
            MovableBlock(
                content = {
                    // 1.6.6: exactly ONE delete button (MovableBlock's); the inner blocks no longer draw their own.
                    Box(modifier = Modifier.padding(top = 40.dp).fillMaxWidth()) {
                        if (hasLayout) {
                            LaidOutMedia(item.layout, captionColor, onTap = if (item.kind == "photo") ({ showLayout = true }) else null) {
                                if (item.kind == "photo") PhotoBlock(fileName = item.path, onDelete = null, shape = mediaShape(item.layout))
                                else VideoBlock(fileName = item.path, onDelete = null, shape = mediaShape(item.layout), fixedHeight = item.layout.isDefault || item.layout.widthFraction == 1f)
                            }
                        } else {
                            PhotoBlock(fileName = item.path, onDelete = null)
                        }
                    }
                },
                fullScreenContent = {
                    when (item.kind) {
                        "drawing", "photo" -> PhotoBlock(fileName = item.path, onDelete = null, fullScreen = true)
                        else -> VideoBlock(fileName = item.path, onDelete = null, fullScreen = true)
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
                onLayoutClick = if (hasLayout) ({ showLayout = true }) else null,
            )
            if (showLayout) {
                MediaLayoutSheet(
                    layout = item.layout,
                    isVideo = item.kind == "video",
                    onChange = onLayoutChange,
                    onDismiss = { showLayout = false },
                )
            }
        }
    }
}

/** Parses "#RRGGBB" / "#AARRGGBB" (or the same without "#"); [fallback] on bad input. */
internal fun parseHexColor(hex: String, fallback: Color): Color {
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
internal fun parseTags(tags: String): List<String> =
    tags.split(",")
        .map { it.trim().removePrefix("#") }
        .filter { it.isNotEmpty() }
