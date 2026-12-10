package dev.rotalex.rotablock.ui.block

import dev.rotalex.rotablock.core.block.BlockId
import dev.rotalex.rotablock.core.block.BlockNode
import dev.rotalex.rotablock.core.block.BlockTree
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

/**
 * The consecutive siblings of one multiple slot that [selection] covers completely, in document order.
 *
 * A selection only becomes a range when it holds whole siblings of a single list slot: the covered
 * blocks must share an owner and a slot, be consecutive with nothing between them, and sit in a slot
 * that holds several children. The selection must touch at least one edge of the run it covers,
 * because separators between siblings belong to neither block's range. Anything else — a partial
 * block, two slots, a single-child slot — is not a range and offers no range action.
 */
fun siblingRange(tree: BlockTree, selection: TextRange): Pair<BlockId, Int>? {
    var found: Pair<BlockId, Int>? = null
    fun visit(owner: BlockNode) {
        owner.slots.forEachIndexed { slotIndex, slot ->
            if (slot.multiple) {
                val covered = slot.children.filter { child ->
                    child.range.start >= selection.start && child.range.end <= selection.end
                }
                if (covered.isNotEmpty()) {
                    val contiguous = covered.zipWithNext().all { (a, b) ->
                        slot.children.indexOf(b) == slot.children.indexOf(a) + 1
                    }
                    val touchesEdges = covered.first().range.start == selection.start ||
                        covered.last().range.end == selection.end
                    if (contiguous && touchesEdges && found == null) {
                        found = owner.id to covered.size
                    }
                }
            }
            slot.children.forEach(::visit)
        }
    }
    visit(tree.root)
    return found
}

/**
 * The selection that extends [selection] by one sibling in [forward] direction, or `null` when the
 * extension would leave the slot.
 *
 * Without a selection the anchor is [anchor]'s own block. The selection always stays exact: from the
 * end of the first covered sibling to the end of the last (or the mirrored start when shrinking
 * backwards is not modelled yet: extension only grows here).
 */
fun extendedSelection(tree: BlockTree, selection: TextRange?, anchor: BlockId, forward: Boolean): TextRange? {
    var ownerNode: BlockNode? = null
    var slotIndexOf = -1
    var indexOf = -1
    fun visit(node: BlockNode) {
        node.slots.forEachIndexed { slotIndex, slot ->
            slot.children.forEachIndexed { index, child ->
                if (child.id == anchor) {
                    ownerNode = node
                    slotIndexOf = slotIndex
                    indexOf = index
                }
                visit(child)
            }
        }
    }
    visit(tree.root)
    val owner = ownerNode ?: return null
    val slot = owner.slots.getOrNull(slotIndexOf) ?: return null
    if (!slot.multiple) return null
    val current = selection?.let { range ->
        slot.children.filter { child ->
            child.range.start >= range.start && child.range.end <= range.end
        }
    } ?: listOf(slot.children.getOrNull(indexOf) ?: return null)
    if (current.isEmpty()) return null
    val first = current.first()
    val last = current.last()
    val nextIndex = if (forward) slot.children.indexOf(last) + 1 else slot.children.indexOf(first) - 1
    if (nextIndex !in slot.children.indices) return null
    val extended = if (forward) {
        TextRange(first.range.start, slot.children[nextIndex].range.end)
    } else {
        TextRange(slot.children[nextIndex].range.start, last.range.end)
    }
    return extended
}
