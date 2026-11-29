package dev.rotalex.rotablock.ui.block

import dev.rotalex.rotablock.core.block.BlockId

import kotlin.test.Test
import kotlin.test.assertEquals

class ArrowIntentTest {
    private val layout = layoutBlocks(
        treeOf(listOf(leaf("a", "a"), leaf("b", "b"), leaf("c", "c"))),
        charSizer,
        testMetrics,
    )

    private val holes = layoutBlocks(
        treeOf(listOf(owner("o1", emptyList()), owner("o2", emptyList()))),
        charSizer,
        testMetrics,
    )

    private fun field(id: String): BlockFocus = BlockFocus.Field(BlockId(id), 0)

    @Test
    fun aBlockStepsBetweenBlocks() {
        assertEquals(
            ArrowIntent.MoveTo(BlockFocus.Block(BlockId("a"))),
            arrowIntent(layout, BlockFocus.Block(BlockId("b")), ArrowDirection.Up),
        )
        assertEquals(
            ArrowIntent.MoveTo(BlockFocus.Block(BlockId("c"))),
            arrowIntent(layout, BlockFocus.Block(BlockId("b")), ArrowDirection.Down),
        )
    }

    @Test
    fun aFieldKeepsTheHorizontalKeyWhileTheCaretMoves() {
        assertEquals(ArrowIntent.None, arrowIntent(layout, field("b"), ArrowDirection.Left))
        assertEquals(ArrowIntent.None, arrowIntent(layout, field("b"), ArrowDirection.Right))
    }

    @Test
    fun aFieldLeavesAtItsStart() {
        assertEquals(
            ArrowIntent.MoveTo(BlockFocus.Block(BlockId("a"))),
            arrowIntent(layout, field("b"), ArrowDirection.Left, atStart = true),
        )
    }

    @Test
    fun aFieldLeavesAtItsEnd() {
        assertEquals(
            ArrowIntent.MoveTo(BlockFocus.Block(BlockId("c"))),
            arrowIntent(layout, field("b"), ArrowDirection.Right, atEnd = true),
        )
    }

    @Test
    fun aSingleLineFieldLeavesOnAVerticalKey() {
        assertEquals(
            ArrowIntent.MoveTo(BlockFocus.Block(BlockId("a"))),
            arrowIntent(layout, field("b"), ArrowDirection.Up),
        )
        assertEquals(
            ArrowIntent.MoveTo(BlockFocus.Block(BlockId("c"))),
            arrowIntent(layout, field("b"), ArrowDirection.Down),
        )
    }

    @Test
    fun anEmptySlotWalksTheHoles() {
        assertEquals(
            ArrowIntent.MoveTo(BlockFocus.Slot(BlockId("o2"), 0)),
            arrowIntent(holes, BlockFocus.Slot(BlockId("o1"), 0), ArrowDirection.Down),
        )
        assertEquals(
            ArrowIntent.MoveTo(BlockFocus.Slot(BlockId("o1"), 0)),
            arrowIntent(holes, BlockFocus.Slot(BlockId("o2"), 0), ArrowDirection.Up),
        )
    }

    @Test
    fun aHorizontalKeyLeavesAHoleToTheBlocks() {
        assertEquals(
            ArrowIntent.None,
            arrowIntent(holes, BlockFocus.Slot(BlockId("o1"), 0), ArrowDirection.Left),
        )
    }
}
