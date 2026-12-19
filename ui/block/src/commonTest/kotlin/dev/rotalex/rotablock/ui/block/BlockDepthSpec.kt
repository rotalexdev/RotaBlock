package dev.rotalex.rotablock.ui.block

import androidx.compose.ui.graphics.Color
import dev.rotalex.rotablock.core.block.BlockField
import dev.rotalex.rotablock.core.block.BlockPart
import dev.rotalex.rotablock.core.block.SlotCategory
import dev.rotalex.rotablock.core.block.ValueKind
import io.kotest.core.spec.style.StringSpec
import io.kotest.matchers.shouldBe

class BlockDepthSpec : StringSpec({
    "aStatementInAMouthStaysAtDepthZero" {
        val inner = owner("inner", listOf(leaf("abcd", id = "child")))
        val layout = layoutBlocks(treeOf(listOf(owner("statement", listOf(inner)))), charSizer, testMetrics)

        val block = layout.blocks.single()
        block.depth shouldBe 0
        block.children.single().depth shouldBe 0
    }
    "aValueInAStatementSocketStaysAtDepthZero" {
        val inner = owner("inner", listOf(leaf("y", id = "y")))
        val layout = layoutBlocks(treeOf(listOf(owner("call", listOf(inner), multiple = false))), charSizer, testMetrics)

        layout.blocks.single().children.single().depth shouldBe 0
    }
    "aValueInAReporterSocketDeepensByOne" {
        val inner = owner("inner", listOf(leaf("y", id = "y")))
        val reporter = withParts(
            "sum",
            listOf(
                BlockPart.Field(BlockField.chrome("syntax", "+")),
                BlockPart.Slot(slotOf(SlotCategory.EXPRESSION, listOf(inner), multiple = false)),
            ),
            category = SlotCategory.EXPRESSION,
            valueKind = ValueKind.NUMBER,
        )
        val layout = layoutBlocks(treeOf(listOf(reporter)), charSizer, testMetrics)

        val block = layout.blocks.single()
        block.depth shouldBe 0
        block.children.single().depth shouldBe 1
    }
    "aLambdaBodyInAReporterSocketStaysAtDepthZero" {
        val body = owner("body", listOf(leaf("value", id = "value")), kind = "test.lambda_literal")
        val reporter = withParts(
            "call",
            listOf(
                BlockPart.Field(BlockField.chrome("syntax", "map")),
                BlockPart.Slot(slotOf(SlotCategory.EXPRESSION, listOf(body), multiple = false)),
            ),
            category = SlotCategory.EXPRESSION,
            valueKind = ValueKind.NUMBER,
        )
        val layout = layoutBlocks(treeOf(listOf(reporter)), charSizer, testMetrics)

        layout.blocks.single().children.single().depth shouldBe 0
    }
    "deepenedDarkensPerLevelAndCapsAtThree" {
        val palette = BlockPalette()
        val base = Color(0xFF808080)

        palette.deepened(base, 0) shouldBe base
        (palette.deepened(base, 1).red < base.red) shouldBe true
        (palette.deepened(base, 2).red < palette.deepened(base, 1).red) shouldBe true
        palette.deepened(base, 9) shouldBe palette.deepened(base, 3)
    }
})
