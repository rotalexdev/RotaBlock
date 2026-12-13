package dev.rotalex.rotablock.ui.block

import androidx.compose.ui.geometry.Rect
import dev.rotalex.rotablock.core.block.BlockField
import dev.rotalex.rotablock.core.block.BlockId
import dev.rotalex.rotablock.core.block.BlockNode

/**
 * One node of the accessibility tree the surface exposes over its painting.
 *
 * The surface is drawn, so nothing in it exists for a screen reader until it is published here: every block,
 * every editable field and every ghost becomes a node placed at the box it occupies, and activating the node
 * moves the focus there.
 *
 * @property rect the box the node covers, in the coordinates of the surface.
 * @property label what a screen reader reads for it.
 * @property focus what activating it focuses.
 */
internal class SemanticNode(val rect: Rect, val label: String, val focus: BlockFocus)

/** The label a screen reader reads for [block]: its mapping label when it has one, then its category. */
internal fun blockLabel(block: BlockNode): String =
    listOfNotNull(
        block.label,
        "${block.category.name.lowercase().replace('_', ' ')} block",
        if (block.isError) "error" else null,
    ).joinToString(", ")

/** The label a screen reader reads for [field]: the role name its mapping gave it. */
internal fun fieldLabel(field: BlockField): String = field.role

/** The label a screen reader reads for the trailing append marker of a slot. */
internal fun appendLabel(append: PlacedAppend): String = "add block"

/** The label a screen reader reads for the ghost of an empty slot. */
internal fun ghostLabel(ghost: PlacedGhost): String = "${ghost.label}, empty slot"

/** Every node the surface exposes, in the order a reader walks them. */
internal fun semanticNodes(layout: BlockLayout): List<SemanticNode> {
    val nodes = mutableListOf<SemanticNode>()
    fun collect(node: PlacedBlock) {
        nodes += SemanticNode(node.rect, blockLabel(node.block), BlockFocus.Block(node.block.id))
        node.tokens.forEach { token -> nodes += tokenNode(token) }
        node.closingTokens.forEach { token -> nodes += tokenNode(token) }
        node.ghost?.let { ghost -> nodes += ghostNode(ghost) }
        node.children.forEach(::collect)
        node.append?.let { append ->
            nodes += SemanticNode(append.rect, appendLabel(append), BlockFocus.Slot(append.blockId, append.slotIndex))
        }
    }
    layout.blocks.forEach(::collect)
    layout.ghost?.let { ghost -> nodes += ghostNode(ghost) }
    return nodes
}

internal fun tokenNode(token: PlacedToken): SemanticNode {
    val focus = if (token.chip) {
        BlockFocus.Field(token.blockId, token.fieldIndex)
    } else {
        BlockFocus.Block(token.blockId)
    }
    return SemanticNode(token.rect, token.role, focus)
}

private fun ghostNode(ghost: PlacedGhost): SemanticNode {
    val focus = if (ghost.slotIndex >= 0) BlockFocus.Slot(ghost.blockId, ghost.slotIndex) else BlockFocus.Block(ghost.blockId)
    return SemanticNode(ghost.rect, ghostLabel(ghost), focus)
}
