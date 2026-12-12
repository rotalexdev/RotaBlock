package dev.rotalex.rotablock.shared

import androidx.compose.runtime.Composable
import androidx.room.Dao
import androidx.room.Database
import androidx.room.Delete
import androidx.room.Entity
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.PrimaryKey
import androidx.room.Query
import androidx.room.RoomDatabase
import dev.rotalex.rotablock.core.language.LanguageId
import io.github.vinceglb.filekit.PlatformFile
import io.github.vinceglb.filekit.path
import kotlinx.coroutines.flow.Flow

/** One session document as the store keeps it between launches. */
@Entity(tableName = "documents")
internal data class StoredDocument(
    @PrimaryKey val id: String,
    val name: String,
    val language: String,
    val text: String,
    val filePath: String?,
)

/** Reads and writes the stored session documents. */
@Dao
internal interface DocumentDao {
    /** Every stored document, oldest first. */
    @Query("SELECT * FROM documents ORDER BY rowid")
    fun observeAll(): Flow<List<StoredDocument>>

    /** Stores [document], replacing the stored form of the same id when there is one. */
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(document: StoredDocument)

    /** Drops [document] from the store. */
    @Delete
    suspend fun delete(document: StoredDocument)

    /** Drops the stored document with [id], if it has one. */
    @Query("DELETE FROM documents WHERE id = :id")
    suspend fun deleteById(id: String)
}

/** The database the session documents live in. */
@Database(entities = [StoredDocument::class], version = 1, exportSchema = false)
@androidx.room.ConstructedBy(DocumentsDatabaseConstructor::class)
internal abstract class DocumentsDatabase : RoomDatabase() {
    abstract fun documentDao(): DocumentDao
}

@Suppress("NO_ACTUAL_FOR_EXPECT")
internal expect object DocumentsDatabaseConstructor : androidx.room.RoomDatabaseConstructor<DocumentsDatabase>

/** The one documents database of the app, created from the platform's own storage. */
@Composable
internal expect fun rememberDocumentsDatabase(): DocumentsDatabase

/** The stored form of this document, ready to persist. */
internal fun SessionDocument.toStored(): StoredDocument = StoredDocument(
    id = id,
    name = name,
    language = language.id,
    text = text,
    filePath = file?.path,
)

/** The session document [StoredDocument] restores to. */
internal fun StoredDocument.toSession(): SessionDocument = SessionDocument(
    id = id,
    name = name,
    language = LanguageId(language),
    text = text,
    file = filePath?.let { path -> PlatformFile(path) },
)
