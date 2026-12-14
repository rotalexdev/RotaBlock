package dev.rotalex.rotablock.ui.block

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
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
    val block = deepestAt(layout.blocks, point)
    if (block != null) {
        block.ghost?.takeIf { ghost -> ghost.rect.contains(point) }?.let { ghost ->
            return DropTarget(ghost.blockId, ghost.slotIndex, 0)
        }
        insertionAt(block, point, metrics)?.let { return it }
        return positionAt(block, tree, point)
    }
    return nearestTarget(layout, tree, point, metrics)
}

/**
 * The drop target a point outside every block names: the nearest sensible slot position.
 *
 * A drag that leaves the blocks behind — the pointer carried over the paper, or down to the trashcan —
 * must never lose its target, or the drag dies the moment it crosses empty canvas. Every slot position of
 * every block not inside the dragged subtree is a candidate, scored by the distance from the point to the
 * place the drop would land: the child's own rect, or the owner's mouth when the slot is empty. The
 * nearest candidate wins, so carrying a block across the canvas retargets it continuously.
 */
private fun nearestTarget(layout: BlockLayout, tree: BlockTree, point: Offset, metrics: BlockMetrics): DropTarget? {
    var best: DropTarget? = null
    var bestDistance = Float.MAX_VALUE
    fun consider(target: DropTarget, anchor: Offset) {
        val dx = point.x - anchor.x
        val dy = point.y - anchor.y
        val distance = dx * dx + dy * dy
        if (distance < bestDistance) {
            bestDistance = distance
            best = target
        }
    }
    fun visit(placed: PlacedBlock) {
        val block = tree.block(placed.block.id) ?: return
        var cursor = 0
        block.slots.forEachIndexed { slotIndex, slot ->
            if (slot.multiple) {
                val placedChildren = (0 until slot.children.size).mapNotNull { placed.children.getOrNull(cursor + it) }
                if (placedChildren.isEmpty()) {
                    val anchor = placed.ghost?.rect?.center ?: Offset(
                        placed.rect.left + metrics.mouthIndent,
                        placed.rect.top + placed.openHeight + metrics.chipHeight / 2f,
                    )
                    consider(DropTarget(block.id, slotIndex, 0), anchor)
                } else {
                    placedChildren.forEachIndexed { index, child ->
                        consider(DropTarget(block.id, slotIndex, index), Offset(child.rect.left, child.rect.center.y))
                        if (index == placedChildren.lastIndex) {
                            consider(
                                DropTarget(block.id, slotIndex, slot.children.size),
                                Offset(child.rect.left, child.rect.bottom),
                            )
                        }
                    }
                }
                cursor += slot.children.size
            }
        }
        placed.children.forEach(::visit)
    }
    layout.blocks.forEach(::visit)
    val insideTopLevelLane = layout.blocks.any { block ->
        point.x >= block.rect.left && point.x <= block.rect.right
    }
    if (!insideTopLevelLane) tree.root.slots.forEachIndexed { slotIndex, slot ->
        if (slot.multiple && layout.blocks.isNotEmpty()) {
            layout.blocks.forEachIndexed { index, child ->
                consider(DropTarget(tree.root.id, slotIndex, index), Offset(child.rect.left, child.rect.center.y))
                if (index == layout.blocks.lastIndex) {
                    consider(
                        DropTarget(tree.root.id, slotIndex, layout.blocks.size),
                        Offset(child.rect.left, child.rect.bottom),
                    )
                }
            }
        }
    }
    return best
}

/**
 * Where the insertion marker for [target] sits: the horizontal bar the drop would land on.
 *
 * The marker names the exact position inside the slot — before the child at [DropTarget.index], or after
 * the last one when the index is the child count — spanning the slot's mouth when there is one. An empty
 * slot names its ghost, so the first drop into a container is visible there too.
 */
