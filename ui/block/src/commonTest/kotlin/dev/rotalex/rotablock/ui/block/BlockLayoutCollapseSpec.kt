package dev.rotalex.rotablock.ui.block

import dev.rotalex.rotablock.core.block.BlockId
import dev.rotalex.rotablock.core.block.BlockTree
import dev.rotalex.rotablock.core.block.SlotCategory
import dev.rotalex.rotablock.core.language.LanguageId
import dev.rotalex.rotablock.core.language.NodeKind
import io.kotest.core.spec.style.StringSpec
import io.kotest.matchers.shouldBe

class BlockLayoutCollapseSpec : StringSpec({
    "aCollapsedBlockShowsOnlyItsOpeningBar" {
        val owner = owner("owner", listOf(leaf("a"), leaf("b")))
        val expanded = layoutBlocks(treeOf(listOf(owner)), charSizer, testMetrics)
        val collapsed = layoutBlocks(treeOf(listOf(owner)), charSizer, testMetrics, setOf(BlockId("owner")))

        val block = collapsed.blocks.single()
        (block.children.isEmpty()) shouldBe true
        block.tokens.first().text shouldBe "do"
        (block.tokens.any { token -> token.text == "…" }) shouldBe true
        (collapsed.height < expanded.height) shouldBe true
    }
    "aLabeledRootRendersAsAStaticHat" {
        val root = withParts(
            id = "root",
            parts = listOf(
                dev.rotalex.rotablock.core.block.BlockPart.Slot(
                    slotOf(SlotCategory.OPAQUE, listOf(leaf("a")), multiple = true),
                ),
            ),
            kind = NodeKind.ROOT.id,
            category = SlotCategory.DECLARATION,
            label = "Java file",
        )
        val tree = BlockTree(root, 1L, LanguageId("test"))

        val block = layoutBlocks(tree, charSizer, testMetrics).blocks.single()

        block.tokens.first().text shouldBe "Java file"
        block.children.size shouldBe 1
    }
    "anUncollapsedBlockKeepsItsMouth" {
        val owner = owner("owner", listOf(leaf("a"), leaf("b")))

        val block = layoutBlocks(treeOf(listOf(owner)), charSizer, testMetrics).blocks.single()

        block.children.size shouldBe 2
        (block.tokens.none { token -> token.text == "…" }) shouldBe true
    }
})
