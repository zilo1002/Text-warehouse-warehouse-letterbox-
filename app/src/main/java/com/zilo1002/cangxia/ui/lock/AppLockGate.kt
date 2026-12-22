package com.zilo1002.cangxia.ui.lock

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.zilo1002.cangxia.R
import com.zilo1002.cangxia.data.AppLockCrypto
import com.zilo1002.cangxia.data.AppSecurityQuestion
import com.zilo1002.cangxia.data.NoteLock
import com.zilo1002.cangxia.ui.theme.CangxiaBackground
import com.zilo1002.cangxia.ui.theme.CangxiaInk
import com.zilo1002.cangxia.ui.theme.CangxiaMuted
import com.zilo1002.cangxia.ui.theme.CangxiaPalettes
import com.zilo1002.cangxia.ui.theme.ThemeText
import com.zilo1002.cangxia.ui.theme.ThemeOutlinedTextField
import com.zilo1002.cangxia.util.tr

/**
 * 2.5.1.7 应用锁锁屏：画对图案解锁；忘记图案时必须逐个答对预设密保问题（最多3个，
 * 全部答对才允许在锁屏上重置图案）。没有密保问题时不提供重置入口，并明确警告可能锁死。
 * 解锁后在应用内（[AppLockSettingsDialog]）可以直接重置图案，不需要答题。
 */
@Composable
fun AppLockGate(
    patternHash: String,
    questions: List<AppSecurityQuestion>,
    onUnlocked: () -> Unit,
    onResetPattern: (String) -> Unit,
) {
    var error by remember { mutableStateOf(false) }
    var forgot by remember { mutableStateOf(false) }
    var answers by remember { mutableStateOf(questions.map { "" }) }
    var wrongAnswer by remember { mutableStateOf(false) }
    var verified by remember { mutableStateOf(false) }
    var pendingDots by remember { mutableStateOf<List<Int>?>(null) }
    var resetError by remember { mutableStateOf(false) }
    if (answers.size != questions.size) answers = questions.map { "" }
    Box(Modifier.fillMaxSize().background(CangxiaBackground), contentAlignment = Alignment.Center) {
        Column(
            Modifier.fillMaxWidth().verticalScroll(rememberScrollState()).padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
        ) {
            Text("\uD83D\uDD12", fontSize = 36.sp)
            Spacer(Modifier.height(8.dp))
            ThemeText(
                tr(R.string.app_lock_title), color = CangxiaInk, fontSize = 18.sp,
                textAlign = TextAlign.Center, backgroundForOutline = CangxiaBackground,
            )
            Spacer(Modifier.height(6.dp))
            if (!forgot) {
                ThemeText(
                    tr(if (error) R.string.note_lock_wrong else R.string.app_lock_unlock_hint),
                    color = if (error) CangxiaInk else CangxiaMuted,
                    textAlign = TextAlign.Center, backgroundForOutline = CangxiaBackground,
                )
                Spacer(Modifier.height(12.dp))
                PatternPad(error = error, onDone = { dots ->
                    if (NoteLock.verify(patternHash, dots)) onUnlocked() else error = true
                })
                Spacer(Modifier.height(16.dp))
                if (questions.isNotEmpty()) {
                    TextButton(onClick = { forgot = true; error = false }) {
                        ThemeText(tr(R.string.app_lock_forgot), backgroundForOutline = CangxiaBackground)
                    }
                } else {
                    ThemeText(
                        tr(R.string.app_lock_no_questions_warning), color = CangxiaMuted,
                        textAlign = TextAlign.Center, backgroundForOutline = CangxiaBackground,
                    )
                }
            } else if (!verified) {
                questions.forEachIndexed { index, item ->
                    ThemeText(
                        item.question, color = CangxiaInk,
                        modifier = Modifier.fillMaxWidth().padding(top = 10.dp),
                        backgroundForOutline = CangxiaBackground,
                    )
                    ThemeOutlinedTextField(
                        value = answers[index],
                        onValueChange = { v -> answers = answers.toMutableList().also { it[index] = v } },
                        ink = CangxiaInk,
                        background = CangxiaBackground,
                        chosenOutline = CangxiaPalettes.current.outlineColor,
                        label = { ThemeText(tr(R.string.app_lock_answer_hint), backgroundForOutline = CangxiaBackground, chosenOutline = CangxiaPalettes.current.outlineColor) },
                        modifier = Modifier.fillMaxWidth().padding(top = 4.dp),
                    )
                }
                if (wrongAnswer) {
                    Spacer(Modifier.height(8.dp))
                    ThemeText(
                        tr(R.string.app_lock_wrong_answer), color = CangxiaInk,
                        textAlign = TextAlign.Center, backgroundForOutline = CangxiaBackground,
                    )
                }
                Spacer(Modifier.height(16.dp))
                Button(onClick = {
                    val ok = questions.indices.all { AppLockCrypto.verifyAnswer(questions[it].answerHash, answers[it]) }
                    if (ok) { verified = true; wrongAnswer = false } else wrongAnswer = true
                }) {
                    ThemeText(tr(R.string.app_lock_reset), backgroundForOutline = MaterialTheme.colorScheme.primary)
                }
            } else {
                ThemeText(
                    tr(if (pendingDots == null) R.string.app_lock_draw_new else R.string.app_lock_draw_again),
                    color = CangxiaMuted, textAlign = TextAlign.Center, backgroundForOutline = CangxiaBackground,
                )
                if (resetError) {
                    Spacer(Modifier.height(6.dp))
                    ThemeText(
                        tr(R.string.app_lock_pattern_too_short), color = CangxiaInk,
                        textAlign = TextAlign.Center, backgroundForOutline = CangxiaBackground,
                    )
                }
                Spacer(Modifier.height(12.dp))
                PatternPad(error = resetError, onDone = { dots ->
                    when {
                        !NoteLock.isValidPattern(dots) -> resetError = true
                        pendingDots == null -> { pendingDots = dots; resetError = false }
                        pendingDots == dots -> { onResetPattern(NoteLock.hash(dots)); onUnlocked() }
                        else -> { pendingDots = null; resetError = true }
                    }
                })
            }
        }
    }
}

