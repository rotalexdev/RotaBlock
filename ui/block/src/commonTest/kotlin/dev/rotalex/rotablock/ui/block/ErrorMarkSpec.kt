package dev.rotalex.rotablock.ui.block

import dev.rotalex.rotablock.core.block.BlockField
import dev.rotalex.rotablock.core.block.BlockId
import dev.rotalex.rotablock.core.block.BlockNode
import dev.rotalex.rotablock.core.block.BlockPart
import dev.rotalex.rotablock.core.block.SlotCategory
import dev.rotalex.rotablock.core.block.ValueKind
import dev.rotalex.rotablock.core.language.NodeKind
import dev.rotalex.rotablock.core.language.TextRange
import io.kotest.core.spec.style.StringSpec
import io.kotest.matchers.shouldBe

class ErrorMarkSpec : StringSpec({
    fun errorBlock(isError: Boolean): BlockNode {
        val range = TextRange(0, 2)
        return BlockNode(
            id = BlockId("error#0"),
            kind = NodeKind.ERROR,
            category = SlotCategory.OPAQUE,
            anchor = null,
            range = range,
            parts = listOf(BlockPart.Field(BlockField(role = "text", text = "??", editable = true, range = range))),
            isError = isError,
        )
    }
    "anErrorBlockReadsAsAnErrorToAScreenReader" {
        blockLabel(errorBlock(isError = true)) shouldBe "opaque block, error"
    }
    "aBlockThatIsNotAnErrorKeepsItsPlainLabel" {
        blockLabel(errorBlock(isError = false)) shouldBe "opaque block"
    }
    "anErrorBlockIsPaintedWithTheErrorColour" {
        val palette = BlockPalette()

        palette.fill(SlotCategory.OPAQUE, ValueKind.UNKNOWN, isError = true) shouldBe palette.error
        palette.fill(SlotCategory.OPAQUE, ValueKind.UNKNOWN, isError = false) shouldBe palette.fill(SlotCategory.OPAQUE, ValueKind.UNKNOWN)
    }
    "theLayoutCarriesTheErrorFlagToThePainter" {
        val layout = layoutBlocks(treeOf(listOf(errorBlock(isError = true))), charSizer)

        (layout.blocks.single().isError) shouldBe true
    }
})
