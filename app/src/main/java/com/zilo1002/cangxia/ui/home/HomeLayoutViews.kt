package com.zilo1002.cangxia.ui.home

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.staggeredgrid.LazyVerticalStaggeredGrid
import androidx.compose.foundation.lazy.staggeredgrid.StaggeredGridCells
import androidx.compose.foundation.lazy.staggeredgrid.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.zilo1002.cangxia.R
import com.zilo1002.cangxia.data.Note
import com.zilo1002.cangxia.data.Attachment
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.runtime.produceState
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import com.zilo1002.cangxia.ui.editor.features.backgroundColors
import com.zilo1002.cangxia.ui.photo.hasPhotoBackground
import com.zilo1002.cangxia.ui.photo.photoBackground
import com.zilo1002.cangxia.ui.photo.cardPhoto
import com.zilo1002.cangxia.ui.photo.rememberCardPhoto
import com.zilo1002.cangxia.ui.photo.rememberPhotoBackdrop
import com.zilo1002.cangxia.ui.photo.PhotoBackdrop
import com.zilo1002.cangxia.ui.photo.PhotoBackdropCache
import com.zilo1002.cangxia.ui.photo.CARD_MAX_PX
import androidx.compose.ui.BiasAlignment
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import com.zilo1002.cangxia.ui.adaptive.readableWidth
import com.zilo1002.cangxia.ui.editor.features.rememberFontFamily
import com.zilo1002.cangxia.ui.editor.features.moodEmoji
import com.zilo1002.cangxia.ui.theme.CangxiaAccent
import com.zilo1002.cangxia.ui.theme.globalThemeCardShadow
import com.zilo1002.cangxia.ui.theme.globalThemeCardOverlay
import com.zilo1002.cangxia.ui.theme.plushSelectedEar
import com.zilo1002.cangxia.ui.theme.hasGlobalThemeChrome
import com.zilo1002.cangxia.ui.theme.isNeoBrutalism
import com.zilo1002.cangxia.ui.theme.isPlushStarBlue
import com.zilo1002.cangxia.ui.theme.PlushEarPink
import com.zilo1002.cangxia.ui.theme.CangxiaBorder
import com.zilo1002.cangxia.ui.theme.CangxiaInk
import com.zilo1002.cangxia.ui.theme.CangxiaMuted
import com.zilo1002.cangxia.ui.theme.CangxiaPaper
import com.zilo1002.cangxia.ui.theme.CangxiaPalettes
import com.zilo1002.cangxia.ui.theme.readingCardFontKey
import com.zilo1002.cangxia.ui.theme.readingCardTextColor
import com.zilo1002.cangxia.ui.theme.cardContentInkOnGround
import com.zilo1002.cangxia.ui.theme.sceneCardTape
import com.zilo1002.cangxia.ui.theme.UserTheme
import com.zilo1002.cangxia.ui.theme.ThemeText
import com.zilo1002.cangxia.ui.theme.CangxiaInkOnThemeBackdrop
import com.zilo1002.cangxia.ui.theme.opaqueOver
import com.zilo1002.cangxia.ui.theme.themeCardSurfaceColor
import com.zilo1002.cangxia.ui.theme.themeEffectiveBackdropColor
import com.zilo1002.cangxia.util.formatDate
import com.zilo1002.cangxia.util.tr

/** Search highlight used by every 1.6.3 layout (same look as the list card). */
@Composable
private fun rememberHighlight(): SpanStyle = remember { SpanStyle(background = CangxiaAccent.copy(alpha = .38f), fontWeight = FontWeight.Bold) }

@Composable
internal fun highlightedTitle(note: Note, searchTerms: List<String>): AnnotatedString {
    val style = rememberHighlight()
    return remember(note.title, searchTerms) { highlightSearchMatches(note.title.trim(), searchTerms, style) }
}

/** Preview text: the line-broken body, or the excerpt around the first match while searching. */
@Composable
private fun highlightedPreview(note: Note, searchTerms: List<String>): AnnotatedString {
    val style = rememberHighlight()
    // 2.3.0 倒数纪念日: the live countdown leads the preview (same line budget, so the card is no taller).
    val countdown = com.zilo1002.cangxia.ui.templates.rememberCountdownLine(note)
    return remember(note.body, searchTerms, countdown) {
        if (searchTerms.isEmpty()) AnnotatedString(listOfNotNull(countdown, previewBody(note.body)).joinToString("\n"))
        else highlightSearchMatches(searchSnippet(searchableBody(note.body), searchTerms), searchTerms, style)
    }
}

// ───────────────────────────── 网格 Grid ─────────────────────────────

/** 网格 card height: every cell is the same size (1.6.4), so the grid reads as a regular grid next to 瀑布流. */
internal val GridCardHeight = 188.dp