/**
 * 应用内应用锁设置：未启用时设置图案（画两次确认），随后可设最多3个密保问题；
 * 已启用时可直接重置图案、改密保或移除。答案只经哈希保存（[AppLockCrypto]）。
 */
@Composable
fun AppLockSettingsDialog(
    enabled: Boolean,
    questions: List<AppSecurityQuestion>,
    onSavePattern: (String) -> Unit,
    onClear: () -> Unit,
    onSaveQuestions: (List<Pair<String, String>>) -> Unit,
    onDismiss: () -> Unit,
) {
    var phase by remember { mutableStateOf("menu") }
    var pendingDots by remember { mutableStateOf<List<Int>?>(null) }
    var patternError by remember { mutableStateOf(false) }
    var confirmRemove by remember { mutableStateOf(false) }
    var questionTexts by remember { mutableStateOf(questions.map { it.question }) }
    var answerTexts by remember { mutableStateOf(questions.map { "" }) }
    var savedHint by remember { mutableStateOf(false) }
    while (questionTexts.size < 3) questionTexts = questionTexts + ""
    while (answerTexts.size < 3) answerTexts = answerTexts + ""
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { ThemeText(tr(R.string.app_lock_title), backgroundForOutline = MaterialTheme.colorScheme.surface) },
        text = {
            Column(Modifier.fillMaxWidth().verticalScroll(rememberScrollState())) {
                when (phase) {
                    "pattern" -> {
                        ThemeText(tr(if (pendingDots == null) R.string.app_lock_draw_new else R.string.app_lock_draw_again), color = CangxiaMuted, backgroundForOutline = MaterialTheme.colorScheme.surface)
                        if (patternError) {
                            Spacer(Modifier.height(6.dp))
                            ThemeText(tr(R.string.app_lock_pattern_too_short), color = CangxiaInk, backgroundForOutline = MaterialTheme.colorScheme.surface)
                        }
                        Spacer(Modifier.height(10.dp))
                        PatternPad(error = patternError, onDone = { dots ->
                            when {
                                !NoteLock.isValidPattern(dots) -> patternError = true
                                pendingDots == null -> { pendingDots = dots; patternError = false }
                                pendingDots == dots -> {
                                    onSavePattern(NoteLock.hash(dots))
                                    pendingDots = null; patternError = false
                                    phase = if (enabled) "menu" else "questions"
                                    if (enabled) savedHint = true
                                }
                                else -> { pendingDots = null; patternError = true }
                            }
                        })
                    }
                    "questions" -> {
                        ThemeText(tr(R.string.app_lock_no_questions_warning), color = CangxiaMuted, backgroundForOutline = MaterialTheme.colorScheme.surface)
                        for (i in 0 until 3) {
                            Spacer(Modifier.height(10.dp))
                            ThemeText(tr(R.string.app_lock_question_label, i + 1), color = CangxiaInk, backgroundForOutline = MaterialTheme.colorScheme.surface, chosenOutline = CangxiaPalettes.current.outlineColor)
                            ThemeOutlinedTextField(
                                value = questionTexts[i],
                                onValueChange = { v -> questionTexts = questionTexts.toMutableList().also { it[i] = v } },
                                ink = CangxiaInk,
                                background = MaterialTheme.colorScheme.surface,
                                chosenOutline = CangxiaPalettes.current.outlineColor,
                                modifier = Modifier.fillMaxWidth(),
                            )
                            ThemeOutlinedTextField(
                                value = answerTexts[i],
                                onValueChange = { v -> answerTexts = answerTexts.toMutableList().also { it[i] = v } },
                                ink = CangxiaInk,
                                background = MaterialTheme.colorScheme.surface,
                                chosenOutline = CangxiaPalettes.current.outlineColor,
                                label = { ThemeText(tr(R.string.app_lock_answer_hint), backgroundForOutline = MaterialTheme.colorScheme.surface, chosenOutline = CangxiaPalettes.current.outlineColor) },
                                modifier = Modifier.fillMaxWidth().padding(top = 4.dp),
                            )
                        }
                        if (savedHint) {
                            Spacer(Modifier.height(8.dp))
                            ThemeText(tr(R.string.app_lock_questions_saved), color = CangxiaMuted, backgroundForOutline = MaterialTheme.colorScheme.surface)
                        }
                    }
                    else -> {
                        if (!enabled) {
                            Button(onClick = { phase = "pattern" }, modifier = Modifier.fillMaxWidth()) {
                                ThemeText(tr(R.string.app_lock_enable), backgroundForOutline = MaterialTheme.colorScheme.primary)
                            }
                        } else {
                            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                Button(onClick = { phase = "pattern" }, modifier = Modifier.weight(1f)) {
                                    ThemeText(tr(R.string.app_lock_reset), backgroundForOutline = MaterialTheme.colorScheme.primary)
                                }
                                Button(onClick = { phase = "questions"; savedHint = false }, modifier = Modifier.weight(1f)) {
                                    ThemeText(tr(R.string.app_lock_questions_title), backgroundForOutline = MaterialTheme.colorScheme.primary)
                                }
                            }
                            Spacer(Modifier.height(8.dp))
                            TextButton(onClick = { confirmRemove = true }, modifier = Modifier.fillMaxWidth()) {
                                ThemeText(tr(R.string.app_lock_remove), backgroundForOutline = MaterialTheme.colorScheme.surface)
                            }
                        }
                        if (questions.isEmpty()) {
                            Spacer(Modifier.height(8.dp))
                            ThemeText(tr(R.string.app_lock_no_questions_warning), color = CangxiaMuted, backgroundForOutline = MaterialTheme.colorScheme.surface)
                        }
                        if (savedHint) {
                            Spacer(Modifier.height(8.dp))
                            ThemeText(tr(R.string.app_lock_questions_saved), color = CangxiaMuted, backgroundForOutline = MaterialTheme.colorScheme.surface)
                        }
                    }
                }
            }
        },
        confirmButton = {
            if (phase == "questions") {
                TextButton(onClick = {
                    val pairs = (0 until 3).map { questionTexts[it] to answerTexts[it] }
                        .filter { it.first.isNotBlank() && it.second.isNotBlank() }
                    onSaveQuestions(pairs)
                    savedHint = true; phase = "menu"
                }) { ThemeText(tr(R.string.app_lock_save_questions), backgroundForOutline = MaterialTheme.colorScheme.surface) }
            }
        },
        dismissButton = { TextButton(onClick = onDismiss) { ThemeText(tr(R.string.close), backgroundForOutline = MaterialTheme.colorScheme.surface) } },
    )
    if (confirmRemove) {
        AlertDialog(
            onDismissRequest = { confirmRemove = false },
            title = { ThemeText(tr(R.string.app_lock_remove), backgroundForOutline = MaterialTheme.colorScheme.surface) },
            text = { ThemeText(tr(R.string.app_lock_title), color = CangxiaMuted, backgroundForOutline = MaterialTheme.colorScheme.surface) },
            confirmButton = {
                TextButton(onClick = { onClear(); confirmRemove = false; phase = "menu" }) { ThemeText(tr(R.string.remove), backgroundForOutline = MaterialTheme.colorScheme.surface) }
            },
            dismissButton = {
                TextButton(onClick = { confirmRemove = false }) { ThemeText(tr(R.string.cancel), backgroundForOutline = MaterialTheme.colorScheme.surface) }
            },
        )
    }
}
