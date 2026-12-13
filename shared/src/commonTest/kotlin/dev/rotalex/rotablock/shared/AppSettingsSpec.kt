package dev.rotalex.rotablock.shared

import dev.rotalex.rotablock.ui.block.CanvasBackground
import io.kotest.core.spec.style.StringSpec
import io.kotest.matchers.shouldBe

class AppSettingsSpec : StringSpec({
    "everyThemeModeRoundTripsThroughItsStoredForm" {
        ThemeMode.entries.forEach { mode ->
            decodeThemeMode(encodeThemeMode(mode)) shouldBe mode
        }
    }
    "everyCanvasBackgroundRoundTripsThroughItsStoredForm" {
        CanvasBackground.entries.forEach { background ->
            decodeCanvasBackground(encodeCanvasBackground(background)) shouldBe background
        }
    }
    "anAbsentOrUnknownCanvasBackgroundFallsBackToNone" {
        decodeCanvasBackground(null) shouldBe CanvasBackground.None
        decodeCanvasBackground("grid") shouldBe CanvasBackground.None
    }
    "anAbsentOrUnknownStoredThemeFallsBackToTheDeviceDefault" {
        decodeThemeMode(null) shouldBe ThemeMode.System
        decodeThemeMode("") shouldBe ThemeMode.System
        decodeThemeMode("sepia") shouldBe ThemeMode.System
    }
})
