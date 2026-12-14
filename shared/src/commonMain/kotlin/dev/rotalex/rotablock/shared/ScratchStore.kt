package dev.rotalex.rotablock.shared

import androidx.compose.runtime.Composable
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import dev.rotalex.rotablock.core.block.SlotCategory
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

/** The scratch preferences store of the app, created from the platform's own files directory. */
@Composable
internal expect fun rememberScratchDataStore(): DataStore<Preferences>

private val LANES_KEY = stringPreferencesKey("lanes")

/** Keeps each document's scratch lane between sessions, one encoded map under a single key. */
internal class ScratchStore(private val dataStore: DataStore<Preferences>) {
    /** The lane kept for [documentKey] (a file path, or a session document's id), oldest first. */
    fun lane(documentKey: String): Flow<List<ParkedEntry>> =
        dataStore.data.map { preferences ->
            decodeLanes(preferences[LANES_KEY].orEmpty())[documentKey].orEmpty()
        }

    /** Stores [entries] as the lane of [documentKey], replacing the lane kept for it before. */
    suspend fun save(documentKey: String, entries: List<ParkedEntry>) {
        dataStore.edit { preferences ->
            val lanes = decodeLanes(preferences[LANES_KEY].orEmpty()).toMutableMap()
            lanes[documentKey] = entries
            preferences[LANES_KEY] = encodeLanes(lanes)
        }
    }
}

/**
 * Encodes [lanes] as length-prefixed document keys and lanes concatenated.
 *
 * Keys are file paths or ids and texts are arbitrary source, so neither separators nor escaping
 * can be trusted: every part announces its length in characters and the next part follows.
 */
internal fun encodeLanes(lanes: Map<String, List<ParkedEntry>>): String =
    lanes.entries.joinToString("") { (key, entries) ->
        val lane = encodeLane(entries)
        "${key.length}:$key${lane.length}:$lane"
    }

/** Decodes [encodeLanes] output; malformed input decodes to no lanes rather than a partial map. */
internal fun decodeLanes(encoded: String): Map<String, List<ParkedEntry>> {
    val cursor = LaneCursor(encoded)
    val lanes = linkedMapOf<String, List<ParkedEntry>>()
    while (cursor.hasMore) {
        val key = cursor.takePart() ?: return emptyMap()
        val lane = cursor.takePart() ?: return emptyMap()
        lanes[key] = decodeLane(lane)
    }
    return lanes
}

/** Encodes one lane as length-prefixed category names and block texts concatenated. */
internal fun encodeLane(entries: List<ParkedEntry>): String =
    entries.joinToString("") { entry ->
        "${entry.category.name.length}:${entry.category.name}${entry.text.length}:${entry.text}"
    }

/** Decodes [encodeLane] output; malformed input decodes to an empty lane. */
internal fun decodeLane(encoded: String): List<ParkedEntry> {
    val cursor = LaneCursor(encoded)
    val entries = mutableListOf<ParkedEntry>()
    while (cursor.hasMore) {
        val categoryName = cursor.takePart() ?: return emptyList()
        val text = cursor.takePart() ?: return emptyList()
        val category = SlotCategory.entries.firstOrNull { category -> category.name == categoryName }
            ?: return emptyList()
        entries += ParkedEntry(text, category)
    }
    return entries
}

private class LaneCursor(private val encoded: String) {
    private var at = 0

    val hasMore: Boolean get() = at < encoded.length

    fun takePart(): String? {
        val colon = encoded.indexOf(':', at)
        if (colon < 0) return null
        val length = encoded.substring(at, colon).toIntOrNull() ?: return null
        val start = colon + 1
        val end = start + length
        if (length < 0 || end > encoded.length) return null
        at = end
        return encoded.substring(start, end)
    }
}
