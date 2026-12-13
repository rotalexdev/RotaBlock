package dev.rotalex.rotablock.ui.block

import androidx.compose.ui.geometry.Offset
import dev.rotalex.rotablock.core.block.BlockId
import io.kotest.core.spec.style.StringSpec
import io.kotest.matchers.shouldBe

class EditingInputSpec : StringSpec({
    "theInputFollowsTheDraggedSubtree" {
        val layout = layoutBlocks(
            treeOf(listOf(owner("owner", listOf(leaf("a"), leaf("b"))))),
            charSizer,
            testMetrics,
        )
        val offset = Offset(30f, 40f)
        val dragged = listOf(layout.blocks.single())

        inputDragOffset(dragged, BlockId("owner"), offset) shouldBe offset
        inputDragOffset(dragged, BlockId("a"), offset) shouldBe offset
        inputDragOffset(dragged, BlockId("b"), offset) shouldBe offset
    }
    "theInputStaysPutOutsideTheDraggedSubtree" {
        val layout = layoutBlocks(
            treeOf(listOf(owner("owner", listOf(leaf("a"))), leaf("z"))),
            charSizer,
            testMetrics,
        )
        val offset = Offset(30f, 40f)
        val dragged = listOf(layout.blocks.first())

        inputDragOffset(dragged, BlockId("z"), offset) shouldBe Offset.Zero
        inputDragOffset(dragged, BlockId("a"), Offset.Zero) shouldBe Offset.Zero
        inputDragOffset(emptyList(), BlockId("a"), offset) shouldBe Offset.Zero
    }
    "theInputFollowsARangeMemberOnly" {
        val layout = layoutBlocks(
            treeOf(listOf(owner("owner", listOf(leaf("a"), leaf("b"), leaf("c"))))),
            charSizer,
            testMetrics,
        )
        val range = layout.blocks.single().children.subList(0, 2)
        val offset = Offset(30f, 40f)

        inputDragOffset(range, BlockId("b"), offset) shouldBe offset
        inputDragOffset(range, BlockId("c"), offset) shouldBe Offset.Zero
    }
    "theSlotInputOpensOnlyForAnExplicitEdit" {
        val slot = BlockFocus.Slot(BlockId("owner"), 0)

        (slotInputVisible(null, slot, hasGhost = true)) shouldBe false
        (slotInputVisible(slot, slot, hasGhost = true)) shouldBe true
        (slotInputVisible(BlockFocus.Slot(BlockId("owner"), 1), slot, hasGhost = true)) shouldBe false
        (slotInputVisible(slot, slot, hasGhost = false)) shouldBe false
        (slotInputVisible(slot, null, hasGhost = true)) shouldBe false
    }
})
