package dev.rotalex.rotablock.shared

import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.stringPreferencesKey

/** How the app picks its color scheme: with the device, or forced either way. */
internal enum class ThemeMode {
    System,
    Light,
    Dark,
}

/** Whether [mode] renders dark given the device asks for dark itself with [systemDark]. */
internal fun resolveDark(mode: ThemeMode, systemDark: Boolean): Boolean = when (mode) {
    ThemeMode.System -> systemDark
    ThemeMode.Light -> false
    ThemeMode.Dark -> true
}

/** The preferences key the theme mode is stored under. */
internal val THEME_MODE_KEY = stringPreferencesKey("theme_mode")

/** The stored form of [mode]. */
internal fun encodeThemeMode(mode: ThemeMode): String = mode.name

/** The theme mode [value] names, or the device-following default when it names none. */
internal fun decodeThemeMode(value: String?): ThemeMode =
    ThemeMode.entries.firstOrNull { entry -> entry.name == value } ?: ThemeMode.System

/** The theme mode these preferences hold. */
internal fun Preferences.themeMode(): ThemeMode = decodeThemeMode(this[THEME_MODE_KEY])
