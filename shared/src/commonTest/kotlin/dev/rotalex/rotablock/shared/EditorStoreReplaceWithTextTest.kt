package dev.rotalex.rotablock.shared

import dev.rotalex.rotablock.core.block.BlockNode
import dev.rotalex.rotablock.core.block.BlockTree
import dev.rotalex.rotablock.ui.block.BlockFocus

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs

class EditorStoreReplaceWithTextTest {
    private fun document(tree: BlockTree): BlockNode = tree.root.slots.flatMap { slot -> slot.children }.single()

    private fun members(tree: BlockTree): List<BlockNode> =
        document(tree).slots.flatMap { slot -> slot.children }

    @Test
    fun textTypedIntoAHoleBecomesItsChild() {
        val store = EditorStore("{}")

        store.replaceWithText(document(store.snapshot.tree).id, 0, "\"k\": 1")

        assertEquals("""{"k": 1}""", store.snapshot.text)
        assertEquals(2L, store.snapshot.version)
        assertEquals(1, members(store.snapshot.tree).size)
    }

    @Test
    fun theCreatedBlockTakesTheFocus() {
        val store = EditorStore("{}")

        store.replaceWithText(document(store.snapshot.tree).id, 0, "\"k\": 1")

        val created = members(store.snapshot.tree).single()
        val focus = assertIs<BlockFocus.Field>(store.focus)
        assertEquals(created.id, focus.id)
    }

    @Test
    fun emptyTextChangesNothing() {
        val store = EditorStore("{}")

        store.replaceWithText(document(store.snapshot.tree).id, 0, "")

        assertEquals("{}", store.snapshot.text)
        assertEquals(1L, store.snapshot.version)
    }

    @Test
    fun undoRestoresTheEmptySlot() {
        val store = EditorStore("{}")
        store.replaceWithText(document(store.snapshot.tree).id, 0, "\"k\": 1")

        store.undo()

        assertEquals("{}", store.snapshot.text)
        assertEquals(0, members(store.snapshot.tree).size)
    }
}
