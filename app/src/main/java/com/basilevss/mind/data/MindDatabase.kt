package com.basilevss.mind.data

import androidx.room.Database
import androidx.room.RoomDatabase

@Database(
    entities = [Board::class, Note::class],
    version = 1,
    exportSchema = false,
)
abstract class MindDatabase : RoomDatabase() {
    abstract fun boardDao(): BoardDao
    abstract fun noteDao(): NoteDao
}
