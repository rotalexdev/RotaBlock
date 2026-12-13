package dev.rotalex.rotablock.core.block

import dev.rotalex.rotablock.core.language.DomNode
import dev.rotalex.rotablock.core.language.NodeKind
import dev.rotalex.rotablock.core.language.TextRange

/**
 * The seam a [BlockMapping] projects through.
 *
 * A mapping decides what a node decomposes into; the engine owns everything a mapping must not: reading
 * the source, interleaving chrome, projecting children and assigning block ids. That split is what keeps a
 * mapping pure and projection deterministic.
 */
interface ProjectionContext {
    /** The text the projection is computed against. */
    val source: CharSequence

    /** The source text of [node]. */
    fun textOf(node: DomNode): String

    /**
     * The generic interleave of [node]: the literal source between consecutive children as read-only chrome
     * fields, with one single-child slot per child, and trailing chrome.
     */
    fun carve(node: DomNode): List<BlockPart>

    /**
     * Projects one child node in isolation, or `null` when the child occupies no text at all.
     *
     * A region the parser could not read that covers no text is an absence: something was expected there and
     * nothing is. Projecting it would invent a block for nothing, so a slot holding only that region stays
     * empty and offers its ghost instead.
     */
    fun child(node: DomNode): BlockNode?

    /**
     * The category a block of [kind] declares.
     *
     * A kind the mapping handles without a declared category is a mapping defect and is not guessed; a kind
     * the mapping does not handle is opaque and accepts anything.
     */
    fun category(kind: NodeKind): SlotCategory

    /** Builds a block, letting the engine assign its id. */
    fun block(
        kind: NodeKind,
        range: TextRange,
        parts: List<BlockPart>,
        anchor: DomNode? = null,
        label: String? = null,
        valueKind: ValueKind = ValueKind.UNKNOWN,
        isError: Boolean = false,
        jump: Boolean = false,
        variable: Boolean = false,
    ): BlockNode

    /**
     * Builds a slot that offers [templates] to a host that wants to create a child in it.
     *
     * [expects] names the hole in the mapping's own words; when it is omitted the engine asks the mapping for
     * the notation of the kind whose slot this is.
     */
    fun slot(
        category: SlotCategory,
        children: List<BlockNode>,
        multiple: Boolean,
        range: TextRange? = null,
        valueKind: ValueKind = ValueKind.UNKNOWN,
        templates: List<BlockTemplate> = emptyList(),
        expects: String? = null,
    ): BlockSlot

    /**
     * Builds a field.
     *
     * A delimiter declares [spacing] so it hugs the field it delimits; every other field leaves the
     * default and stands apart from its neighbours.
     */
    fun field(
        role: String,
        text: String,
        editable: Boolean,
        range: TextRange? = null,
        spacing: FieldSpacing = FieldSpacing.Normal,
    ): BlockField
}
