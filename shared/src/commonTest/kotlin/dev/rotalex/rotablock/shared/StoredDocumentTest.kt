package dev.rotalex.rotablock.shared

import dev.rotalex.rotablock.lang.json.TreeSitterJson
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class StoredDocumentTest {
    @Test
    fun aSessionDocumentRoundTripsThroughItsStoredForm() {
        val document = SessionDocument("doc-1", "a.json", TreeSitterJson.id, "{\"a\": 1}")

        val stored = document.toStored()

        assertEquals("doc-1", stored.id)
        assertEquals("a.json", stored.name)
        assertEquals(TreeSitterJson.id.id, stored.language)
        assertEquals("{\"a\": 1}", stored.text)
        assertNull(stored.filePath)
        assertEquals(document, stored.toSession())
    }
}
