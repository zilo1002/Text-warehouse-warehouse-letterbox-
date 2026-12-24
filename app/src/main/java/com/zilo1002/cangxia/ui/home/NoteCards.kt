package com.zilo1002.cangxia.ui.home

import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.draw.shadow
import com.zilo1002.cangxia.ui.editor.features.voiceDurationFromExtra

import com.zilo1002.cangxia.util.tr
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.PushPin
import androidx.compose.material3.Icon

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.combinedClickable
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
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
import android.os.Build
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
import com.zilo1002.cangxia.ui.editor.features.moodEmoji
import com.zilo1002.cangxia.ui.theme.CangxiaAccent
import com.zilo1002.cangxia.ui.theme.CangxiaBackground
import com.zilo1002.cangxia.ui.theme.CangxiaBorder
import com.zilo1002.cangxia.ui.theme.CangxiaMuted
import com.zilo1002.cangxia.ui.theme.CangxiaPaper
import com.zilo1002.cangxia.ui.theme.readableInk
import com.zilo1002.cangxia.ui.theme.readingCardFontKey
import com.zilo1002.cangxia.ui.theme.readingCardTextColor
import com.zilo1002.cangxia.ui.theme.homeCardColors
import com.zilo1002.cangxia.ui.editor.features.rememberFontFamily
import com.zilo1002.cangxia.ui.theme.ThemeText
import com.zilo1002.cangxia.ui.theme.UserTheme
import com.zilo1002.cangxia.ui.theme.opaqueOver
import com.zilo1002.cangxia.ui.theme.themeCardSurfaceColor
import com.zilo1002.cangxia.ui.theme.sceneCardTape
import com.zilo1002.cangxia.ui.theme.sceneCardArt
import com.zilo1002.cangxia.ui.theme.isLighthouseLetter
import com.zilo1002.cangxia.ui.theme.isSunsetPostbox
import com.zilo1002.cangxia.ui.theme.isChristmasB
import com.zilo1002.cangxia.ui.photo.cardPhoto
import com.zilo1002.cangxia.ui.photo.rememberCardPhoto
import com.zilo1002.cangxia.ui.editor.features.backgroundColors
import com.zilo1002.cangxia.util.formatDateTime
import com.zilo1002.cangxia.util.formatDate
import com.zilo1002.cangxia.ui.theme.PaperMinimalDate
import com.zilo1002.cangxia.ui.theme.isPaperMinimal
import com.zilo1002.cangxia.ui.theme.globalThemeCardShadow
import com.zilo1002.cangxia.ui.theme.globalThemeCardOverlay
import com.zilo1002.cangxia.ui.theme.plushSelectedEar
import com.zilo1002.cangxia.ui.theme.isPlushStarBlue
import com.zilo1002.cangxia.ui.theme.PlushEarPink
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.font.FontWeight

@Composable
internal fun MediaMiniThumbnail(attachment: Attachment, onClick: () -> Unit) {
    val thumbnail = rememberAttachmentThumbnail(attachment)
    Box(Modifier.size(42.dp).clip(RoundedCornerShape(6.dp)).background(CangxiaBackground).clickable(onClick = onClick), contentAlignment = Alignment.Center) {
        thumbnail?.let { Image(bitmap = it, contentDescription = null, modifier = Modifier.fillMaxSize(), contentScale = ContentScale.Crop) }
            ?: ThemeText(
                when (com.zilo1002.cangxia.data.MediaKinds.effectiveKind(attachment.kind, attachment.path)) {
                    "video" -> "▶"
                    "gif" -> tr(R.string.kind_gif)
                    else -> "✎"
                },
                color = CangxiaMuted, style = MaterialTheme.typography.labelSmall,
                backgroundForOutline = CangxiaBackground,
            )
    }
}

/**
 * 1.8.1: a media thumbnail from the shared [WaterfallThumbCache]: shown at once when already decoded, otherwise
 * decoded on [Dispatchers.IO] (never on the main thread) and kept for the next card or tile showing it.
 */
