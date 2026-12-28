package com.zilo1002.cangxia.ui.editor

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.zilo1002.cangxia.data.Attachment
import com.zilo1002.cangxia.data.PendingAttachment
import com.zilo1002.cangxia.data.InlineMediaAnchors
import com.zilo1002.cangxia.data.MediaKinds
import com.zilo1002.cangxia.data.MediaLayout
import com.zilo1002.cangxia.ui.editor.features.MovableBlock
import com.zilo1002.cangxia.ui.editor.features.EditableMedia
import com.zilo1002.cangxia.data.MediaTools
import com.zilo1002.cangxia.ui.editor.features.PhotoBlock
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
    /** 1.6.7: stable key of this item in the editor (selection of the floating toolbar). */
    val mediaKey: String get() = anchorId ?: "$kind:$path"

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
            // 2.5.1.1: a GIF stored by an older version as a photo (its file ends .gif) loads as a GIF;
            // saving it from the editor then writes the gif kind while keeping every layout suffix.
            val effective = MediaKinds.effectiveKind(attachment.kind, attachment.path)
            return EditorAttachment(
                kind = effective,
                path = attachment.path,
                extra = base,
                stickerEmoji = if (attachment.kind == "sticker") base.substringBefore("|") else "",
                saved = attachment,
                anchorId = InlineMediaAnchors.anchorIdFromExtra(attachment.extra),
                scale = if (transformed) values[0].coerceIn(0.5f, 3f) else 1f,
                rotation = if (transformed) values[1] else 0f,
                offsetX = if (transformed) values[2] else 0f,
                offsetY = if (transformed) values[3] else 0f,
                layout = if (effective in LAYOUT_KINDS) MediaLayout.parse(attachment.extra) else MediaLayout.DEFAULT,
            )
        }

        /** Inserted pictures, videos and GIFs get the layout options. */
        val LAYOUT_KINDS = setOf("photo", "video", "gif")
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
    /** 1.6.7: this picture / video shows the floating toolbar. */
    selected: Boolean = false,
    onSelect: () -> Unit = {},
    onDeselect: () -> Unit = {},
    onPositioned: (androidx.compose.ui.layout.LayoutCoordinates) -> Unit = {},
    /** 2.5.1.2: fill the caller's wrap-pairing cell (see EditableMedia). */
    fillWidth: Boolean = false,
    /** 2.5.7.5 table block: new encoded table data / layer move (-2..+2). */
    onTableChange: (String) -> Unit = {},
    onTableLayerChange: (Int) -> Unit = {},
    tableTextColor: Color = Color.Unspecified,
    /** Floating 表格工具 in the editor: controlled selection + active-table tracking. */
    tableSelection: com.zilo1002.cangxia.ui.editor.features.TableCellRange? = null,
    onTableSelectionChange: ((com.zilo1002.cangxia.ui.editor.features.TableCellRange) -> Unit)? = null,
    onTableActivate: () -> Unit = {},
    tableActive: Boolean = false,
    onTableOpenTools: () -> Unit = {},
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
        "photo", "video", "gif" -> EditableMedia(
            // 1.6.7: tap → floating toolbar next to it (适应、放大、缩小、旋转、删除、左、右、更多); 🔍 = full screen.
            isVideo = item.kind == "video",
            isGif = item.kind == "gif",
            fileName = item.path,
            layout = item.layout,
            rotation = MediaTools.normalize(item.rotation),
            selected = selected,
            captionColor = captionColor,
            onSelect = onSelect,
            onClose = onDeselect,
            onPositioned = onPositioned,
            onLayoutChange = onLayoutChange,
            onRotationChange = { onTransformChange(item.scale, it, item.offsetX, item.offsetY) },
            onDelete = onDelete,
            fillWidth = fillWidth,
        )
        "table" -> com.zilo1002.cangxia.data.NoteTableData.decode(item.extra)?.let { table ->
            com.zilo1002.cangxia.ui.editor.features.TableBlockView(
                data = table,
                editable = true,
                textColor = if (tableTextColor == Color.Unspecified) com.zilo1002.cangxia.ui.theme.CangxiaInk else tableTextColor,
                onChange = { onTableChange(it.encode()) },
                onDelete = onDelete,
                onLayerChange = onTableLayerChange,
                selection = tableSelection,
                onSelectionChange = onTableSelectionChange,
                onActivate = onTableActivate,
                // Selected table shows a floating bar under itself; no inline bar/panel.
                inlineTools = false,
                isActive = tableActive,
                onOpenTools = onTableOpenTools,
                onPositioned = onPositioned,
            )
        }
        "drawing" -> MovableBlock(
            content = {
                Box(modifier = Modifier.padding(top = 40.dp).fillMaxWidth()) {
                    PhotoBlock(fileName = item.path, onDelete = null)
                }
            },
            fullScreenContent = { PhotoBlock(fileName = item.path, onDelete = null, fullScreen = true) },
            fullScreenFile = item.path,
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
