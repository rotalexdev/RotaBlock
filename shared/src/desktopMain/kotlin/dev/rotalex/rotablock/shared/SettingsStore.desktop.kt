package dev.rotalex.rotablock.shared

import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import androidx.datastore.preferences.core.Preferences
import java.io.File

private object SettingsStoreHolder {
    @Volatile
    var instance: DataStore<Preferences>? = null
}

@Composable
internal actual fun rememberSettingsDataStore(): DataStore<Preferences> = remember {
    synchronized(SettingsStoreHolder) {
        SettingsStoreHolder.instance ?: PreferenceDataStoreFactory.create(
            produceFile = {
                File(System.getProperty("user.home"), ".config/rotablock/settings.preferences_pb").apply {
                    parentFile?.mkdirs()
                }
            },
        ).also { created -> SettingsStoreHolder.instance = created }
    }
}
