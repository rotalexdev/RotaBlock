package dev.rotalex.rotablock.ui.block

import dev.rotalex.rotablock.core.block.BlockId
import io.kotest.core.spec.style.StringSpec
import io.kotest.matchers.shouldBe

class BlockSearchSpec : StringSpec({
    val tree = treeOf(
        listOf(
            leaf("path", id = "a"),
            leaf("other", id = "b"),
            leaf("Pathfinder", id = "c"),
        ),
    )
    "searchMatchesLabelsCaseInsensitively" {
        val matches = searchBlocks(tree, "path")

        matches shouldBe listOf(BlockId("a"), BlockId("c"))
    }
    "anEmptyQueryMatchesNothing" {
        (searchBlocks(tree, "").isEmpty()) shouldBe true
        (searchBlocks(tree, "   ").isEmpty()) shouldBe true
    }
    "steppingWrapsAround" {
        val matches = listOf(BlockId("a"), BlockId("b"), BlockId("c"))

        stepMatch(matches, BlockId("a"), forward = true) shouldBe BlockId("b")
        stepMatch(matches, BlockId("a"), forward = false) shouldBe BlockId("c")
        stepMatch(matches, null, forward = true) shouldBe BlockId("a")
        stepMatch(matches, null, forward = false) shouldBe BlockId("c")
        stepMatch(matches, BlockId("missing"), forward = true) shouldBe BlockId("a")
    }
    "noMatchesStepsToNothing" {
        stepMatch(emptyList(), BlockId("a"), forward = true) shouldBe null
    }
})
