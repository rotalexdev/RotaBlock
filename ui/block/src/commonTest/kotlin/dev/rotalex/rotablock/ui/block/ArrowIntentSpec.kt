package dev.rotalex.rotablock.ui.block

import dev.rotalex.rotablock.core.block.BlockId
import io.kotest.core.spec.style.StringSpec
import io.kotest.matchers.shouldBe

class ArrowIntentSpec : StringSpec({
    val layout = layoutBlocks(
        treeOf(listOf(leaf("a", "a"), leaf("b", "b"), leaf("c", "c"))),
        charSizer,
        testMetrics,
    )

    val holes = layoutBlocks(
        treeOf(listOf(owner("o1", emptyList()), owner("o2", emptyList()))),
        charSizer,
        testMetrics,
    )

    fun field(id: String): BlockFocus = BlockFocus.Field(BlockId(id), 0)
    "aBlockStepsBetweenBlocks" {
        arrowIntent(layout, BlockFocus.Block(BlockId("b")), ArrowDirection.Up) shouldBe ArrowIntent.MoveTo(BlockFocus.Block(BlockId("a")))
        arrowIntent(layout, BlockFocus.Block(BlockId("b")), ArrowDirection.Down) shouldBe ArrowIntent.MoveTo(BlockFocus.Block(BlockId("c")))
    }
    "aFieldKeepsTheHorizontalKeyWhileTheCaretMoves" {
        arrowIntent(layout, field("b"), ArrowDirection.Left) shouldBe ArrowIntent.None
        arrowIntent(layout, field("b"), ArrowDirection.Right) shouldBe ArrowIntent.None
    }
    "aFieldLeavesAtItsStart" {
        arrowIntent(layout, field("b"), ArrowDirection.Left, atStart = true) shouldBe ArrowIntent.MoveTo(BlockFocus.Block(BlockId("a")))
    }
    "aFieldLeavesAtItsEnd" {
        arrowIntent(layout, field("b"), ArrowDirection.Right, atEnd = true) shouldBe ArrowIntent.MoveTo(BlockFocus.Block(BlockId("c")))
    }
    "aSingleLineFieldLeavesOnAVerticalKey" {
        arrowIntent(layout, field("b"), ArrowDirection.Up) shouldBe ArrowIntent.MoveTo(BlockFocus.Block(BlockId("a")))
        arrowIntent(layout, field("b"), ArrowDirection.Down) shouldBe ArrowIntent.MoveTo(BlockFocus.Block(BlockId("c")))
    }
    "anEmptySlotWalksTheHoles" {
        arrowIntent(holes, BlockFocus.Slot(BlockId("o1"), 0), ArrowDirection.Down) shouldBe ArrowIntent.MoveTo(BlockFocus.Slot(BlockId("o2"), 0))
        arrowIntent(holes, BlockFocus.Slot(BlockId("o2"), 0), ArrowDirection.Up) shouldBe ArrowIntent.MoveTo(BlockFocus.Slot(BlockId("o1"), 0))
    }
    "aHorizontalKeyLeavesAHoleToTheBlocks" {
        arrowIntent(holes, BlockFocus.Slot(BlockId("o1"), 0), ArrowDirection.Left) shouldBe ArrowIntent.None
    }
})
