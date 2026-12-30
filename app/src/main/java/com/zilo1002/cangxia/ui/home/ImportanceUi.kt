package com.zilo1002.cangxia.ui.home

import com.zilo1002.cangxia.ui.theme.CleanDialogWindow

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.zilo1002.cangxia.R
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.shape.RoundedCornerShape
import com.zilo1002.cangxia.ui.theme.CangxiaBorder
import com.zilo1002.cangxia.ui.theme.CangxiaPalettes
import com.zilo1002.cangxia.ui.theme.DeskRose
import com.zilo1002.cangxia.ui.theme.NeoEmphasis
import com.zilo1002.cangxia.ui.theme.NeoKeyYellow
import com.zilo1002.cangxia.ui.theme.NeoOutline
import com.zilo1002.cangxia.ui.theme.PlushDeepSea
import com.zilo1002.cangxia.ui.theme.PlushStarBlueDesign
import com.zilo1002.cangxia.ui.theme.PlushEarPink
import com.zilo1002.cangxia.ui.theme.PlushMilky
import com.zilo1002.cangxia.ui.theme.isDeskCreamPink
import com.zilo1002.cangxia.ui.theme.isNeoBrutalism
import com.zilo1002.cangxia.ui.theme.isPlushStarBlue
import com.zilo1002.cangxia.ui.theme.CangxiaMuted
import com.zilo1002.cangxia.ui.theme.ThemeText
import com.zilo1002.cangxia.util.tr

/** 2.5.2.7: the pink used by the right-swipe importance picker and every home-card dots row. */
internal val ImportanceFilledColor: Color = Color(0xFFE5484D)

/**
 * Five dots for a set importance level. Renders nothing at all when the level is unset (0),
 * so unset cards keep their exact original height and spacing.
 */
@Composable
internal fun ImportanceDots(
    importance: Int,
    modifier: Modifier = Modifier,
    dotSize: Dp = 9.dp,
    spacing: Dp = 4.dp,
    filledColor: Color = ImportanceFilledColor,
    emptyColor: Color = CangxiaBorder,
) {
    val level = importance.coerceIn(0, 5)
    if (level == 0) return
    Row(
        modifier = modifier.semantics { contentDescription = tr(R.string.set_importance) },
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(spacing),
    ) {
        for (index in 1..5) {
            Box(
                Modifier.size(dotSize).clip(CircleShape)
                    .background(if (index <= level) filledColor else emptyColor),
            )
        }
    }
}

