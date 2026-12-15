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
import com.zilo1002.cangxia.ui.theme.CangxiaBorder
import com.zilo1002.cangxia.ui.theme.CangxiaInk
import com.zilo1002.cangxia.ui.theme.CangxiaMuted
import com.zilo1002.cangxia.ui.theme.CangxiaPaper
import com.zilo1002.cangxia.util.formatDate
import com.zilo1002.cangxia.util.tr

/** Search highlight used by every 1.6.3 layout (same look as the list card). */
@Composable
private fun rememberHighlight(): SpanStyle = remember { SpanStyle(background = CangxiaAccent.copy(alpha = .38f), fontWeight = FontWeight.Bold) }

@Composable
private fun highlightedTitle(note: Note, searchTerms: List<String>): AnnotatedString {
    val style = rememberHighlight()
    return remember(note.title, searchTerms) { highlightSearchMatches(note.title.trim(), searchTerms, style) }
}

/** Preview text: the line-broken body, or the excerpt around the first match while searching. */
@Composable
private fun highlightedPreview(note: Note, searchTerms: List<String>): AnnotatedString {
    val style = rememberHighlight()
    return remember(note.body, searchTerms) {
        if (searchTerms.isEmpty()) AnnotatedString(previewBody(note.body))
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
) {
    LazyVerticalGrid(
        columns = GridCells.Adaptive(minSize = 156.dp),
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 12.dp, end = 12.dp, top = 4.dp, bottom = 88.dp),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        items(notes, key = { it.id }) { note ->
            EnvelopeGridCard(note, attachmentsByNote[note.id].orEmpty(), note.id in selectedIds, searchTerms, onClick = { onClick(note) }, onLongClick = { onLongClick(note) })
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun EnvelopeGridCard(note: Note, attachments: List<Attachment>, isSelected: Boolean, searchTerms: List<String>, onClick: () -> Unit, onLongClick: () -> Unit) {
    val photo = rememberCardPhoto(note.backgroundKey, note.envelopeBackgroundPath, note.envelopeCropX, note.envelopeCropY)
    val ink = photo?.palette?.text ?: CangxiaInk
    val muted = photo?.palette?.muted ?: CangxiaMuted
    val border = if (photo != null) ink.copy(alpha = .4f) else CangxiaBorder
    val accent = CangxiaAccent
    val shape = RoundedCornerShape(10.dp)
    val (family, weight) = rememberFontFamily(note.fontFamily)
    Column(
        Modifier
            .fillMaxWidth()
            .height(GridCardHeight)
            .clip(shape)
            .background(CangxiaPaper)
            .cardPhoto(photo)
            .border(if (isSelected) 2.dp else 1.dp, if (isSelected) accent else border, shape)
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
            Text(formatDate(note.createdAt), style = MaterialTheme.typography.labelSmall, color = muted, modifier = Modifier.weight(1f), maxLines = 1)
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
                    color = ink, maxLines = 2, overflow = TextOverflow.Ellipsis,
                )
                val preview = highlightedPreview(note, searchTerms)
                if (preview.isNotEmpty()) {
                    Spacer(Modifier.height(6.dp))
                    // Fixed cell: the preview takes what is left and ends in an ellipsis.
                    Text(preview, style = MaterialTheme.typography.bodySmall, fontFamily = family, color = ink.copy(alpha = .86f), maxLines = 4, overflow = TextOverflow.Ellipsis)
                }
            }
            LetterSideThumb(attachments, GridThumbSize, Modifier.padding(start = 8.dp, top = 2.dp))
        }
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
                WaterfallCard(note, cover, tintSource, note.id in selectedIds, searchTerms, onClick = { onClick(note) }, onLongClick = { onLongClick(note) })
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
) {
    val shape = RoundedCornerShape(14.dp)
    val (family, weight) = rememberFontFamily(note.fontFamily)
    val colors = rememberWaterfallTint(tintSource)
    // Only the colours change when the tint arrives (never the size), and they fade in instead of jumping.
    val background by animateColorAsState(colors?.let { Color(it.background) } ?: CangxiaPaper, tween(220), label = "waterfallTint")
    val titleColor by animateColorAsState(colors?.let { Color(it.text) } ?: CangxiaInk, tween(220), label = "waterfallTitle")
    val bodyColor by animateColorAsState(colors?.let { Color(it.body) } ?: CangxiaInk.copy(alpha = .86f), tween(220), label = "waterfallBody")
    val mutedColor by animateColorAsState(colors?.let { Color(it.muted) } ?: CangxiaMuted, tween(220), label = "waterfallMuted")
    val edge = colors?.let { Color(it.text).copy(alpha = .16f) } ?: CangxiaBorder
    Box(Modifier.fillMaxWidth()) {
        Column(
            Modifier
                .fillMaxWidth()
                .clip(shape)
                .background(background)
                // Selected: accent ring with a thin text-coloured line inside it, so it shows on any card colour.
                .border(if (isSelected) 2.dp else 1.dp, if (isSelected) CangxiaAccent else edge, shape)
                .then(if (isSelected) Modifier.border(3.5.dp, titleColor.copy(alpha = .55f), shape) else Modifier)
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
                        preview, style = MaterialTheme.typography.bodySmall, fontFamily = family, color = bodyColor,
                        maxLines = if (cover != null) WATERFALL_COVER_PREVIEW_LINES else WATERFALL_MAX_PREVIEW_LINES,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                Spacer(Modifier.height(8.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(formatDate(note.createdAt), style = MaterialTheme.typography.labelSmall, color = mutedColor, modifier = Modifier.weight(1f), maxLines = 1)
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
) {
    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 6.dp, bottom = 88.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        items(notes, key = { it.id }) { note ->
            BigLetterCard(note, attachmentsByNote[note.id].orEmpty(), note.id in selectedIds, searchTerms, onClick = { onClick(note) }, onLongClick = { onLongClick(note) })
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun BigLetterCard(note: Note, attachments: List<Attachment>, isSelected: Boolean, searchTerms: List<String>, onClick: () -> Unit, onLongClick: () -> Unit) {
    val photo = rememberCardPhoto(note.backgroundKey, note.envelopeBackgroundPath, note.envelopeCropX, note.envelopeCropY)
    val (paper, paperText) = remember(note.backgroundKey) { backgroundColors(note.backgroundKey) }
    val ink = photo?.palette?.text ?: paperText
    val muted = photo?.palette?.muted ?: paperText.copy(alpha = .7f)
    val shape = RoundedCornerShape(20.dp)
    val (family, weight) = rememberFontFamily(note.fontFamily)
    Column(
        Modifier
            .widthIn(max = CardsMaxWidth)
            .fillMaxWidth()
            .shadow(if (isSelected) 1.dp else 4.dp, shape, clip = false)
            .clip(shape)
            .background(paper)
            .cardPhoto(photo)
            .border(if (isSelected) 2.dp else 0.5.dp, if (isSelected) CangxiaAccent else CangxiaBorder.copy(alpha = .7f), shape)
            .combinedClickable(onClick = onClick, onLongClick = onLongClick, role = Role.Button)
            .padding(horizontal = 24.dp, vertical = 22.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(formatDate(note.createdAt), style = MaterialTheme.typography.labelLarge, color = muted, modifier = Modifier.weight(1f), maxLines = 1)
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
                    Text(preview, style = MaterialTheme.typography.bodyLarge, fontFamily = family, color = ink.copy(alpha = .88f), lineHeight = 26.sp, maxLines = CARDS_PREVIEW_LINES, overflow = TextOverflow.Ellipsis)
                }
            }
            LetterSideThumb(attachments, CardsThumbSize, Modifier.padding(start = 14.dp, top = 4.dp))
        }
        val tags = tagsOf(note)
        if (tags.isNotEmpty()) {
            Spacer(Modifier.height(12.dp))
            Text(tags.joinToString("  ") { "#$it" }, style = MaterialTheme.typography.labelMedium, color = muted, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
    }
}

// ───────────────────────────── 表格 Table ─────────────────────────────

private val DateColumnWidth = 116.dp
private val MoodColumnWidth = 52.dp
private val LengthColumnWidth = 60.dp
private val TagsColumnWidth = 104.dp
private val MinTitleWidth = 150.dp
private const val TABLE_THUMB_PX = 96

/**
 * 表格: dense rows 标题 / 日期 / 心情 / 字数. Tapping a header sorts by it (again: reverses). Until a header is
 * tapped the rows keep the home order (the ⋮ 最新优先 / 最早优先 choice). On a narrow screen the table keeps its
 * minimum width and scrolls sideways.
 */
@OptIn(ExperimentalFoundationApi::class)
@Composable
internal fun LetterTable(
    notes: List<Note>,
    selectedIds: Set<Long>,
    searchTerms: List<String>,
    onClick: (Note) -> Unit,
    onLongClick: (Note) -> Unit,
    modifier: Modifier = Modifier,
    /** 2.2.3: a 标签 column after 心情, only once the writer has tagged a letter. */
    showTags: Boolean = false,
) {
    var sortColumn by rememberSaveable { mutableStateOf<LetterTableColumn?>(null) }
    var ascending by rememberSaveable { mutableStateOf(false) }
    val lengths = remember(notes) { notes.associate { it.id to noteLength(it) } }
    val rows = remember(notes, sortColumn, ascending, lengths) {
        sortColumn?.let { sortLetterRows(notes, it, ascending, lengthOf = { n -> lengths[n.id] ?: noteLength(n) }) } ?: notes
    }
    BoxWithConstraints(modifier.fillMaxSize()) {
        val tagsWidth = if (showTags) TagsColumnWidth else 0.dp
        val fixed = DateColumnWidth + MoodColumnWidth + tagsWidth + LengthColumnWidth + 24.dp
        val tableWidth = maxOf(maxWidth, fixed + MinTitleWidth)
        val titleWidth = tableWidth - fixed
        val hScroll = rememberScrollState()
        Box(Modifier.fillMaxSize().horizontalScroll(hScroll)) {
            LazyColumn(Modifier.width(tableWidth).fillMaxHeight()) {
                stickyHeader(key = "table-header") {
                    Row(
                        Modifier.width(tableWidth).background(CangxiaPaper).padding(horizontal = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        HeaderCell(tr(R.string.table_col_title), LetterTableColumn.TITLE, sortColumn, ascending, Modifier.width(titleWidth)) { tapped ->
                            nextTableSort(sortColumn, ascending, tapped).let { (c, a) -> sortColumn = c; ascending = a }
                        }
                        HeaderCell(tr(R.string.table_col_date), LetterTableColumn.DATE, sortColumn, ascending, Modifier.width(DateColumnWidth)) { tapped ->
                            nextTableSort(sortColumn, ascending, tapped).let { (c, a) -> sortColumn = c; ascending = a }
                        }
                        HeaderCell(tr(R.string.table_col_mood), LetterTableColumn.MOOD, sortColumn, ascending, Modifier.width(MoodColumnWidth)) { tapped ->
                            nextTableSort(sortColumn, ascending, tapped).let { (c, a) -> sortColumn = c; ascending = a }
                        }
                        if (showTags) Text(
                            tr(R.string.table_col_tags), Modifier.width(TagsColumnWidth).padding(end = 8.dp),
                            style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Medium, color = CangxiaMuted, maxLines = 1,
                        )
                        HeaderCell(tr(R.string.table_col_length), LetterTableColumn.LENGTH, sortColumn, ascending, Modifier.width(LengthColumnWidth)) { tapped ->
                            nextTableSort(sortColumn, ascending, tapped).let { (c, a) -> sortColumn = c; ascending = a }
                        }
                    }
                    HorizontalDivider(Modifier.width(tableWidth), color = CangxiaBorder)
                }
                items(rows, key = { it.id }) { note ->
                    val selected = note.id in selectedIds
                    Row(
                        Modifier
                            .width(tableWidth)
                            .background(if (selected) CangxiaAccent.copy(alpha = .18f) else Color.Transparent)
                            .combinedClickable(onClick = { onClick(note) }, onLongClick = { onLongClick(note) }, role = Role.Button)
                            .padding(horizontal = 12.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        val thumb = if (hasPhotoBackground(note.backgroundKey, note.envelopeBackgroundPath)) rememberPhotoBackdrop(note.envelopeBackgroundPath, TABLE_THUMB_PX) else null
                        if (thumb != null) {
                            // 表格 keeps its dense rows: the uploaded background is only a small square before the title.
                            Box(Modifier.size(20.dp).clip(RoundedCornerShape(4.dp)).photoBackground(thumb, Color.Transparent, note.envelopeCropX, note.envelopeCropY))
                            Spacer(Modifier.width(6.dp))
                        }
                        Text(highlightedTitle(note, searchTerms), Modifier.width(if (thumb != null) titleWidth - 26.dp else titleWidth).padding(end = 8.dp), style = MaterialTheme.typography.bodyMedium, color = CangxiaInk, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        Text(formatDate(note.createdAt), Modifier.width(DateColumnWidth), style = MaterialTheme.typography.bodySmall, color = CangxiaMuted, maxLines = 1)
                        Text(moodEmoji(note.mood).ifEmpty { "—" }, Modifier.width(MoodColumnWidth), style = MaterialTheme.typography.bodyMedium, color = CangxiaMuted)
                        // Letters without a tag leave the cell blank.
                        if (showTags) Text(HomeTagBar.tableCell(note), Modifier.width(TagsColumnWidth).padding(end = 8.dp),
                            style = MaterialTheme.typography.bodySmall, color = CangxiaMuted, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        Text((lengths[note.id] ?: 0).toString(), Modifier.width(LengthColumnWidth), style = MaterialTheme.typography.bodySmall, color = CangxiaMuted, maxLines = 1)
                    }
                    HorizontalDivider(Modifier.width(tableWidth), color = CangxiaBorder.copy(alpha = .6f), thickness = .5.dp)
                }
                item(key = "table-bottom") { Spacer(Modifier.height(88.dp)) }
            }
        }
    }
}

@Composable
private fun HeaderCell(
    label: String,
    column: LetterTableColumn,
    sortColumn: LetterTableColumn?,
    ascending: Boolean,
    modifier: Modifier,
    onSort: (LetterTableColumn) -> Unit,
) {
    val active = sortColumn == column
    val arrow = if (!active) "" else if (ascending) " ▲" else " ▼"
    val description = when {
        !active -> tr(R.string.table_sort_by, label)
        ascending -> tr(R.string.table_sorted_ascending, label)
        else -> tr(R.string.table_sorted_descending, label)
    }
    Text(
        text = label + arrow,
        style = MaterialTheme.typography.labelLarge,
        fontWeight = if (active) FontWeight.Bold else FontWeight.Medium,
        color = if (active) CangxiaInk else CangxiaMuted,
        maxLines = 1,
        modifier = modifier
            .clickable(role = Role.Button) { onSort(column) }
            .semantics { contentDescription = description; heading() }
            .padding(vertical = 12.dp),
    )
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
    selectedIds: Set<Long>,
    searchTerms: List<String>,
    onClick: (Note) -> Unit,
    onLongClick: (Note) -> Unit,
    modifier: Modifier = Modifier,
) {
    val now = remember(notes) { System.currentTimeMillis() }
    val initial = remember(author) { avatarInitial(author) }
    LazyColumn(modifier.fillMaxSize().readableWidth()) {
        items(notes, key = { it.id }) { note ->
            FeedItem(note, attachmentsByNote[note.id].orEmpty(), author, initial, now, note.id in selectedIds, searchTerms, onClick = { onClick(note) }, onLongClick = { onLongClick(note) })
            HorizontalDivider(Modifier.padding(horizontal = 20.dp), color = CangxiaBorder, thickness = .6.dp)
        }
        item(key = "feed-bottom") { Spacer(Modifier.height(88.dp)) }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun FeedItem(
    note: Note,
    attachments: List<Attachment>,
    author: String,
    initial: String,
    now: Long,
    isSelected: Boolean,
    searchTerms: List<String>,
    onClick: () -> Unit,
    onLongClick: () -> Unit,
) {
    val (family, weight) = rememberFontFamily(note.fontFamily)
    val edited = isMeaningfullyEdited(note)
    val date = remember(note.createdAt, now) { feedDateLabel(note.createdAt, now) }
    var overflowing by remember(note.id) { mutableStateOf(false) }
    // 1.6.4: a letter with an uploaded picture gets it as the background of its own feed entry (cropped to it).
    val photo = rememberCardPhoto(note.backgroundKey, note.envelopeBackgroundPath, note.envelopeCropX, note.envelopeCropY)
    val ink = photo?.palette?.text ?: CangxiaInk
    val muted = photo?.palette?.muted ?: CangxiaMuted
    Row(
        Modifier
            .fillMaxWidth()
            .then(if (photo != null) Modifier.padding(horizontal = 8.dp, vertical = 6.dp).clip(RoundedCornerShape(16.dp)).cardPhoto(photo) else Modifier)
            .background(if (isSelected) CangxiaAccent.copy(alpha = .14f) else Color.Transparent)
            .combinedClickable(onClick = onClick, onLongClick = onLongClick, role = Role.Button)
            .padding(start = 20.dp, end = 20.dp, top = 22.dp, bottom = 24.dp),
    ) {
        Box(
            Modifier.size(40.dp).clip(CircleShape).border(1.dp, CangxiaBorder, CircleShape).clearAndSetSemantics { },
            contentAlignment = Alignment.Center,
        ) {
            Text(initial, color = muted, fontSize = 17.sp, fontFamily = family, fontWeight = FontWeight.Medium)
        }
        Spacer(Modifier.width(14.dp))
        Column(Modifier.weight(1f)) {
            Row(verticalAlignment = Alignment.Bottom) {
                Text(author, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold, color = ink, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.widthIn(max = 160.dp))
                Spacer(Modifier.width(8.dp))
                Text(date, style = MaterialTheme.typography.bodySmall, color = muted.copy(alpha = .8f), maxLines = 1)
                if (edited) {
                    Text(tr(R.string.feed_edited), style = MaterialTheme.typography.bodySmall, color = muted.copy(alpha = .8f), maxLines = 1)
                }
                if (note.pinnedAt > 0) PinnedMark(muted.copy(alpha = .8f), Modifier.padding(start = 6.dp, bottom = 2.dp))
            }
            Spacer(Modifier.height(6.dp))
            if (note.title.isNotBlank()) Text(
                highlightedTitle(note, searchTerms),
                style = MaterialTheme.typography.headlineSmall,
                fontFamily = family,
                fontWeight = if (weight == FontWeight.Normal) FontWeight.Bold else weight,
                color = ink,
                lineHeight = 34.sp,
            )
            val preview = highlightedPreview(note, searchTerms)
            if (preview.isNotEmpty()) {
                Spacer(Modifier.height(10.dp))
                Text(
                    preview,
                    style = MaterialTheme.typography.bodyLarge,
                    fontFamily = family,
                    color = ink.copy(alpha = .88f),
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
}
