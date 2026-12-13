package dev.rotalex.rotablock.shared

import app.cash.turbine.test
import androidx.room.Room
import androidx.sqlite.driver.bundled.BundledSQLiteDriver
import io.kotest.core.spec.style.StringSpec
import io.kotest.matchers.shouldBe
import kotlinx.coroutines.Dispatchers

class DocumentsDatabaseSpec : StringSpec({
    "storedDocumentsSurviveUpsertAndDelete" {
        val database = Room.inMemoryDatabaseBuilder<DocumentsDatabase>()
            .setDriver(BundledSQLiteDriver())
            .setQueryCoroutineContext(Dispatchers.IO)
            .build()
        val dao = database.documentDao()
        val first = StoredDocument("doc-1", "one.json", "json", "{}", "/tmp/one.json")
        val second = StoredDocument("doc-2", "two.kt", "kotlin", "class C\n", null)

        dao.observeAll().test {
            awaitItem() shouldBe emptyList()

            dao.upsert(first)
            awaitItem() shouldBe listOf(first)

            dao.upsert(second)
            awaitItem() shouldBe listOf(first, second)

            dao.upsert(first.copy(text = "{\"a\": 1}"))
            awaitItem() shouldBe listOf(second, first.copy(text = "{\"a\": 1}"))

            dao.deleteById("doc-1")
            awaitItem() shouldBe listOf(second)

            cancelAndIgnoreRemainingEvents()
        }
    }
})
