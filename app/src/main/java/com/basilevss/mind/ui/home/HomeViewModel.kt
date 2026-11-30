package com.basilevss.mind.ui.home

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.basilevss.mind.data.Board
import com.basilevss.mind.data.MindRepository
import com.basilevss.mind.data.Note
import com.basilevss.mind.data.SettingsRepository
import com.basilevss.mind.data.matches
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class HomeViewModel(
    private val repo: MindRepository,
    private val settings: SettingsRepository,
) : ViewModel() {

    val boards: StateFlow<List<Board>> = repo.observeBoards()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val currentBoard: StateFlow<Board?> = combine(boards, settings.lastBoardId) { list, lastId ->
        list.firstOrNull { it.id == lastId } ?: list.firstOrNull()
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)

    var isSearching by mutableStateOf(false)
        private set
    var query by mutableStateOf("")
        private set

    /** null — ещё загружается. */
    @OptIn(ExperimentalCoroutinesApi::class)
    val notes: StateFlow<List<Note>?> = combine(
        currentBoard.map { it?.id }.distinctUntilChanged(),
        snapshotFlow { if (isSearching) query.trim() else "" },
    ) { boardId, q -> boardId to q }
        .flatMapLatest { (boardId, q) ->
            val flow: Flow<List<Note>?> = when {
                q.isNotEmpty() -> repo.observeAllNotes().map { list -> list.filter { it.matches(q) } }
                boardId == null -> flowOf(null)
                else -> repo.observeNotes(boardId)
            }
            flow
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)

    private val deletedChannel = Channel<String>(Channel.BUFFERED)
    /** id удалённых заметок — для снекбара «Отменить». */
    val deletedNotes = deletedChannel.receiveAsFlow()

    fun openSearch() {
        isSearching = true
    }

    fun closeSearch() {
        isSearching = false
        query = ""
    }

    fun onQueryChange(value: String) {
        query = value
    }

    fun selectBoard(id: String) {
        viewModelScope.launch { settings.setLastBoardId(id) }
    }

    fun addBoard(name: String) {
        if (name.isBlank()) return
        viewModelScope.launch {
            val id = repo.addBoard(name)
            settings.setLastBoardId(id)
        }
    }

    fun renameBoard(id: String, name: String) {
        if (name.isBlank()) return
        viewModelScope.launch { repo.renameBoard(id, name) }
    }

    fun deleteBoard(id: String) {
        val next = boards.value.firstOrNull { it.id != id } ?: return
        viewModelScope.launch {
            settings.setLastBoardId(next.id)
            repo.deleteBoard(id)
        }
    }

    fun togglePin(note: Note) {
        viewModelScope.launch { repo.setPinned(note.id, !note.isPinned) }
    }

    fun deleteNote(note: Note) {
        viewModelScope.launch {
            repo.softDeleteNote(note.id)
            deletedChannel.send(note.id)
        }
    }

    fun notifyNoteDeleted(id: String) {
        deletedChannel.trySend(id)
    }

    fun restoreNote(id: String) {
        viewModelScope.launch { repo.restoreNote(id) }
    }
}
