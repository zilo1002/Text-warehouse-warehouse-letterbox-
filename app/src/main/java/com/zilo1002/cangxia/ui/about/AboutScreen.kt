package com.zilo1002.cangxia.ui.about

import android.content.ActivityNotFoundException
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.provider.Settings
import android.widget.ImageView
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.Email
import androidx.compose.material.icons.filled.Policy
import androidx.compose.material.icons.filled.SystemUpdate
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import com.zilo1002.cangxia.data.ApkCandidate
import com.zilo1002.cangxia.data.UpdatePackages
import com.zilo1002.cangxia.data.updateVerdict
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.pm.PackageInfoCompat
import com.zilo1002.cangxia.R
import com.zilo1002.cangxia.UpdateInstaller
import com.zilo1002.cangxia.ui.adaptive.readableWidth
import com.zilo1002.cangxia.ui.theme.CangxiaAccentDark
import com.zilo1002.cangxia.ui.theme.CangxiaBackground
import com.zilo1002.cangxia.ui.theme.CangxiaInk
import com.zilo1002.cangxia.ui.theme.CangxiaMuted
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/**
 * 关于仓匣 (1.6.2): app name, the 信堆 icon, version name + code, and the entries that used to be scattered:
 * 安装更新包 (moved here from the drawer; same UpdateInstaller logic), 隐私政策, 服务条款, 联系开发者.
 */
@Composable
fun AboutScreen(
    onBack: () -> Unit,
    onOpenDocument: (LegalDoc) -> Unit,
    /** Opened from the home banner 「发现新安装包」: run the 安装更新包 flow right away. */
    autoStartUpdate: Boolean = false,
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val version = remember { appVersion(context) }
    var updateDialog by remember { mutableStateOf<UpdateDialog?>(null) }
    fun install(candidate: ApkCandidate) {
        updateDialog = null
        scope.launch {
            runCatching { withContext(Dispatchers.IO) { UpdateInstaller.installSelected(context, Uri.parse(candidate.uri)) } }
                .onFailure { Toast.makeText(context, it.message ?: "无法启动更新安装", Toast.LENGTH_LONG).show() }
        }
    }
    val pickFileLauncher = rememberLauncherForActivityResult(ActivityResultContracts.StartActivityForResult()) { result ->
        val uri = result.data?.data
        if (result.resultCode == android.app.Activity.RESULT_OK && uri != null) scope.launch {
            updateDialog = UpdateDialog.Searching
            val candidate = withContext(Dispatchers.IO) {
                runCatching { UpdatePackages.probe(context, uri, uri.lastPathSegment.orEmpty().substringAfterLast('/')) }.getOrNull()
            }
            updateDialog = if (candidate == null || candidate.packageName != context.packageName) {
                Toast.makeText(context, "这不是仓匣的安装包", Toast.LENGTH_LONG).show()
                null
            } else UpdateDialog.Found(candidate, updateVerdict(candidate, version.second), manual = true)
        }
    }
    fun pickFile() {
        updateDialog = null
        pickFileLauncher.launch(
            Intent(Intent.ACTION_OPEN_DOCUMENT).apply {
                addCategory(Intent.CATEGORY_OPENABLE)
                type = "application/vnd.android.package-archive"
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_GRANT_WRITE_URI_PERMISSION or Intent.FLAG_GRANT_PERSISTABLE_URI_PERMISSION)
            },
        )
    }
    fun scanFolder() {
        updateDialog = UpdateDialog.Searching
        scope.launch {
            val latest = withContext(Dispatchers.IO) { runCatching { UpdatePackages.findLatest(context) }.getOrNull() }
            updateDialog = UpdateDialog.Found(latest, updateVerdict(latest, version.second), manual = false)
        }
    }
    val pickFolderLauncher = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocumentTree()) { tree ->
        if (tree != null) {
            UpdatePackages.rememberFolder(context, tree)
            scanFolder()
        }
    }
    fun pickFolder() {
        updateDialog = null
        runCatching { pickFolderLauncher.launch(UpdatePackages.downloadInitialUri) }
            .onFailure { runCatching { pickFolderLauncher.launch(null) } }
    }
    fun installUpdate() {
        if (android.os.Build.VERSION.SDK_INT >= 26 && !context.packageManager.canRequestPackageInstalls()) {
            Toast.makeText(context, "请允许仓匣安装外部更新包，返回后再点「安装更新包」。", Toast.LENGTH_LONG).show()
            context.startActivity(Intent(Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES, Uri.parse("package:${context.packageName}")))
        } else if (UpdatePackages.folder(context) == null) {
            updateDialog = UpdateDialog.NeedFolder
        } else {
            scanFolder()
        }
    }
    var autoStarted by androidx.compose.runtime.saveable.rememberSaveable { mutableStateOf(false) }
    LaunchedEffect(autoStartUpdate) {
        if (autoStartUpdate && !autoStarted) {
            autoStarted = true
            installUpdate()
        }
    }
    updateDialog?.let { dialog ->
        UpdatePackageDialog(
            dialog = dialog,
            installedName = version.first,
            installedCode = version.second,
            onInstall = ::install,
            onPickFile = ::pickFile,
            onPickFolder = ::pickFolder,
            onDismiss = { updateDialog = null },
        )
    }

    Scaffold(
        containerColor = CangxiaBackground,
        topBar = {
            Row(Modifier.fillMaxWidth().padding(8.dp), verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = onBack) {
                    Icon(Icons.Default.ArrowBack, contentDescription = "返回", tint = CangxiaInk)
                }
                Text("关于仓匣", style = MaterialTheme.typography.titleLarge, color = CangxiaInk)
            }
        },
    ) { padding ->
        Column(
            Modifier
                .fillMaxSize()
                .padding(padding)
                .verticalScroll(rememberScrollState())
                .readableWidth()
                .padding(horizontal = 20.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Spacer(Modifier.height(16.dp))
            // The adaptive launcher icon (信堆) drawn by the platform, masked to the launcher's shape.
            AndroidView(
                factory = { ImageView(it).apply { setImageResource(R.mipmap.ic_launcher) } },
                modifier = Modifier.size(96.dp),
            )
            Spacer(Modifier.height(12.dp))
            Text("仓匣", style = MaterialTheme.typography.headlineMedium, color = CangxiaInk)
            Text("版本 ${version.first}（${version.second}）", style = MaterialTheme.typography.bodyMedium, color = CangxiaMuted)
            Spacer(Modifier.height(12.dp))
            Text(
                "本地优先的个人文字收藏 App。不联网、不注册账号，记录只保存在这台设备上；备份文件由你选择保存位置，应用不会自动上传任何内容。",
                style = MaterialTheme.typography.bodyMedium,
                color = CangxiaInk,
                textAlign = TextAlign.Center,
            )
            Spacer(Modifier.height(20.dp))
            AboutEntry(Icons.Default.SystemUpdate, "安装更新包", "自动找出下载文件夹里最新的仓匣安装包（需与当前版本签名一致）") { installUpdate() }
            HorizontalDivider()
            AboutEntry(Icons.Default.Policy, LegalDoc.PRIVACY.title, "仓匣保存了什么、需要哪些权限、如何删除") { onOpenDocument(LegalDoc.PRIVACY) }
            HorizontalDivider()
            AboutEntry(Icons.Default.Description, LegalDoc.TERMS.title, "使用仓匣的约定、许可与免责声明") { onOpenDocument(LegalDoc.TERMS) }
            HorizontalDivider()
            AboutEntry(Icons.Default.Email, "联系开发者", DEVELOPER_EMAIL) { emailDeveloper(context) }
            Spacer(Modifier.height(24.dp))
            Text("开发者 $DEVELOPER_NAME", style = MaterialTheme.typography.labelMedium, color = CangxiaMuted)
            Spacer(Modifier.height(32.dp))
        }
    }
}

