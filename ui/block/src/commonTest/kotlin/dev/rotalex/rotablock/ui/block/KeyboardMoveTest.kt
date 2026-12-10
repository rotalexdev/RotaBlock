package dev.rotalex.rotablock.ui.block

import dev.rotalex.rotablock.core.block.BlockId
import dev.rotalex.rotablock.core.block.SlotCategory
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class KeyboardMoveTest {
    private val first = leaf("a", id = "a", category = SlotCategory.STATEMENT)
    private val second = leaf("bbbb", id = "b", category = SlotCategory.STATEMENT)
    private val outer = owner("outer", listOf(first, second), slotCategory = SlotCategory.STATEMENT)
    private val tree = treeOf(listOf(outer))
    private val layout = layoutBlocks(tree, charSizer, testMetrics)

    @Test
    fun liftNamesTheFocusedBlock() {
        assertEquals(
            LiftIntent.LiftBlock(BlockId("a")),
            liftIntent(BlockFocus.Block(BlockId("a"))),
        )
        assertEquals(
            LiftIntent.LiftBlock(BlockId("a")),
            liftIntent(BlockFocus.Field(BlockId("a"), 0)),
        )
        assertEquals(LiftIntent.None, liftIntent(BlockFocus.Slot(BlockId("outer"), 0)))
        assertEquals(LiftIntent.None, liftIntent(null))
    }

    @Test
    fun legalTargetsExcludeTheBlocksOwnPlaceAndSingularSlots() {
        val targets = legalDropTargets(layout, tree, BlockId("a"))

        assertTrue(DropTarget(BlockId("outer"), 0, 1) in targets)
        assertTrue(DropTarget(BlockId("outer"), 0, 2) in targets)
        assertTrue(DropTarget(BlockId("outer"), 0, 0) !in targets)
    }

    @Test
    fun legalTargetsRefuseAnotherCategory() {
        val expression = leaf("1", id = "1", category = SlotCategory.EXPRESSION)
        val mixed = treeOf(listOf(expression, outer))
        val mixedLayout = layoutBlocks(mixed, charSizer, testMetrics)

        val targets = legalDropTargets(mixedLayout, mixed, BlockId("1"))

        assertTrue(targets.none { target -> target.ownerId == BlockId("outer") })
    }

    @Test
    fun steppingWrapsAroundTheLegalPlaces() {
        val targets = legalDropTargets(layout, tree, BlockId("a"))
        val firstLegal = targets.first()

        assertEquals(
            targets[1],
            stepDropTarget(targets, firstLegal, forward = true),
        )
        assertEquals(
            targets.last(),
            stepDropTarget(targets, firstLegal, forward = false),
        )
        assertEquals(firstLegal, stepDropTarget(targets, null, forward = true))
    }
}
