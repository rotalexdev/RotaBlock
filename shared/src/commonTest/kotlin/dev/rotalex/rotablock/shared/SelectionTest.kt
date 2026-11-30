package dev.rotalex.rotablock.shared

import dev.rotalex.rotablock.core.block.BlockTree
import dev.rotalex.rotablock.core.language.TextRange
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class SelectionTest {
    @Test
    fun selectingAllCoversTheWholeDocument() {
        val store = EditorStore("""{"a": 1}""")

        store.selectAll()

        assertEquals(TextRange(0, store.snapshot.text.length), store.selection)
    }

    @Test
    fun anEditClampsTheSelectionToTheShorterText() {
        val store = EditorStore("""{"a": 1}""")
        val member = document(store.snapshot.tree).slots.first().children.single()

        store.selectAll()
        store.delete(member.id)

        assertEquals(TextRange(0, store.snapshot.text.length), store.selection)
    }

    @Test
    fun clearingLeavesNoSelection() {
        val store = EditorStore("""{"a": 1}""")

        store.selectAll()
        store.clearSelection()

        assertNull(store.selection)
    }

    private fun document(tree: BlockTree) = tree.root.slots.flatMap { slot -> slot.children }.single()
}
