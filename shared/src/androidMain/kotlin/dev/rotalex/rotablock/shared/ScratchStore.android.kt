package dev.rotalex.rotablock.shared

import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalContext
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import androidx.datastore.preferences.core.Preferences
import java.io.File

private object ScratchStoreHolder {
    @Volatile
    var instance: DataStore<Preferences>? = null
}

@Composable
internal actual fun rememberScratchDataStore(): DataStore<Preferences> {
    val context = LocalContext.current.applicationContext
    return remember(context) {
        synchronized(ScratchStoreHolder) {
            ScratchStoreHolder.instance ?: PreferenceDataStoreFactory.create(
                produceFile = { File(context.filesDir, "scratch.preferences_pb") },
            ).also { created -> ScratchStoreHolder.instance = created }
        }
    }
}
