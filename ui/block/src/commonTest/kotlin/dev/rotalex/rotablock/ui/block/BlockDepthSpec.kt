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
        val inner = withParts(
            "inner",
            listOf(BlockPart.Slot(slotOf(SlotCategory.EXPRESSION, listOf(leaf("y"))))),
            category = SlotCategory.EXPRESSION,
            valueKind = ValueKind.NUMBER,
        )
        val layout = layoutBlocks(treeOf(listOf(owner("call", listOf(inner), multiple = false))), charSizer, testMetrics)

        layout.blocks.single().children.single().depth shouldBe 0
    }
    "aValueInAReporterSocketDeepensByOne" {
        val inner = withParts(
            "inner",
            listOf(BlockPart.Slot(slotOf(SlotCategory.EXPRESSION, listOf(leaf("y"))))),
            category = SlotCategory.EXPRESSION,
            valueKind = ValueKind.NUMBER,
        )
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
    "deepenedDarkensPerLevelAndCapsAtThree" {
        val palette = BlockPalette()
        val base = Color(0xFF808080)

        palette.deepened(base, 0) shouldBe base
        (palette.deepened(base, 1).red < base.red) shouldBe true
        (palette.deepened(base, 2).red < palette.deepened(base, 1).red) shouldBe true
        palette.deepened(base, 9) shouldBe palette.deepened(base, 3)
    }
})
