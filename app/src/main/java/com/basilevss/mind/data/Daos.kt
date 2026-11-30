package com.basilevss.mind.data

import androidx.room.Dao
import androidx.room.Query
import androidx.room.Upsert
import kotlinx.coroutines.flow.Flow

@Dao
interface BoardDao {
    @Query("SELECT * FROM boards WHERE deletedAt IS NULL ORDER BY position, createdAt")
    fun observeBoards(): Flow<List<Board>>

    @Query("SELECT COUNT(*) FROM boards WHERE deletedAt IS NULL")
    suspend fun count(): Int

    @Query("SELECT COALESCE(MAX(position), -1) FROM boards")
    suspend fun maxPosition(): Int

    @Upsert
    suspend fun upsert(board: Board)

    @Query("UPDATE boards SET name = :name, updatedAt = :time WHERE id = :id")
    suspend fun rename(id: String, name: String, time: Long)

    @Query("UPDATE boards SET deletedAt = :time, updatedAt = :time WHERE id = :id")
    suspend fun softDelete(id: String, time: Long)
}

@Dao
interface NoteDao {
    @Query(
        "SELECT * FROM notes WHERE boardId = :boardId AND deletedAt IS NULL " +
            "ORDER BY isPinned DESC, position DESC, updatedAt DESC"
    )
    fun observeNotes(boardId: String): Flow<List<Note>>

    @Query("SELECT * FROM notes WHERE deletedAt IS NULL ORDER BY isPinned DESC, updatedAt DESC")
    fun observeAllActive(): Flow<List<Note>>

    @Query("SELECT * FROM notes WHERE id = :id")
    suspend fun getById(id: String): Note?

    @Query("SELECT COALESCE(MAX(position), 0) FROM notes WHERE boardId = :boardId")
    suspend fun maxPosition(boardId: String): Long

    @Upsert
    suspend fun upsert(note: Note)

    @Query("UPDATE notes SET isPinned = :pinned, updatedAt = :time WHERE id = :id")
    suspend fun setPinned(id: String, pinned: Boolean, time: Long)

    @Query("UPDATE notes SET deletedAt = :time, updatedAt = :time WHERE id = :id")
    suspend fun softDelete(id: String, time: Long)

    @Query("UPDATE notes SET deletedAt = NULL, updatedAt = :time WHERE id = :id")
    suspend fun restore(id: String, time: Long)

    @Query("UPDATE notes SET deletedAt = :time, updatedAt = :time WHERE boardId = :boardId AND deletedAt IS NULL")
    suspend fun softDeleteByBoard(boardId: String, time: Long)

    @Query("DELETE FROM notes WHERE id = :id")
    suspend fun hardDelete(id: String)
}
