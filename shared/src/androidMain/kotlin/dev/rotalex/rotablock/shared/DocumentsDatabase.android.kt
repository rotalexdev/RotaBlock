package dev.rotalex.rotablock.shared

import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalContext
import androidx.room.Room
import androidx.sqlite.driver.bundled.BundledSQLiteDriver
import kotlinx.coroutines.Dispatchers

private object DocumentsDatabaseHolder {
    @Volatile
    var instance: DocumentsDatabase? = null
}

@Composable
internal actual fun rememberDocumentsDatabase(): DocumentsDatabase {
    val context = LocalContext.current.applicationContext
    return remember(context) {
        synchronized(DocumentsDatabaseHolder) {
            DocumentsDatabaseHolder.instance ?: Room.databaseBuilder(
                context = context,
                klass = DocumentsDatabase::class.java,
                name = "documents.db",
            )
                .setDriver(BundledSQLiteDriver())
                .setQueryCoroutineContext(Dispatchers.IO)
                .build()
                .also { created -> DocumentsDatabaseHolder.instance = created }
        }
    }
}
