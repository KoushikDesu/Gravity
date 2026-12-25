package com.kingtech1120.gravity.core.model

import kotlinx.serialization.Serializable

@Serializable
enum class AppThemeMode(val displayName: String) {
    DARK("Dark"),
    LIGHT("Light"),
    SYSTEM("System"),
}

@Serializable
data class AppLanguage(
    val code: String,
    val displayName: String,
) {
    companion object {
        val English = AppLanguage("en", "English")
        val Supported = listOf(
            English,
            AppLanguage("es", "Español"),
            AppLanguage("fr", "Français"),
            AppLanguage("de", "Deutsch"),
            AppLanguage("ja", "日本語"),
            AppLanguage("hi", "हिन्दी"),
        )
    }
}
