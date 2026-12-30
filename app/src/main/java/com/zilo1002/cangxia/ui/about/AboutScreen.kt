package com.zilo1002.cangxia.ui.about
import com.zilo1002.cangxia.ui.theme.ThemeText

import com.zilo1002.cangxia.util.tr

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
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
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
import com.zilo1002.cangxia.data.OnlineUpdate
import com.zilo1002.cangxia.data.RemoteRelease
import com.zilo1002.cangxia.data.compareVersionNames
import com.zilo1002.cangxia.data.UpdateNotice
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.foundation.shape.CircleShape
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
import com.zilo1002.cangxia.ui.theme.CangxiaPalettes
import com.zilo1002.cangxia.ui.theme.OutlinedThemeIcon
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/**
 * 关于仓匣 (1.6.2): app name, the 信堆 icon, version name + code, and the entries that used to be scattered:
 * 检查更新 (1.6.9: checks Gitee for the latest release; the old folder flow still serves the home banner), 隐私政策, 服务条款, 联系开发者.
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
                .onFailure { Toast.makeText(context, it.message ?: tr(R.string.update_start_failed), Toast.LENGTH_LONG).show() }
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
                Toast.makeText(context, tr(R.string.update_not_ours), Toast.LENGTH_LONG).show()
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
            Toast.makeText(context, tr(R.string.update_allow_install), Toast.LENGTH_LONG).show()
            context.startActivity(Intent(Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES, Uri.parse("package:${context.packageName}")))
        } else if (UpdatePackages.folder(context) == null) {
            updateDialog = UpdateDialog.NeedFolder
        } else {
            scanFolder()
        }
    }
    // 2.5.0 red dot on the 检查更新 entry: persisted pending (discovered) vs seen (dialog opened) versions.
    var pendingUpdateVersion by remember { mutableStateOf(UpdateNotice.pendingVersion(context)) }
    var seenUpdateVersion by remember { mutableStateOf(UpdateNotice.seenVersion(context)) }
    val showUpdateRedDot = UpdateNotice.shouldShowRedDot(version.first, pendingUpdateVersion, seenUpdateVersion)
    // Silent check when the 关于 page appears or resumes: it only moves the dot, never opens a dialog.
    // 2.5.1.5: short-throttled from the last successful fetch and recorded only after a successful fetch,
    // so a release published later the same day lights the dot before any tap on 检查更新. A failed check
    // (offline etc.) leaves the persisted pending/seen and the timestamp untouched, so it cannot light
    // the dot, cannot clear a known pending one, and cannot suppress discovery for a whole day.
    var silentCheckTick by remember { androidx.compose.runtime.mutableIntStateOf(0) }
    val updateLifecycleOwner = androidx.lifecycle.compose.LocalLifecycleOwner.current
    androidx.compose.runtime.DisposableEffect(updateLifecycleOwner) {
        val observer = androidx.lifecycle.LifecycleEventObserver { _, event ->
            if (event == androidx.lifecycle.Lifecycle.Event.ON_RESUME) silentCheckTick++
        }
        updateLifecycleOwner.lifecycle.addObserver(observer)
        onDispose { updateLifecycleOwner.lifecycle.removeObserver(observer) }
    }
    LaunchedEffect(silentCheckTick) {
        if (silentCheckTick == 0) return@LaunchedEffect
        if (!UpdateNotice.shouldRunSilentCheck(context, System.currentTimeMillis())) return@LaunchedEffect
        val release = withContext(Dispatchers.IO) { runCatching { OnlineUpdate.fetchLatest(context) }.getOrNull() } ?: return@LaunchedEffect
        UpdateNotice.recordSilentCheck(context, System.currentTimeMillis())
        if (compareVersionNames(release.versionName, version.first) > 0) {
            UpdateNotice.recordDiscovered(context, release.versionName)
            pendingUpdateVersion = release.versionName
        } else {
            UpdateNotice.clearDiscovered(context)
            pendingUpdateVersion = null
            seenUpdateVersion = null
        }
    }
    // 检查更新 (1.6.9): asks Gitee for the latest release when the user taps it.
    var checkState by remember { mutableStateOf<CheckUpdateState?>(null) }
    fun checkForUpdate() {
        checkState = CheckUpdateState.Checking
        scope.launch {
            val result = withContext(Dispatchers.IO) { runCatching { OnlineUpdate.fetchLatest(context) } }
            if (checkState != CheckUpdateState.Checking) return@launch
            val release = result.getOrNull()
            // A successful manual fetch also counts as the last successful check for the silent throttle.
            if (release != null) UpdateNotice.recordSilentCheck(context, System.currentTimeMillis())
            checkState = when {
                release == null -> CheckUpdateState.Failed(tr(R.string.update_check_failed))
                compareVersionNames(release.versionName, version.first) > 0 -> {
                    // 2.5.1.1: viewing the dialog no longer extinguishes the three dots; they stay lit
                    // until the installed app catches up with this version. Record it as discovered.
                    UpdateNotice.recordDiscovered(context, release.versionName)
                    pendingUpdateVersion = release.versionName
                    CheckUpdateState.Available(release)
                }
                else -> {
                    // Definitive successful up-to-date result: forget pending and any stale legacy seen.
                    // (A failed fetch above leaves both untouched; starting a download clears neither.)
                    UpdateNotice.clearDiscovered(context)
                    pendingUpdateVersion = null
                    seenUpdateVersion = null
                    CheckUpdateState.UpToDate(release.versionName)
                }
            }
        }
    }
    fun downloadAndInstall(release: RemoteRelease) {
        if (checkState is CheckUpdateState.Downloading) return
        if (android.os.Build.VERSION.SDK_INT >= 26 && !context.packageManager.canRequestPackageInstalls()) {
            Toast.makeText(context, tr(R.string.update_allow_install), Toast.LENGTH_LONG).show()
            context.startActivity(Intent(Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES, Uri.parse("package:${context.packageName}")))
            return
        }
        checkState = CheckUpdateState.Downloading()
        scope.launch {
            val file = withContext(Dispatchers.IO) {
                runCatching {
                    OnlineUpdate.download(context, release) { downloaded, total ->
                        val now = checkState
                        if (now is CheckUpdateState.Downloading && (now.downloadedBytes != downloaded || now.totalBytes != total)) {
                            checkState = now.copy(downloadedBytes = downloaded, totalBytes = total)
                        }
                    }
                }.getOrNull()
            }
            if (checkState !is CheckUpdateState.Downloading) { file?.delete(); return@launch }
            if (file == null) {
                checkState = CheckUpdateState.Failed(tr(R.string.update_download_failed))
                return@launch
            }
            val candidate = withContext(Dispatchers.IO) {
                runCatching { UpdatePackages.probe(context, Uri.fromFile(file), file.name) }.getOrNull()
            }
            if (checkState !is CheckUpdateState.Downloading) { file.delete(); return@launch }
            if (candidate == null || candidate.packageName != context.packageName || candidate.sameSignature == false) {
                file.delete()
                checkState = null
                Toast.makeText(context, tr(R.string.update_bad_package), Toast.LENGTH_LONG).show()
                return@launch
            }
            checkState = null
            install(candidate)
        }
    }
    checkState?.let { state ->
        CheckUpdateDialog(
            state = state,
            installedName = version.first,
            installedCode = version.second,
            onDownload = ::downloadAndInstall,
            onRetry = ::checkForUpdate,
            onPickFile = { checkState = null; pickFile() },
            onDismiss = { checkState = null },
        )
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
                // 2.5.1.8: 返回箭头在浅顶栏上白形看不见 (截图圈出), 按实际底加自选描边、对比够不加。
                IconButton(onClick = onBack) {
                    OutlinedThemeIcon(Icons.Default.ArrowBack, contentDescription = tr(R.string.back), tint = CangxiaInk, background = CangxiaBackground, chosenOutline = CangxiaPalettes.current.outlineColor)
                }
                ThemeText(tr(R.string.about_title), style = MaterialTheme.typography.titleLarge, color = CangxiaInk, backgroundForOutline = CangxiaBackground)
            }
        },
    ) { padding ->
        // LazyColumn with keyed items: only the rows on screen are composed/measured,
        // instead of the whole page at once in a scrolling Column. Same order/spacing.
        LazyColumn(
            Modifier
                .fillMaxSize()
                .padding(padding)
                .readableWidth()
                .padding(horizontal = 20.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            item(key = "about-top-spacer") { Spacer(Modifier.height(16.dp)) }
            // The adaptive launcher icon (信堆) drawn by the platform, masked to the launcher's shape.
            item(key = "about-icon") {
                AndroidView(
                    factory = { ImageView(it).apply { setImageResource(R.mipmap.ic_launcher) } },
                    modifier = Modifier.size(96.dp),
                )
            }
            item(key = "about-icon-spacer") { Spacer(Modifier.height(12.dp)) }
            item(key = "about-name") {
                ThemeText(tr(R.string.app_display_name), style = MaterialTheme.typography.headlineMedium, color = CangxiaInk, backgroundForOutline = CangxiaBackground)
            }
            item(key = "about-version") {
                ThemeText(tr(R.string.about_version, version.first, version.second), style = MaterialTheme.typography.bodyMedium, color = CangxiaMuted, backgroundForOutline = CangxiaBackground)
            }
            item(key = "about-version-spacer") { Spacer(Modifier.height(12.dp)) }
            item(key = "about-intro") {
                ThemeText(
                    tr(R.string.about_intro),
                    style = MaterialTheme.typography.bodyMedium,
                    color = CangxiaInk,
                    textAlign = TextAlign.Center,
                backgroundForOutline = CangxiaBackground,)
            }
            item(key = "about-intro-spacer") { Spacer(Modifier.height(20.dp)) }
            item(key = "about-entry-update") {
                AboutEntry(Icons.Default.SystemUpdate, tr(R.string.install_update), tr(R.string.install_update_sub), showDot = showUpdateRedDot) { checkForUpdate() }
            }
            item(key = "about-divider-update") { HorizontalDivider() }
            // 1.9.0 更新日志: what each version changed.
            item(key = "about-divider-changelog") { HorizontalDivider() }
            item(key = "about-entry-privacy") {
                AboutEntry(Icons.Default.Policy, tr(LegalDoc.PRIVACY.titleRes), tr(R.string.privacy_policy_sub)) { onOpenDocument(LegalDoc.PRIVACY) }
            }
            item(key = "about-divider-privacy") { HorizontalDivider() }
            item(key = "about-entry-terms") {
                AboutEntry(Icons.Default.Description, tr(LegalDoc.TERMS.titleRes), tr(R.string.terms_sub)) { onOpenDocument(LegalDoc.TERMS) }
            }
            item(key = "about-divider-terms") { HorizontalDivider() }
            item(key = "about-entry-contact") {
                AboutEntry(Icons.Default.Email, tr(R.string.contact_developer), DEVELOPER_EMAIL) { emailDeveloper(context) }
            }
            item(key = "about-contact-spacer") { Spacer(Modifier.height(24.dp)) }
            item(key = "about-developer") {
                ThemeText(tr(R.string.developer_line, DEVELOPER_NAME), style = MaterialTheme.typography.labelMedium, color = CangxiaMuted, backgroundForOutline = CangxiaBackground)
            }
            item(key = "about-bottom-spacer") { Spacer(Modifier.height(32.dp)) }
        }
    }
}

@Composable
private fun AboutEntry(icon: ImageVector, title: String, subtitle: String, showDot: Boolean = false, onClick: () -> Unit) {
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
            ThemeText(title, style = MaterialTheme.typography.titleMedium, color = CangxiaInk, backgroundForOutline = CangxiaBackground)
            ThemeText(subtitle, style = MaterialTheme.typography.bodySmall, color = CangxiaMuted, backgroundForOutline = CangxiaBackground)
        }
        if (showDot) {
            Box(Modifier.size(10.dp).clip(CircleShape).background(Color(0xFFF44336)))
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
        putExtra(Intent.EXTRA_SUBJECT, tr(R.string.email_subject))
    }
    try {
        context.startActivity(intent)
    } catch (_: ActivityNotFoundException) {
        val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
        clipboard?.setPrimaryClip(ClipData.newPlainText(tr(R.string.email_clip_label), DEVELOPER_EMAIL))
        Toast.makeText(context, tr(R.string.email_no_app, DEVELOPER_EMAIL), Toast.LENGTH_LONG).show()
    } catch (_: SecurityException) {
        Toast.makeText(context, tr(R.string.email_cannot_open, DEVELOPER_EMAIL), Toast.LENGTH_LONG).show()
    }
}