/** The shared right-swipe picker: five dots, a clear cross, Save/Cancel. Every note type uses it. */
@Composable
internal fun ImportanceDialog(
    noteId: Long,
    initialImportance: Int,
    onDismiss: () -> Unit,
    onSave: (Long, Int) -> Unit,
) {
    var selected by remember(noteId, initialImportance) { mutableIntStateOf(initialImportance.coerceIn(0, 5)) }
    val palette = CangxiaPalettes.current
    AlertDialog(
        onDismissRequest = onDismiss,
        // 2.5.2.8 对话框专用头条：毛绒星蓝条白字、粗野主义红条白字；奶油粉/圣诞/其它主题保持原标题。
        title = { CleanDialogWindow();
            when {
                palette.isPlushStarBlue -> Box(
                    Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp)).background(PlushStarBlueDesign).padding(horizontal = 14.dp, vertical = 10.dp),
                ) {
                    ThemeText(tr(R.string.set_importance), color = Color.White, backgroundForOutline = PlushStarBlueDesign)
                }
                palette.isNeoBrutalism -> Box(
                    Modifier.fillMaxWidth().clip(RoundedCornerShape(2.dp)).background(NeoEmphasis).border(2.dp, NeoOutline, RoundedCornerShape(2.dp)).padding(horizontal = 14.dp, vertical = 10.dp),
                ) {
                    ThemeText(tr(R.string.set_importance), color = Color.White, backgroundForOutline = NeoEmphasis)
                }
                else -> ThemeText(tr(R.string.set_importance), backgroundForOutline = MaterialTheme.colorScheme.surface)
            }
        },
        text = {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                IconButton(onClick = { selected = 0 }) { Text("×", fontSize = 24.sp, color = if (palette.isNeoBrutalism) NeoEmphasis else CangxiaMuted) }
                (1..5).forEach { level ->
                    val isCurrent = level == selected
                    when {
                        palette.isNeoBrutalism -> Box(
                            Modifier.size(if (isCurrent) 36.dp else 28.dp)
                                .offset(y = if (isCurrent) (-3).dp else 0.dp)
                                .clip(RoundedCornerShape(2.dp))
                                .background(if (isCurrent) NeoKeyYellow else Color.White)
                                .border(2.5.dp, NeoOutline, RoundedCornerShape(2.dp))
                                .clickable { selected = level },
                        )
                        palette.isPlushStarBlue -> Box(
                            Modifier.size(if (isCurrent) 34.dp else 28.dp)
                                .offset(y = if (isCurrent) (-4).dp else 0.dp)
                                .clip(RoundedCornerShape(14.dp))
                                .background(if (isCurrent) Color.White else PlushMilky)
                                .border(if (isCurrent) 3.dp else 1.dp, if (isCurrent) PlushEarPink else PlushEarPink.copy(alpha = .6f), RoundedCornerShape(14.dp))
                                .clickable { selected = level },
                        )
                        palette.isDeskCreamPink -> Box(
                            Modifier.size(28.dp).clip(CircleShape)
                                .background(if (level <= selected) DeskRose else CangxiaBorder)
                                .clickable { selected = level },
                        )
                        else -> Box(
                            Modifier.size(28.dp).clip(CircleShape)
                                .background(if (level <= selected) ImportanceFilledColor else CangxiaBorder)
                                .clickable { selected = level },
                        )
                    }
                }
            }
        },
        confirmButton = {
            // 2.5.2.8 确认键专用面：毛绒耳粉药丸、新粗野主义红键帽（白字）；其它主题原样文字按钮。
            when {
                palette.isPlushStarBlue -> TextButton(
                    onClick = { onSave(noteId, selected); onDismiss() },
                    modifier = Modifier.clip(RoundedCornerShape(50.dp)).background(PlushEarPink).border(2.dp, PlushEarPink, RoundedCornerShape(50.dp)),
                ) {
                    ThemeText(tr(R.string.save), color = PlushDeepSea, backgroundForOutline = PlushEarPink)
                }
                palette.isNeoBrutalism -> TextButton(
                    onClick = { onSave(noteId, selected); onDismiss() },
                    modifier = Modifier.clip(RoundedCornerShape(2.dp)).background(NeoEmphasis).border(2.5.dp, NeoOutline, RoundedCornerShape(2.dp)),
                ) {
                    ThemeText(tr(R.string.save), color = Color.White, backgroundForOutline = NeoEmphasis)
                }
                else -> TextButton(onClick = { onSave(noteId, selected); onDismiss() }) {
                    ThemeText(tr(R.string.save), color = androidx.compose.ui.graphics.Color.Unspecified, backgroundForOutline = MaterialTheme.colorScheme.surface)
                }
            }
        },
        dismissButton = {
            // 2.5.2.8 粗野主义取消是白键帽（黑框）；其它主题原样。
            if (palette.isNeoBrutalism) {
                TextButton(
                    onClick = onDismiss,
                    modifier = Modifier.clip(RoundedCornerShape(2.dp)).background(Color.White).border(2.5.dp, NeoOutline, RoundedCornerShape(2.dp)),
                ) {
                    ThemeText(tr(R.string.cancel), color = NeoOutline, backgroundForOutline = Color.White)
                }
            } else {
                TextButton(onClick = onDismiss) {
                    ThemeText(tr(R.string.cancel), backgroundForOutline = MaterialTheme.colorScheme.surface)
                }
            }
        },
    )
}

/**
 * 2.5.2.7: right-swipe to set importance, shared by every home card. Applies to ordinary and
 * template notes alike (the old NoteCard gate wrongly required a blank templateId). Positive
 * drags are consumed so a swipe never also scrolls sideways or opens the note.
 */
internal fun Modifier.importanceSwipe(enabled: Boolean = true, onTrigger: () -> Unit): Modifier =
    if (!enabled) this else pointerInput(enabled) {
        var total = 0f
        detectHorizontalDragGestures(
            onHorizontalDrag = { change, amount ->
                total += amount
                if (total > 0f) change.consume()
            },
            onDragEnd = {
                if (total > 64.dp.toPx()) onTrigger()
                total = 0f
            },
            onDragCancel = { total = 0f },
        )
    }
