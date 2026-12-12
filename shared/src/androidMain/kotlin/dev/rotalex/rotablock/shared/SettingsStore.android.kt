package dev.rotalex.rotablock.shared

import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalContext
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import androidx.datastore.preferences.core.Preferences
import java.io.File

private object SettingsStoreHolder {
    @Volatile
    var instance: DataStore<Preferences>? = null
}

@Composable
internal actual fun rememberSettingsDataStore(): DataStore<Preferences> {
    val context = LocalContext.current.applicationContext
    return remember(context) {
        synchronized(SettingsStoreHolder) {
            SettingsStoreHolder.instance ?: PreferenceDataStoreFactory.create(
                produceFile = { File(context.filesDir, "settings.preferences_pb") },
            ).also { created -> SettingsStoreHolder.instance = created }
        }
    }
}
