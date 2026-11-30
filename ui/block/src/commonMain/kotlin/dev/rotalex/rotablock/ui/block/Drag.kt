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
 * @property index the position inside that slot, counted from zero.
 */
data class DropTarget(val ownerId: BlockId, val slotIndex: Int, val index: Int)

/**
 * The slot position [point] names, or `null` when it names none.
 *
 * The point names the deepest block it falls in, and that block names its own position in its parent: a drop
 * takes the place of the block it lands on.
 */
fun dropTargetAt(layout: BlockLayout, tree: BlockTree, point: Offset): DropTarget? {
    val hit = focusAt(layout, point)?.id ?: return null
    return targetFor(tree, hit)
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

private fun contains(block: BlockNode, id: BlockId): Boolean =
    block.id == id || block.slots.any { slot -> slot.children.any { child -> contains(child, id) } }
