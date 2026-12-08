package dev.rotalex.rotablock.ui.block

import dev.rotalex.rotablock.core.block.BlockId
import dev.rotalex.rotablock.core.language.TextRange

/**
 * The blocks [selection] covers, outermost first.
 *
 * A selection is a range of document offsets, never a set of block ids: an offset means the same text after a
 * reprojection, while a block id may change. A block whose ancestor is already covered is not listed again,
 * because the ancestor's range covers the same text and is drawn over it.
 */
fun blocksInSelection(layout: BlockLayout, selection: TextRange): List<BlockId> {
    val covered = mutableListOf<BlockId>()
    fun visit(block: PlacedBlock) {
        val range = block.block.range
        if (range.start >= selection.start && range.end <= selection.end && range.end > range.start) {
            covered += block.block.id
        } else {
            block.children.forEach(::visit)
        }
    }
    layout.blocks.forEach(::visit)
    return covered
}
