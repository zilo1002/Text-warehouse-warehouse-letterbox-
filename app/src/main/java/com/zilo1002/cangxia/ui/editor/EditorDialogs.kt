package com.zilo1002.cangxia.ui.editor
import com.zilo1002.cangxia.ui.theme.ThemeText

import com.zilo1002.cangxia.util.tr

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.snapping.SnapPosition
import androidx.compose.foundation.gestures.snapping.rememberSnapFlingBehavior
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.snapshotFlow
import com.zilo1002.cangxia.ui.theme.CangxiaMuted
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.draw.clip
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TextField
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.zilo1002.cangxia.ui.adaptive.readableWidth
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.zilo1002.cangxia.R
import com.zilo1002.cangxia.ui.editor.features.PhotoBlock
import com.zilo1002.cangxia.ui.editor.features.backgroundColors
import com.zilo1002.cangxia.util.formatDateTime
import com.zilo1002.cangxia.ui.theme.CangxiaAccent
import com.zilo1002.cangxia.ui.theme.CangxiaInk
import java.time.Instant
import java.time.LocalDateTime
import java.time.ZoneId
import java.time.ZoneOffset
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight


/** Full-screen look at the letter as it will appear once saved. */
@Composable
internal fun EditorDraftPreviewDialog(
    title: String,
    body: String,
    createdAt: Long,
    attachments: List<EditorAttachment>,
    pageBackground: Color,
    backgroundKey: String,
    envelopeBackgroundPath: String,
    effectiveTextColor: Color,
    hintColor: Color,
    textFontFamily: FontFamily,
    textFontWeight: FontWeight,
    fontSizeSp: Float,
    textAlignment: TextAlign,
    /** 1.6.8: lines aligned on their own. */
    lineAlign: com.zilo1002.cangxia.data.LineAlign = com.zilo1002.cangxia.data.LineAlign(),
    /** 1.8.6: 首行缩进 / 段落背景 / 字体高亮. */
    paraStyle: com.zilo1002.cangxia.data.ParaStyle = com.zilo1002.cangxia.data.ParaStyle(),
    onDismiss: () -> Unit,
    focusX: Float = .5f,
    focusY: Float = .5f,
    /** 2.0.0: the 贴纸层, drawn over the text as in the editor. */
    stickers: List<com.zilo1002.cangxia.data.PlacedSticker> = emptyList(),
) {
    Dialog(onDismissRequest = onDismiss, properties = DialogProperties(usePlatformDefaultWidth = false)) {
        Column(Modifier.fillMaxSize().background(pageBackground).readableWidth()) {
            Row(Modifier.fillMaxWidth().padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                ThemeText(tr(R.string.draft_preview_title), style = MaterialTheme.typography.titleMedium, color = CangxiaInk, modifier = Modifier.weight(1f), backgroundForOutline = pageBackground)
                TextButton(onClick = onDismiss) { ThemeText(tr(R.string.back_to_editing), backgroundForOutline = pageBackground) }
            }
            Box(Modifier.fillMaxSize().padding(horizontal = 16.dp, vertical = 8.dp).clip(RoundedCornerShape(14.dp)).background(backgroundColors(backgroundKey).first)) {
                if (backgroundKey == "photo" && envelopeBackgroundPath.isNotBlank()) {
                    val backdrop = com.zilo1002.cangxia.ui.photo.rememberPhotoBackdrop(envelopeBackgroundPath, com.zilo1002.cangxia.ui.photo.FULL_SCREEN_MAX_PX)
                    val scrim = com.zilo1002.cangxia.ui.photo.rememberPhotoScrimPercent()
                    val colors = backdrop?.let { com.zilo1002.cangxia.ui.photo.photoPalette(it.luminance, scrim) }
                    com.zilo1002.cangxia.ui.photo.FullPhotoBackdrop(backdrop, colors?.scrim ?: Color.Transparent, focusX, focusY, fallback = pageBackground)
                }
                Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(20.dp)) {
                    if (title.isNotBlank()) Text(title, style = MaterialTheme.typography.headlineSmall, color = effectiveTextColor)
                    Text(tr(R.string.created_at, formatDateTime(createdAt)), style = MaterialTheme.typography.labelMedium, color = hintColor)
                    Spacer(Modifier.height(16.dp))
                    // 1.8.6: text runs with their formatting, dividers drawn; media tokens are left out (media is listed below).
                    val bodyStyle = MaterialTheme.typography.bodyLarge.copy(color = effectiveTextColor, fontFamily = textFontFamily, fontWeight = textFontWeight, fontSize = fontSizeSp.sp, textAlign = textAlignment)
                    val segments = androidx.compose.runtime.remember(body) { com.zilo1002.cangxia.data.InlineMediaAnchors.parse(body) }
                    Box(Modifier.fillMaxWidth()) {
                    Column(Modifier.fillMaxWidth()) {
                    for (segment in segments) {
                        val divider = segment.divider
                        val text = segment.text
                        if (divider != null) {
                            com.zilo1002.cangxia.ui.editor.features.DividerLine(divider)
                        } else if (!text.isNullOrEmpty()) {
                            // 2.5.4: bound each preview layout the same way as the reader, so an
                            // imported long note cannot become one giant text layout here either.
                            for ((chunkStart, chunkEnd) in com.zilo1002.cangxia.data.ReaderTextSplit.chunks(text)) {
                                com.zilo1002.cangxia.ui.editor.features.ParaText(
                                    rawText = text.substring(chunkStart, chunkEnd),
                                    firstLine = com.zilo1002.cangxia.data.LineAlign.lineOf(body, segment.start + chunkStart),
                                    segmentStart = segment.start + chunkStart,
                                    align = lineAlign,
                                    para = paraStyle,
                                    style = bodyStyle,
                                )
                            }
                        }
                    }
                    }
                    com.zilo1002.cangxia.ui.editor.features.StickerLayerView(stickers, Modifier.matchParentSize())
                    }
                    Spacer(Modifier.height(16.dp))
                    attachments.forEach { item ->
                        when (item.kind) {
                            "voice" -> Text(tr(R.string.preview_voice, item.extra), color = effectiveTextColor)
                            "sticker" -> Text(item.stickerEmoji, fontSize = 48.sp)
                            "photo", "drawing" -> PhotoBlock(fileName = item.path, onDelete = null)
                            "video" -> Text(tr(R.string.preview_video), color = effectiveTextColor)
                        }
                        Spacer(Modifier.height(8.dp))
                    }
                }
            }
        }
    }
}

