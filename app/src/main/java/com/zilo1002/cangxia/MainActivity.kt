package com.zilo1002.cangxia
import com.zilo1002.cangxia.ui.theme.ThemeText

import com.zilo1002.cangxia.util.tr

import android.app.Activity
import android.app.KeyguardManager
import android.content.Context
import android.os.Bundle
import android.os.SystemClock
import com.zilo1002.cangxia.ui.theme.LeavingScreenGuard
import android.view.WindowManager
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext
import androidx.compose.runtime.getValue
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.Button
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.zilo1002.cangxia.ui.CangxiaViewModel
import com.zilo1002.cangxia.ui.calendar.CalendarScreen
import com.zilo1002.cangxia.ui.about.AboutScreen
import com.zilo1002.cangxia.ui.about.LegalDoc
import com.zilo1002.cangxia.ui.about.LegalScreen
import com.zilo1002.cangxia.ui.editor.EditorScreen
import com.zilo1002.cangxia.ui.home.HomeScreen
import com.zilo1002.cangxia.ui.home.editorSaveReturnDestination
import com.zilo1002.cangxia.ui.preview.PreviewScreen
import com.zilo1002.cangxia.ui.theme.CangxiaTheme
import com.zilo1002.cangxia.ui.theme.CangxiaPalettes
import com.zilo1002.cangxia.ui.theme.CangxiaBackground
import com.zilo1002.cangxia.ui.theme.SystemBarsFrame
import com.zilo1002.cangxia.ui.theme.CangxiaMuted
import com.zilo1002.cangxia.ui.adaptive.ListDetailLayout
import com.zilo1002.cangxia.ui.adaptive.TwoPanePreference
import com.zilo1002.cangxia.ui.adaptive.rememberFoldingFeatures
import com.zilo1002.cangxia.ui.adaptive.toHeightClass
import com.zilo1002.cangxia.ui.adaptive.toWidthClass
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.material3.windowsizeclass.ExperimentalMaterial3WindowSizeClassApi
import androidx.compose.material3.windowsizeclass.calculateWindowSizeClass
import androidx.compose.runtime.key
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider

/**
 * 仓匣 entry point and navigation.
 *
 * Flow: home list -> editor (no envelope step since 1.5.7) -> save -> preview.
 * Calendar is a second way back into the same letters, by date.
 */
class MainActivity : ComponentActivity() {
    /** 2.3.1: a letter to open in the reader, from a tapped 倒数纪念日 reminder. */
    private var openNoteRequest by mutableStateOf<Long?>(null)

    // 2.5.2.7: the cold-start splash decision and its first frame are settled in onCreate, before
    // composition, so the first frame never waits on a composition-time preference read or decode
    // and the window background is already the splash canvas colour.
    private var coldSplashConfig: com.zilo1002.cangxia.ui.splash.SplashConfig? = null
    private var coldSplashShowing: Boolean = false

    // 2.6.5.7 每次打开都播放开屏动画: the splash overlay's visibility lives on the activity so a warm /
    // hot return (launcher icon or recents after the user left with Home / Recents / another app)
    // can show it again. onUserLeaveHint marks a user-chosen leave; our own launches (SAF pickers,
    // photo / video picker, camera, share sheet, settings, ...) set ownLaunchPending first so their
    // leave hint is ignored. The replay happens on the next onStart (so only after a real stop:
    // permission dialogs, rotation and screen off/on never replay it).
    private var splashShowingState by mutableStateOf(false)
    private var splashRunId by mutableStateOf(0)
    private var ownLaunchPending = false
    private var leftByUser = false
    private var splashReplayPending = false
    // 2.6.5.8 后台返回直接显示开屏动画: the splash is armed (opening frame on screen, paused) the moment
    // she leaves, so the last frame drawn - and the Recents snapshot / warm-start starting window -
    // is the splash itself, never the home list; it starts playing from the beginning on return.
    private var splashPaused by mutableStateOf(false)

    @Suppress("DEPRECATION", "OVERRIDE_DEPRECATION")
    override fun startActivityForResult(intent: android.content.Intent, requestCode: Int, options: Bundle?) {
        ownLaunchPending = true
        super.startActivityForResult(intent, requestCode, options)
    }

    override fun onUserLeaveHint() {
        super.onUserLeaveHint()
        if (!ownLaunchPending) {
            leftByUser = true
            // Before onPause, so the snapshot taken as she leaves already shows the splash.
            armSplashIfEnabled()
        }
    }

    override fun onStop() {
        super.onStop()
        if (leftByUser && !isChangingConfigurations) {
            splashReplayPending = true
            if (!splashPaused) armSplashIfEnabled()
        }
        leftByUser = false
    }

    override fun onStart() {
        super.onStart()
        ownLaunchPending = false
        if (splashReplayPending) {
            splashReplayPending = false
            // Armed when she left: it is already on screen and starts playing in onResume.
            if (!splashPaused) replaySplashIfEnabled()
        }
    }

    override fun onResume() {
        super.onResume()
        // An armed splash (also after a leave hint with no stop, e.g. Recents opened and closed)
        // now plays from its beginning.
        if (splashPaused) splashPaused = false
        ownLaunchPending = false
        leftByUser = false
    }

    override fun onSaveInstanceState(outState: Bundle) {
        super.onSaveInstanceState(outState)
        outState.putBoolean(KEY_SPLASH_SHOWING, splashShowingState)
    }

