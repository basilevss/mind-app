package com.basilevss.mind.data

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey
import java.util.UUID

/*
 * Модель сразу готова к будущей синхронизации с сервером:
 *  - id — UUID (уникален на любом устройстве),
 *  - createdAt / updatedAt — для разрешения конфликтов,
 *  - deletedAt — «мягкое» удаление (корзина и передача удалений на сервер).
 */

@Entity(tableName = "boards")
data class Board(
    @PrimaryKey val id: String = UUID.randomUUID().toString(),
    val name: String,
    val position: Int = 0,
    val createdAt: Long = System.currentTimeMillis(),
    val updatedAt: Long = System.currentTimeMillis(),
    val deletedAt: Long? = null,
)

@Entity(
    tableName = "notes",
    indices = [Index("boardId")],
)
data class Note(
    @PrimaryKey val id: String = UUID.randomUUID().toString(),
    val boardId: String,
    val title: String = "",
    val content: String = "",
    /** Индекс цвета из палитры NoteColors, 0 — без цвета. */
    val color: Int = 0,
    val isPinned: Boolean = false,
    /** Чем больше, тем выше в списке. */
    val position: Long = 0,
    val createdAt: Long = System.currentTimeMillis(),
    val updatedAt: Long = System.currentTimeMillis(),
    val deletedAt: Long? = null,
)
