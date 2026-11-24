package com.zilo1002.cangxia.ui.preview

import android.widget.Toast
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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.zilo1002.cangxia.R
import com.zilo1002.cangxia.data.Note
import com.zilo1002.cangxia.ui.CangxiaViewModel
import com.zilo1002.cangxia.ui.editor.EnvelopeArt
import com.zilo1002.cangxia.ui.editor.EnvelopeStyle
import com.zilo1002.cangxia.ui.theme.CangxiaAccentDark
import com.zilo1002.cangxia.ui.theme.CangxiaEyeProtectBackground
import com.zilo1002.cangxia.ui.theme.CangxiaInk
import com.zilo1002.cangxia.ui.theme.CangxiaMuted
import com.zilo1002.cangxia.ui.theme.CangxiaPaper
import com.zilo1002.cangxia.util.formatDate

/**
 * Preview is the LAST step of the flow and is read-only.
 * The eye icon toggles eye protection: a warm beige background.
 */
@Composable
fun PreviewScreen(
    noteId: Long,
    viewModel: CangxiaViewModel,
    onBack: () -> Unit,
    onEdit: (envelopeStyleKey: String) -> Unit,
) {
    var note by remember { mutableStateOf<Note?>(null) }
    val eyeProtection by viewModel.eyeProtection.collectAsState()
    val context = LocalContext.current

    LaunchedEffect(noteId) {
        note = viewModel.getNote(noteId)
    }

    val background = if (eyeProtection) CangxiaEyeProtectBackground else CangxiaPaper

    Scaffold(
        containerColor = background,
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
                    text = stringResource(R.string.preview_title),
                    style = MaterialTheme.typography.titleLarge,
                    color = CangxiaInk,
                )
                Spacer(modifier = Modifier.weight(1f))
                IconButton(
                    onClick = {
                        viewModel.toggleEyeProtection()
                        val msg = if (!eyeProtection) {
                            context.getString(R.string.eye_protection_on)
                        } else {
                            context.getString(R.string.eye_protection_off)
                        }
                        Toast.makeText(context, msg, Toast.LENGTH_SHORT).show()
                    },
                ) {
                    Icon(
                        if (eyeProtection) Icons.Default.VisibilityOff else Icons.Default.Visibility,
                        contentDescription = stringResource(R.string.eye_protection),
                        tint = CangxiaInk,
                    )
                }
                TextButton(
                    onClick = {
                        note?.let { onEdit(it.envelopeStyle) }
                    },
                ) {
                    Text(
                        text = stringResource(R.string.edit),
                        style = MaterialTheme.typography.titleMedium,
                        color = CangxiaAccentDark,
                    )
                }
            }
        },
    ) { padding ->
        val current = note
        if (current == null) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(padding),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = "…",
                    style = MaterialTheme.typography.bodyLarge,
                    color = CangxiaMuted,
                )
            }
        } else {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(padding)
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 16.dp),
            ) {
                EnvelopeArt(
                    style = EnvelopeStyle.fromKey(current.envelopeStyle),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(140.dp),
                )
                Spacer(modifier = Modifier.height(16.dp))
                Text(
                    text = current.title.ifBlank { stringResource(R.string.untitled) },
                    style = MaterialTheme.typography.titleLarge,
                    color = CangxiaInk,
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = formatDate(current.createdAt),
                    style = MaterialTheme.typography.labelMedium,
                    color = CangxiaMuted,
                )
                Spacer(modifier = Modifier.height(16.dp))
                Text(
                    text = current.body,
                    style = MaterialTheme.typography.bodyLarge,
                    color = CangxiaInk,
                )
                Spacer(modifier = Modifier.height(24.dp))
            }
        }
    }
}
