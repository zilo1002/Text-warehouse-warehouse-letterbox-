package com.zilo1002.cangxia.ui.editor

import com.zilo1002.cangxia.ui.theme.CleanDialogWindow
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
import androidx.compose.runtime.mutableStateOf
import androidx.compose.material3.AlertDialog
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
import androidx.compose.foundation.layout.heightIn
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
import com.zilo1002.cangxia.util.parseClockTime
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
    Dialog(onDismissRequest = onDismiss, properties = DialogProperties(usePlatformDefaultWidth = false)) { CleanDialogWindow();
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
            }) { ThemeText(tr(R.string.ok), backgroundForOutline = MaterialTheme.colorScheme.surface, forceOutline = com.zilo1002.cangxia.ui.theme.CangxiaPalettes.current.key == com.zilo1002.cangxia.ui.theme.UserTheme.KEY) }
        },
        dismissButton = { TextButton(onClick = onDismiss) { ThemeText(tr(R.string.cancel), backgroundForOutline = MaterialTheme.colorScheme.surface, forceOutline = com.zilo1002.cangxia.ui.theme.CangxiaPalettes.current.key == com.zilo1002.cangxia.ui.theme.UserTheme.KEY) } },
    ) { DatePicker(state = datePickerState) }
}

/** 2.5.5.8: the value a virtual wheel index shows — the range repeated endlessly, so the wheel
 *  cycles (23 is followed by 00, 59 by 00) instead of stopping at either end. */
internal fun cyclicWheelValue(values: IntRange, virtualIndex: Int): Int =
    values.first + Math.floorMod(virtualIndex, values.count())

/** 2.5.5.8: where a cyclic wheel starts for [selected] — deep in the repeated middle copy, so
 *  scrolling either way has hundreds of full cycles before any end could be reached. */
internal fun cyclicWheelStartIndex(selected: Int, values: IntRange): Int {
    val count = values.count()
    return count * 100 + (selected - values.first).coerceIn(0, count - 1)
}

/** One snap wheel (hour 0-23, minute/second 0-59): centred item is the selected value, tap jumps to it.
 *  2.5.5.8: the list is the range repeated 201 times; indices wrap by modulo, so scrolling down past
 *  23 / 59 continues at 00 and scrolling up past 00 continues at the top value — never a dead end. */
@OptIn(androidx.compose.foundation.ExperimentalFoundationApi::class)
@Composable
private fun TimeWheel(
    values: IntRange,
    selected: Int,
    onSelected: (Int) -> Unit,
) {
    val count = values.count()
    val startIndex = cyclicWheelStartIndex(selected, values)
    val listState = rememberLazyListState(initialFirstVisibleItemIndex = startIndex)
    // Manual box -> wheel: whenever the selected value changes and the centred item differs, jump there.
    // Jumping between identical repeated copies is invisible (the neighbour sequence is the same).
    LaunchedEffect(selected) {
        if (cyclicWheelValue(values, listState.firstVisibleItemIndex) != selected) {
            listState.scrollToItem(cyclicWheelStartIndex(selected, values))
        }
    }
    // Wheel -> manual box: once scrolling settles, report the centred item.
    LaunchedEffect(listState, values) {
        snapshotFlow { listState.isScrollInProgress to listState.firstVisibleItemIndex }.collect { (scrolling, index) ->
            if (!scrolling) {
                val value = cyclicWheelValue(values, index)
                if (value != selected) onSelected(value)
            }
        }
    }
    LazyColumn(
        state = listState,
        modifier = Modifier.width(64.dp).height(108.dp),
        flingBehavior = rememberSnapFlingBehavior(listState, snapPosition = SnapPosition.Center),
        contentPadding = PaddingValues(vertical = 36.dp),
    ) {
        items(count * 201) { virtualIndex ->
            val value = cyclicWheelValue(values, virtualIndex)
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
                    forceOutline = com.zilo1002.cangxia.ui.theme.CangxiaPalettes.current.key == com.zilo1002.cangxia.ui.theme.UserTheme.KEY,
                )
            }
        }
    }
}

/** Pick the letter's time of day: three cyclic snap wheels (hour / minute / second, every minute
 *  selectable so the recorded time reaches the second) plus a manual HH:mm:ss box, kept in sync
 *  both ways. Minutes run 00-59 and wrap to 00 after 59; seconds likewise. (2.5.5.8) */
