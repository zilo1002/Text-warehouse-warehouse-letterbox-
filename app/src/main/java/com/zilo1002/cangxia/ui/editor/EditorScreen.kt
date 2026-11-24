package com.zilo1002.cangxia.ui.editor

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TextField
import androidx.compose.material3.TextFieldDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.zilo1002.cangxia.R
import com.zilo1002.cangxia.ui.CangxiaViewModel
import com.zilo1002.cangxia.ui.draftKey
import com.zilo1002.cangxia.ui.theme.CangxiaAccentDark
import com.zilo1002.cangxia.ui.theme.CangxiaBackground
import com.zilo1002.cangxia.ui.theme.CangxiaBorder
import com.zilo1002.cangxia.ui.theme.CangxiaInk
import com.zilo1002.cangxia.ui.theme.CangxiaMuted
import com.zilo1002.cangxia.util.formatDate
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

/**
 * Plain-text editor (milestone 1 only).
 * Title optional, body required. Drafts auto-save locally while typing.
 * Saving goes to preview as the LAST step — never straight back to home.
 */
@Composable
fun EditorScreen(
    noteId: Long?,
    envelopeStyleKey: String,
    viewModel: CangxiaViewModel,
    onSaved: (Long) -> Unit,
    onBack: () -> Unit,
) {
    var title by remember { mutableStateOf("") }
    var body by remember { mutableStateOf("") }
    var envelopeStyle by remember { mutableStateOf(EnvelopeStyle.fromKey(envelopeStyleKey)) }
    var createdAt by remember { mutableStateOf(System.currentTimeMillis()) }
    var loaded by remember { mutableStateOf(false) }
    var draftSaved by remember { mutableStateOf(false) }
    var showBodyError by remember { mutableStateOf(false) }
    val scope = rememberCoroutineScope()
    val key = draftKey(noteId)

    // Load the letter being edited, or a locally auto-saved draft if one
    // exists (a draft wins: it is the newest text the user typed).
    LaunchedEffect(noteId) {
        val draft = viewModel.loadDraft(key)
        if (draft != null) {
            title = draft.title
            body = draft.body
            envelopeStyle = EnvelopeStyle.fromKey(draft.envelopeStyle)
        } else if (noteId != null && noteId > 0) {
            viewModel.getNote(noteId)?.let { note ->
                title = note.title
                body = note.body
                envelopeStyle = EnvelopeStyle.fromKey(note.envelopeStyle)
                createdAt = note.createdAt
            }
        }
        loaded = true
    }

    // Local draft auto-save, 600 ms after the last keystroke.
    LaunchedEffect(title, body, envelopeStyle) {
        if (!loaded) return@LaunchedEffect
        delay(600)
        if (title.isNotBlank() || body.isNotBlank()) {
            viewModel.saveDraft(key, title, body, envelopeStyle.key)
            draftSaved = true
        }
    }

    fun save() {
        if (body.isBlank()) {
            showBodyError = true
            return
        }
        scope.launch {
            val id = viewModel.saveNote(
                id = noteId?.takeIf { it > 0 },
                title = title.trim(),
                body = body,
                envelopeStyle = envelopeStyle.key,
            )
            viewModel.deleteDraft(key)
            onSaved(id)
        }
    }

    val fieldColors = TextFieldDefaults.colors(
        focusedContainerColor = Color.Transparent,
        unfocusedContainerColor = Color.Transparent,
        disabledContainerColor = Color.Transparent,
        focusedIndicatorColor = Color.Transparent,
        unfocusedIndicatorColor = Color.Transparent,
    )

    Scaffold(
        containerColor = CangxiaBackground,
        topBar = {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 8.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                IconButton(onClick = onBack) {
                    Icon(
                        Icons.Default.ArrowBack,
                        contentDescription = stringResource(R.string.back),
                        tint = CangxiaInk,
                    )
                }
                Text(
                    text = if (noteId != null && noteId > 0) {
                        stringResource(R.string.edit)
                    } else {
                        stringResource(R.string.create_note)
                    },
                    style = MaterialTheme.typography.titleLarge,
                    color = CangxiaInk,
                )
                Spacer(modifier = Modifier.weight(1f))
                if (draftSaved) {
                    Text(
                        text = stringResource(R.string.editor_draft_saved),
                        style = MaterialTheme.typography.labelMedium,
                        color = CangxiaMuted,
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                }
                TextButton(onClick = ::save) {
                    Text(
                        text = stringResource(R.string.save),
                        style = MaterialTheme.typography.titleMedium,
                        color = CangxiaAccentDark,
                    )
                }
            }
        },
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .padding(horizontal = 16.dp),
        ) {
            EnvelopeArt(
                style = envelopeStyle,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(120.dp),
            )
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = formatDate(createdAt),
                style = MaterialTheme.typography.labelMedium,
                color = CangxiaMuted,
            )
            TextField(
                value = title,
                onValueChange = { title = it },
                placeholder = {
                    Text(
                        text = stringResource(R.string.editor_title_hint),
                        style = MaterialTheme.typography.titleLarge,
                        color = CangxiaMuted,
                    )
                },
                textStyle = MaterialTheme.typography.titleLarge.copy(color = CangxiaInk),
                singleLine = true,
                colors = fieldColors,
                modifier = Modifier.fillMaxWidth(),
            )
            Spacer(modifier = Modifier.height(1.dp))
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(1.dp)
                    .background(CangxiaBorder),
            )
            TextField(
                value = body,
                onValueChange = {
                    body = it
                    showBodyError = false
                },
                placeholder = {
                    Text(
                        text = stringResource(R.string.editor_body_hint),
                        style = MaterialTheme.typography.bodyLarge,
                        color = CangxiaMuted,
                    )
                },
                textStyle = MaterialTheme.typography.bodyLarge.copy(color = CangxiaInk),
                colors = fieldColors,
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f),
            )
            if (showBodyError) {
                Text(
                    text = stringResource(R.string.editor_body_required),
                    style = MaterialTheme.typography.bodyMedium,
                    color = CangxiaAccentDark,
                    modifier = Modifier.padding(bottom = 16.dp),
                )
            }
        }
    }
}
