package com.basilevss.mind.data

import androidx.room.withTransaction
import kotlinx.coroutines.flow.Flow

/** Единая точка доступа к данным. Позже здесь же появится синхронизация с сервером. */
class MindRepository(private val db: MindDatabase) {
    private val boardDao = db.boardDao()
    private val noteDao = db.noteDao()

    // Доски
    fun observeBoards(): Flow<List<Board>> = boardDao.observeBoards()

    suspend fun ensureDefaultBoard(name: String) {
        if (boardDao.count() == 0) boardDao.upsert(Board(name = name))
    }

    suspend fun addBoard(name: String): String {
        val board = Board(name = name.trim(), position = boardDao.maxPosition() + 1)
        boardDao.upsert(board)
        return board.id
    }

    suspend fun renameBoard(id: String, name: String) = boardDao.rename(id, name.trim(), now())

    suspend fun deleteBoard(id: String) = db.withTransaction {
        val time = now()
        noteDao.softDeleteByBoard(id, time)
        boardDao.softDelete(id, time)
    }

    // Заметки
    fun observeNotes(boardId: String): Flow<List<Note>> = noteDao.observeNotes(boardId)

    fun observeAllNotes(): Flow<List<Note>> = noteDao.observeAllActive()

    suspend fun getNote(id: String): Note? = noteDao.getById(id)

    suspend fun nextNotePosition(boardId: String): Long = noteDao.maxPosition(boardId) + 1

    suspend fun upsertNote(note: Note) = noteDao.upsert(note)

    suspend fun setPinned(id: String, pinned: Boolean) = noteDao.setPinned(id, pinned, now())

    suspend fun softDeleteNote(id: String) = noteDao.softDelete(id, now())

    suspend fun restoreNote(id: String) = noteDao.restore(id, now())

    suspend fun hardDeleteNote(id: String) = noteDao.hardDelete(id)

    private fun now() = System.currentTimeMillis()
}
