package dev.rotalex.rotablock.shared

import dev.rotalex.rotablock.core.block.BlockRef
import dev.rotalex.rotablock.core.block.BlockTree
import dev.rotalex.rotablock.core.block.SlotRef
import kotlin.test.Test
import kotlin.test.assertEquals

class EditorStoreMoveRangeTest {
    private fun document(tree: BlockTree) =
        tree.root.slots.flatMap { slot -> slot.children }.single()

    private fun elements(tree: BlockTree) =
        document(tree).slots.flatMap { slot -> slot.children }

    @Test
    fun movingARangeMovesWholeSiblingsAsOneStep() {
        val store = EditorStore("[1, 2, 3, 4]")
        val array = document(store.snapshot.tree)
        val third = elements(store.snapshot.tree)[2]

        store.moveRange(third.id to 2, SlotRef(BlockRef(array.id), 0, 0))

        assertEquals("[3, 4, 1, 2]", store.snapshot.text)

        store.undo()
        assertEquals("[1, 2, 3, 4]", store.snapshot.text)
    }
}
