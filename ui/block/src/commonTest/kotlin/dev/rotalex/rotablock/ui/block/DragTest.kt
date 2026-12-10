package dev.rotalex.rotablock.ui.block

import androidx.compose.ui.geometry.Offset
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
    private val second = leaf("bbbb", id = "b", category = SlotCategory.STATEMENT)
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
    fun aPointOnTheClosingBarAppendsToTheList() {
        val layout = layoutBlocks(tree, charSizer, testMetrics)
        val placed = layout.blocks.single()
        val point = Offset(placed.rect.center.x, placed.rect.bottom - 1f)

        assertEquals(DropTarget(BlockId("outer"), 0, 2), dropTargetAt(layout, tree, point, testMetrics))
    }

    @Test
    fun aPointBesideANarrowerChildInsertsAfterIt() {
        val layout = layoutBlocks(tree, charSizer, testMetrics)
        val placed = layout.blocks.single()
        val point = Offset(placed.rect.right - 1f, placed.children[0].rect.center.y)

        assertEquals(DropTarget(BlockId("outer"), 0, 1), dropTargetAt(layout, tree, point, testMetrics))
    }

    @Test
    fun aPointOnAGhostNamesTheSlotItStandsFor() {
        val empty = withParts(
            "empty",
            listOf(BlockPart.Slot(slotOf(SlotCategory.DECLARATION, emptyList(), multiple = true, expects = "member"))),
        )
        val ghostTree = treeOf(listOf(empty))
        val layout = layoutBlocks(ghostTree, charSizer, testMetrics)
        val point = layout.blocks.single().ghost!!.rect.center

        assertEquals(DropTarget(BlockId("empty"), 0, 0), dropTargetAt(layout, ghostTree, point, testMetrics))
    }

    @Test
    fun aGhostAcceptsABlockOfItsCategory() {
        val member = leaf("k", id = "k", category = SlotCategory.DECLARATION)
        val empty = withParts(
            "empty",
            listOf(BlockPart.Slot(slotOf(SlotCategory.DECLARATION, emptyList(), multiple = true, expects = "member"))),
        )

        assertTrue(acceptsDrop(treeOf(listOf(empty, member)), DropTarget(BlockId("empty"), 0, 0), BlockId("k")))
    }

    @Test
    fun aPointOnTheLowerHalfOfAChildInsertsAfterIt() {
        val layout = layoutBlocks(tree, charSizer, testMetrics)
        val placed = layout.blocks.single()
        val point = Offset(placed.children[1].rect.center.x, placed.children[1].rect.bottom - 1f)

        assertEquals(DropTarget(BlockId("outer"), 0, 2), dropTargetAt(layout, tree, point, testMetrics))
    }

    @Test
    fun aPointOnTheUpperHalfOfAChildKeepsItsPlace() {
        val layout = layoutBlocks(tree, charSizer, testMetrics)
        val placed = layout.blocks.single()
        val point = Offset(placed.children[1].rect.center.x, placed.children[1].rect.top + 1f)

        assertEquals(DropTarget(BlockId("outer"), 0, 1), dropTargetAt(layout, tree, point, testMetrics))
    }

    @Test
    fun aPointOutsideEveryBlockStillNamesTheNearestPosition() {
        val layout = layoutBlocks(tree, charSizer, testMetrics)
        val placed = layout.blocks.single()
        val point = Offset(placed.rect.right + 240f, placed.rect.top + testMetrics.grid)

        assertEquals(DropTarget(BlockId("outer"), 0, 0), dropTargetAt(layout, tree, point, testMetrics))
    }

    @Test
    fun aPointFarBelowTheStackNamesTheAppendPosition() {
        val layout = layoutBlocks(tree, charSizer, testMetrics)
        val placed = layout.blocks.single()
        val point = Offset(placed.rect.center.x, placed.rect.bottom + 400f)

        assertEquals(DropTarget(BlockId("outer"), 0, 2), dropTargetAt(layout, tree, point, testMetrics))
    }

    @Test
    fun theMarkerSitsBeforeTheNamedChild() {
        val layout = layoutBlocks(tree, charSizer, testMetrics)
        val child = layout.blocks.single().children[1]

        val marker = insertionRectFor(layout, tree, DropTarget(BlockId("outer"), 0, 1), testMetrics)

        assertEquals(child.rect.top - testMetrics.grid, marker!!.top)
        assertEquals(child.rect.left, marker.left)
    }

    @Test
    fun theAppendMarkerSitsAfterTheLastChild() {
        val layout = layoutBlocks(tree, charSizer, testMetrics)
        val last = layout.blocks.single().children.last()

        val marker = insertionRectFor(layout, tree, DropTarget(BlockId("outer"), 0, 2), testMetrics)

        assertEquals(last.rect.bottom - testMetrics.grid, marker!!.top)
    }

    @Test
    fun aSingularSlotHasNoMarker() {
        val holder = withParts("holder", listOf(BlockPart.Slot(slotOf(SlotCategory.STATEMENT, listOf(first)))))
        val holderTree = treeOf(listOf(holder))
        val layout = layoutBlocks(holderTree, charSizer, testMetrics)

        assertNull(insertionRectFor(layout, holderTree, DropTarget(BlockId("holder"), 0, 0), testMetrics))
    }

    @Test
    fun theRootMarkerSpansTheTopLevelStack() {
        val stacked = treeOf(listOf(outer, leaf("z", id = "z", category = SlotCategory.STATEMENT)))
        val layout = layoutBlocks(stacked, charSizer, testMetrics)

        val marker = insertionRectFor(layout, stacked, DropTarget(stacked.root.id, 0, 1), testMetrics)

        assertEquals(layout.blocks[1].rect.top - testMetrics.grid, marker!!.top)
        assertEquals(layout.blocks.first().rect.left, marker.left)
    }

    @Test
    fun anUnknownOwnerHasNoMarker() {
        val layout = layoutBlocks(tree, charSizer, testMetrics)

        assertNull(insertionRectFor(layout, tree, DropTarget(BlockId("missing"), 0, 0), testMetrics))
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