/**
 * 网格: envelope-style cards in a regular grid of equal cells. Columns adapt to the pane width: two on a phone,
 * more on a tablet or an unfolded phone in 仅列表 mode; in 双栏阅读 the list pane is narrower and keeps two.
 */
@OptIn(ExperimentalFoundationApi::class)
@Composable
internal fun LetterGrid(
    notes: List<Note>,
    attachmentsByNote: Map<Long, List<Attachment>>,
    selectedIds: Set<Long>,
    searchTerms: List<String>,
    onClick: (Note) -> Unit,
    onLongClick: (Note) -> Unit,
    modifier: Modifier = Modifier,
    onSetImportance: (Long, Int) -> Unit = { _, _ -> },
) {
    LazyVerticalGrid(
        columns = GridCells.Adaptive(minSize = 156.dp),
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 12.dp, end = 12.dp, top = 4.dp, bottom = 88.dp),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        items(notes, key = { it.id }) { note ->
            EnvelopeGridCard(note, attachmentsByNote[note.id].orEmpty(), note.id in selectedIds, searchTerms, onClick = { onClick(note) }, onLongClick = { onLongClick(note) }, onSetImportance = onSetImportance)
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun EnvelopeGridCard(note: Note, attachments: List<Attachment>, isSelected: Boolean, searchTerms: List<String>, onClick: () -> Unit, onLongClick: () -> Unit, onSetImportance: (Long, Int) -> Unit = { _, _ -> }) {
    var importanceDialog by remember(note.id) { mutableStateOf(false) }
    val photo = rememberCardPhoto(note.backgroundKey, note.envelopeBackgroundPath, note.envelopeCropX, note.envelopeCropY)
    val ink = photo?.palette?.text ?: CangxiaInk
    val muted = photo?.palette?.muted ?: CangxiaMuted
    val border = if (photo != null) ink.copy(alpha = .4f) else CangxiaBorder
    val accent = CangxiaAccent
    val shape = RoundedCornerShape(10.dp)
    // 2.5.1.5: without its own picture the grid card takes the theme's card fill (solid/glass/
    // transparent); lettering then floats on that fill over the backdrop, judged for outline
    // against the composited ground. A letter's own picture keeps its paper and palette text.
    val palette = CangxiaPalettes.current
    val cardSurface = if (photo == null) themeCardSurfaceColor(palette) else CangxiaPaper
    val (family, weight) = rememberFontFamily(readingCardFontKey(note.fontFamily))
    // 纠正口径: 内容字镜像阅读字体/有效色; ink/muted 仍供日期等 meta 与边框。
    val (contentPaper, contentPaperText) = backgroundColors(note.backgroundKey)
    // 2.5.5.2: 无照片时卡面就是主题卡面，内容色按实际卡面判定（深卡面回退到与卡片时间同色的主题墨）。
    val contentInk = photo?.palette?.text ?: cardContentInkOnGround(note.fontColorHex, contentPaperText, opaqueOver(cardSurface, palette.background), palette.ink)
    // 2.5.1.6: the date line is interface meta on the theme card fill over the backdrop — judged
    // against every composited ground (photo cards keep their palette text with no theme ground).
    val metaGrounds = if (photo == null) UserTheme.currentBackdropOutlineGrounds().map { opaqueOver(cardSurface, it) } else emptyList()
    Column(
        Modifier
            .fillMaxWidth()
            .height(GridCardHeight)
            .clip(shape)
            .background(cardSurface)
            .cardPhoto(photo)
            .border(if (isSelected) 2.dp else 1.dp, if (isSelected) accent else border, shape)
            .importanceSwipe(enabled = !isSelected) { importanceDialog = true }
            .combinedClickable(onClick = onClick, onLongClick = onLongClick, role = Role.Button)
            // The envelope flap: a soft V from the top corners, with the theme's accent as the seal.
            .drawBehind {
                val flapDepth = 26.dp.toPx()
                val stroke = 1.dp.toPx()
                drawLine(border, Offset(0f, 0f), Offset(size.width / 2, flapDepth), stroke)
                drawLine(border, Offset(size.width, 0f), Offset(size.width / 2, flapDepth), stroke)
                drawCircle(accent.copy(alpha = .55f), radius = 4.dp.toPx(), center = Offset(size.width / 2, flapDepth))
            }
            .padding(start = 12.dp, end = 12.dp, top = 34.dp, bottom = 12.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            ThemeText(formatDate(note.createdAt) + " · " + tr(R.string.word_count, rememberWordCount(note)), style = MaterialTheme.typography.labelSmall, color = muted, modifier = Modifier.weight(1f), maxLines = 1, overflow = TextOverflow.Ellipsis, backgroundsForOutline = metaGrounds, chosenOutline = palette.outlineColor)
            ImportanceDots(note.importance, modifier = Modifier.padding(end = 4.dp))
            if (note.pinnedAt > 0) PinnedMark(muted, Modifier.padding(end = 4.dp))
            val mood = moodEmoji(note.mood)
            if (mood.isNotEmpty()) Text(mood, fontSize = 14.sp)
        }
        Spacer(Modifier.height(4.dp))
        // 1.7.1: one small thumbnail to the right of the text (never a full-width strip).
        Row(Modifier.weight(1f, fill = false)) {
            Column(Modifier.weight(1f)) {
                if (note.title.isNotBlank()) Text(
                    highlightedTitle(note, searchTerms),
                    style = MaterialTheme.typography.titleSmall,
                    fontFamily = family, fontWeight = if (weight == FontWeight.Normal) FontWeight.SemiBold else weight,
                    color = contentInk, maxLines = 2, overflow = TextOverflow.Ellipsis,
                )
                val preview = highlightedPreview(note, searchTerms)
                if (preview.isNotEmpty()) {
                    Spacer(Modifier.height(6.dp))
                    // Fixed cell: the preview takes what is left and ends in an ellipsis.
                    Text(preview, style = MaterialTheme.typography.bodySmall, fontFamily = family, fontWeight = weight, color = contentInk.copy(alpha = .86f), maxLines = 4, overflow = TextOverflow.Ellipsis)
                }
            }
            LetterSideThumb(attachments, GridThumbSize, Modifier.padding(start = 8.dp, top = 2.dp))
        }
    }
    if (importanceDialog) {
        ImportanceDialog(noteId = note.id, initialImportance = note.importance, onDismiss = { importanceDialog = false }, onSave = onSetImportance)
    }
}

// ───────────────────────────── 瀑布流 Waterfall ─────────────────────────────

/** Preview lines a text-only 瀑布流 card shows at most: short letters stay short, long ones grow to this. */
internal const val WATERFALL_MAX_PREVIEW_LINES = 9

/**
 * 瀑布流 (1.6.5, 1.6.6): a real masonry like 小红书 / Pinterest. Each card is as tall as its own content: on top a
 * cover at the picture's own shape (2:3 … 16:9), taken ONLY from the first photo / drawing / video inserted into the
 * letter (1.6.6: the uploaded background picture is no longer a cover); under it the title, a short caption, date and
 * mood. A letter with an uploaded 背景图 gets its card body coloured from that picture (WaterfallTint.kt); letters
 * without one keep the paper colour. Exactly two columns on a phone (and in the narrow 双栏阅读 list pane), more on
 * wide windows; each new card goes into the shortest column.
 */
@OptIn(ExperimentalFoundationApi::class)
@Composable
internal fun LetterWaterfall(
    notes: List<Note>,
    attachmentsByNote: Map<Long, List<Attachment>>,
    selectedIds: Set<Long>,
    searchTerms: List<String>,
    onClick: (Note) -> Unit,
    onLongClick: (Note) -> Unit,
    modifier: Modifier = Modifier,
    onSetImportance: (Long, Int) -> Unit = { _, _ -> },
) {
    BoxWithConstraints(modifier.fillMaxSize()) {
        // 1.6.4 used Adaptive(160dp) everywhere, which gave a single column in the 320dp 双栏阅读 list pane.
        val columns = if (maxWidth < WATERFALL_FIXED_COLUMNS_BELOW_DP.dp) StaggeredGridCells.Fixed(WATERFALL_PHONE_COLUMNS)
        else StaggeredGridCells.Adaptive(minSize = WATERFALL_MIN_COLUMN_DP.dp)
        LazyVerticalStaggeredGrid(
            columns = columns,
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(start = 10.dp, end = 10.dp, top = 4.dp, bottom = 88.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalItemSpacing = 8.dp,
        ) {
            items(
                notes,
                key = { it.id },
                contentType = { note ->
                    if (waterfallCover(attachmentsByNote[note.id].orEmpty()) != null) "waterfall-cover" else "waterfall-text"
                },
            ) { note ->
                val attachments = attachmentsByNote[note.id]
                val cover = remember(attachments) { waterfallCover(attachments.orEmpty()) }
                val tintSource = remember(note.backgroundKey, note.envelopeBackgroundPath) { waterfallTintSource(note) }
                WaterfallCard(note, cover, tintSource, note.id in selectedIds, searchTerms, onClick = { onClick(note) }, onLongClick = { onLongClick(note) }, onSetImportance = onSetImportance)
            }
        }
    }
}

/** Card colours from the background picture: null while it is still being read (the card shows paper meanwhile). */
@Composable
private fun rememberWaterfallTint(source: WaterfallTintSource?): WaterfallCardColors? {
    val context = LocalContext.current
    val tint by produceState(initialValue = source?.let { WaterfallTintCache.peek(it.path) }, source?.path) {
        value = if (source == null) null else withContext(Dispatchers.IO) { WaterfallTintCache.load(context, source.path) }
    }
    return remember(tint) { tint?.let(::waterfallCardColors) }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun WaterfallCard(
    note: Note,
    cover: Attachment?,
    tintSource: WaterfallTintSource?,
    isSelected: Boolean,
    searchTerms: List<String>,
    onClick: () -> Unit,
    onLongClick: () -> Unit,
    onSetImportance: (Long, Int) -> Unit = { _, _ -> },
) {
    var importanceDialog by remember(note.id) { mutableStateOf(false) }
    val shape = RoundedCornerShape(14.dp)
    val (family, weight) = rememberFontFamily(readingCardFontKey(note.fontFamily))
    val colors = rememberWaterfallTint(tintSource)
    // Only the colours change when the tint arrives (never the size), and they fade in instead of jumping.
    // 2.5.1.5: with no picture tint the card body takes the theme's card fill; a tinted letter
    // keeps its picture-derived colours and gets no theme outline ground (null below).
    val palette = CangxiaPalettes.current
    val (contentPaper, contentPaperText) = backgroundColors(note.backgroundKey)
    val fallbackSurface = themeCardSurfaceColor(palette)
    // 2.5.5.2: 无图片晕染时卡体是主题卡面，内容色按实际卡面判定；有晕染时保持图片色不变。
    val contentInk = if (colors == null) {
        cardContentInkOnGround(note.fontColorHex, contentPaperText, opaqueOver(fallbackSurface, palette.background), palette.ink)
    } else {
        readingCardTextColor(note.fontColorHex, contentPaperText, contentPaper)
    }
    val background by animateColorAsState(colors?.let { Color(it.background) } ?: fallbackSurface, tween(220), label = "waterfallTint")
    val titleColor by animateColorAsState(colors?.let { Color(it.text) } ?: contentInk, tween(220), label = "waterfallTitle")
    val bodyColor by animateColorAsState(colors?.let { Color(it.body) } ?: contentInk.copy(alpha = .86f), tween(220), label = "waterfallBody")
    val mutedColor by animateColorAsState(colors?.let { Color(it.muted) } ?: CangxiaMuted, tween(220), label = "waterfallMuted")
    val edge = colors?.let { Color(it.text).copy(alpha = .16f) } ?: CangxiaBorder
    // 2.5.1.6: a tinted card is judged against its own picture ground; an untinted one against
    // the theme fill over every backdrop ground. Colour rules themselves are unchanged.
    val metaGrounds = if (colors != null) listOf(Color(colors.background)) else UserTheme.currentBackdropOutlineGrounds().map { opaqueOver(background, it) }
    Box(Modifier.fillMaxWidth()) {
        Column(
            Modifier
                .fillMaxWidth()
                .clip(shape)
                .background(background)
                // Selected: accent ring with a thin text-coloured line inside it, so it shows on any card colour.
                .border(if (isSelected) 2.dp else 1.dp, if (isSelected) CangxiaAccent else edge, shape)
                .then(if (isSelected) Modifier.border(3.5.dp, titleColor.copy(alpha = .55f), shape) else Modifier)
                .importanceSwipe(enabled = !isSelected) { importanceDialog = true }
                .combinedClickable(onClick = onClick, onLongClick = onLongClick, role = Role.Button),
        ) {
            if (cover != null) WaterfallMediaCover(cover, seam = colors?.let { background })
            Column(Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = if (cover != null) 10.dp else 12.dp)) {
                if (note.title.isNotBlank()) Text(
                    highlightedTitle(note, searchTerms),
                    style = MaterialTheme.typography.titleSmall,
                    fontFamily = family, fontWeight = if (weight == FontWeight.Normal) FontWeight.SemiBold else weight,
                    color = titleColor, maxLines = if (cover != null) 2 else 3, overflow = TextOverflow.Ellipsis,
                )
                val preview = highlightedPreview(note, searchTerms)
                if (preview.isNotEmpty()) {
                    Spacer(Modifier.height(6.dp))
                    Text(
                        preview, style = MaterialTheme.typography.bodySmall, fontFamily = family, fontWeight = weight, color = bodyColor,
                        maxLines = if (cover != null) WATERFALL_COVER_PREVIEW_LINES else WATERFALL_MAX_PREVIEW_LINES,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                Spacer(Modifier.height(8.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    ThemeText(formatDate(note.createdAt) + " · " + tr(R.string.word_count, rememberWordCount(note)), style = MaterialTheme.typography.labelSmall, color = mutedColor, modifier = Modifier.weight(1f), maxLines = 1, overflow = TextOverflow.Ellipsis, backgroundsForOutline = metaGrounds, chosenOutline = palette.outlineColor)
                    ImportanceDots(note.importance, modifier = Modifier.padding(end = 4.dp))
                    if (note.pinnedAt > 0) PinnedMark(mutedColor, Modifier.padding(end = 4.dp))
                    val mood = moodEmoji(note.mood)
                    if (mood.isNotEmpty()) Text(mood, fontSize = 14.sp)
                }
            }
        }
        if (isSelected) {
            Text(
                "✓", color = Color.White, fontSize = 12.sp, fontWeight = FontWeight.Bold,
                modifier = Modifier.align(Alignment.TopEnd).padding(6.dp).clip(CircleShape).background(CangxiaAccent)
                    .border(1.5.dp, Color.White, CircleShape).padding(horizontal = 6.dp, vertical = 1.dp),
            )
        }
    }
    if (importanceDialog) {
        ImportanceDialog(noteId = note.id, initialImportance = note.importance, onDismiss = { importanceDialog = false }, onSave = onSetImportance)
    }
}

/** A cover decode: [done] once the decode finished; a finished decode with no bitmap means the file is unreadable. */
private class WaterfallCoverLoad<T>(val value: T?, val done: Boolean)

/**
 * Cover from the letter's own picture / drawing / video (video: its poster frame with a play badge), at its own
 * shape (clamped 2:3 … 16:9). [seam]: the card colour, faded in over the cover's lower edge so it blends into the body.
 */
@Composable
private fun WaterfallMediaCover(attachment: Attachment, seam: Color?) {
    val context = LocalContext.current
    val load by produceState(
        initialValue = WaterfallThumbCache.peek(attachment)?.let { WaterfallCoverLoad(it, true) } ?: WaterfallCoverLoad<ImageBitmap>(null, false),
        attachment.path, attachment.kind,
    ) {
        if (!value.done) value = WaterfallCoverLoad(withContext(Dispatchers.IO) { WaterfallThumbCache.load(context, attachment) }, true)
    }
    if (load.done && load.value == null) return
    val bitmap = load.value
    val ratio = if (bitmap != null) waterfallCoverRatio(bitmap.width, bitmap.height) else WATERFALL_PLACEHOLDER_RATIO
    Box(Modifier.fillMaxWidth().aspectRatio(ratio).background(CangxiaBorder.copy(alpha = .35f))) {
        if (bitmap != null) Image(bitmap = bitmap, contentDescription = null, contentScale = ContentScale.Crop, modifier = Modifier.fillMaxSize())
        if (seam != null) {
            Box(
                Modifier.align(Alignment.BottomCenter).fillMaxWidth().height(18.dp)
                    .background(Brush.verticalGradient(listOf(Color.Transparent, seam.copy(alpha = .55f)))),
            )
        }
        if (attachment.kind == "video") {
            Text("▶", color = Color.White, modifier = Modifier.align(Alignment.Center).background(Color(0x77000000), RoundedCornerShape(20.dp)).padding(horizontal = 8.dp, vertical = 4.dp))
        }
    }
}

// ───────────────────────────── 卡片 Cards ─────────────────────────────

/** Widest a 卡片 card gets on a wide window. */
internal val CardsMaxWidth = 720.dp
internal const val CARDS_PREVIEW_LINES = 6

/**
 * 卡片: one large card per row: big title, date and mood, about six lines of the letter, generous padding.
 * Full width on a phone, at most [CardsMaxWidth] and centred on a wide window.
 */
@OptIn(ExperimentalFoundationApi::class)
@Composable
internal fun LetterCards(
    notes: List<Note>,
    attachmentsByNote: Map<Long, List<Attachment>>,
    selectedIds: Set<Long>,
    searchTerms: List<String>,
    onClick: (Note) -> Unit,
    onLongClick: (Note) -> Unit,
    modifier: Modifier = Modifier,
    onSetImportance: (Long, Int) -> Unit = { _, _ -> },
) {
    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 6.dp, bottom = 88.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        items(notes, key = { it.id }) { note ->
            BigLetterCard(note, attachmentsByNote[note.id].orEmpty(), note.id in selectedIds, searchTerms, onClick = { onClick(note) }, onLongClick = { onLongClick(note) }, onSetImportance = onSetImportance)
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun BigLetterCard(note: Note, attachments: List<Attachment>, isSelected: Boolean, searchTerms: List<String>, onClick: () -> Unit, onLongClick: () -> Unit, onSetImportance: (Long, Int) -> Unit = { _, _ -> }) {
    var importanceDialog by remember(note.id) { mutableStateOf(false) }
    val photo = rememberCardPhoto(note.backgroundKey, note.envelopeBackgroundPath, note.envelopeCropX, note.envelopeCropY)
    val (paper, paperText) = remember(note.backgroundKey) { backgroundColors(note.backgroundKey) }
    // 2.5.1.5: a plain-paper big card takes the theme's card fill and literal theme ink (like the
    // list card); the letter's own paper colour or picture keeps its colours and gets no outline.
    val palette = CangxiaPalettes.current
    val themedPlain = photo == null && note.backgroundKey == "paper"
    // 2.5.1.6: an explicitly picked card material also applies here (same gate as the list card);
    // legacy archives keep the old plain-paper-only gating.
    val explicitSurface = photo == null && palette.card.material != null
    val cardSurface = if (themedPlain || explicitSurface) themeCardSurfaceColor(palette) else paper
    // 纠正口径: 大卡片没有照片时内容字同样镜像阅读有效色,不再取主题墨色; muted(meta) 保持原口径。
    // 2.5.5.2: 主题卡面（普通纸/显式材质）按实际卡面判定内容色；自有纸面保持阅读色不变。
    val ink = photo?.palette?.text ?: if (themedPlain || explicitSurface) {
        cardContentInkOnGround(note.fontColorHex, paperText, opaqueOver(cardSurface, palette.background), palette.ink)
    } else {
        readingCardTextColor(note.fontColorHex, paperText, paper)
    }
    val muted = photo?.palette?.muted ?: if (themedPlain || explicitSurface) palette.muted else paperText.copy(alpha = .7f)
    val metaGrounds = if (themedPlain || explicitSurface) UserTheme.currentBackdropOutlineGrounds().map { opaqueOver(cardSurface, it) } else emptyList()
    val shape = if (palette.hasGlobalThemeChrome) RoundedCornerShape(palette.card.cornerDp.dp) else RoundedCornerShape(20.dp)
    val (family, weight) = rememberFontFamily(readingCardFontKey(note.fontFamily))
    Column(
        Modifier
            .widthIn(max = CardsMaxWidth)
            .fillMaxWidth()
            .globalThemeCardShadow(palette, isSelected)
            .then(if (palette.isNeoBrutalism) Modifier else Modifier.shadow(if (isSelected) 1.dp else 4.dp, shape, clip = false))
            .plushSelectedEar(palette, isSelected)
            .clip(shape)
            .background(cardSurface)
            .cardPhoto(photo)
            .globalThemeCardOverlay(palette, note.importance, note.pinnedAt > 0)
            .sceneCardTape(palette)
            .border(if (isSelected && palette.isPlushStarBlue) 3.dp else if (isSelected) 2.dp else 0.5.dp, if (isSelected && palette.isPlushStarBlue) PlushEarPink else if (isSelected) CangxiaAccent else CangxiaBorder.copy(alpha = .7f), shape)
            .importanceSwipe(enabled = !isSelected) { importanceDialog = true }
            .combinedClickable(onClick = onClick, onLongClick = onLongClick, role = Role.Button)
            .padding(horizontal = 24.dp, vertical = 22.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            ThemeText(formatDate(note.createdAt) + " · " + tr(R.string.word_count, rememberWordCount(note)), style = MaterialTheme.typography.labelLarge, color = muted, modifier = Modifier.weight(1f), maxLines = 1, overflow = TextOverflow.Ellipsis, backgroundsForOutline = metaGrounds, chosenOutline = palette.outlineColor)
            ImportanceDots(note.importance, modifier = Modifier.padding(end = 6.dp))
            if (note.pinnedAt > 0) PinnedMark(muted, Modifier.padding(end = 6.dp))
            val mood = moodEmoji(note.mood)
            if (mood.isNotEmpty()) Text(mood, fontSize = 22.sp)
        }
        Spacer(Modifier.height(8.dp))
        Row {
            Column(Modifier.weight(1f)) {
                if (note.title.isNotBlank()) Text(
                    highlightedTitle(note, searchTerms),
                    style = MaterialTheme.typography.headlineSmall,
                    fontFamily = family, fontWeight = if (weight == FontWeight.Normal) FontWeight.Bold else weight,
                    color = ink, maxLines = 2, overflow = TextOverflow.Ellipsis,
                )
                val preview = highlightedPreview(note, searchTerms)
                if (preview.isNotEmpty()) {
                    Spacer(Modifier.height(12.dp))
                    Text(preview, style = MaterialTheme.typography.bodyLarge, fontFamily = family, fontWeight = weight, color = ink.copy(alpha = .88f), lineHeight = 26.sp, maxLines = CARDS_PREVIEW_LINES, overflow = TextOverflow.Ellipsis)
                }
            }
            LetterSideThumb(attachments, CardsThumbSize, Modifier.padding(start = 14.dp, top = 4.dp))
        }
        val tags = tagsOf(note)
        if (tags.isNotEmpty()) {
            Spacer(Modifier.height(12.dp))
            ThemeText(tags.joinToString("  ") { "#$it" }, style = MaterialTheme.typography.labelMedium, color = muted, maxLines = 1, overflow = TextOverflow.Ellipsis, backgroundsForOutline = metaGrounds, chosenOutline = palette.outlineColor)
        }
    }
    if (importanceDialog) {
        ImportanceDialog(noteId = note.id, initialImportance = note.importance, onDismiss = { importanceDialog = false }, onSave = onSetImportance)
    }
}

// ───────────────────────────── 动态 Feed ─────────────────────────────

/**
 * 动态: a quiet social-feed timeline. Round avatar with the 署名's first character, name in bold, date and
 * 「（已编辑）」 in grey, the title large and bold, then about four lines of the body that fade out.
 */
@OptIn(ExperimentalFoundationApi::class)
@Composable
internal fun LetterFeed(
    notes: List<Note>,
    attachmentsByNote: Map<Long, List<Attachment>>,
    author: String,
    avatarFileName: String?,
    selectedIds: Set<Long>,
    searchTerms: List<String>,
    onClick: (Note) -> Unit,
    onLongClick: (Note) -> Unit,
    modifier: Modifier = Modifier,
    onSetImportance: (Long, Int) -> Unit = { _, _ -> },
) {
    val now = remember(notes) { System.currentTimeMillis() }
    LazyColumn(modifier.fillMaxSize().readableWidth()) {
        items(notes, key = { it.id }) { note ->
            FeedItem(note, attachmentsByNote[note.id].orEmpty(), author, avatarFileName, now, note.id in selectedIds, searchTerms, onClick = { onClick(note) }, onLongClick = { onLongClick(note) }, onSetImportance = onSetImportance)
            HorizontalDivider(Modifier.padding(horizontal = 20.dp), color = CangxiaBorder, thickness = .6.dp)
        }
        item(key = "feed-bottom") { Spacer(Modifier.height(88.dp)) }
    }
}

@OptIn(ExperimentalFoundationApi::class, ExperimentalLayoutApi::class)
@Composable
private fun FeedItem(
    note: Note,
    attachments: List<Attachment>,
    author: String,
    avatarFileName: String?,
    now: Long,
    isSelected: Boolean,
    searchTerms: List<String>,
    onClick: () -> Unit,
    onLongClick: () -> Unit,
    onSetImportance: (Long, Int) -> Unit = { _, _ -> },
) {
    var importanceDialog by remember(note.id) { mutableStateOf(false) }
    val (family, weight) = rememberFontFamily(readingCardFontKey(note.fontFamily))
    val edited = isMeaningfullyEdited(note)
    val date = remember(note.createdAt, now) { feedDateLabel(note.createdAt, now) }
    var overflowing by remember(note.id) { mutableStateOf(false) }
    // 1.6.4: a letter with an uploaded picture gets it as the background of its own feed entry (cropped to it).
    val photo = rememberCardPhoto(note.backgroundKey, note.envelopeBackgroundPath, note.envelopeCropX, note.envelopeCropY)
    val ink = photo?.palette?.text ?: CangxiaInk
    val muted = photo?.palette?.muted ?: CangxiaMuted
    // 2.5.1.6: 动态视图的作者/日期行是全局界面字体，和时间轴同一口径——主题字体族+主题墨色、
    // 对实际底色不足才细描边。只有显式选过的卡片材质才给条目垫同源填充（选中再叠一层），
    // 旧存档/内置主题的动态条仍透明垫底、样子不变；标题/正文预览仍镜像阅读模式。
    val palette = CangxiaPalettes.current
    val feedFill = if (photo == null && palette.card.material != null) themeCardSurfaceColor(palette) else Color.Transparent
    val metaInk = photo?.palette?.text ?: CangxiaInkOnThemeBackdrop
    val metaGrounds = if (photo == null) UserTheme.currentBackdropOutlineGrounds().map { ground ->
        val filled = opaqueOver(feedFill, ground)
        if (isSelected) opaqueOver(CangxiaAccent.copy(alpha = .14f), filled) else filled
    } else emptyList()
    // 纠正口径: 动态条的标题/正文是内容预览,镜像阅读字体与有效色; 作者行/日期仍是界面 meta,保持 ink/muted。
    val (contentPaper, contentPaperText) = backgroundColors(note.backgroundKey)
    // 2.5.5.2: 动态条实际底是主题填充（或透明垫在主题底上）时，内容色按该实际底判定。
    val contentInk = photo?.palette?.text ?: cardContentInkOnGround(note.fontColorHex, contentPaperText, opaqueOver(feedFill, palette.background), palette.ink)
    Row(
        Modifier
            .fillMaxWidth()
            .then(if (photo != null) Modifier.padding(horizontal = 8.dp, vertical = 6.dp).clip(RoundedCornerShape(16.dp)).cardPhoto(photo) else Modifier.background(feedFill))
            .background(if (isSelected) CangxiaAccent.copy(alpha = .14f) else Color.Transparent)
            .importanceSwipe(enabled = !isSelected) { importanceDialog = true }
            .combinedClickable(onClick = onClick, onLongClick = onLongClick, role = Role.Button)
            .padding(start = 20.dp, end = 20.dp, top = 22.dp, bottom = 24.dp),
    ) {
        ProfileAvatar(author = author, fileName = avatarFileName, size = 40.dp)
        Spacer(Modifier.width(14.dp))
        Column(Modifier.weight(1f)) {
            FlowRow(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalArrangement = Arrangement.spacedBy(2.dp),
            ) {
                // Each metadata label may flow onto another line on narrow screens instead of
                // fighting for one horizontal Row and disappearing behind ellipses.
                ThemeText(author, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold, color = metaInk, maxLines = 2, overflow = TextOverflow.Clip, modifier = Modifier.widthIn(max = 160.dp), backgroundsForOutline = metaGrounds, chosenOutline = palette.outlineColor)
                ThemeText(date, style = MaterialTheme.typography.bodySmall, color = metaInk, maxLines = 2, overflow = TextOverflow.Clip, backgroundsForOutline = metaGrounds, chosenOutline = palette.outlineColor)
                if (edited) {
                    ThemeText(tr(R.string.feed_edited), style = MaterialTheme.typography.bodySmall, color = metaInk, maxLines = 2, overflow = TextOverflow.Clip, backgroundsForOutline = metaGrounds, chosenOutline = palette.outlineColor)
                }
                ThemeText("· " + tr(R.string.word_count, rememberWordCount(note)), style = MaterialTheme.typography.bodySmall, color = metaInk, maxLines = 2, overflow = TextOverflow.Clip, modifier = Modifier.widthIn(max = 140.dp), backgroundsForOutline = metaGrounds, chosenOutline = palette.outlineColor)
                ImportanceDots(note.importance, modifier = Modifier.padding(start = 2.dp, bottom = 2.dp))
                if (note.pinnedAt > 0) PinnedMark(metaInk.copy(alpha = .8f), Modifier.padding(start = 2.dp, bottom = 2.dp))
                MoodCardIcon(note.mood, fontSize = 16.sp)
            }
            Spacer(Modifier.height(6.dp))
            if (note.title.isNotBlank()) Text(
                highlightedTitle(note, searchTerms),
                style = MaterialTheme.typography.headlineSmall,
                fontFamily = family,
                fontWeight = if (weight == FontWeight.Normal) FontWeight.Bold else weight,
                color = contentInk,
                lineHeight = 34.sp,
            )
            val preview = highlightedPreview(note, searchTerms)
            if (preview.isNotEmpty()) {
                Spacer(Modifier.height(10.dp))
                Text(
                    preview,
                    style = MaterialTheme.typography.bodyLarge,
                    fontFamily = family,
                    fontWeight = weight,
                    color = contentInk.copy(alpha = .88f),
                    lineHeight = 32.sp,
                    maxLines = 4,
                    overflow = TextOverflow.Clip,
                    onTextLayout = { overflowing = it.hasVisualOverflow },
                    // Not an ellipsis: the last visible line fades to transparent, as in the reference.
                    modifier = Modifier
                        .graphicsLayer { compositingStrategy = CompositingStrategy.Offscreen }
                        .drawWithContent {
                            drawContent()
                            if (overflowing) {
                                drawRect(
                                    brush = Brush.verticalGradient(
                                        0f to Color.Black, .7f to Color.Black, 1f to Color.Transparent,
                                    ),
                                    blendMode = BlendMode.DstIn,
                                )
                            }
                        },
                )
            }
        }
        // 1.7.1: thumbnail at the right edge, level with the title, so the text keeps its width.
        LetterSideThumb(attachments, FeedThumbSize, Modifier.padding(start = 12.dp, top = 30.dp))
    }
    if (importanceDialog) {
        ImportanceDialog(noteId = note.id, initialImportance = note.importance, onDismiss = { importanceDialog = false }, onSave = onSetImportance)
    }
}
