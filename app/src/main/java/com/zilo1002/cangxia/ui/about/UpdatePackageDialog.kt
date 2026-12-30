package com.zilo1002.cangxia.ui.about

import com.zilo1002.cangxia.ui.theme.CleanDialogWindow
import com.zilo1002.cangxia.ui.theme.ThemeText

import com.zilo1002.cangxia.util.tr

import com.zilo1002.cangxia.R

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.zilo1002.cangxia.data.ApkCandidate
import com.zilo1002.cangxia.data.UpdateVerdict
import com.zilo1002.cangxia.ui.theme.CangxiaMuted

/** States of the 安装更新包 flow in 关于仓匣. */
sealed interface UpdateDialog {
    data object NeedFolder : UpdateDialog
    data object Searching : UpdateDialog
    /** [manual] = a file the user picked by hand rather than the folder scan. */
    data class Found(val latest: ApkCandidate?, val verdict: UpdateVerdict, val manual: Boolean) : UpdateDialog
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun UpdatePackageDialog(
    dialog: UpdateDialog,
    installedName: String,
    installedCode: Long,
    onInstall: (ApkCandidate) -> Unit,
    onPickFile: () -> Unit,
    onPickFolder: () -> Unit,
    onDismiss: () -> Unit,
) {
    when (dialog) {
        UpdateDialog.Searching -> AlertDialog(
            onDismissRequest = onDismiss,
            title = { CleanDialogWindow(); ThemeText(tr(R.string.install_update), backgroundForOutline = MaterialTheme.colorScheme.surface) },
            text = {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                    CircularProgressIndicator(Modifier.size(24.dp))
                    ThemeText(tr(R.string.update_searching), backgroundForOutline = MaterialTheme.colorScheme.surface)
                }
            },
            confirmButton = { TextButton(onClick = onDismiss) { ThemeText(tr(R.string.cancel), backgroundForOutline = MaterialTheme.colorScheme.surface) } },
        )
        UpdateDialog.NeedFolder -> AlertDialog(
            onDismissRequest = onDismiss,
            title = { CleanDialogWindow(); ThemeText(tr(R.string.update_need_folder_title), backgroundForOutline = MaterialTheme.colorScheme.surface) },
            text = {
                ThemeText(tr(R.string.update_need_folder_body), backgroundForOutline = MaterialTheme.colorScheme.surface)
            },
            confirmButton = {
                FlowRow(horizontalArrangement = Arrangement.End) {
                    TextButton(onClick = onDismiss) { ThemeText(tr(R.string.cancel), backgroundForOutline = MaterialTheme.colorScheme.surface) }
                    TextButton(onClick = onPickFile) { ThemeText(tr(R.string.update_pick_file), backgroundForOutline = MaterialTheme.colorScheme.surface) }
                    TextButton(onClick = onPickFolder) { ThemeText(tr(R.string.update_pick_folder), backgroundForOutline = MaterialTheme.colorScheme.surface) }
                }
            },
        )
        is UpdateDialog.Found -> {
            val latest = dialog.latest
            val current = tr(R.string.update_current, installedName, installedCode)
            val title = when (dialog.verdict) {
                UpdateVerdict.NEWER -> tr(R.string.update_found, latest?.versionName.orEmpty(), latest?.versionCode ?: 0L)
                UpdateVerdict.SAME_OR_OLDER -> if (dialog.manual) tr(R.string.update_package_version, latest?.versionName.orEmpty(), latest?.versionCode ?: 0L) else tr(R.string.update_up_to_date)
                UpdateVerdict.NONE_FOUND -> tr(R.string.update_none_found)
            }
            AlertDialog(
                onDismissRequest = onDismiss,
                title = { CleanDialogWindow(); ThemeText(title, backgroundForOutline = MaterialTheme.colorScheme.surface) },
                text = {
                    Column {
                        ThemeText(current, backgroundForOutline = MaterialTheme.colorScheme.surface)
                        if (latest != null) {
                            Spacer(Modifier.height(6.dp))
                            ThemeText(tr(R.string.update_file, latest.displayName), style = MaterialTheme.typography.bodySmall, color = CangxiaMuted, backgroundForOutline = MaterialTheme.colorScheme.surface)
                            if (dialog.verdict == UpdateVerdict.SAME_OR_OLDER) {
                                Spacer(Modifier.height(8.dp))
                                ThemeText(
                                    if (latest.versionCode == installedCode) tr(R.string.update_same_version)
                                    else tr(R.string.update_older_version),
                                backgroundForOutline = MaterialTheme.colorScheme.surface,)
                            }
                            if (latest.sameSignature == false) {
                                Spacer(Modifier.height(8.dp))
                                ThemeText(
                                    tr(R.string.update_signature_mismatch),
                                    color = MaterialTheme.colorScheme.error,
                                backgroundForOutline = MaterialTheme.colorScheme.surface,)
                            }
                        } else {
                            Spacer(Modifier.height(8.dp))
                            ThemeText(tr(R.string.update_none_in_folder), backgroundForOutline = MaterialTheme.colorScheme.surface)
                        }
                    }
                },
                confirmButton = {
                    FlowRow(horizontalArrangement = Arrangement.End) {
                        TextButton(onClick = onDismiss) { ThemeText(tr(R.string.cancel), backgroundForOutline = MaterialTheme.colorScheme.surface) }
                        if (!dialog.manual) TextButton(onClick = onPickFolder) { ThemeText(tr(R.string.change_folder), backgroundForOutline = MaterialTheme.colorScheme.surface) }
                        TextButton(onClick = onPickFile) { ThemeText(tr(R.string.update_pick_other), backgroundForOutline = MaterialTheme.colorScheme.surface) }
                        val canInstall = latest != null && (dialog.verdict == UpdateVerdict.NEWER || dialog.manual)
                        if (canInstall && latest != null) {
                            TextButton(onClick = { onInstall(latest) }) {
                                ThemeText(if (dialog.verdict == UpdateVerdict.NEWER) tr(R.string.update_install) else tr(R.string.update_install_anyway), backgroundForOutline = MaterialTheme.colorScheme.surface)
                            }
                        }
                    }
                },
            )
        }
    }
}
