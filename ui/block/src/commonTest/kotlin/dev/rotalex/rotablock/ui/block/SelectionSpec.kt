package dev.rotalex.rotablock.ui.block

import dev.rotalex.rotablock.core.block.BlockField
import dev.rotalex.rotablock.core.block.BlockId
import dev.rotalex.rotablock.core.block.BlockNode
import dev.rotalex.rotablock.core.block.BlockPart
import dev.rotalex.rotablock.core.block.BlockSlot
import dev.rotalex.rotablock.core.block.SlotCategory
import dev.rotalex.rotablock.core.block.ValueKind
import dev.rotalex.rotablock.core.language.NodeKind
import dev.rotalex.rotablock.core.language.TextRange
import io.kotest.core.spec.style.StringSpec
import io.kotest.matchers.shouldBe

class SelectionSpec : StringSpec({






    fun ranged(id: String, from: Int, to: Int): BlockNode {
        val range = TextRange(from, to)
        return BlockNode(
            id = BlockId(id),
            kind = NodeKind("test.leaf"),
            category = SlotCategory.EXPRESSION,
            anchor = null,
            range = range,
            parts = listOf(BlockPart.Field(BlockField("text", "x", editable = true, range = range))),
        )
    }

    fun container(id: String, from: Int, to: Int, children: List<BlockNode>): BlockNode = BlockNode(
        id = BlockId(id),
        kind = NodeKind("test.statement"),
        category = SlotCategory.STATEMENT,
        anchor = null,
        range = TextRange(from, to),
        parts = listOf(
            BlockPart.Field(BlockField.chrome("syntax", "do")),
            BlockPart.Slot(
                BlockSlot(
                    category = SlotCategory.STATEMENT,
                    children = children,
                    multiple = true,
                    range = null,
                    valueKind = ValueKind.UNKNOWN,
                ),
            ),
        ),
    )
    "aSelectionListsOnlyTheBlocksWhoseTextItCovers" {
        val layout = layoutBlocks(
            treeOf(listOf(ranged("first", 0, 3), ranged("second", 4, 7))),
            charSizer,
            testMetrics,
        )

        blocksInSelection(layout, TextRange(0, 3)) shouldBe listOf(BlockId("first"))
        blocksInSelection(layout, TextRange(4, 7)) shouldBe listOf(BlockId("second"))
    }
    "aCollapsedSelectionSelectsNothing" {
        val layout = layoutBlocks(treeOf(listOf(ranged("first", 0, 3))), charSizer, testMetrics)

        blocksInSelection(layout, TextRange(1, 1)) shouldBe emptyList<BlockId>()
    }
    "aCoveredContainerIsListedInsteadOfItsChildren" {
        val layout = layoutBlocks(
            treeOf(listOf(container("outer", 0, 7, listOf(ranged("inner", 1, 3))))),
            charSizer,
            testMetrics,
        )

        blocksInSelection(layout, TextRange(0, 7)) shouldBe listOf(BlockId("outer"))
    }
})
