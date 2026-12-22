package com.zilo1002.cangxia.ui.home

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.size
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
import com.zilo1002.cangxia.ui.theme.CangxiaBorder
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
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { ThemeText(tr(R.string.set_importance), backgroundForOutline = MaterialTheme.colorScheme.surface) },
        text = {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                IconButton(onClick = { selected = 0 }) { Text("×", fontSize = 24.sp, color = CangxiaMuted) }
                (1..5).forEach { level ->
                    Box(
                        Modifier.size(28.dp).clip(CircleShape)
                            .background(if (level <= selected) ImportanceFilledColor else CangxiaBorder)
                            .clickable { selected = level },
                    )
                }
            }
        },
        confirmButton = {
            TextButton(onClick = { onSave(noteId, selected); onDismiss() }) {
                ThemeText(tr(R.string.save), backgroundForOutline = MaterialTheme.colorScheme.surface)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                ThemeText(tr(R.string.cancel), backgroundForOutline = MaterialTheme.colorScheme.surface)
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
