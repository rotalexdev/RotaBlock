package dev.rotalex.rotablock.shared

import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import androidx.datastore.preferences.core.Preferences
import java.io.File

private object ScratchStoreHolder {
    @Volatile
    var instance: DataStore<Preferences>? = null
}

@Composable
internal actual fun rememberScratchDataStore(): DataStore<Preferences> = remember {
    synchronized(ScratchStoreHolder) {
        ScratchStoreHolder.instance ?: PreferenceDataStoreFactory.create(
            produceFile = {
                File(System.getProperty("user.home"), ".config/rotablock/scratch.preferences_pb").apply {
                    parentFile?.mkdirs()
                }
            },
        ).also { created -> ScratchStoreHolder.instance = created }
    }
}
