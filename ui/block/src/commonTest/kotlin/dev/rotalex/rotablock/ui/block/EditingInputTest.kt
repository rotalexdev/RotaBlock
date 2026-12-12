package dev.rotalex.rotablock.ui.block

import androidx.compose.ui.geometry.Offset
import dev.rotalex.rotablock.core.block.BlockId
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class EditingInputTest {
    @Test
    fun theInputFollowsTheDraggedSubtree() {
        val layout = layoutBlocks(
            treeOf(listOf(owner("owner", listOf(leaf("a"), leaf("b"))))),
            charSizer,
            testMetrics,
        )
        val offset = Offset(30f, 40f)
        val dragged = listOf(layout.blocks.single())

        assertEquals(offset, inputDragOffset(dragged, BlockId("owner"), offset))
        assertEquals(offset, inputDragOffset(dragged, BlockId("a"), offset))
        assertEquals(offset, inputDragOffset(dragged, BlockId("b"), offset))
    }

    @Test
    fun theInputStaysPutOutsideTheDraggedSubtree() {
        val layout = layoutBlocks(
            treeOf(listOf(owner("owner", listOf(leaf("a"))), leaf("z"))),
            charSizer,
            testMetrics,
        )
        val offset = Offset(30f, 40f)
        val dragged = listOf(layout.blocks.first())

        assertEquals(Offset.Zero, inputDragOffset(dragged, BlockId("z"), offset))
        assertEquals(Offset.Zero, inputDragOffset(dragged, BlockId("a"), Offset.Zero))
        assertEquals(Offset.Zero, inputDragOffset(emptyList(), BlockId("a"), offset))
    }

    @Test
    fun theInputFollowsARangeMemberOnly() {
        val layout = layoutBlocks(
            treeOf(listOf(owner("owner", listOf(leaf("a"), leaf("b"), leaf("c"))))),
            charSizer,
            testMetrics,
        )
        val range = layout.blocks.single().children.subList(0, 2)
        val offset = Offset(30f, 40f)

        assertEquals(offset, inputDragOffset(range, BlockId("b"), offset))
        assertEquals(Offset.Zero, inputDragOffset(range, BlockId("c"), offset))
    }

    @Test
    fun theSlotInputOpensOnlyForAnExplicitEdit() {
        val slot = BlockFocus.Slot(BlockId("owner"), 0)

        assertFalse(slotInputVisible(null, slot, hasGhost = true))
        assertTrue(slotInputVisible(slot, slot, hasGhost = true))
        assertFalse(slotInputVisible(BlockFocus.Slot(BlockId("owner"), 1), slot, hasGhost = true))
        assertFalse(slotInputVisible(slot, slot, hasGhost = false))
        assertFalse(slotInputVisible(slot, null, hasGhost = true))
    }
}