@OptIn(androidx.compose.foundation.ExperimentalFoundationApi::class)
@Composable
internal fun CreatedTimeDialog(
    timeInput: String,
    timeInputError: Boolean,
    onTimeInputChange: (String) -> Unit,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit,
) {
    val initial = parseClockTime(timeInput)
    var wheelHour by remember { mutableIntStateOf(initial?.first ?: 0) }
    var wheelMinute by remember { mutableIntStateOf(initial?.second ?: 0) }
    var wheelSecond by remember { mutableIntStateOf(initial?.third ?: 0) }
    fun pushWheel() { onTimeInputChange("%02d:%02d:%02d".format(wheelHour, wheelMinute, wheelSecond)) }
    // Manual typing (valid value) moves the wheels; incomplete/invalid typing leaves them at the last valid time.
    LaunchedEffect(timeInput) {
        parseClockTime(timeInput)?.let { (h, m, sec) -> wheelHour = h; wheelMinute = m; wheelSecond = sec }
    }
    androidx.compose.material3.AlertDialog(
        onDismissRequest = onDismiss,
        title = { CleanDialogWindow(); ThemeText(tr(R.string.record_time), backgroundForOutline = MaterialTheme.colorScheme.surface, forceOutline = com.zilo1002.cangxia.ui.theme.CangxiaPalettes.current.key == com.zilo1002.cangxia.ui.theme.UserTheme.KEY) },
        text = {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                ThemeText(tr(R.string.record_time_hint), backgroundForOutline = MaterialTheme.colorScheme.surface, forceOutline = com.zilo1002.cangxia.ui.theme.CangxiaPalettes.current.key == com.zilo1002.cangxia.ui.theme.UserTheme.KEY)
                Spacer(Modifier.height(8.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    TimeWheel(values = 0..23, selected = wheelHour, onSelected = { wheelHour = it; pushWheel() })
                    ThemeText(text = ":", fontSize = 20.sp, color = CangxiaInk, backgroundForOutline = MaterialTheme.colorScheme.surface, forceOutline = com.zilo1002.cangxia.ui.theme.CangxiaPalettes.current.key == com.zilo1002.cangxia.ui.theme.UserTheme.KEY)
                    TimeWheel(values = 0..59, selected = wheelMinute, onSelected = { wheelMinute = it; pushWheel() })
                    ThemeText(text = ":", fontSize = 20.sp, color = CangxiaInk, backgroundForOutline = MaterialTheme.colorScheme.surface, forceOutline = com.zilo1002.cangxia.ui.theme.CangxiaPalettes.current.key == com.zilo1002.cangxia.ui.theme.UserTheme.KEY)
                    TimeWheel(values = 0..59, selected = wheelSecond, onSelected = { wheelSecond = it; pushWheel() })
                }
                Spacer(Modifier.height(8.dp))
                TextField(
                    value = timeInput,
                    onValueChange = { onTimeInputChange(it.take(8)) },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Ascii),
                    isError = timeInputError,
                    placeholder = { ThemeText(tr(R.string.record_time_placeholder), backgroundForOutline = MaterialTheme.colorScheme.surface, forceOutline = com.zilo1002.cangxia.ui.theme.CangxiaPalettes.current.key == com.zilo1002.cangxia.ui.theme.UserTheme.KEY) },
                )
                if (timeInputError) ThemeText(tr(R.string.record_time_invalid), color = MaterialTheme.colorScheme.error, backgroundForOutline = MaterialTheme.colorScheme.surface, forceOutline = com.zilo1002.cangxia.ui.theme.CangxiaPalettes.current.key == com.zilo1002.cangxia.ui.theme.UserTheme.KEY)
            }
        },
        confirmButton = {
            TextButton(onClick = {
                onConfirm()
            }) { ThemeText(tr(R.string.ok), backgroundForOutline = MaterialTheme.colorScheme.surface, forceOutline = com.zilo1002.cangxia.ui.theme.CangxiaPalettes.current.key == com.zilo1002.cangxia.ui.theme.UserTheme.KEY) }
        },
        dismissButton = { TextButton(onClick = onDismiss) { ThemeText(tr(R.string.cancel), backgroundForOutline = MaterialTheme.colorScheme.surface, forceOutline = com.zilo1002.cangxia.ui.theme.CangxiaPalettes.current.key == com.zilo1002.cangxia.ui.theme.UserTheme.KEY) } },
    )
}

/** 2.5.5.8 编辑页切换邮仓: the current warehouse is marked; a new one can be created right here
 *  (the caller de-duplicates against existing top-level names and syncs it to the home drawer,
 *  which reads the same warehouse list). */
@Composable
internal fun EditorWarehousePickerDialog(
    targets: List<Pair<Long, String>>,
    currentId: Long,
    onDismiss: () -> Unit,
    onPick: (Long) -> Unit,
    onCreateNew: (String) -> Unit,
) {
    var creating by remember { mutableStateOf(false) }
    var name by remember { mutableStateOf("") }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { CleanDialogWindow(); ThemeText(tr(R.string.editor_switch_warehouse), backgroundForOutline = MaterialTheme.colorScheme.surface) },
        text = {
            Column(Modifier.fillMaxWidth()) {
                LazyColumn(Modifier.fillMaxWidth().heightIn(max = 320.dp)) {
                    items(targets, key = { it.first }) { (id, label) ->
                        Row(
                            Modifier.fillMaxWidth().clickable { onPick(id) }.padding(vertical = 10.dp, horizontal = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            ThemeText(label, modifier = Modifier.weight(1f), backgroundForOutline = MaterialTheme.colorScheme.surface)
                            if (id == currentId) {
                                ThemeText(
                                    "\u2713 " + tr(R.string.editor_warehouse_current),
                                    color = CangxiaInk,
                                    backgroundForOutline = MaterialTheme.colorScheme.surface,
                                )
                            }
                        }
                    }
                }
                TextButton(onClick = { creating = true }) { ThemeText(tr(R.string.warehouse_new), backgroundForOutline = MaterialTheme.colorScheme.surface) }
                if (creating) {
                    TextField(
                        value = name,
                        onValueChange = { name = it },
                        label = { ThemeText(tr(R.string.warehouse_name_hint), backgroundForOutline = MaterialTheme.colorScheme.surface) },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
            }
        },
        confirmButton = {
            if (creating) {
                TextButton(onClick = { onCreateNew(name.trim()) }, enabled = name.isNotBlank()) { ThemeText(tr(R.string.save), backgroundForOutline = MaterialTheme.colorScheme.surface) }
            }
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
