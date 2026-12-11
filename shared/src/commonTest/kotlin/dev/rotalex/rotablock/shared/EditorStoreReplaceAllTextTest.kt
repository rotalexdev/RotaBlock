package dev.rotalex.rotablock.shared

import dev.rotalex.rotablock.core.block.BlockNode
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class EditorStoreReplaceAllTextTest {
    private fun hasError(block: BlockNode): Boolean =
        block.isError || block.slots.any { slot -> slot.children.any(::hasError) }

    @Test
    fun applyingNewTextReprojectsAndUndoesInOneStep() {
        val store = EditorStore("""{"a": 1}""")

        store.replaceAllText("{\"b\": [1, 2]}")
        assertEquals("""{"b": [1, 2]}""", store.snapshot.text)

        store.undo()
        assertEquals("""{"a": 1}""", store.snapshot.text)
    }

    @Test
    fun malformedTextProjectsErrorsInsteadOfBeingRefused() {
        val store = EditorStore("""{"a": 1}""")

        store.replaceAllText("""{"b": ???}""")

        assertEquals("""{"b": ???}""", store.snapshot.text)
        assertTrue(hasError(store.snapshot.tree.root))
    }

    @Test
    fun applyingTheSameTextChangesNothing() {
        val store = EditorStore("""{"a": 1}""")

        store.replaceAllText("""{"a": 1}""")

        assertEquals(1L, store.snapshot.version)
    }
}
