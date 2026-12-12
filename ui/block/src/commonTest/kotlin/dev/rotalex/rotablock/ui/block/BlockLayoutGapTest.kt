package dev.rotalex.rotablock.ui.block

import dev.rotalex.rotablock.core.block.BlockId
import dev.rotalex.rotablock.core.block.SlotCategory
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class BlockLayoutGapTest {
    private val tree = treeOf(
        listOf(
            owner("owner", listOf(leaf("a"), leaf("b"), leaf("c"))),
            leaf("z"),
        ),
    )

    @Test
    fun theGapPushesFollowingSiblingsDown() {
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
        assertEquals(baseOwner.children[0].rect.top, gappedOwner.children[0].rect.top)
        assertEquals(baseOwner.children[1].rect.top + 40f, gappedOwner.children[1].rect.top)
        assertEquals(baseOwner.children[2].rect.top + 40f, gappedOwner.children[2].rect.top)
        assertEquals(baseOwner.rect.height + 40f, gappedOwner.rect.height)
        assertEquals(base.blocks[1].rect.top + 40f, gapped.blocks[1].rect.top)
    }

    @Test
    fun theEndGapGrowsTheOwnerWithoutMovingChildren() {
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
        assertEquals(baseOwner.children[2].rect.top, gappedOwner.children[2].rect.top)
        assertEquals(baseOwner.rect.height + 40f, gappedOwner.rect.height)
    }

    @Test
    fun anEmptySlotTargetOpensNoGap() {
        val empty = treeOf(listOf(owner("empty", emptyList())))
        val base = layoutBlocks(empty, charSizer, testMetrics)
        val gapped = layoutBlocks(
            empty,
            charSizer,
            testMetrics,
            gapTarget = DropTarget(BlockId("empty"), 0, 0),
            gapHeight = 40f,
        )

        assertEquals(base.height, gapped.height)
        assertTrue(gapped.blocks.single().ghost != null)
    }

    @Test
    fun onlyCompatibleEmptySlotsAreHighlighted() {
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

        assertEquals(listOf(BlockId("b")), compatible.map { ghost -> ghost.blockId })
        assertTrue(incompatible.isEmpty())
    }
}
