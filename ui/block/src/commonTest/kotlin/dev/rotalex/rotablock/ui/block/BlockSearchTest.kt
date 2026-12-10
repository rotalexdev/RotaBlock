package dev.rotalex.rotablock.ui.block

import dev.rotalex.rotablock.core.block.BlockId
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class BlockSearchTest {
    private val tree = treeOf(
        listOf(
            leaf("path", id = "a"),
            leaf("other", id = "b"),
            leaf("Pathfinder", id = "c"),
        ),
    )

    @Test
    fun searchMatchesLabelsCaseInsensitively() {
        val matches = searchBlocks(tree, "path")

        assertEquals(listOf(BlockId("a"), BlockId("c")), matches)
    }

    @Test
    fun anEmptyQueryMatchesNothing() {
        assertTrue(searchBlocks(tree, "").isEmpty())
        assertTrue(searchBlocks(tree, "   ").isEmpty())
    }

    @Test
    fun steppingWrapsAround() {
        val matches = listOf(BlockId("a"), BlockId("b"), BlockId("c"))

        assertEquals(BlockId("b"), stepMatch(matches, BlockId("a"), forward = true))
        assertEquals(BlockId("c"), stepMatch(matches, BlockId("a"), forward = false))
        assertEquals(BlockId("a"), stepMatch(matches, null, forward = true))
        assertEquals(BlockId("c"), stepMatch(matches, null, forward = false))
        assertEquals(BlockId("a"), stepMatch(matches, BlockId("missing"), forward = true))
    }

    @Test
    fun noMatchesStepsToNothing() {
        assertEquals(null, stepMatch(emptyList(), BlockId("a"), forward = true))
    }
}
