package com.devsorg.pdftoolkit.ui.theme

import android.content.Context
import androidx.core.content.edit

data class ThemeSettings(
    val themeMode: AppThemeMode = AppThemeMode.SYSTEM,
    val themePalette: AppThemePalette = AppThemePalette.GREEN,
    val dynamicColor: Boolean = false
)

class ThemePreferences(context: Context) {

    private val prefs = context.getSharedPreferences("pdf616_theme_prefs", Context.MODE_PRIVATE)

    fun load(): ThemeSettings {
        val mode = prefs.getString(KEY_THEME_MODE, AppThemeMode.SYSTEM.name)
            ?.let { runCatching { AppThemeMode.valueOf(it) }.getOrNull() }
            ?: AppThemeMode.SYSTEM

        val palette = prefs.getString(KEY_THEME_PALETTE, AppThemePalette.GREEN.name)
            ?.let { runCatching { AppThemePalette.valueOf(it) }.getOrNull() }
            ?: AppThemePalette.GREEN

        val dynamic = prefs.getBoolean(KEY_DYNAMIC_COLOR, false)

        return ThemeSettings(
            themeMode = mode,
            themePalette = palette,
            dynamicColor = dynamic
        )
    }

    fun save(settings: ThemeSettings) {
        prefs.edit {
            putString(KEY_THEME_MODE, settings.themeMode.name)
            putString(KEY_THEME_PALETTE, settings.themePalette.name)
            putBoolean(KEY_DYNAMIC_COLOR, settings.dynamicColor)
        }
    }

    companion object {
        private const val KEY_THEME_MODE = "theme_mode"
        private const val KEY_THEME_PALETTE = "theme_palette"
        private const val KEY_DYNAMIC_COLOR = "dynamic_color"
    }
}

