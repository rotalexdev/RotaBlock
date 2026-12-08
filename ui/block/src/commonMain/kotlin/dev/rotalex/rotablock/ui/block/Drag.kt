package dev.rotalex.rotablock.ui.block

import androidx.compose.ui.geometry.Offset
import dev.rotalex.rotablock.core.block.BlockEdit
import dev.rotalex.rotablock.core.block.BlockId
import dev.rotalex.rotablock.core.block.BlockNode
import dev.rotalex.rotablock.core.block.BlockRef
import dev.rotalex.rotablock.core.block.BlockTree
import dev.rotalex.rotablock.core.block.SlotRef

/**
 * Where a drop would place a block: the slot [ownerId] opens at [slotIndex], before the child at [index].
 *
 * @property ownerId the block that opens the slot.
 * @property slotIndex which of the owner's slots, counted from zero.
 * @property index the position inside that slot, counted from zero. Equal to the slot's child count means
 * after the last child.
 */
data class DropTarget(val ownerId: BlockId, val slotIndex: Int, val index: Int)

/**
 * The slot position [point] names, or `null` when it names none.
 *
 * Three readings, in order. A point on a ghost names the empty slot that ghost stands for, so the first
 * member of an empty container is a drop away. A point inside the mouth of a block that opens one list slot
 * names a position in that list, counted from the children above the point, so a list can be appended to and
 * filled. Any other point names the block it falls in, and that block names its own position in its parent,
 * so a drop takes the place of the block it lands on.
 *
 * @param metrics the geometry the layout was measured with, which gives the mouth its indent.
 */
fun dropTargetAt(
    layout: BlockLayout,
    tree: BlockTree,
    point: Offset,
    metrics: BlockMetrics = BlockMetrics(),
): DropTarget? {
    val block = deepestAt(layout.blocks, point) ?: return null
    block.ghost?.takeIf { ghost -> ghost.rect.contains(point) }?.let { ghost ->
        return DropTarget(ghost.blockId, ghost.slotIndex, 0)
    }
    insertionAt(block, point, metrics)?.let { return it }
    return positionAt(block, tree, point)
}

/**
 * The position a point on [block] names: its own, or the one after it when the point sits on its lower half.
 *
 * Without the half the only place a block could be dropped was where it already was, because taking the
 * place of the next sibling inserts before it and so changes nothing.
 */
private fun positionAt(block: PlacedBlock, tree: BlockTree, point: Offset): DropTarget? {
    val target = targetFor(tree, block.block.id) ?: return null
    if (point.y <= block.rect.center.y) return target
    return DropTarget(target.ownerId, target.slotIndex, target.index + 1)
}

/** The position [id] occupies inside [tree], or `null` for the root, which no slot holds. */
fun targetFor(tree: BlockTree, id: BlockId): DropTarget? {
    var found: DropTarget? = null
    fun visit(owner: BlockNode) {
        owner.slots.forEachIndexed { slotIndex, slot ->
            slot.children.forEachIndexed { index, child ->
                if (child.id == id) {
                    found = DropTarget(owner.id, slotIndex, index)
                } else {
                    visit(child)
                }
            }
        }
    }
    visit(tree.root)
    return found
}

/**
 * Whether the slot [target] names accepts [dragged].
 *
 * A drop is refused when the slot is singular, when the categories differ (`I-9`), when the block would land
 * back where it already is, and when the target sits inside the dragged block, which no move can express.
 */
fun acceptsDrop(tree: BlockTree, target: DropTarget, dragged: BlockId): Boolean {
    val owner = tree.block(target.ownerId) ?: return false
    val slot = owner.slots.getOrNull(target.slotIndex) ?: return false
    if (!slot.multiple) return false
    val block = tree.block(dragged) ?: return false
    if (slot.category != block.category) return false
    if (targetFor(tree, dragged) == target) return false
    return !contains(block, target.ownerId)
}

/** The single edit a drop emits. */
fun moveFor(target: DropTarget, dragged: BlockId): BlockEdit.Move =
    BlockEdit.Move(BlockRef(dragged), SlotRef(BlockRef(target.ownerId), target.slotIndex, target.index))

private fun insertionAt(block: PlacedBlock, point: Offset, metrics: BlockMetrics): DropTarget? {
    val slot = block.block.slots.singleOrNull() ?: return null
    if (!slot.multiple) return null
    val top = block.rect.top + block.openHeight
    if (block.rect.bottom <= top) return null
    if (point.y < top) return null
    if (point.x < block.rect.left + metrics.mouthIndent) return null
    val index = block.children.count { child -> child.rect.center.y <= point.y }
    return DropTarget(block.block.id, 0, index)
}

private fun contains(block: BlockNode, id: BlockId): Boolean =
    block.id == id || block.slots.any { slot -> slot.children.any { child -> contains(child, id) } }
