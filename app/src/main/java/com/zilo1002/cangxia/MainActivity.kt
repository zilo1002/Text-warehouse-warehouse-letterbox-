package com.zilo1002.cangxia

import android.app.Activity
import android.app.KeyguardManager
import android.content.Context
import android.os.Bundle
import android.os.SystemClock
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
import androidx.compose.runtime.getValue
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
import com.zilo1002.cangxia.ui.editor.EditorScreen
import com.zilo1002.cangxia.ui.editor.EnvelopePickerScreen
import com.zilo1002.cangxia.ui.home.HomeScreen
import com.zilo1002.cangxia.ui.home.editorSaveReturnDestination
import com.zilo1002.cangxia.ui.preview.PreviewScreen
import com.zilo1002.cangxia.ui.theme.CangxiaTheme
import com.zilo1002.cangxia.ui.theme.CangxiaPalettes

/**
 * 仓匣 entry point and navigation.
 *
 * Flow: home list -> envelope -> editor -> save -> preview (last step).
 * Calendar is a second way back into the same letters, by date.
 */
class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val preferences = getSharedPreferences("cangxia_preferences", Context.MODE_PRIVATE)
        CangxiaPalettes.select(preferences.getString("interface_palette", "warm") ?: "warm")
        // Secure the window before the first frame so a locked diary never shows in recents.
        applyDiarySecureFlag(preferences.getBoolean("diary_lock_enabled", false))
        setContent {
            var diaryLockEnabled by remember { mutableStateOf(preferences.getBoolean("diary_lock_enabled", false)) }
            var unlocked by remember { mutableStateOf(!diaryLockEnabled) }
            var promptRequested by remember { mutableStateOf(diaryLockEnabled) }
            var promptInFlight by remember { mutableStateOf(false) }
            var backgroundedAt by remember { mutableStateOf<Long?>(null) }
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
            LaunchedEffect(diaryLockEnabled) { applyDiarySecureFlag(diaryLockEnabled) }
            LaunchedEffect(promptRequested, diaryLockEnabled) {
                if (promptRequested && diaryLockEnabled && !promptInFlight) {
                    promptRequested = false
                    val keyguard = getSystemService(Context.KEYGUARD_SERVICE) as KeyguardManager
                    if (!keyguard.isDeviceSecure) {
                        diaryLockEnabled = false
                        unlocked = true
                        preferences.edit().putBoolean("diary_lock_enabled", false).apply()
                        Toast.makeText(this@MainActivity, "设备屏幕锁已关闭，日记锁也已关闭。", Toast.LENGTH_LONG).show()
                    } else {
                        val intent = keyguard.createConfirmDeviceCredentialIntent("解锁仓匣", "请验证设备屏幕锁以查看日记")
                        if (intent == null) {
                            Toast.makeText(this@MainActivity, "无法启动系统解锁验证。", Toast.LENGTH_LONG).show()
                        } else {
                            promptInFlight = true
                            unlockLauncher.launch(intent)
                        }
                    }
                }
            }
            CangxiaTheme {
                val viewModel: CangxiaViewModel = viewModel()
                val navController = rememberNavController()
                NavHost(navController = navController, startDestination = "home") {
                    composable("home") {
                        HomeScreen(
                            viewModel = viewModel,
                            onCreateClick = { navController.navigate("envelope") },
                            onNoteClick = { note -> navController.navigate("preview/${note.id}?originView=home") },
                            onStackNoteClick = { note -> navController.navigate("preview/${note.id}?originView=home") },
                            onCalendarClick = { navController.navigate("calendar") },
                            onPaletteChange = { key ->
                                preferences.edit().putString("interface_palette", key).apply()
                                CangxiaPalettes.select(key)
                            },
                            diaryLockEnabled = diaryLockEnabled,
                            onDiaryLockChange = { enabled ->
                                if (enabled) {
                                    val keyguard = getSystemService(Context.KEYGUARD_SERVICE) as KeyguardManager
                                    if (!keyguard.isDeviceSecure) {
                                        Toast.makeText(this@MainActivity, "请先在系统设置中设置屏幕锁，再开启日记锁。", Toast.LENGTH_LONG).show()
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
                    }
                    composable("calendar") {
                        CalendarScreen(
                            viewModel = viewModel,
                            onNoteClick = { note -> navController.navigate("preview/${note.id}?originView=calendar") },
                            onBack = { navController.popBackStack() },
                        )
                    }
                    composable("envelope") {
                        EnvelopePickerScreen(
                            onEnvelopeSelected = { style ->
                                navController.navigate(
                                    "editor?noteId=-1&envelope=${style.key}",
                                )
                            },
                            onBack = { navController.popBackStack() },
                        )
                    }
                    composable(
                        route = "editor?noteId={noteId}&envelope={envelope}&returnView={returnView}",
                        arguments = listOf(
                            navArgument("noteId") {
                                type = NavType.LongType
                                defaultValue = -1L
                            },
                            navArgument("envelope") {
                                type = NavType.StringType
                                defaultValue = "plain"
                            },
                            navArgument("returnView") {
                                type = NavType.StringType
                                defaultValue = "home"
                            },
                        ),
                    ) { backStackEntry ->
                        val noteId = backStackEntry.arguments?.getLong("noteId") ?: -1L
                        val envelope =
                            backStackEntry.arguments?.getString("envelope") ?: "plain"
                        val returnView = backStackEntry.arguments?.getString("returnView") ?: "home"
                        EditorScreen(
                            noteId = noteId.takeIf { it > 0 },
                            envelopeStyleKey = envelope,
                            viewModel = viewModel,
                            onSaved = { id ->
                                val returnDestination = editorSaveReturnDestination(returnView)
                                if (returnDestination != null) {
                                    // Keep the originating fixed view, including its saveable selection and scroll.
                                    navController.popBackStack(returnDestination, inclusive = false)
                                } else {
                                    navController.navigate("preview/$id") {
                                        popUpTo("home")
                                    }
                                }
                            },
                            onBack = { navController.popBackStack() },
                        )
                    }
                    composable(
                        route = "preview/{noteId}?originView={originView}",
                        arguments = listOf(
                            navArgument("noteId") { type = NavType.LongType },
                            navArgument("originView") { type = NavType.StringType; defaultValue = "home" },
                        ),
                    ) { backStackEntry ->
                        val noteId = backStackEntry.arguments?.getLong("noteId") ?: -1L
                        val originView = backStackEntry.arguments?.getString("originView") ?: "home"
                        PreviewScreen(
                            noteId = noteId,
                            viewModel = viewModel,
                            onBack = { navController.popBackStack() },
                            onEdit = { envelopeStyle ->
                                navController.navigate(
                                    "editor?noteId=$noteId&envelope=$envelopeStyle&returnView=$originView",
                                )
                            },
                            onDeleted = { navController.popBackStack("home", inclusive = false) },
                        )
                    }
                }
                if (diaryLockEnabled && !unlocked) {
                    Surface(modifier = Modifier.fillMaxSize(), color = androidx.compose.material3.MaterialTheme.colorScheme.background) {
                        Column(
                            modifier = Modifier.fillMaxSize(),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.Center,
                        ) {
                            Text("仓匣已锁定", style = androidx.compose.material3.MaterialTheme.typography.headlineSmall)
                            Button(onClick = { promptRequested = true }, enabled = !promptInFlight) {
                                Text(if (promptInFlight) "等待系统验证…" else "使用设备屏幕锁解锁")
                            }
                        }
                    }
                }
            }
        }
    }

    /** FLAG_SECURE hides the diary in the recents preview and blocks screenshots/recording. */
    private fun applyDiarySecureFlag(enabled: Boolean) {
        if (enabled) window.addFlags(WindowManager.LayoutParams.FLAG_SECURE)
        else window.clearFlags(WindowManager.LayoutParams.FLAG_SECURE)
    }
}
