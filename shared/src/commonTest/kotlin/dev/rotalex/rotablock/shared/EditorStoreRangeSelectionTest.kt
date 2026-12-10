package dev.rotalex.rotablock.shared

import dev.rotalex.rotablock.core.block.BlockNode
import dev.rotalex.rotablock.core.block.BlockTemplate
import dev.rotalex.rotablock.core.block.BlockTree
import dev.rotalex.rotablock.core.block.SlotRef
import dev.rotalex.rotablock.core.language.NodeKind
import dev.rotalex.rotablock.ui.block.BlockFocus
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class EditorStoreRangeSelectionTest {
    private fun document(tree: BlockTree): BlockNode =
        tree.root.slots.flatMap { slot -> slot.children }.single()

    private fun children(tree: BlockTree): List<BlockNode> =
        document(tree).slots.flatMap { slot -> slot.children }

    private fun elements(tree: BlockTree): List<BlockNode> =
        document(tree).slots.flatMap { slot -> slot.children }

    @Test
    fun extendingDownSelectsConsecutiveSiblings() {
        val store = EditorStore("[1, 2, 3]")
        val first = elements(store.snapshot.tree).first()
        store.focusOn(BlockFocus.Block(first.id))

        store.extendSelection(forward = true)

        val range = store.selectionRange()
        assertTrue(range != null)
        assertEquals(first.id, range.first)
        assertEquals(2, range.second)
    }

    @Test
    fun extendingUpFromTheSecondSelectsBoth() {
        val store = EditorStore("[1, 2, 3]")
        val second = elements(store.snapshot.tree)[1]
        store.focusOn(BlockFocus.Block(second.id))

        store.extendSelection(forward = false)

        val range = store.selectionRange()
        assertTrue(range != null)
        assertEquals(2, range.second)
    }

    @Test
    fun extendingPastTheEndDoesNothing() {
        val store = EditorStore("[1, 2]")
        val last = elements(store.snapshot.tree).last()
        store.focusOn(BlockFocus.Block(last.id))

        store.extendSelection(forward = true)

        assertEquals(null, store.selection)
    }

    @Test
    fun deletingTheSelectionRangeRemovesItAsOneStep() {
        val store = EditorStore("[1, 2, 3]")
        val first = elements(store.snapshot.tree).first()
        store.focusOn(BlockFocus.Block(first.id))
        store.extendSelection(forward = true)

        store.deleteSelectionRange()

        assertEquals("[3]", store.snapshot.text)

        store.undo()

        assertEquals("[1, 2, 3]", store.snapshot.text)
    }

    @Test
    fun wrappingTheSelectionRangeKeepsItValid() {
        val store = EditorStore("[1, 2]")
        val first = elements(store.snapshot.tree).first()
        store.focusOn(BlockFocus.Block(first.id))
        store.extendSelection(forward = true)

        store.wrapSelectionRange(BlockTemplate("wrap-in-array", NodeKind("json.array"), "[", "]"))

        assertEquals("[[1, 2]]", store.snapshot.text)
    }

    @Test
    fun aPartialSelectionIsNotARange() {
        val store = EditorStore("""{"a": 1, "b": 2}""")
        val member = children(store.snapshot.tree).first()

        store.focusOn(BlockFocus.Block(member.id))
        store.extendSelection(forward = true)

        val range = store.selectionRange()
        assertTrue(range != null)
        assertEquals(2, range.second)
    }
}
