package dev.rotalex.rotablock.shared

import dev.rotalex.rotablock.core.block.BlockNode
import dev.rotalex.rotablock.core.block.BlockTree
import dev.rotalex.rotablock.ui.block.BlockFocus
import kotlin.test.Test
import kotlin.test.assertFalse
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class EditorStoreScratchTest {
    private fun document(tree: BlockTree): BlockNode =
        tree.root.slots.flatMap { slot -> slot.children }.single()

    private fun elements(tree: BlockTree): List<BlockNode> =
        document(tree).slots.flatMap { slot -> slot.children }

    @Test
    fun parkingABlockRemovesItFromTheDocument() {
        val store = EditorStore("[1, 2, 3]")
        val first = elements(store.snapshot.tree).first()

        store.parkBlock(first.id)

        assertEquals("[2, 3]", store.snapshot.text)
        assertEquals(listOf("1"), store.scratchBlocks)
    }

    @Test
    fun parkingIsOneUndoStep() {
        val store = EditorStore("[1, 2]")
        val first = elements(store.snapshot.tree).first()

        store.parkBlock(first.id)
        store.undo()

        assertEquals("[1, 2]", store.snapshot.text)
    }

    @Test
    fun insertingParkedBlockAfterTheFocusRestoresIt() {
        val store = EditorStore("[1, 2, 3]")
        store.parkBlock(elements(store.snapshot.tree).first().id)
        store.focusOn(BlockFocus.Block(elements(store.snapshot.tree).first().id))

        store.insertFromScratch(0)

        assertEquals("[2, 1, 3]", store.snapshot.text)
        assertTrue(store.scratchBlocks.isEmpty())
    }

    @Test
    fun insertingParkedBlockWithoutFocusAppendsItToTheDocument() {
        val store = EditorStore("[1, 2, 3]")
        store.parkBlock(elements(store.snapshot.tree).first().id)
        store.focusOn(null)

        store.insertFromScratch(0)

        assertEquals("[2, 3, 1]", store.snapshot.text)
        assertTrue(store.scratchBlocks.isEmpty())
    }

    @Test
    fun insertingParkedBlockIsOneUndoStep() {
        val store = EditorStore("[1, 2, 3]")
        store.parkBlock(elements(store.snapshot.tree).first().id)
        store.focusOn(BlockFocus.Block(elements(store.snapshot.tree).first().id))
        store.insertFromScratch(0)
        store.undo()

        assertEquals("[2, 3]", store.snapshot.text)
    }

    @Test
    fun insertingParkedBlockWhereTheFocusSlotCannotHoldItDoesNothing() {
        val store = EditorStore("{\"a\": 1, \"b\": 2}")
        store.parkBlock(elements(store.snapshot.tree).first().id)
        val afterParking = store.snapshot.text
        val member = elements(store.snapshot.tree).first()
        val value = member.slots.flatMap { slot -> slot.children }.first()
        store.focusOn(BlockFocus.Block(value.id))

        assertFalse(store.canInsertFromScratch(0))
        store.insertFromScratch(0)

        assertEquals(afterParking, store.snapshot.text)
        assertEquals(1, store.scratchBlocks.size)
    }

    @Test
    fun insertingOutOfBoundsDoesNothing() {
        val store = EditorStore("[1, 2]")
        store.parkBlock(elements(store.snapshot.tree).first().id)
        val afterParking = store.snapshot.text

        store.insertFromScratch(4)

        assertEquals(afterParking, store.snapshot.text)
        assertEquals(listOf("1"), store.scratchBlocks)
    }

    @Test
    fun takingFromScratchRemovesOnlyThatEntry() {
        val store = EditorStore("[1, 2, 3]")
        store.parkBlock(elements(store.snapshot.tree)[0].id)
        store.parkBlock(elements(store.snapshot.tree)[0].id)

        store.takeFromScratch(0)

        assertEquals(listOf("2"), store.scratchBlocks)
        assertEquals("[3]", store.snapshot.text)
    }

    @Test
    fun takingOutOfBoundsDoesNothing() {
        val store = EditorStore("[1]")

        store.takeFromScratch(4)

        assertTrue(store.scratchBlocks.isEmpty())
        assertEquals("[1]", store.snapshot.text)
    }
}
