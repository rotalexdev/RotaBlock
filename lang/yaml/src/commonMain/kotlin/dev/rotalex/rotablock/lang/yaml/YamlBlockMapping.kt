package dev.rotalex.rotablock.lang.yaml

import dev.rotalex.rotablock.core.block.BlockMapping
import dev.rotalex.rotablock.core.block.BlockNode
import dev.rotalex.rotablock.core.block.BlockPart
import dev.rotalex.rotablock.core.block.BlockTemplate
import dev.rotalex.rotablock.core.block.KindNotation
import dev.rotalex.rotablock.core.block.LayoutPolicy
import dev.rotalex.rotablock.core.block.ProjectionContext
import dev.rotalex.rotablock.core.block.SlotCategory
import dev.rotalex.rotablock.core.block.ValueKind
import dev.rotalex.rotablock.core.language.DomNode
import dev.rotalex.rotablock.core.language.LanguageId
import dev.rotalex.rotablock.core.language.NodeKind
import dev.rotalex.rotablock.core.language.TextRange

/**
 * The YAML decomposition: block mappings and sequences become containers of declaration and expression
 * slots, a pair becomes a declaration with an editable key, and the grammar's wrapper nodes stay
 * transparent so a value projects as itself.
 *
 * Flow collections decompose like block ones. Scalars the grammar wraps or quotes are left to the engine:
 * a wrapped scalar resolves through its single child, and anything else collapses into one editable
 * field, comments included, so no construct is ever a dead end.
 */
class YamlBlockMapping : BlockMapping {
    override val languages: Set<LanguageId> = setOf(TreeSitterYaml.id)

    override val handles: Set<NodeKind> = YamlKinds.handled

    override val categories: Map<NodeKind, SlotCategory> = YamlKinds.handled.associateWith { kind ->
        when (kind) {
            YamlKinds.BLOCK_PAIR, YamlKinds.FLOW_PAIR -> SlotCategory.DECLARATION
            NodeKind.ROOT, YamlKinds.DOCUMENT, YamlKinds.BLOCK_NODE, YamlKinds.FLOW_NODE -> SlotCategory.OPAQUE
            else -> SlotCategory.EXPRESSION
        }
    }

    override val triviaKinds: Set<NodeKind> = setOf(YamlKinds.COMMENT)

    override val layout: LayoutPolicy = YamlLayoutPolicy

    override fun notation(kind: NodeKind): KindNotation? = when (kind) {
        YamlKinds.BLOCK_MAPPING, YamlKinds.FLOW_MAPPING -> KindNotation("member")
        YamlKinds.BLOCK_SEQUENCE, YamlKinds.FLOW_SEQUENCE -> KindNotation("element")
        YamlKinds.BLOCK_PAIR, YamlKinds.FLOW_PAIR -> KindNotation("value")
        else -> null
    }

    override fun project(node: DomNode, context: ProjectionContext): BlockNode = when (node.kind) {
        NodeKind.ROOT -> container(node, context, SlotCategory.OPAQUE, ValueKind.UNKNOWN, listOf(VALUE_TEMPLATE), label = "YAML file")
        YamlKinds.DOCUMENT, YamlKinds.BLOCK_NODE, YamlKinds.FLOW_NODE -> transparent(node, context)
        YamlKinds.BLOCK_MAPPING -> lined(node, context, SlotCategory.DECLARATION, ValueKind.OBJECT, listOf(PAIR_TEMPLATE))
        YamlKinds.BLOCK_SEQUENCE -> lined(node, context, SlotCategory.EXPRESSION, ValueKind.ARRAY, emptyList())
        YamlKinds.FLOW_MAPPING -> braced(node, context, SlotCategory.DECLARATION, ValueKind.OBJECT)
        YamlKinds.FLOW_SEQUENCE -> braced(node, context, SlotCategory.EXPRESSION, ValueKind.ARRAY)
        YamlKinds.BLOCK_PAIR, YamlKinds.FLOW_PAIR -> pair(node, context)
        YamlKinds.BLOCK_SEQUENCE_ITEM -> context.block(node.kind, node.range, context.carve(node), anchor = node)
        else -> literal(node, context)
    }