@Composable
private fun AboutEntry(icon: ImageVector, title: String, subtitle: String, onClick: () -> Unit) {
    Row(
        Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(vertical = 14.dp, horizontal = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        Icon(icon, contentDescription = null, tint = CangxiaAccentDark)
        Column(Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.titleMedium, color = CangxiaInk)
            Text(subtitle, style = MaterialTheme.typography.bodySmall, color = CangxiaMuted)
        }
        Icon(Icons.Default.ChevronRight, contentDescription = null, tint = CangxiaMuted)
    }
}

/** (versionName, versionCode) from the installed package. */
private fun appVersion(context: Context): Pair<String, Long> = runCatching {
    val info = context.packageManager.getPackageInfo(context.packageName, 0)
    (info.versionName ?: "?") to PackageInfoCompat.getLongVersionCode(info)
}.getOrDefault("?" to 0L)

/**
 * Opens the user's mail app (ACTION_SENDTO mailto:, no network permission involved). Without a mail app the
 * address is copied to the clipboard instead.
 */
internal fun emailDeveloper(context: Context) {
    val intent = Intent(Intent.ACTION_SENDTO, Uri.parse("mailto:$DEVELOPER_EMAIL")).apply {
        putExtra(Intent.EXTRA_SUBJECT, "关于仓匣")
    }
    try {
        context.startActivity(intent)
    } catch (_: ActivityNotFoundException) {
        val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
        clipboard?.setPrimaryClip(ClipData.newPlainText("仓匣开发者邮箱", DEVELOPER_EMAIL))
        Toast.makeText(context, "没有找到邮件应用，已复制邮箱地址：$DEVELOPER_EMAIL", Toast.LENGTH_LONG).show()
    } catch (_: SecurityException) {
        Toast.makeText(context, "无法打开邮件应用，开发者邮箱：$DEVELOPER_EMAIL", Toast.LENGTH_LONG).show()
    }
}
