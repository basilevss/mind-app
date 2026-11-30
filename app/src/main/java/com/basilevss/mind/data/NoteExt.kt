package com.basilevss.mind.data

val Note.isEmptyNote: Boolean
    get() = title.isBlank() && content.isBlank()

/** Поиск без учёта регистра (в т.ч. для кириллицы, в отличие от LIKE в SQLite). */
fun Note.matches(query: String): Boolean =
    title.contains(query, ignoreCase = true) || content.contains(query, ignoreCase = true)
