package dev.rotalex.rotablock.shared

import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import androidx.datastore.preferences.core.edit
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import java.io.File
import java.nio.file.Files
import kotlin.test.Test
import kotlin.test.assertEquals

class SettingsStoreTest {
    @Test
    fun theThemeModeSurvivesAStoreRoundTrip() {
        runBlocking {
            val directory = Files.createTempDirectory("rotablock-settings").toFile()
            val store = PreferenceDataStoreFactory.create(
                produceFile = { File(directory, "settings.preferences_pb") },
            )

            store.edit { preferences ->
                preferences[THEME_MODE_KEY] = encodeThemeMode(ThemeMode.Dark)
            }

            assertEquals(ThemeMode.Dark, store.data.first().themeMode())
        }
    }
}
