package dev.rotalex.rotablock.shared

import androidx.compose.runtime.Composable
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences

/** The one preferences store of the app, created from the platform's own files directory. */
@Composable
internal expect fun rememberSettingsDataStore(): DataStore<Preferences>