/** Pick the letter's date; the time of day is kept. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun CreatedDatePickerDialog(
    createdAt: Long,
    localZone: ZoneId,
    onDatePicked: (Long) -> Unit,
    onDismiss: () -> Unit,
) {
    val datePickerState = rememberDatePickerState(
        initialSelectedDateMillis = Instant.ofEpochMilli(createdAt).atZone(ZoneOffset.UTC)
            .toLocalDate().atStartOfDay(ZoneOffset.UTC).toInstant().toEpochMilli(),
    )
    DatePickerDialog(
        onDismissRequest = onDismiss,
        confirmButton = {
            TextButton(onClick = {
                datePickerState.selectedDateMillis?.let { selectedMillis ->
                    val selectedDate = Instant.ofEpochMilli(selectedMillis).atZone(ZoneOffset.UTC).toLocalDate()
                    val localTime = Instant.ofEpochMilli(createdAt).atZone(localZone).toLocalTime()
                    onDatePicked(LocalDateTime.of(selectedDate, localTime).atZone(localZone).toInstant().toEpochMilli())
                }
                onDismiss()
            }) { ThemeText(tr(R.string.ok), backgroundForOutline = MaterialTheme.colorScheme.surface) }
        },
        dismissButton = { TextButton(onClick = onDismiss) { ThemeText(tr(R.string.cancel), backgroundForOutline = MaterialTheme.colorScheme.surface) } },
    ) { DatePicker(state = datePickerState) }
}

/** Type the letter's time of day as HH:mm (24-hour). */
/** HH:mm 24-hour parse shared by the wheel sync and the manual box. Null when not a full valid value. */
private fun parseClockInput(value: String): Pair<Int, Int>? {
    val match = Regex("^(?:[01]\\d|2[0-3]):[0-5]\\d$").matchEntire(value.trim()) ?: return null
    val parts = match.value.split(":")
    return parts[0].toInt() to parts[1].toInt()
}

/** One snap wheel (hour 0-23 or minute 0-59): centred item is the selected value, tap jumps to it. */
@OptIn(androidx.compose.foundation.ExperimentalFoundationApi::class)
@Composable
private fun TimeWheel(
    values: IntRange,
    selected: Int,
    onSelected: (Int) -> Unit,
) {
    val listState = rememberLazyListState()
    val valueList = remember(values) { values.toList() }
    // Manual box -> wheel: whenever the selected value changes and the centred item differs, jump there.
    LaunchedEffect(selected) {
        if (listState.firstVisibleItemIndex != selected) listState.scrollToItem(selected)
    }
    // Wheel -> manual box: once scrolling settles, report the centred item.
    LaunchedEffect(listState, valueList) {
        snapshotFlow { listState.isScrollInProgress to listState.firstVisibleItemIndex }.collect { (scrolling, index) ->
            if (!scrolling) {
                val value = valueList.getOrNull(index) ?: return@collect
                if (value != selected) onSelected(value)
            }
        }
    }
    LazyColumn(
        state = listState,
        modifier = Modifier.width(72.dp).height(108.dp),
        flingBehavior = rememberSnapFlingBehavior(listState, snapPosition = SnapPosition.Center),
        contentPadding = PaddingValues(vertical = 36.dp),
    ) {
        items(valueList) { value ->
            val isSelected = value == selected
            Box(
                Modifier.fillMaxWidth().height(36.dp).clickable { onSelected(value) },
                contentAlignment = Alignment.Center,
            ) {
                ThemeText(
                    text = "%02d".format(value),
                    fontSize = if (isSelected) 18.sp else 15.sp,
                    color = if (isSelected) CangxiaInk else CangxiaMuted,
                    backgroundForOutline = MaterialTheme.colorScheme.surface,
                )
            }
        }
    }
}

