package dev.rotalex.rotablock.core.block

import dev.rotalex.rotablock.core.language.DomNode
import dev.rotalex.rotablock.core.language.NodeKind
import dev.rotalex.rotablock.core.language.TextRange

class FakeProjectionContext(override val source: CharSequence) : ProjectionContext {
    val carved: MutableList<DomNode> = mutableListOf()
    val projected: MutableList<DomNode> = mutableListOf()
    private var counter = 0

    override fun textOf(node: DomNode): String = node.text()

    override fun carve(node: DomNode): List<BlockPart> {
        carved += node
        return listOf(
            BlockPart.Field(BlockField.chrome("open", "<", TextRange(node.range.start, node.range.start))),
            BlockPart.Field(BlockField.chrome("close", ">", TextRange(node.range.end, node.range.end))),
        )
    }

    override fun child(node: DomNode): BlockNode? {
        projected += node
        return block(node.kind, node.range, emptyList(), node)
    }

    override fun category(kind: NodeKind): SlotCategory = SlotCategory.OPAQUE

    override fun block(
        kind: NodeKind,
        range: TextRange,
        parts: List<BlockPart>,
        anchor: DomNode?,
        label: String?,
        valueKind: ValueKind,
        isError: Boolean,
        jump: Boolean,
        variable: Boolean,
    ): BlockNode {
        counter += 1
        return BlockNode(BlockId("b" + counter), kind, category(kind), anchor, range, parts, label, valueKind, isError, jump, variable)
    }

    override fun slot(
        category: SlotCategory,
        children: List<BlockNode>,
        multiple: Boolean,
        range: TextRange?,
        valueKind: ValueKind,
        templates: List<BlockTemplate>,
        expects: String?,
    ): BlockSlot = BlockSlot(category, children, multiple, range, valueKind, templates, expects)

    override fun field(
        role: String,
        text: String,
        editable: Boolean,
        range: TextRange?,
        spacing: FieldSpacing,
    ): BlockField = BlockField(role, text, editable, range, spacing)
}
