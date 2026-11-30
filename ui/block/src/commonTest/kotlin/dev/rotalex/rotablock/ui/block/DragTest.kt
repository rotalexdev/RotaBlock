package dev.rotalex.rotablock.ui.block

import dev.rotalex.rotablock.core.block.BlockId
import dev.rotalex.rotablock.core.block.BlockPart
import dev.rotalex.rotablock.core.block.SlotCategory
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

class DragTest {
    private val first = leaf("a", id = "a", category = SlotCategory.STATEMENT)
    private val second = leaf("b", id = "b", category = SlotCategory.STATEMENT)
    private val outer = owner("outer", listOf(first, second), slotCategory = SlotCategory.STATEMENT)
    private val tree = treeOf(listOf(outer))

    @Test
    fun aBlockNamesItsOwnPositionInItsParent() {
        assertEquals(DropTarget(BlockId("outer"), 0, 1), targetFor(tree, BlockId("b")))
    }

    @Test
    fun theRootNamesNoPosition() {
        assertNull(targetFor(tree, BlockId("root")))
    }

    @Test
    fun aSlotAcceptsABlockOfItsOwnCategory() {
        assertTrue(acceptsDrop(tree, DropTarget(BlockId("outer"), 0, 1), BlockId("a")))
    }

    @Test
    fun aSingularSlotAcceptsNothing() {
        val only = leaf("a", id = "a", category = SlotCategory.STATEMENT)
        val holder = withParts("holder", listOf(BlockPart.Slot(slotOf(SlotCategory.STATEMENT, listOf(only)))))

        assertFalse(acceptsDrop(treeOf(listOf(holder)), DropTarget(BlockId("holder"), 0, 0), BlockId("b")))
    }

    @Test
    fun aSlotRefusesAnotherCategory() {
        val expression = leaf("1", id = "1", category = SlotCategory.EXPRESSION)

        assertFalse(acceptsDrop(treeOf(listOf(expression, outer)), DropTarget(BlockId("outer"), 0, 1), BlockId("1")))
    }

    @Test
    fun aSlotRefusesThePlaceTheBlockAlreadyHas() {
        assertFalse(acceptsDrop(tree, DropTarget(BlockId("outer"), 0, 0), BlockId("a")))
    }

    @Test
    fun aSlotRefusesABlockThatContainsIt() {
        assertFalse(acceptsDrop(tree, DropTarget(BlockId("outer"), 0, 1), BlockId("outer")))
    }

    @Test
    fun aPointOverAChildNamesThatChildsPosition() {
        val layout = layoutBlocks(tree, charSizer, testMetrics)
        val point = layout.blocks.single().children[1].rect.center

        assertEquals(DropTarget(BlockId("outer"), 0, 1), dropTargetAt(layout, tree, point))
    }

    @Test
    fun aDropEmitsOneMove() {
        val move = moveFor(DropTarget(BlockId("outer"), 0, 1), BlockId("a"))

        assertEquals(BlockId("a"), move.block.id)
        assertEquals(BlockId("outer"), move.target.owner.id)
        assertEquals(0, move.target.slotIndex)
        assertEquals(1, move.target.index)
    }
}
