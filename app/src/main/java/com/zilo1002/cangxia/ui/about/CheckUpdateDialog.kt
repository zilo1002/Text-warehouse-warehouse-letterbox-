package com.zilo1002.cangxia.ui.about

import com.zilo1002.cangxia.ui.theme.CleanDialogWindow
import com.zilo1002.cangxia.ui.theme.ThemeText
import androidx.compose.material3.MaterialTheme

import com.zilo1002.cangxia.util.tr

import androidx.compose.animation.animateContentSize
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.size
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.zilo1002.cangxia.R
import com.zilo1002.cangxia.data.RemoteRelease
import com.zilo1002.cangxia.data.downloadFraction
import com.zilo1002.cangxia.data.downloadPercent
import com.zilo1002.cangxia.data.formatDownloadSize

/** States of 检查更新 in 关于仓匣 (1.6.9; 2.5.0 Downloading carries the real progress). */
sealed interface CheckUpdateState {
    data object Checking : CheckUpdateState
    data class UpToDate(val latestName: String) : CheckUpdateState
    data class Available(val release: RemoteRelease) : CheckUpdateState

    /** [totalBytes] -1 means the server sent no Content-Length: indeterminate bar, downloaded bytes only. */
    data class Downloading(val downloadedBytes: Long = 0L, val totalBytes: Long = -1L) : CheckUpdateState
    data class Failed(val message: String) : CheckUpdateState
}

@Composable
internal fun CheckUpdateDialog(
    state: CheckUpdateState,
    installedName: String,
    installedCode: Long,
    onDownload: (RemoteRelease) -> Unit,
    onRetry: () -> Unit,
    onPickFile: () -> Unit,
    onDismiss: () -> Unit,
) {
    val current = tr(R.string.update_current, installedName, installedCode)
    // One dialog for every state (was one AlertDialog per state): swapping dialogs made the
    // Checking -> result change re-center and jump. A minimum text height keeps Checking,
    // UpToDate and Available the same height, and animateContentSize eases the rest.
    val dismissButton: (@Composable () -> Unit)? = when (state) {
        is CheckUpdateState.Available -> {
            { TextButton(onClick = onDismiss) { ThemeText(tr(R.string.cancel), backgroundForOutline = MaterialTheme.colorScheme.surface) } }
        }
        is CheckUpdateState.Failed -> {
            { TextButton(onClick = onPickFile) { ThemeText(tr(R.string.update_install_from_file), backgroundForOutline = MaterialTheme.colorScheme.surface) } }
        }
        else -> null
    }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { CleanDialogWindow();
            ThemeText(
                when (state) {
                    is CheckUpdateState.UpToDate -> tr(R.string.update_up_to_date)
                    is CheckUpdateState.Available -> tr(R.string.update_new_available, state.release.versionName)
                    else -> tr(R.string.install_update)
                },
                backgroundForOutline = MaterialTheme.colorScheme.surface,
            )
        },
        text = {
            Column(
                Modifier
                    .fillMaxWidth()
                    .heightIn(min = 76.dp)
                    .animateContentSize(),
                verticalArrangement = if (state == CheckUpdateState.Checking) Arrangement.Center else Arrangement.Top,
            ) {
                when (state) {
                    CheckUpdateState.Checking -> Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(14.dp),
                    ) {
                        CircularProgressIndicator(Modifier.size(24.dp))
                        ThemeText(tr(R.string.update_checking), backgroundForOutline = MaterialTheme.colorScheme.surface)
                    }
                    is CheckUpdateState.Downloading -> {
                        ThemeText(tr(R.string.update_downloading), backgroundForOutline = MaterialTheme.colorScheme.surface)
                        Spacer(Modifier.height(14.dp))
                        val fraction = downloadFraction(state.downloadedBytes, state.totalBytes)
                        if (fraction != null) {
                            LinearProgressIndicator(progress = { fraction }, modifier = Modifier.fillMaxWidth())
                            Spacer(Modifier.height(8.dp))
                            ThemeText(
                                tr(
                                    R.string.update_downloading_progress,
                                    downloadPercent(state.downloadedBytes, state.totalBytes) ?: 0,
                                    formatDownloadSize(state.downloadedBytes),
                                    formatDownloadSize(state.totalBytes),
                                ),
                            backgroundForOutline = MaterialTheme.colorScheme.surface,)
                        } else {
                            LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
                            Spacer(Modifier.height(8.dp))
                            ThemeText(tr(R.string.update_downloaded_so_far, formatDownloadSize(state.downloadedBytes)), backgroundForOutline = MaterialTheme.colorScheme.surface)
                        }
                    }
                    is CheckUpdateState.UpToDate -> {
                        ThemeText(current, backgroundForOutline = MaterialTheme.colorScheme.surface)
                        Spacer(Modifier.height(6.dp))
                        ThemeText(tr(R.string.update_latest_is, state.latestName), backgroundForOutline = MaterialTheme.colorScheme.surface)
                    }
                    is CheckUpdateState.Available -> ThemeText(current, backgroundForOutline = MaterialTheme.colorScheme.surface)
                    is CheckUpdateState.Failed -> ThemeText(state.message, backgroundForOutline = MaterialTheme.colorScheme.surface)
                }
            }
        },
        dismissButton = dismissButton,
        confirmButton = {
            when (state) {
                is CheckUpdateState.UpToDate ->
                    TextButton(onClick = onDismiss) { ThemeText(tr(R.string.ok), backgroundForOutline = MaterialTheme.colorScheme.surface) }
                is CheckUpdateState.Available ->
                    TextButton(onClick = { onDownload(state.release) }) { ThemeText(tr(R.string.update_download_install), backgroundForOutline = MaterialTheme.colorScheme.surface) }
                is CheckUpdateState.Failed ->
                    TextButton(onClick = onRetry) { ThemeText(tr(R.string.update_retry), backgroundForOutline = MaterialTheme.colorScheme.surface) }
                else ->
                    TextButton(onClick = onDismiss) { ThemeText(tr(R.string.cancel), backgroundForOutline = MaterialTheme.colorScheme.surface) }
            }
        },
    )
}
