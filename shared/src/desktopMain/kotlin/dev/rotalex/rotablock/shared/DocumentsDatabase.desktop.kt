package dev.rotalex.rotablock.shared

import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.room.Room
import androidx.sqlite.driver.bundled.BundledSQLiteDriver
import kotlinx.coroutines.Dispatchers
import java.io.File

private object DocumentsDatabaseHolder {
    @Volatile
    var instance: DocumentsDatabase? = null
}

@Composable
internal actual fun rememberDocumentsDatabase(): DocumentsDatabase = remember {
    synchronized(DocumentsDatabaseHolder) {
        DocumentsDatabaseHolder.instance ?: Room.databaseBuilder<DocumentsDatabase>(
            name = File(
                System.getProperty("user.home"),
                ".config/rotablock/documents.db",
            ).apply { parentFile?.mkdirs() }.absolutePath,
        )
            .setDriver(BundledSQLiteDriver())
            .setQueryCoroutineContext(Dispatchers.IO)
            .build()
            .also { created -> DocumentsDatabaseHolder.instance = created }
    }
}