    /** Show the 开屏动画 again from the beginning, exactly as at a cold start, when it is on with a valid file. */
    private fun replaySplashIfEnabled() = showSplashIfEnabled(paused = false)

    /** 2.6.5.8: put the splash's opening frame on screen, paused, as she leaves (see [splashPaused]). */
    private fun armSplashIfEnabled() = showSplashIfEnabled(paused = true)

    private fun showSplashIfEnabled(paused: Boolean) {
        val cfg = com.zilo1002.cangxia.ui.splash.SplashStore.load(applicationContext)
        val file = java.io.File(com.zilo1002.cangxia.ui.splash.SplashStore.dir(applicationContext), cfg.file)
        if (!(cfg.enabled && cfg.playOnReturn && cfg.file.isNotEmpty() && file.isFile)) return
        coldSplashConfig = cfg
        runCatching { com.zilo1002.cangxia.ui.splash.SplashPreload.preloadSync(applicationContext, cfg) }
        val canvasArgb = runCatching { android.graphics.Color.parseColor(cfg.bgColor) }.getOrDefault(android.graphics.Color.BLACK)
        window.setBackgroundDrawable(android.graphics.drawable.ColorDrawable(canvasArgb))
        splashRunId += 1
        splashPaused = paused
        splashShowingState = true
    }

    private fun readOpenRequest(intent: android.content.Intent?) {
        val id = intent?.getLongExtra(com.zilo1002.cangxia.data.CountdownReminders.EXTRA_OPEN_NOTE, -1L) ?: -1L
        if (id > 0) openNoteRequest = id
    }

    override fun onNewIntent(intent: android.content.Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        readOpenRequest(intent)
        // 2.6.5.7: a launcher-icon tap delivered to the running activity also replays the splash
        // (unless onStart already did for this return).
        if (intent.action == android.content.Intent.ACTION_MAIN && intent.hasCategory(android.content.Intent.CATEGORY_LAUNCHER) && !splashShowingState) {
            splashReplayPending = false
            replaySplashIfEnabled()
        }
    }

    // 2.4.0 音量键翻页: the reader registers VolumePageKeys.handler while it pages by volume keys.
    // 2.4.9.3: 按下键往后翻 (+1)、按上键往前翻 (-1)。
    override fun onKeyDown(keyCode: Int, event: android.view.KeyEvent): Boolean {
        val handler = com.zilo1002.cangxia.data.VolumePageKeys.handler
        if (handler != null) {
            val direction = when (keyCode) {
                android.view.KeyEvent.KEYCODE_VOLUME_UP -> -1
                android.view.KeyEvent.KEYCODE_VOLUME_DOWN -> 1
                else -> 0
            }
            if (direction != 0 && handler(direction)) return true
        }
        return super.onKeyDown(keyCode, event)
    }

    /** The theme paper as an ARGB int, for the window background. */
    private fun paperArgb(): Int = CangxiaPalettes.current.paper.let {
        android.graphics.Color.argb(
            (it.alpha * 255).toInt(), (it.red * 255).toInt(),
            (it.green * 255).toInt(), (it.blue * 255).toInt(),
        )
    }

