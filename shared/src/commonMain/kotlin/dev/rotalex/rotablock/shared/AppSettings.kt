package dev.rotalex.rotablock.shared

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
