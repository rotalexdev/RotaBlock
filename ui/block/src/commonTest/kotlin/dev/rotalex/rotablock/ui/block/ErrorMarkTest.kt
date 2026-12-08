package dev.rotalex.rotablock.ui.block

import dev.rotalex.rotablock.core.block.BlockField
import dev.rotalex.rotablock.core.block.BlockId
import dev.rotalex.rotablock.core.block.BlockNode
import dev.rotalex.rotablock.core.block.BlockPart
import dev.rotalex.rotablock.core.block.SlotCategory
import dev.rotalex.rotablock.core.block.ValueKind
import dev.rotalex.rotablock.core.language.NodeKind
import dev.rotalex.rotablock.core.language.TextRange
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class ErrorMarkTest {
    private fun errorBlock(isError: Boolean): BlockNode {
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

    @Test
    fun anErrorBlockReadsAsAnErrorToAScreenReader() {
        assertEquals("opaque block, error", blockLabel(errorBlock(isError = true)))
    }

    @Test
    fun aBlockThatIsNotAnErrorKeepsItsPlainLabel() {
        assertEquals("opaque block", blockLabel(errorBlock(isError = false)))
    }

    @Test
    fun anErrorBlockIsPaintedWithTheErrorColour() {
        val palette = BlockPalette()

        assertEquals(palette.error, palette.fill(SlotCategory.OPAQUE, ValueKind.UNKNOWN, isError = true))
        assertEquals(
            palette.fill(SlotCategory.OPAQUE, ValueKind.UNKNOWN),
            palette.fill(SlotCategory.OPAQUE, ValueKind.UNKNOWN, isError = false),
        )
    }

    @Test
    fun theLayoutCarriesTheErrorFlagToThePainter() {
        val layout = layoutBlocks(treeOf(listOf(errorBlock(isError = true))), charSizer)

        assertTrue(layout.blocks.single().isError)
    }
}
