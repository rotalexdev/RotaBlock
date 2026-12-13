package dev.rotalex.rotablock.ui.block

import dev.rotalex.rotablock.core.block.BlockId
import io.kotest.core.spec.style.StringSpec
import io.kotest.matchers.shouldBe
import io.kotest.matchers.shouldNotBe

class PageTreeSpec : StringSpec({
    "aPageTreeWrapsTheNamedBlockAsItsOnlyTopBlock" {
        val tree = treeOf(
            listOf(
                owner("fn", listOf(leaf("a"), leaf("b"))),
                leaf("z"),
            ),
        )

        val page = subtreeTree(tree, BlockId("fn"))

        page shouldNotBe null
        val top = page.root.slots.single().children
        (top.map { block -> block.id }) shouldBe listOf(BlockId("fn"))
        page.version shouldBe tree.version
        page.language shouldBe tree.language
    }
    "aPageLaysOutAsTheBlockWithItsMouth" {
        val tree = treeOf(listOf(owner("fn", listOf(leaf("a"), leaf("b")))))
        val page = subtreeTree(tree, BlockId("fn"))
        page shouldNotBe null

        val placed = layoutBlocks(page, charSizer, testMetrics).blocks.single()

        placed.block.id shouldBe BlockId("fn")
        placed.children.size shouldBe 2
    }
    "anUnknownBlockHasNoPage" {
        val tree = treeOf(listOf(leaf("a")))

        subtreeTree(tree, BlockId("missing")) shouldBe null
    }
})
