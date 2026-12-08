package dev.rotalex.rotablock.shared

import dev.rotalex.rotablock.core.block.BlockEdit
import dev.rotalex.rotablock.core.block.BlockId
import dev.rotalex.rotablock.core.block.BlockRef
import dev.rotalex.rotablock.core.block.BlockTree
import dev.rotalex.rotablock.core.block.SlotRef
import kotlin.test.Test
import kotlin.test.assertEquals

class MoveTest {
    private val document = """{"a": 1, "b": 2, "c": 3}"""

    @Test
    fun aMoveAppliesWithoutACommit() {
        val store = EditorStore(document)
        val members = members(store.snapshot.tree)

        store.move(BlockEdit.Move(BlockRef(members[2].id), SlotRef(BlockRef(owner(store.snapshot.tree)), 0, 0)))

        assertEquals("""{"c": 3, "a": 1, "b": 2}""", store.snapshot.text)
    }

    @Test
    fun aMoveToThePlaceTheBlockAlreadyHasChangesNothing() {
        val store = EditorStore(document)
        val members = members(store.snapshot.tree)

        store.move(BlockEdit.Move(BlockRef(members[0].id), SlotRef(BlockRef(owner(store.snapshot.tree)), 0, 0)))

        assertEquals(document, store.snapshot.text)
    }

    @Test
    fun aMoveIsOneUndoStep() {
        val store = EditorStore(document)
        val members = members(store.snapshot.tree)

        store.move(BlockEdit.Move(BlockRef(members[2].id), SlotRef(BlockRef(owner(store.snapshot.tree)), 0, 0)))
        store.undo()

        assertEquals(document, store.snapshot.text)
    }

    private fun owner(tree: BlockTree) = tree.root.slots.flatMap { slot -> slot.children }.single().id

    private fun members(tree: BlockTree) =
        tree.root.slots.flatMap { slot -> slot.children }.single().slots.first().children
}