    @OptIn(ExperimentalMaterial3WindowSizeClassApi::class)
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        if (savedInstanceState == null) readOpenRequest(intent)
        // 1.9.2: always edge to edge (see SystemBarsFrame), so moving between screens never makes home jump.
        androidx.core.view.WindowCompat.setDecorFitsSystemWindows(window, false)
        window.statusBarColor = android.graphics.Color.TRANSPARENT
        window.navigationBarColor = android.graphics.Color.TRANSPARENT
        if (android.os.Build.VERSION.SDK_INT >= 29) {
            window.isNavigationBarContrastEnforced = false
            window.isStatusBarContrastEnforced = false
        }
        androidx.core.view.WindowCompat.getInsetsController(window, window.decorView).apply {
            isAppearanceLightStatusBars = true
            isAppearanceLightNavigationBars = true
        }
        // UI text follows this activity's configuration; a system-language change recreates the activity.
        com.zilo1002.cangxia.util.L10n.attach(this)
        val preferences = getSharedPreferences("cangxia_preferences", Context.MODE_PRIVATE)
        // 2.6.5.4: first launch after an in-app update: drop any task of ours other than this one,
        // so no old-version card (stale snapshot) stays in recents. Snapshots stay enabled.
        if (android.os.Build.VERSION.SDK_INT >= 33) setRecentsScreenshotEnabled(true)
        runCatching {
            val current = androidx.core.content.pm.PackageInfoCompat.getLongVersionCode(packageManager.getPackageInfo(packageName, 0))
            val last = preferences.getLong("last_launched_version_code", -1L)
            if (last != current) {
                if (last != -1L) com.zilo1002.cangxia.UpdateInstallResultReceiver.removeAppTasksOf(this, taskId)
                preferences.edit().putLong("last_launched_version_code", current).apply()
            }
        }
        // 2.2.9 自定义主题: read first, so "user" can be selected.
        com.zilo1002.cangxia.ui.theme.UserTheme.load(applicationContext)
        // Splash first frame: decode synchronously when fast (image / cached video cover)
        // so the first frame is the picture, not a canvas-colour background frame; paint
        // the window with the canvas colour for any gap the system launch window leaves.
        if (savedInstanceState == null) {
            val splashCfg = com.zilo1002.cangxia.ui.splash.SplashStore.load(applicationContext)
            val splashFile = java.io.File(com.zilo1002.cangxia.ui.splash.SplashStore.dir(applicationContext), splashCfg.file)
            if (splashCfg.enabled && splashCfg.file.isNotEmpty() && splashFile.isFile) {
                coldSplashConfig = splashCfg
                coldSplashShowing = true
                com.zilo1002.cangxia.ui.splash.SplashPreload.preloadSync(applicationContext, splashCfg)
                val canvasArgb = runCatching { android.graphics.Color.parseColor(splashCfg.bgColor) }.getOrDefault(android.graphics.Color.BLACK)
                window.setBackgroundDrawable(android.graphics.drawable.ColorDrawable(canvasArgb))
            }
        }
        splashShowingState = coldSplashShowing || savedInstanceState?.getBoolean(KEY_SPLASH_SHOWING, false) == true
        // 2.5.2.8 可下载全局主题: load the downloaded set first, so a downloaded theme (incl. the
        // limited Christmas one) is selectable again and never falls back after its deadline.
        com.zilo1002.cangxia.ui.theme.GlobalThemeStore.init(applicationContext)
        CangxiaPalettes.select(preferences.getString("interface_palette", "warm") ?: "warm")
        // 2.6.6.7: the launch theme shows the system starting window again (black + envelope); paint the
        // window here (splash canvas set above, else the theme paper) before our first frame.
        if (!coldSplashShowing) window.setBackgroundDrawable(android.graphics.drawable.ColorDrawable(paperArgb()))
        // Android 13+: later cold starts get a plain starting window in the colour of her first frame.
        if (android.os.Build.VERSION.SDK_INT >= 33) runCatching {
            val cfg = com.zilo1002.cangxia.ui.splash.SplashStore.load(applicationContext)
            val on = cfg.enabled && cfg.file.isNotEmpty() &&
                java.io.File(com.zilo1002.cangxia.ui.splash.SplashStore.dir(applicationContext), cfg.file).isFile
            val argb = if (on) runCatching { android.graphics.Color.parseColor(cfg.bgColor) }.getOrDefault(android.graphics.Color.BLACK) else paperArgb()
            splashScreen.setSplashScreenTheme(
                when (com.zilo1002.cangxia.util.launchSplashKind(argb, on)) {
                    com.zilo1002.cangxia.util.LaunchSplashKind.BLACK -> R.style.Theme_Cangxia_Splash_Black
                    com.zilo1002.cangxia.util.LaunchSplashKind.WHITE -> R.style.Theme_Cangxia_Splash_White
                    com.zilo1002.cangxia.util.LaunchSplashKind.PAPER -> R.style.Theme_Cangxia_Splash_Paper
                }
            )
        }
        // Secure the window before the first frame so a locked diary never shows in recents.
        applyDiarySecureFlag(preferences.getBoolean("diary_lock_enabled", false))
        // Imported fonts (「我的字体」): read the small local index so notes using them render.
        com.zilo1002.cangxia.data.UserFontStore.init(applicationContext)
        // 2.3.0 时间显示: the date / time shape chosen in 主题.
        com.zilo1002.cangxia.util.NoteTimeFormat.load(applicationContext)
        // Chinese fonts downloaded on first use (1.7.1): index the ones already on this device.
        com.zilo1002.cangxia.data.CloudFonts.init(applicationContext)
        com.zilo1002.cangxia.ui.templates.TplFonts.init(applicationContext)
        // The unlock state lives in a ViewModel: it survives rotation and fold/unfold (the activity is recreated)
        // without asking for the screen lock again, but never survives process death, so a killed app relocks.
        val lockSession = ViewModelProvider(this)[DiaryLockSession::class.java]
        lockSession.initOnce(preferences.getBoolean("diary_lock_enabled", false))
        // 2.5.1.7 应用锁 (in-app pattern gate, separate from the system diary lock above):
        // survives rotation like DiaryLockSession, never survives process death.
        val appLockSession = ViewModelProvider(this)[AppLockSession::class.java]
        appLockSession.initOnce(com.zilo1002.cangxia.data.AppLockStore.isEnabled(applicationContext))
        val twoPanePreference = TwoPanePreference(preferences)
        setContent {
            // 2.3.0 倒数纪念日: the minute clock of live countdowns, and the reminders / calendar entries kept in step with
            // the letters (every save, delete, restore and backup import changes the list; it also runs once at start).
            com.zilo1002.cangxia.ui.templates.TplClock.Ticker()
            LaunchedEffect(Unit) {
                com.zilo1002.cangxia.data.AppDatabase.get(applicationContext).noteDao().observeAll()
                    .map { list -> list.filter { it.templateId == com.zilo1002.cangxia.data.templates.COUNTDOWN_TEMPLATE }.map { Triple(it.id, it.title, it.body) } }
                    .distinctUntilChanged()
                    .collectLatest {
                        kotlinx.coroutines.delay(800)
                        withContext(kotlinx.coroutines.Dispatchers.IO) { runCatching { com.zilo1002.cangxia.data.CountdownReminders.rescheduleAll(applicationContext) } }
                    }
            }
            var diaryLockEnabled by remember { mutableStateOf(preferences.getBoolean("diary_lock_enabled", false)) }
            val rootViewModel: CangxiaViewModel = viewModel()
            val appLockEnabled by rootViewModel.appLockEnabled.collectAsState()
            val appQuestions by rootViewModel.appSecurityQuestions.collectAsState()
            var appUnlocked by appLockSession::unlocked
            var appBackgroundedAt by appLockSession::backgroundedAt
            var unlocked by lockSession::unlocked
            var promptRequested by lockSession::promptRequested
            var promptInFlight by lockSession::promptInFlight
            var backgroundedAt by lockSession::backgroundedAt
            val lifecycleOwner = LocalLifecycleOwner.current
            val unlockLauncher = rememberLauncherForActivityResult(ActivityResultContracts.StartActivityForResult()) { result ->
                promptInFlight = false
                unlocked = result.resultCode == Activity.RESULT_OK
            }
            DisposableEffect(lifecycleOwner, diaryLockEnabled) {
                val observer = LifecycleEventObserver { _, event ->
                    if (diaryLockEnabled) {
                        // Leaving the app starts the grace timer; FLAG_SECURE keeps the content
                        // out of recents/screenshots meanwhile. The system unlock screen itself
                        // also stops this activity, so ignore that stop.
                        if (event == Lifecycle.Event.ON_STOP && unlocked && !promptInFlight) {
                            backgroundedAt = SystemClock.elapsedRealtime()
                        }
                        if (event == Lifecycle.Event.ON_START) {
                            if (unlocked && diaryShouldRelock(true, backgroundedAt, SystemClock.elapsedRealtime())) {
                                unlocked = false
                            }
                            backgroundedAt = null
                            if (!unlocked && !promptInFlight) promptRequested = true
                        }
                    }
                }
                lifecycleOwner.lifecycle.addObserver(observer)
                onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
            }
            DisposableEffect(lifecycleOwner, appLockEnabled) {
                val observer = LifecycleEventObserver { _, event ->
                    if (appLockEnabled) {
                        if (event == Lifecycle.Event.ON_STOP && appUnlocked) {
                            appBackgroundedAt = SystemClock.elapsedRealtime()
                        }
                        if (event == Lifecycle.Event.ON_START) {
                            if (com.zilo1002.cangxia.data.AppLockCrypto.shouldRelock(appUnlocked, appBackgroundedAt, SystemClock.elapsedRealtime())) {
                                appUnlocked = false
                            }
                            appBackgroundedAt = null
                        }
                    }
                }
                lifecycleOwner.lifecycle.addObserver(observer)
                onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
            }
            LaunchedEffect(diaryLockEnabled) { applyDiarySecureFlag(diaryLockEnabled) }
            LaunchedEffect(promptRequested, diaryLockEnabled) {
                if (promptRequested && diaryLockEnabled && !promptInFlight) {
                    promptRequested = false
                    val keyguard = getSystemService(Context.KEYGUARD_SERVICE) as KeyguardManager
                    if (!keyguard.isDeviceSecure) {
                        diaryLockEnabled = false
                        unlocked = true
                        preferences.edit().putBoolean("diary_lock_enabled", false).apply()
                        Toast.makeText(this@MainActivity, tr(R.string.lock_screen_off), Toast.LENGTH_LONG).show()
                    } else {
                        val intent = keyguard.createConfirmDeviceCredentialIntent(tr(R.string.unlock_title), tr(R.string.unlock_desc))
                        if (intent == null) {
                            Toast.makeText(this@MainActivity, tr(R.string.unlock_unavailable), Toast.LENGTH_LONG).show()
                        } else {
                            promptInFlight = true
                            unlockLauncher.launch(intent)
                        }
                    }
                }
            }
            // 2.6.6.5: on a cold start with the 开屏动画, the first frame is the splash alone (its first
            // picture, already decoded); the home tree composes one frame later under it. The first
            // launch after an update runs uncompiled code, and composing home in that first frame
            // left a blank (white) gap before anything was drawn.
            var homeReady by remember { mutableStateOf(!coldSplashShowing) }
            if (!homeReady) LaunchedEffect(Unit) { androidx.compose.runtime.withFrameNanos { }; homeReady = true }
            if (homeReady) {
            CangxiaTheme {
                val viewModel: CangxiaViewModel = viewModel()
                val navController = rememberNavController()
                // 2.3.1: a tapped reminder opens its letter (a locked one asks for its pattern there).
                LaunchedEffect(openNoteRequest) {
                    val id = openNoteRequest ?: return@LaunchedEffect
                    openNoteRequest = null
                    runCatching { navController.navigate("preview/$id?originView=home") }
                }
                NavHost(
                    navController = navController,
                    startDestination = "home",
                    // No cross-fade anywhere: every screen here is opaque and full-size, so fading
                    // one over another draws both top bars and both texts at once for the fade's
                    // whole length (the 保存会跳一下 ghost frame), and a half-fade (one side None,
                    // the other fading) flashes the window background instead. Routes that used
                    // to fade (home <-> editor, editor <-> market, market <-> template, legal)
                    // were exactly those mismatched pairs, so the default is instant for all.
                    enterTransition = { androidx.compose.animation.EnterTransition.None },
                    exitTransition = { androidx.compose.animation.ExitTransition.None },
                    popEnterTransition = { androidx.compose.animation.EnterTransition.None },
                    popExitTransition = { androidx.compose.animation.ExitTransition.None },
                ) {
                    composable(
                        "home",
                        // 1.8.8: 关于 opens instantly (no cross-fade that shows home first). 2.3.1: 使用手册 too — the drawer
                        // snaps shut as it opens, so a cross-fade showed the bare home screen for a moment (the flash).
                        exitTransition = { if (targetState.destination.route.isInstantRoute()) androidx.compose.animation.ExitTransition.None else null },
                        popEnterTransition = { if (initialState.destination.route.isInstantRoute()) androidx.compose.animation.EnterTransition.None else null },
                    ) { LeavingScreenGuard {
                        // 1.6.2 large screens: on a wide window (tablet, unfolded foldable) home can show the list
                        // with the reader beside it (双栏阅读) or the list alone (仅列表); phones are unchanged.
                        val windowSize = calculateWindowSizeClass(this@MainActivity)
                        val foldingFeatures = rememberFoldingFeatures(this@MainActivity)
                        var preferTwoPane by remember { mutableStateOf(twoPanePreference.get()) }
                        var readingNoteId by rememberSaveable { mutableStateOf<Long?>(null) }
                        var readingFromStack by rememberSaveable { mutableStateOf(false) }
                        var twoPaneShown by remember { mutableStateOf(false) }
                        BackHandler(enabled = twoPaneShown && readingNoteId != null) { readingNoteId = null }
                        SystemBarsFrame {
                            ListDetailLayout(
                                widthClass = windowSize.widthSizeClass.toWidthClass(),
                                heightClass = windowSize.heightSizeClass.toHeightClass(),
                                foldingFeatures = foldingFeatures,
                                preferTwoPane = preferTwoPane,
                                onLayout = { layout ->
                                    twoPaneShown = layout.twoPane
                                    // The window got narrow (folded, split-screen, rotated) while a letter was open in
                                    // the reader pane: keep reading it full screen instead of losing it.
                                    val open = readingNoteId
                                    if (!layout.twoPane && open != null) {
                                        readingNoteId = null
                                        navController.navigate("preview/$open?originView=${if (readingFromStack) "stack" else "home"}")
                                    }
                                },
                                list = { layout ->
                                    val openNote: (com.zilo1002.cangxia.data.Note) -> Unit = { note ->
                                        if (layout.twoPane) {
                                            readingNoteId = note.id
                                        } else {
                                            navController.navigate("preview/${note.id}?originView=home")
                                        }
                                    }
                                    // 1.6.6: a letter pulled from 信封抽取 / 信封叠放 is read with its fold creases.
                                    val openStackNote: (com.zilo1002.cangxia.data.Note) -> Unit = { note ->
                                        if (layout.twoPane) {
                                            readingFromStack = true
                                            readingNoteId = note.id
                                        } else {
                                            navController.navigate("preview/${note.id}?originView=stack")
                                        }
                                    }
                                    HomeScreen(
                                        viewModel = viewModel,
                                        onCreateClick = { navController.navigate("editor?noteId=-1") },
                                        onOpenTemplateMarket = { navController.navigate("market") },
                                        onNoteClick = { note -> readingFromStack = false; openNote(note) },
                                        onStackNoteClick = openStackNote,
                                        twoPaneToggleVisible = layout.toggleVisible,
                                        twoPaneEnabled = preferTwoPane,
                                        onTwoPaneChange = { enabled ->
                                            if (!enabled) readingNoteId = null
                                            preferTwoPane = enabled
                                            twoPanePreference.set(enabled)
                                        },
                                        onCalendarClick = { navController.navigate("calendar") },
                                        onAboutClick = { navController.navigate("about") },
                                        onManualClick = { navController.navigate("manual") },
                                        onTrashClick = { navController.navigate("trash") },
                                        onUpdateBannerOpen = { navController.navigate("about?update=true") },
                                        onPaletteChange = { key ->
                                            // 2.5.2.8: a downloadable global theme may only become the
                                            // saved palette once it is downloaded (deadline permitting);
                                            // an already-downloaded copy always passes.
                                            val palette = CangxiaPalettes.options.firstOrNull { it.key == key }
                                            val allowed = palette == null || !palette.requiresDownload ||
                                                key in CangxiaPalettes.downloadedGlobalThemes ||
                                                com.zilo1002.cangxia.ui.theme.GlobalThemeStore.download(this@MainActivity, key)
                                            if (allowed) {
                                                preferences.edit().putString("interface_palette", key).apply()
                                                CangxiaPalettes.select(key)
                                            }
                                        },
                                        diaryLockEnabled = diaryLockEnabled,
                                        onDiaryLockChange = { enabled ->
                                            if (enabled) {
                                                val keyguard = getSystemService(Context.KEYGUARD_SERVICE) as KeyguardManager
                                                if (!keyguard.isDeviceSecure) {
                                                    Toast.makeText(this@MainActivity, tr(R.string.lock_needs_screen_lock), Toast.LENGTH_LONG).show()
                                                } else {
                                                    diaryLockEnabled = true
                                                    unlocked = false
                                                    promptRequested = true
                                                    preferences.edit().putBoolean("diary_lock_enabled", true).apply()
                                                }
                                            } else {
                                                diaryLockEnabled = false
                                                unlocked = true
                                                promptRequested = false
                                                backgroundedAt = null
                                                preferences.edit().putBoolean("diary_lock_enabled", false).apply()
                                            }
                                        },
                                    )
                                },
                                reader = {
                                    val open = readingNoteId
                                    if (open == null) {
                                        ReaderPanePlaceholder()
                                    } else key(open) {
                                        PreviewScreen(
                                            noteId = open,
                                            viewModel = viewModel,
                                            onBack = { readingNoteId = null },
                                            onEdit = { scrollPx -> navController.navigate("editor?noteId=$open&returnView=home&scroll=$scrollPx") },
                                            onDeleted = { readingNoteId = null },
                                            inPane = true,
                                            showFold = readingFromStack,
                                        )
                                    }
                                },
                            )
                        }
                    }
                    }
                    composable(
                        route = "about?update={update}",
                        arguments = listOf(navArgument("update") { type = NavType.BoolType; defaultValue = false }),
                        enterTransition = { androidx.compose.animation.EnterTransition.None },
                        exitTransition = { androidx.compose.animation.ExitTransition.None },
                        popEnterTransition = { androidx.compose.animation.EnterTransition.None },
                        popExitTransition = { androidx.compose.animation.ExitTransition.None },
                    ) { backStackEntry ->
                        SystemBarsFrame {
                            AboutScreen(
                                autoStartUpdate = backStackEntry.arguments?.getBoolean("update") ?: false,
                                onBack = { navController.popBackStack() },
                                onOpenDocument = { doc -> navController.navigate("legal/${doc.route}") },
                            )
                        }
                    }
                    composable(
                        route = "legal/{doc}",
                        arguments = listOf(navArgument("doc") { type = NavType.StringType }),
                    ) { backStackEntry ->
                        val doc = LegalDoc.fromRoute(backStackEntry.arguments?.getString("doc")) ?: LegalDoc.PRIVACY
                        SystemBarsFrame {
                            LegalScreen(doc = doc, onBack = { navController.popBackStack() })
                        }
                    }
                    // 2.2.0 模板市集: the market, a template's details, and (pick=true) choosing one in 换模板.
                    composable(
                        route = "market?pick={pick}",
                        arguments = listOf(navArgument("pick") { type = NavType.BoolType; defaultValue = false }),
                    ) { entry ->
                        val picking = entry.arguments?.getBoolean("pick") ?: false
                        SystemBarsFrame {
                            com.zilo1002.cangxia.ui.templates.TemplateMarketScreen(
                                onBack = { navController.popBackStack() },
                                onOpen = { id -> navController.navigate("template/$id?pick=$picking") },
                                picking = picking,
                                onPickNone = { returnPickedTemplate(navController, com.zilo1002.cangxia.ui.templates.TemplateMarketPrefs.NO_TEMPLATE) },
                            )
                        }
                    }
                    composable(
                        route = "template/{id}?pick={pick}",
                        arguments = listOf(
                            navArgument("id") { type = NavType.StringType },
                            navArgument("pick") { type = NavType.BoolType; defaultValue = false },
                        ),
                    ) { entry ->
                        val id = entry.arguments?.getString("id").orEmpty()
                        val picking = entry.arguments?.getBoolean("pick") ?: false
                        SystemBarsFrame {
                            com.zilo1002.cangxia.ui.templates.TemplateDetailScreen(
                                id = id,
                                picking = picking,
                                onBack = { navController.popBackStack() },
                                onUse = { chosen ->
                                    if (picking) returnPickedTemplate(navController, chosen)
                                    else navController.navigate("editor?noteId=-1&template=$chosen") { popUpTo("home") }
                                },
                            )
                        }
                    }
                    composable(
                        "manual",
                        enterTransition = { androidx.compose.animation.EnterTransition.None },
                        exitTransition = { androidx.compose.animation.ExitTransition.None },
                        popEnterTransition = { androidx.compose.animation.EnterTransition.None },
                        popExitTransition = { androidx.compose.animation.ExitTransition.None },
                    ) {
                        SystemBarsFrame {
                            com.zilo1002.cangxia.ui.manual.ManualScreen(onBack = { navController.popBackStack() })
                        }
                    }
                    composable(
                        "trash",
                        enterTransition = { androidx.compose.animation.EnterTransition.None },
                        exitTransition = { androidx.compose.animation.ExitTransition.None },
                        popEnterTransition = { androidx.compose.animation.EnterTransition.None },
                        popExitTransition = { androidx.compose.animation.ExitTransition.None },
                    ) {
                        SystemBarsFrame {
                            com.zilo1002.cangxia.ui.trash.TrashScreen(
                                viewModel = viewModel,
                                onBack = { navController.popBackStack() },
                            )
                        }
                    }
                    composable(
                        "calendar",
                        enterTransition = { androidx.compose.animation.EnterTransition.None },
                        exitTransition = { androidx.compose.animation.ExitTransition.None },
                        popEnterTransition = { androidx.compose.animation.EnterTransition.None },
                        popExitTransition = { androidx.compose.animation.ExitTransition.None },
                    ) {
                        SystemBarsFrame {
                            CalendarScreen(
                                viewModel = viewModel,
                                onNoteClick = { note -> navController.navigate("preview/${note.id}?originView=calendar") },
                                onBack = { navController.popBackStack() },
                            )
                        }
                    }
                    composable(
                        route = "editor?noteId={noteId}&returnView={returnView}&template={template}&scroll={scroll}",
                        // Reading -> editing is instant like opening a letter: the default
                        // 120ms fade-in played over the window background (still painted
                        // the splash canvas colour), flashing a rust-red background frame.
                        enterTransition = { androidx.compose.animation.EnterTransition.None },
                        exitTransition = { androidx.compose.animation.ExitTransition.None },
                        popEnterTransition = { androidx.compose.animation.EnterTransition.None },
                        popExitTransition = { androidx.compose.animation.ExitTransition.None },
                        arguments = listOf(
                            navArgument("template") {
                                type = NavType.StringType
                                defaultValue = ""
                            },
                            navArgument("noteId") {
                                type = NavType.LongType
                                defaultValue = -1L
                            },
                            navArgument("returnView") {
                                type = NavType.StringType
                                defaultValue = "home"
                            },
                            // Reading -> editing carries the reader's scroll offset (px) so the
                            // editor opens on the passage being read, not back at the top.
                            navArgument("scroll") {
                                type = NavType.IntType
                                defaultValue = -1
                            },
                        ),
                    ) { backStackEntry ->
                        val noteId = backStackEntry.arguments?.getLong("noteId") ?: -1L
                        val returnView = backStackEntry.arguments?.getString("returnView") ?: "home"
                        val pickedTemplate by backStackEntry.savedStateHandle.getStateFlow(PICKED_TEMPLATE, "").collectAsState()
                        EditorScreen(
                            noteId = noteId.takeIf { it > 0 },
                            template = backStackEntry.arguments?.getString("template").orEmpty(),
                            initialScrollPx = backStackEntry.arguments?.getInt("scroll")?.takeIf { it >= 0 },
                            viewModel = viewModel,
                            onSaved = { id, scrollPx ->
                                // 1.9.1: saving opens the letter in the reader. Back from there returns to where the
                                // editor was opened from (home / calendar keep their selection and scroll).
                                val previous = navController.previousBackStackEntry
                                val fromReader = previous?.destination?.route?.startsWith("preview/") == true && previous.arguments?.getLong("noteId") == id
                                val originView = if (fromReader) previous?.arguments?.getString("originView") ?: returnView else returnView
                                // One navigation only: the editor (and the reader it was opened from) make way
                                // for a fresh reader in the same step. Popping the editor first revealed the old
                                // reader for a frame before the fresh one replaced it — the save jump. The fresh
                                // reader also opens at the editor's scroll offset, not the stale saved place.
                                navController.navigate("preview/$id?originView=$originView&scroll=$scrollPx") {
                                    popUpTo(
                                        if (fromReader) previous?.destination?.id ?: backStackEntry.destination.id
                                        else backStackEntry.destination.id,
                                    ) { inclusive = true }
                                }
                            },
                            onBack = { navController.popBackStack() },
                            // 2.2.0 换模板: pick in the market; the choice comes back through this entry's saved state.
                            onChangeTemplate = { navController.navigate("market?pick=true") },
                            pickedTemplate = pickedTemplate.ifEmpty { null },
                            onPickedTemplateUsed = { backStackEntry.savedStateHandle[PICKED_TEMPLATE] = "" },
                            onDeleted = {
                                val home = editorSaveReturnDestination(returnView) ?: "home"
                                if (!navController.popBackStack(home, inclusive = false)) navController.popBackStack()
                            },
                        )
                    }
                    composable(
                        route = "preview/{noteId}?originView={originView}&scroll={scroll}",
                        arguments = listOf(
                            navArgument("noteId") { type = NavType.LongType },
                            navArgument("originView") { type = NavType.StringType; defaultValue = "home" },
                            // Saving carries the editor's scroll offset (px); -1 = open at the saved place.
                            navArgument("scroll") { type = NavType.IntType; defaultValue = -1 },
                        ),
                        // 2.4.9.6: opening a letter is instant too — the 120ms cross-fade showed the
                        // leaving screen over the reader's first frame and read as a flash.
                        enterTransition = { androidx.compose.animation.EnterTransition.None },
                        exitTransition = { androidx.compose.animation.ExitTransition.None },
                        popEnterTransition = { androidx.compose.animation.EnterTransition.None },
                        popExitTransition = { androidx.compose.animation.ExitTransition.None },
                    ) { backStackEntry -> LeavingScreenGuard {
                        val noteId = backStackEntry.arguments?.getLong("noteId") ?: -1L
                        val originView = backStackEntry.arguments?.getString("originView") ?: "home"
                        PreviewScreen(
                            noteId = noteId,
                            initialScrollPx = backStackEntry.arguments?.getInt("scroll")?.takeIf { it >= 0 },
                            viewModel = viewModel,
                            onBack = { navController.popBackStack() },
                            onEdit = { scrollPx ->
                                navController.navigate(
                                    "editor?noteId=$noteId&returnView=$originView&scroll=$scrollPx",
                                )
                            },
                            onDeleted = { navController.popBackStack("home", inclusive = false) },
                            showFold = originView == "stack",
                        )
                    }
                    }
                }
                if (diaryLockEnabled && !unlocked) {
                    Surface(modifier = Modifier.fillMaxSize(), color = androidx.compose.material3.MaterialTheme.colorScheme.background) {
                        Column(
                            modifier = Modifier.fillMaxSize(),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.Center,
                        ) {
                            ThemeText(tr(R.string.locked_title), style = androidx.compose.material3.MaterialTheme.typography.headlineSmall, backgroundForOutline = androidx.compose.material3.MaterialTheme.colorScheme.background)
                            Button(onClick = { promptRequested = true }, enabled = !promptInFlight) {
                                ThemeText(if (promptInFlight) tr(R.string.unlock_waiting) else tr(R.string.unlock_button), backgroundForOutline = androidx.compose.material3.MaterialTheme.colorScheme.primary)
                            }
                        }
                    }
                }
                if (appLockEnabled && !appUnlocked) {
                    Surface(modifier = Modifier.fillMaxSize(), color = androidx.compose.material3.MaterialTheme.colorScheme.background) {
                        com.zilo1002.cangxia.ui.lock.AppLockGate(
                            patternHash = com.zilo1002.cangxia.data.AppLockStore.patternHash(this@MainActivity),
                            questions = appQuestions,
                            onUnlocked = { appUnlocked = true },
                            onResetPattern = { rootViewModel.setAppPattern(it) },
                        )
                    }
                }
            }
            }
            // 2.4.0 护眼模式全覆盖: a translucent amber sheet over every screen (no pointer input of its own,
            // so touches still reach the screen underneath); dialogs are separate windows and stay uncovered.
            val overlayViewModel: CangxiaViewModel = viewModel()
            val eyeOn by overlayViewModel.eyeProtection.collectAsState()
            // 2.5.1.7 夜间模式与护眼共用这一层 (NightOverlay 只画一层, 不叠加过暗); 两个都关则不画.
            val nightOn by overlayViewModel.nightMode.collectAsState()
            com.zilo1002.cangxia.data.NightOverlay.colorArgb(eyeOn, nightOn)?.let { argb ->
                androidx.compose.foundation.layout.Box(Modifier.fillMaxSize().background(androidx.compose.ui.graphics.Color(argb)))
            }
            // 2.2.9 开屏动画: over everything at a cold start when it is on (a tap skips it).
            // 2.6.5.7: also on every return to the app (see replaySplashIfEnabled); key restarts it from the beginning.
            if (splashShowingState) {
                val splashConfig = coldSplashConfig ?: remember { com.zilo1002.cangxia.ui.splash.SplashStore.load(this@MainActivity) }
                key(splashRunId) { CangxiaTheme {
                    com.zilo1002.cangxia.ui.splash.SplashOverlay(splashConfig, paused = splashPaused) {
                        splashShowingState = false
                        // The window background was painted the splash canvas colour for
                        // the launch gap; hand it back to the theme paper so no later
                        // transition or resume can flash that colour as a background frame.
                        window.setBackgroundDrawable(android.graphics.drawable.ColorDrawable(paperArgb()))
                    }
                } }
            }
        }
    }

    /** Empty right-hand pane of 双栏阅读 before a letter is chosen. */
    @androidx.compose.runtime.Composable
    private fun ReaderPanePlaceholder() {
        androidx.compose.foundation.layout.Box(
            modifier = Modifier.fillMaxSize().background(CangxiaBackground),
            contentAlignment = Alignment.Center,
        ) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text("✉", style = androidx.compose.material3.MaterialTheme.typography.displaySmall, color = CangxiaMuted)
                ThemeText(tr(R.string.reader_placeholder), color = CangxiaMuted, backgroundForOutline = CangxiaBackground)
            }
        }
    }

    /** FLAG_SECURE hides the diary in the recents preview and blocks screenshots/recording. */
    private fun applyDiarySecureFlag(enabled: Boolean) {
        if (enabled) window.addFlags(WindowManager.LayoutParams.FLAG_SECURE)
        else window.clearFlags(WindowManager.LayoutParams.FLAG_SECURE)
    }
}