fun insertionRectFor(layout: BlockLayout, tree: BlockTree, target: DropTarget, metrics: BlockMetrics): Rect? {
    fun slotRange(placed: PlacedBlock, slotIndex: Int): Pair<Int, Int> {
        var start = 0
        placed.block.slots.forEachIndexed { index, slot ->
            val count = if (slot.multiple) slot.children.size else 0
            if (index == slotIndex) return start to (start + count)
            start += count
        }
        return 0 to 0
    }

    fun search(placed: PlacedBlock): Rect? {
        if (placed.block.id == target.ownerId) {
            val slot = placed.block.slots.getOrNull(target.slotIndex) ?: return null
            if (!slot.multiple) return null
            placed.ghost?.let { ghost ->
                if (ghost.slotIndex == target.slotIndex && slot.children.isEmpty()) return ghost.rect
            }
            val (rangeStart, rangeEnd) = slotRange(placed, target.slotIndex)
            val children = placed.children
            val slotChildren = (rangeStart until rangeEnd).mapNotNull { children.getOrNull(it) }
            if (slotChildren.isEmpty()) {
                val y = placed.rect.top + placed.openHeight + metrics.chipHeight / 2f
                val left = (placed.rect.left + metrics.mouthIndent).coerceAtMost(placed.rect.right - metrics.barPadding)
                return Rect(
                    left,
                    y - metrics.grid,
                    placed.rect.right - metrics.barPadding,
                    y + metrics.grid,
                )
            }
            val index = target.index.coerceIn(0, slotChildren.size)
            val left = slotChildren.first().rect.left
            val right = slotChildren.maxOf { it.rect.right }
            val y = when {
                index < slotChildren.size -> slotChildren[index].rect.top
                else -> slotChildren.last().rect.bottom
            }
            return Rect(left, y - metrics.grid, right, y + metrics.grid)
        }
        placed.children.forEach { child -> search(child)?.let { return it } }
        return null
    }

    layout.blocks.forEach { block -> search(block)?.let { return it } }
    layout.ghost?.let { ghost ->
        if (ghost.blockId == target.ownerId && ghost.slotIndex == target.slotIndex) return ghost.rect
    }
    if (target.ownerId == tree.root.id && layout.blocks.isNotEmpty()) {
        val slot = tree.root.slots.getOrNull(target.slotIndex) ?: return null
        if (!slot.multiple || target.index !in 0..layout.blocks.size) return null
        val children = layout.blocks
        val index = target.index.coerceIn(0, children.size)
        val left = children.first().rect.left
        val right = children.maxOf { it.rect.right }
        val y = if (index < children.size) children[index].rect.top else children.last().rect.bottom
        return Rect(left, y - metrics.grid, right, y + metrics.grid)
    }
    return null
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
    val owner = tree.block(target.ownerId) ?: return target
    val size = owner.slots.getOrNull(target.slotIndex)?.children?.size ?: return target
    return DropTarget(target.ownerId, target.slotIndex, minOf(target.index + 1, size))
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
 * back where it already is, when the target sits inside the dragged block (which no move can express), and
 * when the jump rule would break: a jump block landing anywhere but last, or anything landing after a jump.
 */
fun acceptsDrop(tree: BlockTree, target: DropTarget, dragged: BlockId): Boolean {
    val owner = tree.block(target.ownerId) ?: return false
    val slot = owner.slots.getOrNull(target.slotIndex) ?: return false
    if (!slot.multiple) return false
    val block = tree.block(dragged) ?: return false
    if (!slot.category.accepts(block.category)) return false
    if (targetFor(tree, dragged) == target) return false
    if (contains(block, target.ownerId)) return false
    val movedWithin = targetFor(tree, dragged)?.takeIf { position ->
        position.ownerId == target.ownerId && position.slotIndex == target.slotIndex
    }
    val siblings = movedWithin?.let { position ->
        slot.children.filterIndexed { index, _ -> index != position.index }
    } ?: slot.children
    val effectiveIndex = movedWithin?.let { position ->
        if (target.index > position.index) target.index - 1 else target.index
    } ?: target.index
    if (block.jump && effectiveIndex < siblings.size) return false
    if (effectiveIndex > 0 && siblings.getOrNull(effectiveIndex - 1)?.jump == true) return false
    return true
}

/** Whether the empty slot [ghost] stands for may take [dragged] while dragging. */
internal fun ghostAccepts(tree: BlockTree, ghost: PlacedGhost, dragged: BlockId): Boolean {
    val owner = tree.block(ghost.blockId) ?: return false
    val slot = owner.slots.getOrNull(ghost.slotIndex) ?: return false
    if (!slot.multiple && slot.children.isNotEmpty()) return false
    val block = tree.block(dragged) ?: return false
    if (!slot.category.accepts(block.category)) return false
    if (targetFor(tree, dragged) == DropTarget(ghost.blockId, ghost.slotIndex, 0)) return false
    return !contains(block, ghost.blockId)
}

/** Every empty slot of [layout] that [accepts] names, in document order. */
internal fun compatibleGhosts(layout: BlockLayout, accepts: (PlacedGhost) -> Boolean): List<PlacedGhost> {
    val found = mutableListOf<PlacedGhost>()
    fun visit(block: PlacedBlock) {
        block.ghost?.takeIf(accepts)?.let { ghost -> found.add(ghost) }
        block.children.forEach(::visit)
    }
    layout.blocks.forEach(::visit)
    layout.ghost?.takeIf(accepts)?.let { ghost -> found.add(ghost) }
    return found
}

/** The single edit a drop emits. */
fun moveFor(target: DropTarget, dragged: BlockId): BlockEdit.Move =
    BlockEdit.Move(BlockRef(dragged), SlotRef(BlockRef(target.ownerId), target.slotIndex, target.index))

private fun insertionAt(block: PlacedBlock, point: Offset, metrics: BlockMetrics): DropTarget? {
    val mouthTop = block.rect.top + block.openHeight
    val mouthBottom = block.rect.bottom - block.closeHeight
    if (point.y < mouthTop) return null
    if (point.y > mouthBottom) {
        val slotIndex = block.block.slots.indexOfLast { slot -> slot.multiple }
        if (slotIndex < 0) return null
        return DropTarget(block.block.id, slotIndex, block.block.slots[slotIndex].children.size)
    }
    if (point.x < block.rect.left + metrics.mouthIndent) return null

    val children = block.children
    if (children.isEmpty()) {
        val slotIndex = block.block.slots.indexOfFirst { slot -> slot.multiple }
        if (slotIndex < 0) return null
        return DropTarget(block.block.id, slotIndex, 0)
    }

    var cursor = 0
    for ((slotIndex, slot) in block.block.slots.withIndex()) {
        if (!slot.multiple || slot.children.isEmpty()) continue
        val count = slot.children.size
        val local = (0 until count).count { offset ->
            val child = children.getOrNull(cursor + offset) ?: return@count false
            point.y > child.rect.center.y ||
                (point.y == child.rect.center.y &&
                    (point.x < child.rect.left || point.x > child.rect.right))
        }
        val nextSlot = block.block.slots
            .drop(slotIndex + 1)
            .firstOrNull { it.multiple && it.children.isNotEmpty() }
        val isLastCandidate = nextSlot == null
        if (local < count || isLastCandidate) {
            val centeredChild = children.getOrNull(cursor + local)
            val insideCenteredChild = centeredChild != null &&
                centeredChild.rect.center.y == point.y &&
                point.x >= centeredChild.rect.left &&
                point.x <= centeredChild.rect.right
            if (!insideCenteredChild) {
                return DropTarget(block.block.id, slotIndex, local.coerceIn(0, count))
            }
        }
        cursor += count
    }
    return null
}

private fun contains(block: BlockNode, id: BlockId): Boolean =
    block.id == id || block.slots.any { slot -> slot.children.any { child -> contains(child, id) } }

/**
 * Every slot position that accepts [dragged], in reading order.
 *
 * A position is a slot and an index inside it, including the append position. The root's multiple
 * slots count too, so a top-level block can move between top-level places from the keyboard. A
 * position inside the dragged block never appears, because no move can express it.
 */
fun legalDropTargets(layout: BlockLayout, tree: BlockTree, dragged: BlockId): List<DropTarget> {
    val targets = mutableListOf<DropTarget>()
    fun consider(ownerId: BlockId, slotIndex: Int, size: Int) {
        for (index in 0..size) {
            val target = DropTarget(ownerId, slotIndex, index)
            if (acceptsDrop(tree, target, dragged)) targets += target
        }
    }
    fun visit(node: dev.rotalex.rotablock.core.block.BlockNode) {
        node.slots.forEachIndexed { slotIndex, slot ->
            if (slot.multiple) consider(node.id, slotIndex, slot.children.size)
        }
        node.slots.forEach { slot -> slot.children.forEach(::visit) }
    }
    visit(tree.root)
    return targets
}

/**
 * The legal drop position [steps] places from [current] in [targets], wrapping around.
 */
fun stepDropTarget(targets: List<DropTarget>, current: DropTarget?, forward: Boolean): DropTarget? {
    if (targets.isEmpty()) return null
    val index = current?.let { targets.indexOf(it) } ?: -1
    if (index < 0) return if (forward) targets.first() else targets.last()
    val step = if (forward) (index + 1) % targets.size else (index - 1 + targets.size) % targets.size
    return targets[step]
}
