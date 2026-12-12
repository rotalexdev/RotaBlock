package dev.rotalex.rotablock.shared

import dev.rotalex.rotablock.ui.block.CanvasBackground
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
    fun everyCanvasBackgroundRoundTripsThroughItsStoredForm() {
        CanvasBackground.entries.forEach { background ->
            assertEquals(background, decodeCanvasBackground(encodeCanvasBackground(background)))
        }
    }

    @Test
    fun anAbsentOrUnknownCanvasBackgroundFallsBackToNone() {
        assertEquals(CanvasBackground.None, decodeCanvasBackground(null))
        assertEquals(CanvasBackground.None, decodeCanvasBackground("grid"))
    }

    @Test
    fun anAbsentOrUnknownStoredThemeFallsBackToTheDeviceDefault() {
        assertEquals(ThemeMode.System, decodeThemeMode(null))
        assertEquals(ThemeMode.System, decodeThemeMode(""))
        assertEquals(ThemeMode.System, decodeThemeMode("sepia"))
    }
}
