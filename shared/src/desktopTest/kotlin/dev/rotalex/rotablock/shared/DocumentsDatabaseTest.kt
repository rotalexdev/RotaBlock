package dev.rotalex.rotablock.shared

import androidx.room.Room
import androidx.sqlite.driver.bundled.BundledSQLiteDriver
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import kotlin.test.Test
import kotlin.test.assertEquals

class DocumentsDatabaseTest {
    @Test
    fun storedDocumentsSurviveUpsertAndDelete() {
        runBlocking {
            val database = Room.inMemoryDatabaseBuilder<DocumentsDatabase>()
                .setDriver(BundledSQLiteDriver())
                .setQueryCoroutineContext(Dispatchers.IO)
                .build()
            val dao = database.documentDao()
            val first = StoredDocument("doc-1", "one.json", "json", "{}", "/tmp/one.json")
            val second = StoredDocument("doc-2", "two.kt", "kotlin", "class C\n", null)

            dao.upsert(first)
            dao.upsert(second)
            dao.upsert(first.copy(text = "{\"a\": 1}"))

            assertEquals(
                listOf(second, first.copy(text = "{\"a\": 1}")),
                dao.observeAll().first(),
            )

            dao.deleteById("doc-1")

            assertEquals(listOf(second), dao.observeAll().first())
        }
    }
}
