package com.basilevss.mind.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

data class NoteColor(val name: String, val light: Color, val dark: Color)

/** Палитра заметок. Индекс 0 — «без цвета» (берётся цвет темы). */
val NoteColors: List<NoteColor?> = listOf(
    null,
    NoteColor("Красный", Color(0xFFFAAFA8), Color(0xFF77172E)),
    NoteColor("Оранжевый", Color(0xFFF39F76), Color(0xFF692B17)),
    NoteColor("Жёлтый", Color(0xFFFFF8B8), Color(0xFF7C4A03)),
    NoteColor("Зелёный", Color(0xFFE2F6D3), Color(0xFF264D3B)),
    NoteColor("Бирюзовый", Color(0xFFB4DDD3), Color(0xFF0C625D)),
    NoteColor("Голубой", Color(0xFFD4E4ED), Color(0xFF256377)),
    NoteColor("Синий", Color(0xFFAECCDC), Color(0xFF284255)),
    NoteColor("Фиолетовый", Color(0xFFD3BFDB), Color(0xFF472E5B)),
    NoteColor("Розовый", Color(0xFFF6E2DD), Color(0xFF6C394F)),
    NoteColor("Бежевый", Color(0xFFE9E3D4), Color(0xFF4B443A)),
    NoteColor("Серый", Color(0xFFEFEFF1), Color(0xFF3C3F43)),
)

@Composable
fun noteContainerColor(
    index: Int,
    default: Color = MaterialTheme.colorScheme.surfaceContainerLow,
): Color {
    val c = NoteColors.getOrNull(index) ?: return default
    return if (LocalDarkTheme.current) c.dark else c.light
}
