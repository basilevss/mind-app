package com.basilevss.mind

import android.app.Application
import androidx.room.Room
import com.basilevss.mind.data.MindDatabase
import com.basilevss.mind.data.MindRepository
import com.basilevss.mind.data.SettingsRepository
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

class MindApp : Application() {

    /** Живёт столько же, сколько приложение: сюда уходят записи, которые нельзя прерывать. */
    val appScope = CoroutineScope(SupervisorJob() + Dispatchers.Default)

    lateinit var repository: MindRepository
        private set
    lateinit var settings: SettingsRepository
        private set

    override fun onCreate() {
        super.onCreate()
        val db = Room.databaseBuilder(this, MindDatabase::class.java, "mind.db").build()
        repository = MindRepository(db)
        settings = SettingsRepository(this)

        appScope.launch {
            repository.ensureDefaultBoard(getString(R.string.default_board_name))
        }
    }
}
