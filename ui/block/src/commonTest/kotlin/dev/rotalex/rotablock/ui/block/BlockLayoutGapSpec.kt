package dev.rotalex.rotablock.ui.block

import dev.rotalex.rotablock.core.block.BlockId
import dev.rotalex.rotablock.core.block.SlotCategory
import io.kotest.core.spec.style.StringSpec
import io.kotest.matchers.shouldBe

class BlockLayoutGapSpec : StringSpec({
    val tree = treeOf(
        listOf(
            owner("owner", listOf(leaf("a"), leaf("b"), leaf("c"))),
            leaf("z"),
        ),
    )
    "theGapPushesFollowingSiblingsDown" {
        val base = layoutBlocks(tree, charSizer, testMetrics)
        val gapped = layoutBlocks(
            tree,
            charSizer,
            testMetrics,
            gapTarget = DropTarget(BlockId("owner"), 0, 1),
            gapHeight = 40f,
        )

        val baseOwner = base.blocks.first()
        val gappedOwner = gapped.blocks.first()
        gappedOwner.children[0].rect.top shouldBe baseOwner.children[0].rect.top
        gappedOwner.children[1].rect.top shouldBe baseOwner.children[1].rect.top + 40f
        gappedOwner.children[2].rect.top shouldBe baseOwner.children[2].rect.top + 40f
        gappedOwner.rect.height shouldBe baseOwner.rect.height + 40f
        gapped.blocks[1].rect.top shouldBe base.blocks[1].rect.top + 40f
    }
    "theEndGapGrowsTheOwnerWithoutMovingChildren" {
        val base = layoutBlocks(tree, charSizer, testMetrics)
        val gapped = layoutBlocks(
            tree,
            charSizer,
            testMetrics,
            gapTarget = DropTarget(BlockId("owner"), 0, 3),
            gapHeight = 40f,
        )

        val baseOwner = base.blocks.first()
        val gappedOwner = gapped.blocks.first()
        gappedOwner.children[2].rect.top shouldBe baseOwner.children[2].rect.top
        gappedOwner.rect.height shouldBe baseOwner.rect.height + 40f
    }
    "anEmptySlotTargetOpensNoGap" {
        val empty = treeOf(listOf(owner("empty", emptyList())))
        val base = layoutBlocks(empty, charSizer, testMetrics)
        val gapped = layoutBlocks(
            empty,
            charSizer,
            testMetrics,
            gapTarget = DropTarget(BlockId("empty"), 0, 0),
            gapHeight = 40f,
        )

        gapped.height shouldBe base.height
        (gapped.blocks.single().ghost != null) shouldBe true
    }
    "onlyCompatibleEmptySlotsAreHighlighted" {
        val statement = treeOf(
            listOf(
                owner("a", listOf(leaf("x", category = SlotCategory.STATEMENT))),
                owner("b", emptyList()),
                leaf("y"),
            ),
        )
        val layout = layoutBlocks(statement, charSizer, testMetrics)

        val compatible = compatibleGhosts(layout) { ghost ->
            ghostAccepts(statement, ghost, BlockId("x"))
        }
        val incompatible = compatibleGhosts(layout) { ghost ->
            ghostAccepts(statement, ghost, BlockId("y"))
        }

        (compatible.map { ghost -> ghost.blockId }) shouldBe listOf(BlockId("b"))
        (incompatible.isEmpty()) shouldBe true
    }
})