    private fun transparent(node: DomNode, context: ProjectionContext): BlockNode {
        val child = node.children.singleOrNull()
        return if (child != null) {
            context.child(child)
                ?: context.block(node.kind, node.range, context.carve(node), anchor = node)
        } else {
            context.block(node.kind, node.range, context.carve(node), anchor = node)
        }
    }

    private fun container(
        node: DomNode,
        context: ProjectionContext,
        category: SlotCategory,
        valueKind: ValueKind,
        templates: List<BlockTemplate>,
        label: String? = null,
    ): BlockNode {
        if (node.children.isEmpty()) {
            val parts = listOf(
                BlockPart.Field(context.field("open", context.textOf(node), editable = false, range = node.range)),
                BlockPart.Slot(
                    context.slot(
                        category = category,
                        children = emptyList(),
                        multiple = true,
                        range = node.range,
                        templates = templates,
                    ),
                ),
            )
            return context.block(node.kind, node.range, parts, anchor = node, label = label, valueKind = valueKind)
        }
        val first = node.children.first()
        val last = node.children.last()
        val parts = listOf(
            BlockPart.Field(context.field("open", slice(context, node.range.start, first.range.start), editable = false)),
            BlockPart.Slot(
                context.slot(
                    category = category,
                    children = node.children.mapNotNull(context::child),
                    multiple = true,
                    range = TextRange(first.range.start, last.range.end),
                    templates = templates,
                ),
            ),
            BlockPart.Field(context.field("close", slice(context, last.range.end, node.range.end), editable = false)),
        )
        return context.block(node.kind, node.range, parts, anchor = node, label = label, valueKind = valueKind)
    }

    private fun lined(
        node: DomNode,
        context: ProjectionContext,
        category: SlotCategory,
        valueKind: ValueKind,
        templates: List<BlockTemplate>,
    ): BlockNode {
        val children = node.children.mapNotNull(context::child)
        val parts = mutableListOf<BlockPart>()
        val first = node.children.firstOrNull()
        if (first != null && first.range.start > node.range.start) {
            parts += BlockPart.Field(
                context.field("open", slice(context, node.range.start, first.range.start), editable = false),
            )
        }
        parts += BlockPart.Slot(
            context.slot(
                category = category,
                children = children,
                multiple = true,
                range = node.children.firstOrNull()?.let { TextRange(it.range.start, node.children.last().range.end) }
                    ?: node.range,
                templates = templates,
            ),
        )
        val last = node.children.lastOrNull()
        if (last != null && last.range.end < node.range.end) {
            parts += BlockPart.Field(
                context.field("close", slice(context, last.range.end, node.range.end), editable = false),
            )
        }
        return context.block(node.kind, node.range, parts, anchor = node, valueKind = valueKind)
    }

    private fun braced(
        node: DomNode,
        context: ProjectionContext,
        category: SlotCategory,
        valueKind: ValueKind,
    ): BlockNode {
        val start = node.range.start
        val end = node.range.end
        if (node.children.isEmpty()) {
            val parts = listOf(
                BlockPart.Field(context.field("open", context.textOf(node), editable = false, range = node.range)),
                BlockPart.Slot(
                    context.slot(
                        category = category,
                        children = emptyList(),
                        multiple = true,
                        range = if (end - start >= 2) TextRange(start + 1, end - 1) else TextRange(start, start),
                    ),
                ),
            )
            return context.block(node.kind, node.range, parts, anchor = node, valueKind = valueKind)
        }
        val first = node.children.first()
        val last = node.children.last()
        val parts = listOf(
            BlockPart.Field(context.field("open", slice(context, start, first.range.start), editable = false)),
            BlockPart.Slot(
                context.slot(
                    category = category,
                    children = node.children.mapNotNull(context::child),
                    multiple = true,
                    range = TextRange(first.range.start, last.range.end),
                ),
            ),
            BlockPart.Field(context.field("close", slice(context, last.range.end, end), editable = false)),
        )
        return context.block(node.kind, node.range, parts, anchor = node, valueKind = valueKind)
    }

