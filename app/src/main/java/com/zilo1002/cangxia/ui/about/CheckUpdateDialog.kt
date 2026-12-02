package com.zilo1002.cangxia.ui.about

import com.zilo1002.cangxia.util.tr

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.zilo1002.cangxia.R
import com.zilo1002.cangxia.data.RemoteRelease

/** States of 检查更新 in 关于仓匣 (1.6.9). */
sealed interface CheckUpdateState {
    data object Checking : CheckUpdateState
    data class UpToDate(val latestName: String) : CheckUpdateState
    data class Available(val release: RemoteRelease) : CheckUpdateState
    data object Downloading : CheckUpdateState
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
    when (state) {
        CheckUpdateState.Checking, CheckUpdateState.Downloading -> AlertDialog(
            onDismissRequest = onDismiss,
            title = { Text(tr(R.string.install_update)) },
            text = {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                    CircularProgressIndicator(Modifier.size(24.dp))
                    Text(if (state == CheckUpdateState.Checking) tr(R.string.update_checking) else tr(R.string.update_downloading))
                }
            },
            confirmButton = { TextButton(onClick = onDismiss) { Text(tr(R.string.cancel)) } },
        )
        is CheckUpdateState.UpToDate -> AlertDialog(
            onDismissRequest = onDismiss,
            title = { Text(tr(R.string.update_up_to_date)) },
            text = {
                Column {
                    Text(current)
                    Spacer(Modifier.height(6.dp))
                    Text(tr(R.string.update_latest_is, state.latestName))
                }
            },
            confirmButton = { TextButton(onClick = onDismiss) { Text(tr(R.string.ok)) } },
        )
        is CheckUpdateState.Available -> AlertDialog(
            onDismissRequest = onDismiss,
            title = { Text(tr(R.string.update_new_available, state.release.versionName)) },
            text = { Text(current) },
            dismissButton = { TextButton(onClick = onDismiss) { Text(tr(R.string.cancel)) } },
            confirmButton = { TextButton(onClick = { onDownload(state.release) }) { Text(tr(R.string.update_download_install)) } },
        )
        is CheckUpdateState.Failed -> AlertDialog(
            onDismissRequest = onDismiss,
            title = { Text(tr(R.string.install_update)) },
            text = { Text(state.message) },
            dismissButton = { TextButton(onClick = onPickFile) { Text(tr(R.string.update_install_from_file)) } },
            confirmButton = { TextButton(onClick = onRetry) { Text(tr(R.string.update_retry)) } },
        )
    }
}
