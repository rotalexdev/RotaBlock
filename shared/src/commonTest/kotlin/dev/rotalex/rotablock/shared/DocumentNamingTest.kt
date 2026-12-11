package dev.rotalex.rotablock.shared

import dev.rotalex.rotablock.lang.json.TreeSitterJson
import dev.rotalex.rotablock.lang.yaml.TreeSitterYaml
import kotlin.test.Test
import kotlin.test.assertEquals

class DocumentNamingTest {
    @Test
    fun aFreeNameIsUsedAsIs() {
        assertEquals("Untitled.json", uniqueDocumentName(TreeSitterJson.id, emptySet()))
    }

    @Test
    fun takenNamesCountUp() {
        val taken = setOf("Untitled.yaml", "Untitled 2.yaml")

        assertEquals("Untitled 3.yaml", uniqueDocumentName(TreeSitterYaml.id, taken))
    }
}
