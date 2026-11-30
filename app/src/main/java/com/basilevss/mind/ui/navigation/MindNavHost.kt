package com.basilevss.mind.ui.navigation

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavController
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.basilevss.mind.MindApp
import com.basilevss.mind.ui.editor.NoteEditorScreen
import com.basilevss.mind.ui.editor.NoteEditorViewModel
import com.basilevss.mind.ui.home.HomeScreen
import com.basilevss.mind.ui.home.HomeViewModel
import com.basilevss.mind.ui.settings.SettingsScreen

private object Routes {
    const val HOME = "home"
    const val SETTINGS = "settings"
    const val NOTE = "note/{noteId}?boardId={boardId}"

    fun note(id: String) = "note/$id"
    fun newNote(boardId: String) = "note/${NoteEditorViewModel.NEW_NOTE_ID}?boardId=$boardId"
}

private const val KEY_DELETED_NOTE = "deleted_note_id"

@Composable
fun MindNavHost(app: MindApp) {
    val nav = rememberNavController()

    NavHost(navController = nav, startDestination = Routes.HOME) {
        composable(Routes.HOME) { entry ->
            val vm: HomeViewModel = viewModel { HomeViewModel(app.repository, app.settings) }

            // Заметку удалили в редакторе — показываем «Отменить» на главной
            val deletedId by entry.savedStateHandle
                .getStateFlow<String?>(KEY_DELETED_NOTE, null)
                .collectAsStateWithLifecycle()
            LaunchedEffect(deletedId) {
                deletedId?.let {
                    vm.notifyNoteDeleted(it)
                    entry.savedStateHandle[KEY_DELETED_NOTE] = null
                }
            }

            HomeScreen(
                vm = vm,
                onOpenNote = { id -> nav.navigate(Routes.note(id)) },
                onNewNote = { boardId -> nav.navigate(Routes.newNote(boardId)) },
                onOpenSettings = { nav.navigate(Routes.SETTINGS) },
            )
        }

        composable(
            route = Routes.NOTE,
            arguments = listOf(
                navArgument("noteId") { type = NavType.StringType },
                navArgument("boardId") {
                    type = NavType.StringType
                    nullable = true
                    defaultValue = null
                },
            ),
        ) { entry ->
            val noteId = entry.arguments?.getString("noteId") ?: NoteEditorViewModel.NEW_NOTE_ID
            val boardId = entry.arguments?.getString("boardId")
            val vm: NoteEditorViewModel = viewModel {
                NoteEditorViewModel(noteId, boardId, app.repository, app.appScope)
            }
            NoteEditorScreen(
                vm = vm,
                onBack = { nav.popSafely() },
                onDeleted = { id ->
                    nav.previousBackStackEntry?.savedStateHandle?.set(KEY_DELETED_NOTE, id)
                    nav.popSafely()
                },
            )
        }

        composable(Routes.SETTINGS) {
            SettingsScreen(settings = app.settings, onBack = { nav.popSafely() })
        }
    }
}

/** Защита от двойного «назад», который мог бы закрыть главный экран. */
private fun NavController.popSafely() {
    if (currentBackStackEntry?.lifecycle?.currentState == Lifecycle.State.RESUMED) {
        popBackStack()
    }
}