@Composable
internal fun rememberAttachmentThumbnail(attachment: Attachment): ImageBitmap? {
    val context = LocalContext.current
    val thumbnail by produceState(initialValue = WaterfallThumbCache.peek(attachment), attachment.path, attachment.kind) {
        if (value == null) value = withContext(Dispatchers.IO) { WaterfallThumbCache.load(context.applicationContext, attachment) }
    }
    return thumbnail
}

/**
 * Decodes a media thumbnail (call off the main thread). Pictures are sampled down to about 512 px; video frames are
 * taken already scaled to [videoMaxPx] where the system can (API 27+), instead of a full-size frame.
 */
internal fun loadAttachmentThumbnail(context: android.content.Context, attachment: Attachment, videoMaxPx: Int = 512): ImageBitmap? = runCatching {
    val file = MediaFiles.file(context, attachment.path)
    if (!file.isFile) return@runCatching null
    val bitmap = if (attachment.kind == "video") {
        val retriever = MediaMetadataRetriever()
        try {
            retriever.setDataSource(file.absolutePath)
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O_MR1) {
                retriever.getScaledFrameAtTime(0, MediaMetadataRetriever.OPTION_CLOSEST_SYNC, videoMaxPx, videoMaxPx)
                    ?: retriever.getFrameAtTime(0, MediaMetadataRetriever.OPTION_CLOSEST_SYNC)
            } else {
                retriever.getFrameAtTime(0, MediaMetadataRetriever.OPTION_CLOSEST_SYNC)
            }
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
    val thumbnail = rememberAttachmentThumbnail(attachment)
    Column(
        modifier = Modifier.width(100.dp).clip(RoundedCornerShape(10.dp))
            .background(CangxiaPaper).border(if (isSelected) 2.dp else 1.dp, if (isSelected) CangxiaAccent else CangxiaBorder, RoundedCornerShape(10.dp))
            .combinedClickable(onClick = onClick, onLongClick = onLongClick).padding(4.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Box(Modifier.fillMaxWidth().height(96.dp).clip(RoundedCornerShape(7.dp)).background(CangxiaBackground), contentAlignment = Alignment.Center) {
            thumbnail?.let { Image(bitmap = it, contentDescription = null, modifier = Modifier.fillMaxSize(), contentScale = ContentScale.Crop) }
                ?: ThemeText(
                    when (com.zilo1002.cangxia.data.MediaKinds.effectiveKind(attachment.kind, attachment.path)) {
                        "video" -> tr(R.string.video_tile)
                        "gif" -> tr(R.string.kind_gif)
                        else -> tr(R.string.kind_drawing)
                    },
                    color = CangxiaMuted,
                    backgroundForOutline = CangxiaBackground,
                )
            if (attachment.kind == "video") {
                Text("▶", color = Color.White, modifier = Modifier.align(Alignment.Center).background(Color(0x77000000), RoundedCornerShape(20.dp)).padding(horizontal = 8.dp, vertical = 4.dp))
            }
        }
        ThemeText(when (com.zilo1002.cangxia.data.MediaKinds.effectiveKind(attachment.kind, attachment.path)) { "photo" -> tr(R.string.kind_photo); "gif" -> tr(R.string.kind_gif); "video" -> tr(R.string.kind_video); else -> tr(R.string.kind_drawing) }, style = MaterialTheme.typography.labelSmall, color = CangxiaMuted, backgroundForOutline = CangxiaPaper)
    }
}

/** 1.8.6 置顶: a small pin shown on pinned letters' cards and rows. */
@Composable
internal fun PinnedMark(tint: Color, modifier: Modifier = Modifier) {
    Icon(
        Icons.Default.PushPin,
        contentDescription = tr(R.string.pinned_mark),
        tint = tint,
        modifier = modifier.size(14.dp),
    )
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
    onSetImportance: (Long, Int) -> Unit = { _, _ -> },
) {
    var importanceDialog by remember(note.id) { androidx.compose.runtime.mutableStateOf(false) }
    val (noteSurfaceColor, paperTextColor) = backgroundColors(note.backgroundKey)
    // 1.6.4: an uploaded picture is painted behind the card, cropped to the card's own (text-sized) bounds.
    val photo = rememberCardPhoto(note.backgroundKey, note.envelopeBackgroundPath, note.envelopeCropX, note.envelopeCropY)
    // 2.0.5 主题: a plain-paper letter takes the theme's card colour; a letter's own colour or picture stays.
    val palette = com.zilo1002.cangxia.ui.theme.CangxiaPalettes.current
    val style = palette.card
    // 2.5.1.8: surface + content/meta ink resolve through the one shared home-card resolver
    // (homeCardColors) — the identical gating this card had inline since 2.5.1.5/2.5.1.6
    // (plain-paper themed path, explicit-material path, own paper / photo otherwise; content
    // mirrors the reading colour, meta follows the surface). Moments cards resolve through
    // the same function, so the two views cannot drift onto different colours again.
    val colors = homeCardColors(palette, note.backgroundKey, noteSurfaceColor, paperTextColor, note.fontColorHex, photo?.palette?.text)
    // 2.4.9.7 方案 A: 纸笺极简 + plain paper -> borderless list row (title + date, one-line summary, thin divider). Own-colour / photo letters keep their card look.
    val paperMinimalRow = palette.isPaperMinimal && colors.plainThemed
    // 2.5.5.8 三套场景主题：主题卡面（普通纸、无照片）才画专用小图/斜纹，落日邮筒三色轮换卡面。
    val sceneArt = colors.plainThemed && photo == null &&
        (palette.isLighthouseLetter || palette.isSunsetPostbox || palette.isChristmasB)
    val surface = if (sceneArt && palette.isSunsetPostbox) com.zilo1002.cangxia.ui.theme.sunsetCardSurface(note.id) else colors.surface
    // 2.5.1.5 outline ground: what is actually visible behind this card's theme lettering — the
    // card fill composited over the home backdrop (+ user picture at its transparency). Null
    // off the themed path, where the letter's own paper/photo keeps governing its text.
    // 2.5.1.6: judged against EVERY backdrop ground (picture average + light/dark extremes,
    // frosted wash included) composited under this card's fill — the average alone let white
    // lettering vanish on a light corner of a dark photo.
    val themedCardGrounds: List<Color>? = if (colors.themedSurface) {
        UserTheme.currentBackdropOutlineGrounds().map { opaqueOver(surface, it) }
    } else null
    val noteTextColor = colors.metaInk
    // 2.5.1.5 纠正口径: 标题/正文预览镜像该篇阅读字体与有效色(不跟主题、无主题描边); dates/tags/meta 仍走 noteTextColor。照片背景篇阅读页用照片调色,卡片沿用照片 palette 字色。
    val (readingFamily, readingWeight) = rememberFontFamily(readingCardFontKey(note.fontFamily))
    val contentTextColor = colors.contentInk
    val shape = RoundedCornerShape(style.cornerDp.dp)
    val highlightStyle = SpanStyle(background = CangxiaAccent.copy(alpha = .38f), fontWeight = FontWeight.Bold)
    val titleText = remember(note.title, searchTerms) {
        highlightSearchMatches(note.title.trim(), searchTerms, highlightStyle)
    }
    // 2.3.0 倒数纪念日: the live countdown leads the preview (same line budget, so the card is no taller).
    val countdown = com.zilo1002.cangxia.ui.templates.rememberCountdownLine(note)
    val bodyText = remember(note.body, searchTerms, countdown) {
        if (searchTerms.isEmpty()) AnnotatedString(listOfNotNull(countdown, previewBody(note.body)).joinToString("\n"))
        else highlightSearchMatches(searchSnippet(searchableBody(note.body), searchTerms), searchTerms, highlightStyle)
    }
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .globalThemeCardShadow(palette, isSelected)
            .then(if (style.warmShadow && !paperMinimalRow) Modifier.shadow(6.dp, shape, ambientColor = Color(0x66D98A3D), spotColor = Color(0x66D98A3D)) else Modifier)
            .plushSelectedEar(palette, isSelected)
            .clip(shape)
            .background(surface)
            .cardPhoto(photo)
            .then(if (sceneArt && palette.isLighthouseLetter) Modifier else Modifier.themeCardStripe(style.stripe))
            .then(if (sceneArt) Modifier.sceneCardArt(palette, note.id) else Modifier)
            .globalThemeCardOverlay(palette, note.importance, note.pinnedAt > 0)
            .sceneCardTape(palette)
            .then(if (paperMinimalRow && !isSelected) Modifier else Modifier.border(if (isSelected && palette.isPlushStarBlue) 3.dp else if (isSelected) 2.dp else 1.dp, if (isSelected && palette.isPlushStarBlue) PlushEarPink else if (isSelected) CangxiaAccent else style.edge ?: CangxiaBorder, shape))
            .importanceSwipe(enabled = !isSelected) { importanceDialog = true }
            .combinedClickable(onClick = onClick, onLongClick = onLongClick),
    ) {
        Column(Modifier.fillMaxWidth().padding(horizontal = if (paperMinimalRow) 4.dp else 16.dp, vertical = if (paperMinimalRow) 14.dp else 16.dp)
            .then(if (sceneArt) Modifier.padding(start = com.zilo1002.cangxia.ui.theme.sceneCardArtStartDp(palette).dp, end = com.zilo1002.cangxia.ui.theme.sceneCardArtEndDp(palette).dp) else Modifier)) {
        if (paperMinimalRow) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                if (titleText.isNotEmpty()) {
                    Text(
                        text = titleText,
                        style = MaterialTheme.typography.titleLarge,
                        fontFamily = readingFamily,
                        fontWeight = if (readingWeight == FontWeight.Normal) FontWeight.SemiBold else readingWeight,
                        color = contentTextColor,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f),
                    )
                } else {
                    Spacer(modifier = Modifier.weight(1f))
                }
                if (note.pinnedAt > 0) PinnedMark(noteTextColor.copy(alpha = .78f), Modifier.padding(end = 6.dp))
                val moodIcon = moodEmoji(note.mood)
                if (moodIcon.isNotEmpty()) Text(text = moodIcon, fontSize = 18.sp, modifier = Modifier.padding(end = 6.dp))
                ThemeText(formatDate(note.createdAt), style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Normal), color = PaperMinimalDate, maxLines = 1, backgroundsForOutline = themedCardGrounds ?: emptyList(), chosenOutline = palette.outlineColor)
            }
            ThemeText(tr(R.string.modified_short, formatDateTime(note.updatedAt)) + " · " + tr(R.string.word_count, rememberWordCount(note)), style = MaterialTheme.typography.labelSmall, color = PaperMinimalDate, maxLines = 1, overflow = TextOverflow.Ellipsis, backgroundsForOutline = themedCardGrounds ?: emptyList(), chosenOutline = palette.outlineColor)
        } else {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(modifier = Modifier.weight(1f)) {
                ThemeText(tr(R.string.created_at, formatDateTime(note.createdAt)) + " · " + tr(R.string.word_count, rememberWordCount(note)), style = MaterialTheme.typography.labelMedium, color = noteTextColor.copy(alpha = .78f), maxLines = 1, overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis, backgroundsForOutline = themedCardGrounds ?: emptyList(), chosenOutline = palette.outlineColor)
                ThemeText(tr(R.string.modified_short, formatDateTime(note.updatedAt)), style = MaterialTheme.typography.labelSmall, color = noteTextColor.copy(alpha = .78f), backgroundsForOutline = themedCardGrounds ?: emptyList(), chosenOutline = palette.outlineColor)
            }
            if (style.echoIcon) EchoMark(palette.accent, Modifier.padding(end = 6.dp))
            if (style.pawMark) PawMark(readableInk(palette.accent, surface), Modifier.padding(end = 6.dp))
            if (note.pinnedAt > 0) PinnedMark(noteTextColor.copy(alpha = .78f), Modifier.padding(end = 6.dp))
            val moodIcon = moodEmoji(note.mood)
            if (moodIcon.isNotEmpty()) {
                Text(
                    text = moodIcon,
                    fontSize = 20.sp,
                )
            }
            // 2.5.5.8 深海灯塔信卡片星标：薄荷描边空心，重要时珊瑚实心（只占顶行右侧，不加高）。
            if (sceneArt && palette.isLighthouseLetter) com.zilo1002.cangxia.ui.theme.LighthouseCardStar(note.importance > 0, Modifier.padding(start = 6.dp))
        }
        if (titleText.isNotEmpty()) Spacer(modifier = Modifier.height(4.dp))
        if (titleText.isNotEmpty()) Text(
            text = titleText,
            style = MaterialTheme.typography.titleMedium,
            fontFamily = readingFamily,
            fontWeight = if (readingWeight == FontWeight.Normal) FontWeight.SemiBold else readingWeight,
            // 2.5.5.8 夜雪松金卡片标题酒红（设计稿）；自定字色的信仍按自己的字色。
            color = if (sceneArt && palette.isChristmasB && note.fontColorHex.equals("#1F1E1D", ignoreCase = true)) com.zilo1002.cangxia.ui.theme.ChristmasWineInk else contentTextColor,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
        }
        // 1.7.2: a media-only letter shows just its thumbnails, never the 〔媒体:…〕 placeholder.
        if (bodyText.isNotEmpty()) {
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = bodyText,
                style = MaterialTheme.typography.bodyMedium,
                fontFamily = readingFamily,
                fontWeight = readingWeight,
                color = contentTextColor,
                maxLines = if (paperMinimalRow) 1 else 2,
                overflow = TextOverflow.Ellipsis,
            )
        }
        if (com.zilo1002.cangxia.data.PhotoLocationStore.hasLocation(note.locationLat, note.locationLng, note.locationName)) {
            Spacer(modifier = Modifier.height(6.dp))
            ThemeText(
                "◎ " + com.zilo1002.cangxia.data.PhotoLocationStore.labelFor(note.locationLat, note.locationLng, note.locationName),
                style = MaterialTheme.typography.labelMedium,
                color = (if (paperMinimalRow) palette.muted else noteTextColor).copy(alpha = .85f),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                backgroundsForOutline = themedCardGrounds ?: emptyList(),
                chosenOutline = palette.outlineColor,
            )
        }
        val voices = attachments.filter { it.kind == "voice" }
        val mediaAll = attachments.filter { com.zilo1002.cangxia.data.MediaKinds.effectiveKind(it.kind, it.path) in setOf("drawing", "photo", "video", "gif") }
        val media = mediaAll.take(3)
        if (voices.isNotEmpty() || media.isNotEmpty()) {
            Spacer(modifier = Modifier.height(8.dp))
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                voices.forEach { voice ->
                    val seconds = voiceDurationFromExtra(voice.extra)
                    ThemeText("♫ ${seconds / 60}:${(seconds % 60).toString().padStart(2, '0')}", style = MaterialTheme.typography.labelSmall, color = noteTextColor.copy(alpha = .78f), backgroundsForOutline = themedCardGrounds ?: emptyList(), chosenOutline = palette.outlineColor)
                }
                ImportanceDots(note.importance)
                media.forEach { attachment ->
                    MediaMiniThumbnail(attachment = attachment, onClick = onClick)
                }
                if (mediaAll.size > media.size) {
                    ThemeText("+${mediaAll.size - media.size}", style = MaterialTheme.typography.labelSmall, color = noteTextColor.copy(alpha = .78f), backgroundsForOutline = themedCardGrounds ?: emptyList(), chosenOutline = palette.outlineColor)
                }
            }
        }
        if (voices.isEmpty() && media.isEmpty() && note.importance.coerceIn(0, 5) > 0) {
            Spacer(modifier = Modifier.height(8.dp))
            Row(verticalAlignment = Alignment.CenterVertically) { ImportanceDots(note.importance) }
        }
        val tags = tagsOf(note)
        if (tags.isNotEmpty() && paperMinimalRow) {
            Spacer(modifier = Modifier.height(6.dp))
            ThemeText(tags.joinToString(" ") { "#$it" }, style = MaterialTheme.typography.labelMedium, color = PaperMinimalDate, maxLines = 1, overflow = TextOverflow.Ellipsis, backgroundsForOutline = themedCardGrounds ?: emptyList(), chosenOutline = palette.outlineColor)
        } else if (tags.isNotEmpty()) {
            Spacer(modifier = Modifier.height(8.dp))
            FlowRow(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                for (tag in tags) {
                    Box(
                        modifier = Modifier
                            .border(1.dp, if (photo != null) noteTextColor.copy(alpha = .45f) else CangxiaBorder, RoundedCornerShape(12.dp))
                            .padding(horizontal = 8.dp, vertical = 4.dp),
                    ) {
                        ThemeText(
                            text = if (searchTerms.isEmpty()) AnnotatedString("#$tag") else highlightSearchMatches("#$tag", searchTerms, highlightStyle),
                            style = MaterialTheme.typography.labelMedium,
                            color = noteTextColor.copy(alpha = .78f),
                            backgroundsForOutline = themedCardGrounds ?: emptyList(),
                            chosenOutline = palette.outlineColor,
                        )
                    }
                }
            }
        }
        // 2.4.9.7 方案 A: thin divider under each plain-paper row, grouping by whitespace instead of a card outline.
        if (paperMinimalRow) {
            Spacer(modifier = Modifier.height(12.dp))
            Box(modifier = Modifier.fillMaxWidth().height(1.dp).background(palette.border))
        }
        }
    }
    if (importanceDialog) {
        ImportanceDialog(
            noteId = note.id,
            initialImportance = note.importance,
            onDismiss = { importanceDialog = false },
            onSave = onSetImportance,
        )
    }
}

