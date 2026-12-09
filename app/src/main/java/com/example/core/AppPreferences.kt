package com.example.core

import android.content.Context

/**
 * Persisted app preferences.
 *
 * Both keys live in the historical `arena_prefs` SharedPreferences file, so an
 * existing installation keeps its appearance choice after the redesign.
 */
object AppPreferences {

    const val THEME_SYSTEM = "system"
    const val THEME_LIGHT = "light"
    const val THEME_DARK = "dark"

    private const val PREFS_NAME = "arena_prefs"
    private const val KEY_THEME = "app_theme"
    private const val KEY_IMMERSIVE = "immersive_mode"

    private fun prefs(context: Context) =
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    fun loadThemePreference(context: Context): String =
        prefs(context).getString(KEY_THEME, THEME_SYSTEM) ?: THEME_SYSTEM

    fun saveThemePreference(context: Context, value: String) {
        prefs(context).edit().putString(KEY_THEME, value).apply()
    }

    /** Hides the native top bar to give the page the full screen height. */
    fun loadImmersiveMode(context: Context): Boolean =
        prefs(context).getBoolean(KEY_IMMERSIVE, false)

    fun saveImmersiveMode(context: Context, enabled: Boolean) {
        prefs(context).edit().putBoolean(KEY_IMMERSIVE, enabled).apply()
    }

    /** Pure resolution of the stored preference against the system mode. */
    fun resolveDarkTheme(preference: String, systemInDarkTheme: Boolean): Boolean = when (preference) {
        THEME_LIGHT -> false
        THEME_DARK -> true
        else -> systemInDarkTheme
    }
}
