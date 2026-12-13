package dev.rotalex.rotablock.ui.block

import dev.rotalex.rotablock.core.block.BlockField
import dev.rotalex.rotablock.core.block.BlockId
import dev.rotalex.rotablock.core.block.BlockPart
import dev.rotalex.rotablock.core.language.TextRange
import io.kotest.core.spec.style.StringSpec
import io.kotest.matchers.shouldBe

class VariableBlocksSpec : StringSpec({
    "variableBlocksInDocumentOrderAcrossNesting" {
        val first = leaf("a", id = "a", variable = true)
        val plain = leaf("b", id = "b")
        val second = leaf("c", id = "c", variable = true)
        val tree = treeOf(listOf(owner("outer", listOf(first, plain, owner("inner", listOf(second))))))

        variableBlocks(tree.root).map { block -> block.id } shouldBe listOf(BlockId("a"), BlockId("c"))
    }

    "variableLabelReadsTheNameField" {
        val range = TextRange(0, 5)
        val block = withParts(
            "decl",
            listOf(
                BlockPart.Field(BlockField(role = "type", text = "Int", editable = true, range = range)),
                BlockPart.Field(BlockField(role = "name", text = "count", editable = true, range = range)),
            ),
        )

        variableLabel(block) shouldBe "count"
    }

    "variableLabelFallsBackToTheDisplayLabel" {
        val block = leaf("hello", id = "v", variable = true)

        variableLabel(block) shouldBe "hello"
    }
})
