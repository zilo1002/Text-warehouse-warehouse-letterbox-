package com.zilo1002.cangxia.ui.lock

import com.zilo1002.cangxia.ui.theme.CleanDialogWindow
import com.zilo1002.cangxia.ui.theme.ThemeText
import androidx.compose.material3.MaterialTheme

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.zilo1002.cangxia.R
import com.zilo1002.cangxia.data.NoteLock
import com.zilo1002.cangxia.ui.theme.CangxiaAccent
import com.zilo1002.cangxia.ui.theme.CangxiaBackground
import com.zilo1002.cangxia.ui.theme.CangxiaInk
import com.zilo1002.cangxia.ui.theme.CangxiaMuted
import com.zilo1002.cangxia.util.tr

/** Which dot (0..8, row by row) a point in a square of side [side] falls on, or null between dots. */
internal fun patternDotAt(x: Float, y: Float, side: Float): Int? {
    if (side <= 0f) return null
    val cell = side / 3f
    val col = (x / cell).toInt(); val row = (y / cell).toInt()
    if (col !in 0..2 || row !in 0..2) return null
    val cx = (col + .5f) * cell; val cy = (row + .5f) * cell
    val dx = x - cx; val dy = y - cy
    return if (dx * dx + dy * dy <= (cell * .34f) * (cell * .34f)) row * 3 + col else null
}

/**
 * The dot between [a] and [b] when the line jumps over one (0 → 2 passes 1), so a pattern joins it like the system
 * lock does; null when they are neighbours.
 */
internal fun patternDotBetween(a: Int, b: Int): Int? {
    val ar = a / 3; val ac = a % 3; val br = b / 3; val bc = b % 3
    return if ((ar + br) % 2 == 0 && (ac + bc) % 2 == 0) ((ar + br) / 2) * 3 + (ac + bc) / 2 else null
}

/** 3 × 3 dots: drag across them; [onDone] gets the joined dots when the finger lifts. */
@Composable
fun PatternPad(modifier: Modifier = Modifier, error: Boolean = false, onDone: (List<Int>) -> Unit) {
    val dots = remember { mutableStateListOf<Int>() }
    var finger by remember { mutableStateOf<Offset?>(null) }
    val lineColor = if (error) Color(0xFFC0392B) else CangxiaAccent
    fun add(d: Int?) {
        if (d == null || d in dots) return
        dots.lastOrNull()?.let { last -> patternDotBetween(last, d)?.let { mid -> if (mid !in dots) dots += mid } }
        dots += d
    }
    // 2.3.0: in landscape (or a short split-screen window) the pad also fits the height.
    val maxPad = minOf(300, (androidx.compose.ui.platform.LocalConfiguration.current.screenHeightDp * 0.5f).toInt().coerceAtLeast(160))
    Canvas(
        modifier
            .widthIn(max = maxPad.dp)
            .fillMaxWidth()
            .aspectRatio(1f)
            .pointerInput(Unit) {
                detectDragGestures(
                    onDragStart = { p -> dots.clear(); finger = p; add(patternDotAt(p.x, p.y, size.width.toFloat())) },
                    onDrag = { change, _ -> finger = change.position; add(patternDotAt(change.position.x, change.position.y, size.width.toFloat())) },
                    onDragEnd = { finger = null; val done = dots.toList(); dots.clear(); if (done.isNotEmpty()) onDone(done) },
                    onDragCancel = { finger = null; dots.clear() },
                )
            },
    ) {
        val cell = size.width / 3f
        fun centre(d: Int) = Offset((d % 3 + .5f) * cell, (d / 3 + .5f) * cell)
        for (i in 0 until dots.size - 1) drawLine(lineColor, centre(dots[i]), centre(dots[i + 1]), strokeWidth = 6.dp.toPx(), cap = StrokeCap.Round)
        val f = finger
        if (f != null && dots.isNotEmpty()) drawLine(lineColor.copy(alpha = .5f), centre(dots.last()), f, strokeWidth = 4.dp.toPx(), cap = StrokeCap.Round)
        for (d in 0..8) {
            val on = d in dots
            drawCircle(if (on) lineColor else CangxiaMuted.copy(alpha = .55f), radius = if (on) 11.dp.toPx() else 7.dp.toPx(), center = centre(d))
        }
    }
}

