package dev.rotalex.rotablock.ui.block

import dev.rotalex.rotablock.core.block.BlockId
import dev.rotalex.rotablock.core.block.SlotCategory
import io.kotest.core.spec.style.StringSpec
import io.kotest.matchers.shouldBe

class KeyboardMoveSpec : StringSpec({
    val first = leaf("a", id = "a", category = SlotCategory.STATEMENT)
    val second = leaf("bbbb", id = "b", category = SlotCategory.STATEMENT)
    val outer = owner("outer", listOf(first, second), slotCategory = SlotCategory.STATEMENT)
    val tree = treeOf(listOf(outer))
    val layout = layoutBlocks(tree, charSizer, testMetrics)
    "liftNamesTheFocusedBlock" {
        liftIntent(BlockFocus.Block(BlockId("a"))) shouldBe LiftIntent.LiftBlock(BlockId("a"))
        liftIntent(BlockFocus.Field(BlockId("a"), 0)) shouldBe LiftIntent.LiftBlock(BlockId("a"))
        liftIntent(BlockFocus.Slot(BlockId("outer"), 0)) shouldBe LiftIntent.None
        liftIntent(null) shouldBe LiftIntent.None
    }
    "legalTargetsExcludeTheBlocksOwnPlaceAndSingularSlots" {
        val targets = legalDropTargets(layout, tree, BlockId("a"))

        (DropTarget(BlockId("outer"), 0, 1) in targets) shouldBe true
        (DropTarget(BlockId("outer"), 0, 2) in targets) shouldBe true
        (DropTarget(BlockId("outer"), 0, 0) !in targets) shouldBe true
    }
    "legalTargetsRefuseAnotherCategory" {
        val expression = leaf("1", id = "1", category = SlotCategory.EXPRESSION)
        val mixed = treeOf(listOf(expression, outer))
        val mixedLayout = layoutBlocks(mixed, charSizer, testMetrics)

        val targets = legalDropTargets(mixedLayout, mixed, BlockId("1"))

        (targets.none { target -> target.ownerId == BlockId("outer") }) shouldBe true
    }
    "steppingWrapsAroundTheLegalPlaces" {
        val targets = legalDropTargets(layout, tree, BlockId("a"))
        val firstLegal = targets.first()

        stepDropTarget(targets, firstLegal, forward = true) shouldBe targets[1]
        stepDropTarget(targets, firstLegal, forward = false) shouldBe targets.last()
        stepDropTarget(targets, null, forward = true) shouldBe firstLegal
    }
})
