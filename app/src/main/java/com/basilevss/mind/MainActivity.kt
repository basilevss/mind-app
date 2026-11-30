package com.basilevss.mind

import android.graphics.Color
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.basilevss.mind.data.ThemeMode
import com.basilevss.mind.ui.navigation.MindNavHost
import com.basilevss.mind.ui.theme.MindTheme
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking

class MainActivity : ComponentActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge()
        super.onCreate(savedInstanceState)

        val app = application as MindApp
        // Читаем тему один раз заранее, чтобы при запуске не мигало
        val initialTheme = runBlocking { app.settings.themeMode.first() }
        val initialDynamic = runBlocking { app.settings.dynamicColor.first() }

        setContent {
            val themeMode by app.settings.themeMode.collectAsStateWithLifecycle(initialTheme)
            val dynamicColor by app.settings.dynamicColor.collectAsStateWithLifecycle(initialDynamic)
            val darkTheme = when (themeMode) {
                ThemeMode.SYSTEM -> isSystemInDarkTheme()
                ThemeMode.LIGHT -> false
                ThemeMode.DARK -> true
            }

            // Цвет значков в статус-баре следует за темой приложения, а не системы
            DisposableEffect(darkTheme) {
                enableEdgeToEdge(
                    statusBarStyle = SystemBarStyle.auto(Color.TRANSPARENT, Color.TRANSPARENT) { darkTheme },
                    navigationBarStyle = SystemBarStyle.auto(Color.TRANSPARENT, Color.TRANSPARENT) { darkTheme },
                )
                onDispose {}
            }

            MindTheme(darkTheme = darkTheme, dynamicColor = dynamicColor) {
                MindNavHost(app)
            }
        }
    }
}
