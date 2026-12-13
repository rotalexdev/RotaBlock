package dev.rotalex.rotablock.core.block

import dev.rotalex.rotablock.core.language.DomNode
import dev.rotalex.rotablock.core.language.NodeKind
import dev.rotalex.rotablock.core.language.TextRange

/**
 * One block of the projection: its identity, the DOM node it projects, and its ordered content.
 *
 * [category] is the structural grammar of the block, which is what lets a slot answer whether it may hold
 * it. [anchor] is the node this block was projected from and is `null` only for synthetic chrome blocks.
 * [fields] and [slots] are views over [parts] and never a second source of truth.
 *
 * @property isError whether the parser could not read the region this block stands for. An opaque block is
 * merely a kind the mapping does not describe; an error block is text the grammar rejected, and a surface
 * marks it so a reader knows the text is there but not understood.
 * @property jump whether this block transfers control out of its list, as a `return`, `throw`, `break` or
 * `continue` does. A jump block may only stand last in its slot, and nothing may be placed after one.
 * @property variable whether this block declares a variable, as a field, local or property declaration does.
 * A host lists variable blocks apart from the block tree and may edit one through a form built from its
 * name, type and initializer facets.
 */
class BlockNode(
    val id: BlockId,
    val kind: NodeKind,
    val category: SlotCategory,
    val anchor: DomNode?,
    val range: TextRange,
    val parts: List<BlockPart>,
    val label: String? = null,
    val valueKind: ValueKind = ValueKind.UNKNOWN,
    val isError: Boolean = false,
    val jump: Boolean = false,
    val variable: Boolean = false,
) {
    /** The fields of this block, in part order. */
    val fields: List<BlockField> = parts.filterIsInstance<BlockPart.Field>().map { it.field }

    /** The slots of this block, in part order. */
    val slots: List<BlockSlot> = parts.filterIsInstance<BlockPart.Slot>().map { it.slot }
}
