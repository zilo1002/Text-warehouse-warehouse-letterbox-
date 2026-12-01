package com.zilo1002.cangxia.ui.editor

import androidx.compose.foundation.background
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
    onDismiss: () -> Unit,
) {
    Dialog(onDismissRequest = onDismiss, properties = DialogProperties(usePlatformDefaultWidth = false)) {
        Column(Modifier.fillMaxSize().background(pageBackground).readableWidth()) {
            Row(Modifier.fillMaxWidth().padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                Text("预览 · 保存后的样子", style = MaterialTheme.typography.titleMedium, color = CangxiaInk, modifier = Modifier.weight(1f))
                TextButton(onClick = onDismiss) { Text("返回编辑") }
            }
            Box(Modifier.fillMaxSize().padding(horizontal = 16.dp, vertical = 8.dp).clip(RoundedCornerShape(14.dp)).background(backgroundColors(backgroundKey).first)) {
                if (backgroundKey == "photo" && envelopeBackgroundPath.isNotBlank()) NoteBackgroundImage(envelopeBackgroundPath, Modifier.fillMaxSize())
                Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(20.dp)) {
                    Text(title.ifBlank { "未命名" }, style = MaterialTheme.typography.headlineSmall, color = effectiveTextColor)
                    Text("创建：${formatDateTime(createdAt)}", style = MaterialTheme.typography.labelMedium, color = hintColor)
                    Spacer(Modifier.height(16.dp))
                    Text(body, style = MaterialTheme.typography.bodyLarge.copy(color = effectiveTextColor, fontFamily = textFontFamily, fontWeight = textFontWeight, fontSize = fontSizeSp.sp, textAlign = textAlignment))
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
            }) { Text("确定") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("取消") } },
    ) { DatePicker(state = datePickerState) }
}

/** Type the letter's time of day as HH:mm (24-hour). */
@Composable
internal fun CreatedTimeDialog(
    timeInput: String,
    timeInputError: Boolean,
    onTimeInputChange: (String) -> Unit,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit,
) {
    androidx.compose.material3.AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("记录时间") },
        text = {
            Column {
                Text("使用 24 小时制，格式为 时:分。")
                TextField(
                    value = timeInput,
                    onValueChange = { onTimeInputChange(it.take(5)) },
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
                onConfirm()
            }) { Text("确定") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("取消") } },
    )
}

/** Choose between drawing a sticker or a full picture. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun DrawModeChooserSheet(onPick: (String) -> Unit, onDismiss: () -> Unit) {
    ModalBottomSheet(onDismissRequest = onDismiss) {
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
                    onPick("sticker")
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
                    onPick("picture")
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
}