/** Full-page gate in front of a locked letter: draw its pattern to open it. */
@Composable
fun NoteUnlockGate(title: String, lockHash: String, onUnlocked: () -> Unit, onCancel: () -> Unit) {
    var error by remember { mutableStateOf(false) }
    // 2.3.0: centred, and scrollable when the window is short (landscape phone, split screen).
    Box(Modifier.fillMaxSize().background(CangxiaBackground), contentAlignment = Alignment.Center) {
    Column(
        Modifier.fillMaxWidth().verticalScroll(androidx.compose.foundation.rememberScrollState()).padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        Text("\uD83D\uDD12", fontSize = 36.sp)
        Spacer(Modifier.height(8.dp))
        if (title.isNotBlank()) ThemeText(title, color = CangxiaInk, fontSize = 18.sp, textAlign = TextAlign.Center, backgroundForOutline = CangxiaBackground)
        Spacer(Modifier.height(6.dp))
        ThemeText(tr(if (error) R.string.note_lock_wrong else R.string.note_lock_draw_to_open), color = if (error) Color(0xFFC0392B) else CangxiaMuted, textAlign = TextAlign.Center, backgroundForOutline = CangxiaBackground)
        Spacer(Modifier.height(20.dp))
        // 2.3.1: the pad has a fixed size here (never measured from a wrap-content column), so it always shows.
        val padSide = minOf(300, (androidx.compose.ui.platform.LocalConfiguration.current.screenHeightDp * 0.5f).toInt().coerceAtLeast(160),
            (androidx.compose.ui.platform.LocalConfiguration.current.screenWidthDp - 48).coerceAtLeast(120))
        PatternPad(Modifier.size(padSide.dp), error = error) { dots ->
            if (NoteLock.verify(lockHash, dots)) { error = false; onUnlocked() } else error = true
        }
        Spacer(Modifier.height(16.dp))
        TextButton(onClick = onCancel) { ThemeText(tr(R.string.cancel), backgroundForOutline = CangxiaBackground) }
    }
    }
}

/** What the pattern dialog is for. */
enum class PatternMode { SET, CHANGE, REMOVE }

/**
 * Set / change / remove a letter's pattern. CHANGE and REMOVE first ask for the current pattern; SET and CHANGE ask
 * for the new one twice. [onResult] gets the new stored hash ("" when removed).
 */
@Composable
fun PatternLockDialog(mode: PatternMode, currentHash: String, onResult: (String) -> Unit, onDismiss: () -> Unit) {
    // Steps: 0 = draw the current pattern, 1 = draw the new one, 2 = draw it again.
    var step by remember { mutableStateOf(if (mode == PatternMode.SET) 1 else 0) }
    var first by remember { mutableStateOf<List<Int>?>(null) }
    var message by remember { mutableStateOf<Int?>(null) }
    var error by remember { mutableStateOf(false) }
    val prompt = when (step) {
        0 -> R.string.note_lock_draw_current
        1 -> R.string.note_lock_draw_new
        else -> R.string.note_lock_draw_again
    }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { CleanDialogWindow(); ThemeText(tr(when (mode) { PatternMode.SET -> R.string.note_lock_set; PatternMode.CHANGE -> R.string.note_lock_change; PatternMode.REMOVE -> R.string.note_lock_remove }), backgroundForOutline = MaterialTheme.colorScheme.surface) },
        text = {
            Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.fillMaxWidth()) {
                ThemeText(tr(message ?: prompt), color = if (error) Color(0xFFC0392B) else CangxiaMuted, textAlign = TextAlign.Center, backgroundForOutline = MaterialTheme.colorScheme.surface)
                Spacer(Modifier.height(12.dp))
                Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
                    // 2.3.1: the pad has a fixed size here (never measured from a wrap-content column), so it always shows.
        val padSide = minOf(300, (androidx.compose.ui.platform.LocalConfiguration.current.screenHeightDp * 0.5f).toInt().coerceAtLeast(160),
            (androidx.compose.ui.platform.LocalConfiguration.current.screenWidthDp - 48).coerceAtLeast(120))
        PatternPad(Modifier.size(padSide.dp), error = error) { dots ->
                        when (step) {
                            0 -> if (NoteLock.verify(currentHash, dots)) {
                                error = false; message = null
                                if (mode == PatternMode.REMOVE) onResult("") else step = 1
                            } else { error = true; message = R.string.note_lock_wrong }
                            1 -> if (dots.size < NoteLock.MIN_DOTS) { error = true; message = R.string.note_lock_too_short }
                                else { first = dots; error = false; message = null; step = 2 }
                            else -> if (dots == first) onResult(NoteLock.hash(dots))
                                else { error = true; message = R.string.note_lock_mismatch; first = null; step = 1 }
                        }
                    }
                }
            }
        },
        confirmButton = {},
        dismissButton = { TextButton(onClick = onDismiss) { ThemeText(tr(R.string.cancel), backgroundForOutline = MaterialTheme.colorScheme.surface) } },
    )
}
