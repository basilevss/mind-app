package com.basilevss.mind.ui.editor

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.basilevss.mind.data.Board
import com.basilevss.mind.data.MindRepository
import com.basilevss.mind.data.Note
import com.basilevss.mind.data.isEmptyNote
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import java.util.UUID

/**
 * Редактор с автосохранением: изменения пишутся в базу через полсекунды
 * после последнего нажатия и при выходе с экрана. Пустые заметки не сохраняются.
 */
class NoteEditorViewModel(
    noteIdArg: String,
    boardIdArg: String?,
    private val repo: MindRepository,
    private val appScope: CoroutineScope,
) : ViewModel() {

    val isNew = noteIdArg == NEW_NOTE_ID
    private val noteId = if (isNew) UUID.randomUUID().toString() else noteIdArg

    var title by mutableStateOf("")
        private set
    var content by mutableStateOf("")
        private set
    var color by mutableIntStateOf(0)
        private set
    var isPinned by mutableStateOf(false)
        private set
    var boardId by mutableStateOf(boardIdArg.orEmpty())
        private set
    var updatedAt by mutableLongStateOf(System.currentTimeMillis())
        private set
    var loaded by mutableStateOf(false)
        private set

    private var createdAt = System.currentTimeMillis()
    private var position = 0L
    private var edited = false
    private var deleted = false
    private var saveJob: Job? = null

    val boards: StateFlow<List<Board>> = repo.observeBoards()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    init {
        viewModelScope.launch {
            if (isNew) {
                position = repo.nextNotePosition(boardId)
            } else {
                repo.getNote(noteId)?.let { n ->
                    title = n.title
                    content = n.content
                    color = n.color
                    isPinned = n.isPinned
                    boardId = n.boardId
                    updatedAt = n.updatedAt
                    createdAt = n.createdAt
                    position = n.position
                }
            }
            loaded = true
        }
    }

    fun updateTitle(value: String) {
        title = value
        onChanged()
    }

    fun updateContent(value: String) {
        content = value
        onChanged()
    }

    fun updateColor(index: Int) {
        color = index
        onChanged()
    }

    fun togglePin() {
        isPinned = !isPinned
        onChanged()
    }

    fun moveToBoard(id: String) {
        if (id == boardId) return
        viewModelScope.launch {
            position = repo.nextNotePosition(id)
            boardId = id
            onChanged()
        }
    }

    /** Возвращает id, если заметку можно восстановить кнопкой «Отменить». */
    fun delete(): String? {
        deleted = true
        saveJob?.cancel()
        val note = snapshot()
        return if (note.isEmptyNote) {
            write { repo.hardDeleteNote(note.id) }
            null
        } else {
            write { repo.upsertNote(note.copy(deletedAt = System.currentTimeMillis())) }
            note.id
        }
    }

    private fun onChanged() {
        if (!loaded) return
        edited = true
        updatedAt = System.currentTimeMillis()
        saveJob?.cancel()
        saveJob = viewModelScope.launch {
            delay(SAVE_DELAY_MS)
            val note = snapshot()
            if (!note.isEmptyNote) write { repo.upsertNote(note) }
        }
    }

    private fun snapshot() = Note(
        id = noteId,
        boardId = boardId,
        title = title,
        content = content,
        color = color,
        isPinned = isPinned,
        position = position,
        createdAt = createdAt,
        updatedAt = updatedAt,
    )

    /** Запись идёт в appScope, чтобы её не прервал выход с экрана. */
    private fun write(block: suspend () -> Unit) {
        appScope.launch { writeMutex.withLock { block() } }
    }

    override fun onCleared() {
        saveJob?.cancel()
        if (deleted || !loaded) return
        val note = snapshot()
        when {
            note.isEmptyNote -> write { repo.hardDeleteNote(note.id) }
            edited -> write { repo.upsertNote(note) }
        }
    }

    companion object {
        const val NEW_NOTE_ID = "new"
        private const val SAVE_DELAY_MS = 500L
        private val writeMutex = Mutex()
    }
}