/** Pick the letter's time of day: a snap wheel pair plus a manual HH:mm box, kept in sync both ways. */
@OptIn(androidx.compose.foundation.ExperimentalFoundationApi::class)
@Composable
internal fun CreatedTimeDialog(
    timeInput: String,
    timeInputError: Boolean,
    onTimeInputChange: (String) -> Unit,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit,
) {
    val initial = parseClockInput(timeInput)
    var wheelHour by remember { mutableIntStateOf(initial?.first ?: 0) }
    var wheelMinute by remember { mutableIntStateOf(initial?.second ?: 0) }
    fun pushWheel() { onTimeInputChange("%02d:%02d".format(wheelHour, wheelMinute)) }
    // Manual typing (valid value) moves the wheels; incomplete/invalid typing leaves them at the last valid time.
    LaunchedEffect(timeInput) {
        parseClockInput(timeInput)?.let { (h, m) -> wheelHour = h; wheelMinute = m }
    }
    androidx.compose.material3.AlertDialog(
        onDismissRequest = onDismiss,
        title = { ThemeText(tr(R.string.record_time), backgroundForOutline = MaterialTheme.colorScheme.surface) },
        text = {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                ThemeText(tr(R.string.record_time_hint), backgroundForOutline = MaterialTheme.colorScheme.surface)
                Spacer(Modifier.height(8.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    TimeWheel(values = 0..23, selected = wheelHour, onSelected = { wheelHour = it; pushWheel() })
                    ThemeText(text = ":", fontSize = 20.sp, color = CangxiaInk, backgroundForOutline = MaterialTheme.colorScheme.surface)
                    TimeWheel(values = 0..59, selected = wheelMinute, onSelected = { wheelMinute = it; pushWheel() })
                }
                Spacer(Modifier.height(8.dp))
                TextField(
                    value = timeInput,
                    onValueChange = { onTimeInputChange(it.take(5)) },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Ascii),
                    isError = timeInputError,
                    placeholder = { ThemeText(tr(R.string.record_time_placeholder), backgroundForOutline = MaterialTheme.colorScheme.surface) },
                )
                if (timeInputError) ThemeText(tr(R.string.record_time_invalid), color = MaterialTheme.colorScheme.error, backgroundForOutline = MaterialTheme.colorScheme.surface)
            }
        },
        confirmButton = {
            TextButton(onClick = {
                onConfirm()
            }) { ThemeText(tr(R.string.ok), backgroundForOutline = MaterialTheme.colorScheme.surface) }
        },
        dismissButton = { TextButton(onClick = onDismiss) { ThemeText(tr(R.string.cancel), backgroundForOutline = MaterialTheme.colorScheme.surface) } },
    )
}

/** Choose between drawing a sticker or a full picture. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun DrawModeChooserSheet(onPick: (String) -> Unit, onDismiss: () -> Unit) {
    com.zilo1002.cangxia.ui.theme.ThemedModalBottomSheet(onDismissRequest = onDismiss) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
                .padding(bottom = 32.dp),
        ) {
            ThemeText(
                text = stringResource(R.string.m2_draw_choose_title),
                fontSize = 18.sp,
                fontFamily = com.zilo1002.cangxia.ui.theme.CangxiaPopupTitleFamily,
                color = com.zilo1002.cangxia.ui.theme.CangxiaPopupTitleInk,
            backgroundForOutline = MaterialTheme.colorScheme.surface,)
            Spacer(modifier = Modifier.height(16.dp))
            Button(
                onClick = {
                    onPick("sticker")
                },
                colors = ButtonDefaults.buttonColors(
                    containerColor = CangxiaAccent,
                    contentColor = CangxiaInk,
                ),
                modifier = Modifier.fillMaxWidth(),
            ) {
                ThemeText(text = stringResource(R.string.m2_draw_sticker), backgroundForOutline = MaterialTheme.colorScheme.surface)
            }
            Spacer(modifier = Modifier.height(12.dp))
            Button(
                onClick = {
                    onPick("picture")
                },
                colors = ButtonDefaults.buttonColors(
                    containerColor = CangxiaAccent,
                    contentColor = CangxiaInk,
                ),
                modifier = Modifier.fillMaxWidth(),
            ) {
                ThemeText(text = stringResource(R.string.m2_draw_picture), backgroundForOutline = MaterialTheme.colorScheme.surface)
            }
        }
    }
}
