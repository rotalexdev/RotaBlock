package dev.rotalex.rotablock.ui.block

import dev.rotalex.rotablock.core.block.BlockField
import dev.rotalex.rotablock.core.block.BlockId
import dev.rotalex.rotablock.core.block.BlockNode
import dev.rotalex.rotablock.core.block.BlockPart
import dev.rotalex.rotablock.core.block.SlotCategory

/**
 * One rendered line of a block: fields read together, or a slot that is either a hole or holds blocks.
 *
 * The lines keep part order, so rendering them in order reproduces the block's own content.
 * A slot whose single child is a leaf or a C-shaped opener (only its opening bar) renders its
 * child's tokens on this line instead of below it: a lone name or call header reads inline,
 * and only a child with a mouth of its own (or a ghost) breaks below.
 */
sealed interface BlockLine {
    /**
     * Consecutive fields rendered on one line, in part order.
     *
     * [owners] names the block each field belongs to, parallel to [fields]: a block's own fields
     * are owned by it, fields inlined from a single-child slot are owned by the child they came
     * from, so a painted token keeps the attribution its field carries in the tree.
     */
    class Tokens(val fields: List<BlockField>, val owners: List<BlockId>) : BlockLine

    /** An empty slot, rendered as the ghost that names what it accepts. */
    class Hole(val slotIndex: Int, val ghost: SlotGhost) : BlockLine

    /** A slot holding blocks, rendered below the containing line. */
    class Children(val slotIndex: Int, val blocks: List<BlockNode>) : BlockLine
}

/** The rendered lines of [block], in part order. */
fun linesOf(block: BlockNode): List<BlockLine> {
    val lines = mutableListOf<BlockLine>()
    val pending = mutableListOf<BlockField>()
    val pendingOwners = mutableListOf<BlockId>()
    fun flush() {
        if (pending.isNotEmpty()) {
            lines += BlockLine.Tokens(pending.toList(), pendingOwners.toList())
            pending.clear()
            pendingOwners.clear()
        }
    }
    fun inlineFieldsOf(node: BlockNode): List<Pair<BlockField, BlockId>>? {
        if (node.slots.any { slot -> slot.multiple }) return null
        val flattened = mutableListOf<Pair<BlockField, BlockId>>()
        node.parts.forEach { part ->
            when (part) {
                is BlockPart.Field -> flattened += part.field to node.id
                is BlockPart.Slot -> {
                    val only = part.slot.children.singleOrNull() ?: return null
                    val inner = inlineFieldsOf(only) ?: return null
                    flattened += inner
                }
            }
        }
        return flattened
    }

    var slotIndex = 0
    block.parts.forEach { part ->
        when (part) {
            is BlockPart.Field -> {
                pending += part.field
                pendingOwners += block.id
            }
            is BlockPart.Slot -> {
                val only = part.slot.children.singleOrNull()
                val ghost = ghostOf(part.slot)
                val inlineFields = if (ghost == null && !part.slot.multiple && only != null) {
                    inlineFieldsOf(only)
                } else {
                    null
                }
                if (inlineFields != null && inlineFields.isNotEmpty()) {
                    inlineFields.forEach { (field, owner) ->
                        pending += field
                        pendingOwners += owner
                    }
                } else {
                    flush()
                    if (ghost == null) {
                        lines += BlockLine.Children(slotIndex, part.slot.children)
                    } else {
                        lines += BlockLine.Hole(slotIndex, ghost)
                    }
                }
                slotIndex += 1
            }
        }
    }
    flush()
    return lines
}

private fun BlockNode.hasMouthLike(): Boolean =
    parts.any { part ->
        part is BlockPart.Slot && part.slot.children.isNotEmpty()
    }
