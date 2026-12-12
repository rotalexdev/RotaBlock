package dev.rotalex.rotablock.ui.block

import dev.rotalex.rotablock.core.block.BlockId
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertNull

class PageTreeTest {
    @Test
    fun aPageTreeWrapsTheNamedBlockAsItsOnlyTopBlock() {
        val tree = treeOf(
            listOf(
                owner("fn", listOf(leaf("a"), leaf("b"))),
                leaf("z"),
            ),
        )

        val page = subtreeTree(tree, BlockId("fn"))

        assertNotNull(page)
        val top = page.root.slots.single().children
        assertEquals(listOf(BlockId("fn")), top.map { block -> block.id })
        assertEquals(tree.version, page.version)
        assertEquals(tree.language, page.language)
    }

    @Test
    fun aPageLaysOutAsTheBlockWithItsMouth() {
        val tree = treeOf(listOf(owner("fn", listOf(leaf("a"), leaf("b")))))
        val page = subtreeTree(tree, BlockId("fn"))
        assertNotNull(page)

        val placed = layoutBlocks(page, charSizer, testMetrics).blocks.single()

        assertEquals(BlockId("fn"), placed.block.id)
        assertEquals(2, placed.children.size)
    }

    @Test
    fun anUnknownBlockHasNoPage() {
        val tree = treeOf(listOf(leaf("a")))

        assertNull(subtreeTree(tree, BlockId("missing")))
    }
}
