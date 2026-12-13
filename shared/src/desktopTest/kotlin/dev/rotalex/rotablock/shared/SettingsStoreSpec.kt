package dev.rotalex.rotablock.shared

import app.cash.turbine.test
import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import androidx.datastore.preferences.core.edit
import io.kotest.core.spec.style.StringSpec
import io.kotest.matchers.shouldBe
import java.io.File
import java.nio.file.Files

class SettingsStoreSpec : StringSpec({
    "theThemeModeSurvivesAStoreRoundTrip" {
        val directory = Files.createTempDirectory("rotablock-settings").toFile()
        val store = PreferenceDataStoreFactory.create(
            produceFile = { File(directory, "settings.preferences_pb") },
        )

        store.data.test {
            awaitItem().themeMode() shouldBe ThemeMode.System

            store.edit { preferences ->
                preferences[THEME_MODE_KEY] = encodeThemeMode(ThemeMode.Dark)
            }
            awaitItem().themeMode() shouldBe ThemeMode.Dark

            cancelAndIgnoreRemainingEvents()
        }
    }
})
