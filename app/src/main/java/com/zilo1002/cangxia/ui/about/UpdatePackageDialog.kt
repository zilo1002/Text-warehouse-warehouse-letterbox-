package com.zilo1002.cangxia.ui.about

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
            title = { Text("安装更新包") },
            text = {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                    CircularProgressIndicator(Modifier.size(24.dp))
                    Text("正在查找最新的安装包…")
                }
            },
            confirmButton = { TextButton(onClick = onDismiss) { Text("取消") } },
        )
        UpdateDialog.NeedFolder -> AlertDialog(
            onDismissRequest = onDismiss,
            title = { Text("选择安装包所在的文件夹") },
            text = {
                Text("第一次使用时，请选择你存放仓匣安装包的文件夹（通常是「下载 / Download」）。之后每次点「安装更新包」，仓匣都会在这个文件夹及其下一层子文件夹里自动找出最新的安装包（.apk，或 GitHub 下载的、里面装着 APK 的 .zip）。仓匣只读取这个文件夹，不联网。")
            },
            confirmButton = {
                FlowRow(horizontalArrangement = Arrangement.End) {
                    TextButton(onClick = onDismiss) { Text("取消") }
                    TextButton(onClick = onPickFile) { Text("直接选择文件") }
                    TextButton(onClick = onPickFolder) { Text("选择文件夹") }
                }
            },
        )
        is UpdateDialog.Found -> {
            val latest = dialog.latest
            val current = "当前 $installedName（版本号 $installedCode）"
            val title = when (dialog.verdict) {
                UpdateVerdict.NEWER -> "发现 ${latest?.versionName}（版本号 ${latest?.versionCode}）"
                UpdateVerdict.SAME_OR_OLDER -> if (dialog.manual) "${latest?.versionName}（版本号 ${latest?.versionCode}）" else "已是最新版本"
                UpdateVerdict.NONE_FOUND -> "没有找到安装包"
            }
            AlertDialog(
                onDismissRequest = onDismiss,
                title = { Text(title) },
                text = {
                    Column {
                        Text(current)
                        if (latest != null) {
                            Spacer(Modifier.height(6.dp))
                            Text("文件：${latest.displayName}", style = MaterialTheme.typography.bodySmall, color = CangxiaMuted)
                            if (dialog.verdict == UpdateVerdict.SAME_OR_OLDER) {
                                Spacer(Modifier.height(8.dp))
                                Text(
                                    if (latest.versionCode == installedCode) "这个安装包和当前安装的是同一个版本。"
                                    else "这个安装包比当前安装的版本旧，系统通常不允许降级安装。",
                                )
                            }
                            if (latest.sameSignature == false) {
                                Spacer(Modifier.height(8.dp))
                                Text(
                                    "⚠ 这个安装包的签名和当前安装的仓匣不同，系统会拒绝覆盖安装。请只安装来自可信来源（官方发布渠道）的安装包；不要为此卸载现有版本，否则本机的信会被清除。",
                                    color = MaterialTheme.colorScheme.error,
                                )
                            }
                        } else {
                            Spacer(Modifier.height(8.dp))
                            Text("在所选文件夹及其子文件夹里没有找到仓匣的安装包（.apk，或包含 APK 的 .zip）。")
                        }
                    }
                },
                confirmButton = {
                    FlowRow(horizontalArrangement = Arrangement.End) {
                        TextButton(onClick = onDismiss) { Text("取消") }
                        if (!dialog.manual) TextButton(onClick = onPickFolder) { Text("更换文件夹") }
                        TextButton(onClick = onPickFile) { Text("选择其他文件") }
                        val canInstall = latest != null && (dialog.verdict == UpdateVerdict.NEWER || dialog.manual)
                        if (canInstall && latest != null) {
                            TextButton(onClick = { onInstall(latest) }) {
                                Text(if (dialog.verdict == UpdateVerdict.NEWER) "安装" else "仍要安装")
                            }
                        }
                    }
                },
            )
        }
    }
}
