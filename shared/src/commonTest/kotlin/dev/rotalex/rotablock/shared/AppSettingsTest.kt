package dev.rotalex.rotablock.shared

import kotlin.test.Test
import kotlin.test.assertEquals

class AppSettingsTest {
    @Test
    fun everyThemeModeRoundTripsThroughItsStoredForm() {
        ThemeMode.entries.forEach { mode ->
            assertEquals(mode, decodeThemeMode(encodeThemeMode(mode)))
        }
    }

    @Test
    fun anAbsentOrUnknownStoredThemeFallsBackToTheDeviceDefault() {
        assertEquals(ThemeMode.System, decodeThemeMode(null))
        assertEquals(ThemeMode.System, decodeThemeMode(""))
        assertEquals(ThemeMode.System, decodeThemeMode("sepia"))
    }
}
