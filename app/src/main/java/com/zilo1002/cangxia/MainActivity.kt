package com.zilo1002.cangxia

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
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
import com.zilo1002.cangxia.ui.preview.PreviewScreen
import com.zilo1002.cangxia.ui.theme.CangxiaTheme

/**
 * 仓匣 V1.0 milestone 1 — skeleton.
 *
 * Flow: home list -> envelope -> editor -> save -> preview (last step).
 * Calendar is a second way back into the same letters, by date.
 */
class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            CangxiaTheme {
                val viewModel: CangxiaViewModel = viewModel()
                val navController = rememberNavController()
                NavHost(navController = navController, startDestination = "home") {
                    composable("home") {
                        HomeScreen(
                            viewModel = viewModel,
                            onCreateClick = { navController.navigate("envelope") },
                            onNoteClick = { note ->
                                navController.navigate(
                                    "editor?noteId=${note.id}&envelope=${note.envelopeStyle}",
                                )
                            },
                            onCalendarClick = { navController.navigate("calendar") },
                        )
                    }
                    composable("calendar") {
                        CalendarScreen(
                            viewModel = viewModel,
                            onNoteClick = { note ->
                                navController.navigate(
                                    "editor?noteId=${note.id}&envelope=${note.envelopeStyle}",
                                )
                            },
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
                        route = "editor?noteId={noteId}&envelope={envelope}",
                        arguments = listOf(
                            navArgument("noteId") {
                                type = NavType.LongType
                                defaultValue = -1L
                            },
                            navArgument("envelope") {
                                type = NavType.StringType
                                defaultValue = "plain"
                            },
                        ),
                    ) { backStackEntry ->
                        val noteId = backStackEntry.arguments?.getLong("noteId") ?: -1L
                        val envelope =
                            backStackEntry.arguments?.getString("envelope") ?: "plain"
                        EditorScreen(
                            noteId = noteId.takeIf { it > 0 },
                            envelopeStyleKey = envelope,
                            viewModel = viewModel,
                            onSaved = { id ->
                                // Preview is the last step: drop the editor
                                // from the back stack, land on preview.
                                navController.navigate("preview/$id") {
                                    popUpTo("home")
                                }
                            },
                            onBack = { navController.popBackStack() },
                        )
                    }
                    composable(
                        route = "preview/{noteId}",
                        arguments = listOf(
                            navArgument("noteId") { type = NavType.LongType },
                        ),
                    ) { backStackEntry ->
                        val noteId = backStackEntry.arguments?.getLong("noteId") ?: -1L
                        PreviewScreen(
                            noteId = noteId,
                            viewModel = viewModel,
                            onBack = { navController.popBackStack() },
                            onEdit = { envelopeStyle ->
                                navController.navigate(
                                    "editor?noteId=$noteId&envelope=$envelopeStyle",
                                )
                            },
                        )
                    }
                }
            }
        }
    }
}