/** 2.0.5 主题: a small left stripe, its colours alternating in short segments. Drawn from a cache. */
private fun Modifier.themeCardStripe(colors: List<Color>): Modifier = if (colors.isEmpty()) this else drawWithCache {
    val width = 4f * density
    val seg = 10f * density
    val inset = 14f * density
    val cardHeight = this.size.height
    val rects = buildList {
        var y = inset
        var i = 0
        while (y < cardHeight - inset) {
            add(colors[i % colors.size] to androidx.compose.ui.geometry.Rect(6f * density, y, 6f * density + width, minOf(y + seg, cardHeight - inset)))
            y += seg; i++
        }
    }
    onDrawBehind { rects.forEach { (c, r) -> drawRect(c, r.topLeft, r.size) } }
}

/** 2.4.9.6 小猫主题: a small paw in the card's top row, so every letter carries the cat identity. */
@Composable
private fun PawMark(color: Color, modifier: Modifier = Modifier) {
    androidx.compose.foundation.Canvas(modifier.size(15.dp)) {
        val w = size.width; val h = size.height
        drawOval(color, androidx.compose.ui.geometry.Offset(w * .22f, h * .48f), androidx.compose.ui.geometry.Size(w * .56f, h * .42f))
        drawOval(color, androidx.compose.ui.geometry.Offset(w * .02f, h * .20f), androidx.compose.ui.geometry.Size(w * .24f, h * .32f))
        drawOval(color, androidx.compose.ui.geometry.Offset(w * .38f, h * .08f), androidx.compose.ui.geometry.Size(w * .24f, h * .34f))
        drawOval(color, androidx.compose.ui.geometry.Offset(w * .74f, h * .20f), androidx.compose.ui.geometry.Size(w * .24f, h * .32f))
    }
}

/** 2.0.5 Hark·回响: three orange sound-wave arcs. */
@Composable
private fun EchoMark(color: Color, modifier: Modifier = Modifier) {
    androidx.compose.foundation.Canvas(modifier.size(14.dp)) {
        val stroke = androidx.compose.ui.graphics.drawscope.Stroke(1.4f * density, cap = androidx.compose.ui.graphics.StrokeCap.Round)
        val origin = androidx.compose.ui.geometry.Offset(size.width * .15f, size.height * .5f)
        listOf(.28f, .55f, .82f).forEach { f ->
            val r = size.width * f
            drawArc(color, -45f, 90f, false, androidx.compose.ui.geometry.Offset(origin.x - r, origin.y - r), androidx.compose.ui.geometry.Size(2 * r, 2 * r), style = stroke)
        }
    }
}
