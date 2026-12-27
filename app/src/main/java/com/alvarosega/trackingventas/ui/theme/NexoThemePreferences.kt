package com.alvarosega.trackingventas.ui.theme

import android.content.Context
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf

enum class NexoThemeMode(val storageValue: String) {
    SYSTEM("system"),
    LIGHT("light"),
    DARK("dark");

    companion object {
        fun fromStorage(value: String?): NexoThemeMode {
            return entries.firstOrNull { it.storageValue == value } ?: SYSTEM
        }
    }
}

object NexoThemePreferences {
    private const val PREFS_NAME = "nexo_theme_prefs"
    private const val KEY_THEME_MODE = "key_theme_mode"

    fun loadMode(context: Context): NexoThemeMode {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        return NexoThemeMode.fromStorage(prefs.getString(KEY_THEME_MODE, NexoThemeMode.SYSTEM.storageValue))
    }

    fun saveMode(context: Context, mode: NexoThemeMode) {
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .putString(KEY_THEME_MODE, mode.storageValue)
            .apply()
    }
}

@Immutable
data class NexoThemeController(
    val isDark: Boolean,
    val mode: NexoThemeMode,
    val onToggleDark: () -> Unit,
    val onSetMode: (NexoThemeMode) -> Unit
)

val LocalNexoThemeController = staticCompositionLocalOf {
    NexoThemeController(
        isDark = false,
        mode = NexoThemeMode.SYSTEM,
        onToggleDark = {},
        onSetMode = {}
    )
}
