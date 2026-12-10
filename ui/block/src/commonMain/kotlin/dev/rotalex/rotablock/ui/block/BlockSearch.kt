package dev.rotalex.rotablock.ui.block

import dev.rotalex.rotablock.core.block.BlockId
import dev.rotalex.rotablock.core.block.BlockNode
import dev.rotalex.rotablock.core.block.BlockTree

/**
 * The blocks whose label contains [query], case-insensitively, in document order.
 *
 * The label is the one the outline shows, so what a reader finds is what a reader sees. An empty
 * or blank query matches nothing.
 */
fun searchBlocks(tree: BlockTree, query: String): List<BlockId> {
    val needle = query.trim().lowercase()
    if (needle.isEmpty()) return emptyList()
    val matches = mutableListOf<BlockId>()
    fun visit(block: BlockNode) {
        if (displayLabel(block).lowercase().contains(needle)) {
            matches += block.id
        }
        block.slots.forEach { slot -> slot.children.forEach(::visit) }
    }
    visit(tree.root)
    return matches
}

/**
 * The match [steps] places from [current] in [matches], wrapping around.
 */
fun stepMatch(matches: List<BlockId>, current: BlockId?, forward: Boolean): BlockId? {
    if (matches.isEmpty()) return null
    val index = current?.let { matches.indexOf(it) } ?: -1
    if (index < 0) return if (forward) matches.first() else matches.last()
    val step = if (forward) (index + 1) % matches.size else (index - 1 + matches.size) % matches.size
    return matches[step]
}
