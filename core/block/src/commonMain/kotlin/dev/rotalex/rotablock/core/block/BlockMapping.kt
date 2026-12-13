package dev.rotalex.rotablock.core.block

import dev.rotalex.rotablock.core.language.DomNode
import dev.rotalex.rotablock.core.language.LanguageId
import dev.rotalex.rotablock.core.language.NodeKind

/**
 * How one language, or one host, decomposes its syntax into blocks.
 *
 * [handles] is the decomposition boundary: a handled child becomes its own block, an unhandled child
 * collapses into a single editable text field, so no construct is ever a dead end. The defaults are the
 * generic behaviour, and a mapping that has nothing specific to say leaves them alone.
 */
interface BlockMapping {
    /** The languages this mapping serves. */
    val languages: Set<LanguageId>

    /** The node kinds this mapping decomposes. */
    val handles: Set<NodeKind>

    /**
     * The category each handled kind produces, which is what makes a slot's acceptance decidable.
     *
     * Every kind in [handles] must have an entry: a mapping that leaves one out fails conformance instead
     * of letting the engine guess.
     */
    val categories: Map<NodeKind, SlotCategory>

    /**
     * The kinds that project as trivia: standalone pieces such as comments that carry no structure.
     *
     * A run of trivia siblings belongs to the element that follows it: deleting that element removes
     * its leading trivia when the trivia is separated from the previous sibling by whitespace only,
     * moving it carries the trivia along, and trivia with no following element belongs to the
     * preceding one and stays where it is. A mapping whose grammar has no trivia leaves this empty.
     */
    val triviaKinds: Set<NodeKind>
        get() = emptySet()

    /** The whitespace and separator rules of this language. */
    val layout: LayoutPolicy

    /** The notation of [kind], or `null` when the mapping has nothing language-specific to say about it. */
    fun notation(kind: NodeKind): KindNotation? = null

    /**
     * The templates a host may offer to wrap [block] in, or an empty list when wrapping would not
     * produce valid text for this language.
     */
    fun wrapTemplates(block: BlockNode): List<BlockTemplate> = emptyList()

    /**
     * Whether blocks of [kind] are jump blocks: block kinds that transfer control out of their list.
     *
     * A jump block may only stand last in a slot, and nothing may be placed after one; the engine
     * and the hosts read this answer instead of knowing any language's jump kinds themselves.
     */
    fun isJump(kind: NodeKind): Boolean = false

    /** Projects one node, carving it by default. */
    fun project(node: DomNode, context: ProjectionContext): BlockNode =
        context.block(kind = node.kind, range = node.range, parts = context.carve(node), anchor = node)

    /**
     * The text of one created or edited [block], by concatenating its parts in order.
     *
     * It is never called on the whole file: syntax outside the block being written is not this mapping's
     * business.
     */
    fun serialize(block: BlockNode): String = buildString {
        block.parts.forEach { part ->
            when (part) {
                is BlockPart.Field -> append(part.field.text)
                is BlockPart.Slot -> part.slot.children.forEach { append(serialize(it)) }
            }
        }
    }
}