/**
 * Diary-lock session state for one app process. Kept outside the activity so a configuration change (rotation,
 * fold/unfold, resizing in multi-window) doesn't relock or re-prompt; a new process always starts locked.
 */
class DiaryLockSession : ViewModel() {
    private var initialized = false
    var unlocked by mutableStateOf(false)
    var promptRequested by mutableStateOf(false)
    var promptInFlight by mutableStateOf(false)
    var backgroundedAt by mutableStateOf<Long?>(null)

    fun initOnce(lockEnabled: Boolean) {
        if (initialized) return
        initialized = true
        unlocked = !lockEnabled
        promptRequested = lockEnabled
    }
}

/** 2.5.1.7 应用锁会话: 与 DiaryLockSession 同口径(随旋转保留, 进程死后重新上锁). */
class AppLockSession : ViewModel() {
    private var initialized = false
    var unlocked by mutableStateOf(false)
    var backgroundedAt by mutableStateOf<Long?>(null)
    fun initOnce(enabled: Boolean) {
        if (initialized) return
        initialized = true
        unlocked = !enabled
    }
}

private const val KEY_SPLASH_SHOWING = "cangxia_splash_showing"
/** 2.2.0 换模板: where the market hands the chosen template back to the editor. */
private const val PICKED_TEMPLATE = "picked_template"
private const val EDITOR_ROUTE = "editor?noteId={noteId}&returnView={returnView}&template={template}&scroll={scroll}"

/** Back to the editor that opened the market (picking), carrying the chosen template id. */
private fun returnPickedTemplate(navController: androidx.navigation.NavHostController, id: String) {
    if (navController.popBackStack(EDITOR_ROUTE, inclusive = false)) {
        navController.currentBackStackEntry?.savedStateHandle?.set(PICKED_TEMPLATE, id)
    } else navController.popBackStack()
}

/** 1.8.8: the 关于 page route ("about?update={update}"). */
/** Screens opened from the drawer that appear at once, with no cross-fade over home (关于, 使用手册). */
internal fun String?.isInstantRoute(): Boolean =
    this?.startsWith("about") == true || this == "manual" || this == "trash" || this == "calendar" || this?.startsWith("preview/") == true || this?.startsWith("editor?") == true
