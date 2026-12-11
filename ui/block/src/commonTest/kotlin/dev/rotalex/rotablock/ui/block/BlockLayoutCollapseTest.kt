package dev.rotalex.rotablock.ui.block

import dev.rotalex.rotablock.core.block.BlockId
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class BlockLayoutCollapseTest {
    @Test
    fun aCollapsedBlockShowsOnlyItsOpeningBar() {
        val owner = owner("owner", listOf(leaf("a"), leaf("b")))
        val expanded = layoutBlocks(treeOf(listOf(owner)), charSizer, testMetrics)
        val collapsed = layoutBlocks(treeOf(listOf(owner)), charSizer, testMetrics, setOf(BlockId("owner")))

        val block = collapsed.blocks.single()
        assertTrue(block.children.isEmpty())
        assertEquals("do", block.tokens.first().text)
        assertTrue(block.tokens.any { token -> token.text == "…" })
        assertTrue(collapsed.height < expanded.height)
    }

    @Test
    fun anUncollapsedBlockKeepsItsMouth() {
        val owner = owner("owner", listOf(leaf("a"), leaf("b")))

        val block = layoutBlocks(treeOf(listOf(owner)), charSizer, testMetrics).blocks.single()

        assertEquals(2, block.children.size)
        assertTrue(block.tokens.none { token -> token.text == "…" })
    }
}