    private fun pair(node: DomNode, context: ProjectionContext): BlockNode {
        val key = node.children.firstOrNull()
        val value = node.children.getOrNull(1)
        if (key == null) {
            return context.block(node.kind, node.range, context.carve(node), anchor = node)
        }
        val parts = mutableListOf<BlockPart>(
            BlockPart.Field(
                context.field("key", slice(context, key.range.start, key.range.end), editable = true, range = key.range),
            ),
        )
        val separatorEnd = value?.range?.start ?: node.range.end
        if (separatorEnd > key.range.end) {
            parts += BlockPart.Field(
                context.field(
                    "separator",
                    slice(context, key.range.end, separatorEnd),
                    editable = false,
                    range = TextRange(key.range.end, separatorEnd),
                ),
            )
        }
        parts += BlockPart.Slot(
            context.slot(
                category = SlotCategory.EXPRESSION,
                children = listOfNotNull(value?.let(context::child)),
                multiple = false,
                range = value?.range ?: TextRange(separatorEnd, separatorEnd),
                valueKind = value?.let(::blockKindOf) ?: ValueKind.UNKNOWN,
            ),
        )
        return context.block(node.kind, node.range, parts, anchor = node)
    }

    private fun literal(node: DomNode, context: ProjectionContext): BlockNode = context.block(
        node.kind,
        node.range,
        listOf(BlockPart.Field(context.field("literal", context.textOf(node), editable = true, range = node.range))),
        anchor = node,
        valueKind = scalarValueKind(node),
    )

    private fun slice(context: ProjectionContext, start: Int, end: Int): String =
        context.source.subSequence(start, end).toString()

    private fun blockKindOf(node: DomNode): ValueKind = when (node.kind) {
        YamlKinds.BLOCK_MAPPING, YamlKinds.FLOW_MAPPING -> ValueKind.OBJECT
        YamlKinds.BLOCK_SEQUENCE, YamlKinds.FLOW_SEQUENCE -> ValueKind.ARRAY
        YamlKinds.BLOCK_NODE, YamlKinds.FLOW_NODE, YamlKinds.DOCUMENT ->
            node.children.singleOrNull()?.let(::blockKindOf) ?: ValueKind.UNKNOWN
        else -> scalarValueKind(node)
    }

    private fun scalarValueKind(node: DomNode): ValueKind = when (node.kind) {
        YamlKinds.PLAIN_SCALAR ->
            node.children.singleOrNull()?.let(::scalarValueKind) ?: ValueKind.UNKNOWN
        in STRING_SCALAR_KINDS -> ValueKind.STRING
        in NUMBER_SCALAR_KINDS -> ValueKind.NUMBER
        YamlKinds.BOOLEAN_SCALAR -> ValueKind.BOOLEAN
        YamlKinds.NULL_SCALAR -> ValueKind.NULL
        else -> ValueKind.UNKNOWN
    }
}

private val STRING_SCALAR_KINDS = setOf(
    YamlKinds.STRING_SCALAR,
    YamlKinds.SINGLE_QUOTE_SCALAR,
    YamlKinds.DOUBLE_QUOTE_SCALAR,
    YamlKinds.BLOCK_SCALAR,
    YamlKinds.TIMESTAMP_SCALAR,
)

private val NUMBER_SCALAR_KINDS = setOf(YamlKinds.INTEGER_SCALAR, YamlKinds.FLOAT_SCALAR)

private val PAIR_TEMPLATE = BlockTemplate("pair", YamlKinds.BLOCK_PAIR, "key: value", "")

private val VALUE_TEMPLATE = BlockTemplate("value", YamlKinds.BLOCK_PAIR, "key: value", "")
