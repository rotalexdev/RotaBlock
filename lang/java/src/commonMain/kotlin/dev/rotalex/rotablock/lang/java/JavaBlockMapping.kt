package dev.rotalex.rotablock.lang.java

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
 * The Java decomposition: a compilation unit, a class body and a block body become one multiple
 * slot of declarations or statements between chrome braces, statements and key expressions decompose
 * through the generic carve, and everything else collapses to one editable field through the engine.
 *
 * The dialect reading lives next to the decomposition, as §8.8 requires: which category a kind
 * satisfies, which role a leaf token carries, and which value kind a position expects are all
 * decided here, per kind, never in the engine.
 */
class JavaBlockMapping : BlockMapping {
    override val languages: Set<LanguageId> = setOf(TreeSitterJava.id)

    override val handles: Set<NodeKind> = JavaKinds.handled

    override val categories: Map<NodeKind, SlotCategory> = JavaKinds.handled.associateWith { kind ->
        when (kind) {
            NodeKind.ROOT, JavaKinds.PROGRAM -> SlotCategory.DECLARATION
            in JavaKinds.declarations -> SlotCategory.DECLARATION
            in JavaKinds.containers -> SlotCategory.STATEMENT
            in JavaKinds.statements -> SlotCategory.STATEMENT
            in JavaKinds.expressions -> SlotCategory.EXPRESSION
            else -> SlotCategory.EXPRESSION
        }
    }

    override val triviaKinds: Set<NodeKind> = setOf(JavaKinds.LINE_COMMENT, JavaKinds.BLOCK_COMMENT)

    override val layout: LayoutPolicy = JavaLayoutPolicy

    override fun isJump(kind: NodeKind): Boolean = kind in JavaKinds.jumps

    override fun wrapTemplates(block: BlockNode): List<BlockTemplate> = when (block.kind) {
        in JavaKinds.statements, in JavaKinds.declarations -> listOf(WRAP_IN_BLOCK)
        else -> emptyList()
    }

    override fun notation(kind: NodeKind): KindNotation? = when (kind) {
        JavaKinds.CLASS_BODY, JavaKinds.INTERFACE_BODY, JavaKinds.ENUM_BODY -> KindNotation("member")
        JavaKinds.BLOCK, JavaKinds.CONSTRUCTOR_BODY -> KindNotation("statement")
        JavaKinds.ARRAY_INITIALIZER -> KindNotation("element")
        JavaKinds.METHOD_DECLARATION, JavaKinds.CONSTRUCTOR_DECLARATION -> KindNotation("statement")
        else -> null
    }

    override fun project(node: DomNode, context: ProjectionContext): BlockNode = when (node.kind) {
        NodeKind.ROOT -> container(node, context, SlotCategory.DECLARATION, listOf(MEMBER_TEMPLATE), label = "Java file")
        JavaKinds.PROGRAM -> container(node, context, SlotCategory.DECLARATION, listOf(MEMBER_TEMPLATE))
        JavaKinds.CLASS_BODY, JavaKinds.INTERFACE_BODY, JavaKinds.ENUM_BODY -> {
            container(node, context, SlotCategory.DECLARATION, listOf(MEMBER_TEMPLATE, FIELD_TEMPLATE, METHOD_TEMPLATE))
        }
        JavaKinds.BLOCK, JavaKinds.CONSTRUCTOR_BODY -> {
            container(node, context, SlotCategory.STATEMENT, listOf(STATEMENT_TEMPLATE, LOCAL_TEMPLATE))
        }
        JavaKinds.ARRAY_INITIALIZER -> container(node, context, SlotCategory.EXPRESSION, listOf(ELEMENT_TEMPLATE))
        JavaKinds.IF_STATEMENT, JavaKinds.WHILE_STATEMENT -> conditional(node, context)
        JavaKinds.TRY_STATEMENT -> tryStatement(node, context)
        JavaKinds.VARIABLE_DECLARATOR -> declarator(node, context)
        JavaKinds.RETURN_STATEMENT -> returnStatement(node, context)
        JavaKinds.METHOD_INVOCATION -> collapsedCall(node, context)
        in JavaKinds.literals -> context.block(
            node.kind,
            node.range,
            listOf(
                BlockPart.Field(
                    context.field("literal", context.textOf(node), editable = true, range = node.range),
                ),
            ),
            anchor = node,
            valueKind = valueKindOf(node, context),
        )
        else -> context.block(
            node.kind,
            node.range,
            context.carve(node),
            anchor = node,
            label = headerLabel(node.kind),
            valueKind = valueKindOf(node, context),
            jump = node.kind in JavaKinds.jumps,
            variable = node.kind in JavaKinds.variables,
        )
    }

    private fun collapsedCall(node: DomNode, context: ProjectionContext): BlockNode {
        val segments = mutableListOf<CallSegment>()
        var receiver: DomNode? = null
        var current: DomNode? = node
        while (current != null && current.kind == JavaKinds.METHOD_INVOCATION) {
            val name = current.children.lastOrNull { child -> child.kind == JavaKinds.IDENTIFIER }
                ?: return context.block(
                    node.kind,
                    node.range,
                    context.carve(node),
                    anchor = node,
                    label = headerLabel(node.kind),
                    valueKind = valueKindOf(node, context),
                )
            val typeArgs = current.children.firstOrNull { child ->
                child.kind.id.endsWith("type_arguments")
            }
            val args = current.children.firstOrNull { child -> child.kind == JavaKinds.ARGUMENT_LIST }
            val objectNode = current.children.firstOrNull { child ->
                child !== name && child !== args && child !== typeArgs
            }
            segments += CallSegment(name, typeArgs, args)
            if (objectNode != null && objectNode.kind == JavaKinds.METHOD_INVOCATION) {
                current = objectNode
            } else {
                receiver = objectNode
                current = null
            }
        }
        val parts = mutableListOf<BlockPart>()
        var cursor = node.range.start
        fun gap(role: String, to: Int) {
            if (to > cursor) {
                parts += BlockPart.Field(
                    context.field(
                        role,
                        slice(context, cursor, to),
                        editable = false,
                        range = TextRange(cursor, to),
                    ),
                )
                cursor = to
            }
        }
        val pureName = receiver?.takeIf { node -> node.kind == JavaKinds.IDENTIFIER }
        if (pureName != null) {
            gap("open", pureName.range.start)
            parts += BlockPart.Field(
                context.field(
                    "qualifier",
                    slice(context, pureName.range.start, pureName.range.end),
                    editable = true,
                    range = pureName.range,
                ),
            )
            cursor = pureName.range.end
        } else if (receiver != null) {
            gap("open", receiver.range.start)
            parts += BlockPart.Slot(
                context.slot(
                    category = SlotCategory.OPAQUE,
                    children = listOfNotNull(context.child(receiver)),
                    multiple = false,
                    range = receiver.range,
                ),
            )
            cursor = receiver.range.end
        }
        segments.asReversed().forEach { segment ->
            gap("separator", segment.typeArguments?.range?.start ?: segment.name.range.start)
            if (segment.typeArguments != null) {
                parts += BlockPart.Slot(
                    context.slot(
                        category = SlotCategory.OPAQUE,
                        children = listOfNotNull(context.child(segment.typeArguments)),
                        multiple = false,
                        range = segment.typeArguments.range,
                    ),
                )
                cursor = segment.typeArguments.range.end
                gap("separator", segment.name.range.start)
            }
            parts += BlockPart.Field(
                context.field(
                    "name",
                    slice(context, segment.name.range.start, segment.name.range.end),
                    editable = true,
                    range = segment.name.range,
                ),
            )
            cursor = segment.name.range.end
            val args = segment.arguments
            if (args != null) {
                args.children.forEach { arg ->
                    gap("separator", arg.range.start)
                    parts += BlockPart.Slot(
                        context.slot(
                            category = SlotCategory.OPAQUE,
                            children = listOfNotNull(context.child(arg)),
                            multiple = false,
                            range = arg.range,
                        ),
                    )
                    cursor = arg.range.end
                }
                missingParameterNames(segment.name, args.children.size, node, context).forEach { param ->
                    val at = maxOf(args.range.end - 1, cursor)
                    parts += BlockPart.Slot(
                        context.slot(
                            category = SlotCategory.OPAQUE,
                            children = emptyList(),
                            multiple = false,
                            range = TextRange(at, at),
                            expects = param,
                        ),
                    )
                }
                gap("close", args.range.end)
            }
        }
        gap("close", node.range.end)
        return context.block(
            node.kind,
            node.range,
            parts,
            anchor = node,
            label = headerLabel(node.kind),
            valueKind = valueKindOf(node, context),
        )
    }

    private fun missingParameterNames(
        name: DomNode,
        argCount: Int,
        from: DomNode,
        context: ProjectionContext,
    ): List<String> {
        val wanted = slice(context, name.range.start, name.range.end).trim()
        var root = from
        while (root.parent != null) {
            root = root.parent!!
        }
        val declarations = mutableListOf<List<String>>()
        fun visit(current: DomNode) {
            if (current.kind == JavaKinds.METHOD_DECLARATION) {
                val declared = current.children.lastOrNull { child -> child.kind == JavaKinds.IDENTIFIER }
                if (declared != null &&
                    slice(context, declared.range.start, declared.range.end).trim() == wanted) {
                    declarations += parameterNamesOf(current, context)
                }
            }
            current.children.forEach(::visit)
        }
        visit(root)
        val chosen = declarations.firstOrNull { names -> names.size >= argCount }
            ?: declarations.firstOrNull()
            ?: return emptyList()
        return chosen.drop(argCount)
    }

    private fun parameterNamesOf(method: DomNode, context: ProjectionContext): List<String> {
        val params = method.children.firstOrNull { child ->
            child.kind.id.endsWith("formal_parameters")
        } ?: return emptyList()
        val required = params.children.filterNot { child -> child.kind.id.endsWith("vararg_parameter") }
        return required.mapNotNull { param ->
            val declarator = param.children.firstOrNull { child ->
                child.kind == JavaKinds.VARIABLE_DECLARATOR
            }
            val identifier = declarator?.children?.firstOrNull { child ->
                child.kind == JavaKinds.IDENTIFIER
            } ?: param.children.lastOrNull { child -> child.kind == JavaKinds.IDENTIFIER }
                ?: return@mapNotNull null
            slice(context, identifier.range.start, identifier.range.end).trim()
        }
    }

    private fun returnStatement(node: DomNode, context: ProjectionContext): BlockNode {
        val value = node.children.firstOrNull()
        val parts = mutableListOf<BlockPart>()
        if (value != null) {
            if (value.range.start > node.range.start) {
                parts += BlockPart.Field(
                    context.field("open", slice(context, node.range.start, value.range.start), editable = false),
                )
            }
            parts += BlockPart.Slot(
                context.slot(
                    category = SlotCategory.EXPRESSION,
                    children = listOfNotNull(context.child(value)),
                    multiple = false,
                    range = value.range,
                    valueKind = enclosingReturnKind(node, context),
                ),
            )
            if (value.range.end < node.range.end) {
                parts += BlockPart.Field(
                    context.field("close", slice(context, value.range.end, node.range.end), editable = false),
                )
            }
        } else {
            val semi = slice(context, node.range.start, node.range.end).lastIndexOf(';')
            if (semi < 0) {
                return context.block(
                    node.kind,
                    node.range,
                    context.carve(node),
                    anchor = node,
                    label = headerLabel(node.kind),
                    valueKind = valueKindOf(node, context),
                    jump = true,
                )
            }
            val at = node.range.start + semi
            parts += BlockPart.Field(
                context.field("open", slice(context, node.range.start, at), editable = false),
            )
            parts += BlockPart.Slot(
                context.slot(
                    category = SlotCategory.EXPRESSION,
                    children = emptyList(),
                    multiple = false,
                    range = TextRange(at, at),
                    valueKind = enclosingReturnKind(node, context),
                ),
            )
            parts += BlockPart.Field(
                context.field("close", slice(context, at, node.range.end), editable = false),
            )
        }
        return context.block(
            node.kind,
            node.range,
            parts,
            anchor = node,
            label = headerLabel(node.kind),
            valueKind = valueKindOf(node, context),
            jump = true,
        )
    }

    private fun enclosingReturnKind(node: DomNode, context: ProjectionContext): ValueKind {
        var cursor = node.parent
        while (cursor != null && cursor.kind != JavaKinds.METHOD_DECLARATION &&
            cursor.kind != JavaKinds.LAMBDA
        ) {
            cursor = cursor.parent
        }
        if (cursor == null || cursor.kind != JavaKinds.METHOD_DECLARATION) return ValueKind.UNKNOWN
        val params = cursor.children.firstOrNull { child ->
            child.kind.id.endsWith("formal_parameters")
        }
        val headEnd = params?.range?.start ?: cursor.children.firstOrNull()?.range?.start
            ?: return ValueKind.UNKNOWN
        val head = slice(context, cursor.range.start, headEnd).trim()
        val words = head.split(' ', '\n', '\t').filter { word -> word.isNotEmpty() }
        val typeWord = if (words.size >= 2) words[words.size - 2] else words.lastOrNull() ?: ""
        if (typeWord == "void") return ValueKind.UNKNOWN
        return kindOfTypeWord(typeWord)
    }

    private fun kindOfTypeWord(typeWord: String): ValueKind = when {
        typeWord in NUMBER_PRIMITIVE_TYPES -> ValueKind.NUMBER
        typeWord == "boolean" -> ValueKind.BOOLEAN
        typeWord == "char" || typeWord == "String" || typeWord == "Character" -> ValueKind.STRING
        typeWord.endsWith("[]") -> ValueKind.ARRAY
        typeWord.isEmpty() -> ValueKind.UNKNOWN
        else -> ValueKind.OBJECT
    }

    private fun declarator(node: DomNode, context: ProjectionContext): BlockNode {
        val id = node.children.firstOrNull()
            ?: return context.block(
                node.kind,
                node.range,
                context.carve(node),
                anchor = node,
                valueKind = valueKindOf(node, context),
            )
        val value = node.children.getOrNull(1)
        val parts = mutableListOf<BlockPart>()
        if (id.range.start > node.range.start) {
            parts += BlockPart.Field(
                context.field("open", slice(context, node.range.start, id.range.start), editable = false),
            )
        }
        parts += BlockPart.Slot(
            context.slot(
                category = SlotCategory.OPAQUE,
                children = listOfNotNull(context.child(id)),
                multiple = false,
                range = id.range,
            ),
        )
        var cursor = id.range.end
        val parentEnd = node.parent?.range?.end ?: node.range.end
        val tail = slice(context, id.range.end, parentEnd)
        val valueRange = value?.range ?: tail.indexOf('=').takeIf { index -> index >= 0 }?.let { index ->
            var at = id.range.end + index + 1
            while (at < parentEnd && context.source[at] == ' ') at++
            TextRange(at, at)
        }
        if (valueRange != null) {
            val separatorEnd = minOf(valueRange.start, node.range.end)
            if (separatorEnd > cursor) {
                parts += BlockPart.Field(
                    context.field(
                        "separator",
                        slice(context, cursor, separatorEnd),
                        editable = false,
                        range = TextRange(cursor, separatorEnd),
                    ),
                )
            }
            parts += BlockPart.Slot(
                context.slot(
                    category = SlotCategory.EXPRESSION,
                    children = value?.let { listOfNotNull(context.child(it)) } ?: emptyList(),
                    multiple = false,
                    range = valueRange,
                    valueKind = expectedKind(node, context),
                ),
            )
            cursor = valueRange.end
        }
        if (cursor < node.range.end) {
            parts += BlockPart.Field(
                context.field("close", slice(context, cursor, node.range.end), editable = false),
            )
        }
        return context.block(
            node.kind,
            node.range,
            parts,
            anchor = node,
            valueKind = valueKindOf(node, context),
        )
    }

    private fun expectedKind(node: DomNode, context: ProjectionContext): ValueKind {
        val parent = node.parent ?: return ValueKind.UNKNOWN
        val head = slice(context, parent.range.start, node.range.start).trim()
        val typeWord = head.substringAfterLast(' ').substringAfterLast('\n').trim()
        return kindOfTypeWord(typeWord)
    }

    private fun conditional(node: DomNode, context: ProjectionContext): BlockNode {
        val first = node.children.firstOrNull()
        val candidate = first?.takeUnless { child ->
            child.kind == NodeKind.ERROR || child.text().startsWith("{")
        }
        val condition = candidate?.let { wrapper ->
            if (wrapper.kind.id.endsWith("parenthesized_expression")) {
                wrapper.children.firstOrNull { child -> child.kind != NodeKind.ERROR }
            } else {
                wrapper
            }
        }?.takeUnless { child -> child.text().startsWith("{") }
        val closeParen = slice(context, node.range.start, node.range.end).indexOf(')')
        val present = condition?.takeUnless { child ->
            closeParen >= 0 && child.range.start >= node.range.start + closeParen
        }
        val conditionRange = present?.range ?: run {
            val headEnd = when {
                first == null -> node.range.end
                present == null && !first.text().startsWith("{") -> first.range.end
                else -> first.range.start
            }
            val head = slice(context, node.range.start, headEnd)
            val paren = head.indexOf('(')
            val at = if (paren >= 0) node.range.start + paren + 1 else node.range.start
            TextRange(at, at)
        }
        val parts = mutableListOf<BlockPart>()
        parts += BlockPart.Field(
            context.field("open", slice(context, node.range.start, conditionRange.start), editable = false),
        )
        parts += BlockPart.Slot(
            context.slot(
                category = SlotCategory.EXPRESSION,
                children = present?.let { listOfNotNull(context.child(it)) } ?: emptyList(),
                multiple = false,
                range = conditionRange,
                valueKind = ValueKind.BOOLEAN,
                expects = "condition",
            ),
        )
        var cursor = conditionRange.end
        val consumedFirst = first != null && (present != null || !first.text().startsWith("{"))
        val rest = if (consumedFirst) node.children.drop(1) else node.children
        rest.forEach { child ->
            if (child.range.start > cursor) {
                parts += BlockPart.Field(
                    context.field(
                        "separator",
                        slice(context, cursor, child.range.start),
                        editable = false,
                        range = TextRange(cursor, child.range.start),
                    ),
                )
            }
            parts += BlockPart.Slot(
                context.slot(
                    category = SlotCategory.OPAQUE,
                    children = listOfNotNull(context.child(child)),
                    multiple = false,
                    range = child.range,
                ),
            )
            cursor = child.range.end
        }
        if (cursor < node.range.end) {
            parts += BlockPart.Field(
                context.field("close", slice(context, cursor, node.range.end), editable = false),
            )
        }
        return context.block(
            node.kind,
            node.range,
            parts,
            anchor = node,
            label = headerLabel(node.kind),
            valueKind = valueKindOf(node, context),
        )
    }

    private fun tryStatement(node: DomNode, context: ProjectionContext): BlockNode {
        val parts = mutableListOf<BlockPart>()
        var cursor = node.range.start
        fun chrome(to: Int) {
            if (to > cursor) {
                parts += BlockPart.Field(
                    context.field(
                        "separator",
                        slice(context, cursor, to),
                        editable = false,
                        range = TextRange(cursor, to),
                    ),
                )
                cursor = to
            }
        }
        fun slot(child: DomNode) {
            parts += BlockPart.Slot(
                context.slot(
                    category = SlotCategory.OPAQUE,
                    children = listOfNotNull(context.child(child)),
                    multiple = false,
                    range = child.range,
                ),
            )
            cursor = child.range.end
        }
        node.children.forEach { child ->
            val clauseBody = when {
                child.kind.id.endsWith("catch_clause") || child.kind.id.endsWith("finally_clause") ->
                    child.children.lastOrNull { it.kind == JavaKinds.BLOCK }
                else -> null
            }
            if (clauseBody != null) {
                chrome(clauseBody.range.start)
                slot(clauseBody)
            } else {
                chrome(child.range.start)
                slot(child)
            }
        }
        chrome(node.range.end)
        return context.block(
            node.kind,
            node.range,
            parts,
            anchor = node,
            label = headerLabel(node.kind),
            valueKind = valueKindOf(node, context),
        )
    }

    private fun headerLabel(kind: NodeKind): String? = when (kind) {
        JavaKinds.CLASS_DECLARATION -> "class"
        JavaKinds.INTERFACE_DECLARATION -> "interface"
        JavaKinds.ENUM_DECLARATION -> "enum"
        JavaKinds.RECORD_DECLARATION -> "record"
        JavaKinds.METHOD_DECLARATION -> "method"
        JavaKinds.CONSTRUCTOR_DECLARATION -> "constructor"
        JavaKinds.FIELD_DECLARATION -> "field"
        JavaKinds.IF_STATEMENT -> "if"
        JavaKinds.WHILE_STATEMENT -> "while"
        JavaKinds.DO_STATEMENT -> "do"
        JavaKinds.FOR_STATEMENT, JavaKinds.ENHANCED_FOR_STATEMENT -> "for"
        JavaKinds.TRY_STATEMENT -> "try"
        JavaKinds.SWITCH_EXPRESSION -> "switch"
        JavaKinds.METHOD_INVOCATION -> "call"
        else -> null
    }

    private fun valueKindOf(node: DomNode, context: ProjectionContext): ValueKind = when (node.kind) {
        in NUMBER_LITERAL_KINDS -> ValueKind.NUMBER
        in STRING_LITERAL_KINDS -> ValueKind.STRING
        JavaKinds.TRUE_LITERAL, JavaKinds.FALSE_LITERAL -> ValueKind.BOOLEAN
        JavaKinds.NULL_LITERAL -> ValueKind.NULL
        JavaKinds.INSTANCEOF -> ValueKind.BOOLEAN
        JavaKinds.UPDATE -> ValueKind.NUMBER
        JavaKinds.BINARY -> binaryValueKind(node, context)
        JavaKinds.UNARY -> unaryValueKind(node, context)
        JavaKinds.CAST -> castValueKind(node, context)
        else -> ValueKind.UNKNOWN
    }

    private fun castValueKind(node: DomNode, context: ProjectionContext): ValueKind {
        val type = node.children.firstOrNull() ?: return ValueKind.UNKNOWN
        val text = slice(context, type.range.start, type.range.end).trim()
        return when {
            text in NUMBER_PRIMITIVE_TYPES -> ValueKind.NUMBER
            text == "boolean" -> ValueKind.BOOLEAN
            text == "char" || text == "String" || text == "Character" -> ValueKind.STRING
            text.endsWith("[]") -> ValueKind.ARRAY
            else -> ValueKind.OBJECT
        }
    }

    private fun binaryValueKind(node: DomNode, context: ProjectionContext): ValueKind {
        val left = node.children.firstOrNull() ?: return ValueKind.UNKNOWN
        val right = node.children.getOrNull(1) ?: return ValueKind.UNKNOWN
        val gap = slice(context, left.range.end, right.range.start).trim()
        return when (gap) {
            in BOOLEAN_BINARY_OPERATORS -> ValueKind.BOOLEAN
            in NUMBER_BINARY_OPERATORS -> ValueKind.NUMBER
            else -> ValueKind.UNKNOWN
        }
    }

    private fun unaryValueKind(node: DomNode, context: ProjectionContext): ValueKind {
        val operand = node.children.firstOrNull() ?: return ValueKind.UNKNOWN
        return when (slice(context, node.range.start, operand.range.start).trim()) {
            "!" -> ValueKind.BOOLEAN
            "-", "+", "~" -> ValueKind.NUMBER
            else -> ValueKind.UNKNOWN
        }
    }


    private fun container(
        node: DomNode,
        context: ProjectionContext,
        category: SlotCategory,
        templates: List<BlockTemplate>,
        label: String? = null,
    ): BlockNode {
        val children = node.children
        val start = node.range.start
        val end = node.range.end
        if (children.isEmpty()) {
            val parts = listOf(
                BlockPart.Field(context.field("open", context.textOf(node), editable = false, range = node.range)),
                BlockPart.Slot(
                    context.slot(
                        category = category,
                        children = emptyList(),
                        multiple = true,
                        range = if (end - start >= 2) TextRange(start + 1, end - 1) else TextRange(start, start),
                        templates = templates,
                    ),
                ),
            )
            return context.block(node.kind, node.range, parts, anchor = node, label = label)
        }
        val first = children.first()
        val last = children.last()
        val parts = listOf(
            BlockPart.Field(context.field("open", slice(context, start, first.range.start), editable = false)),
            BlockPart.Slot(
                context.slot(
                    category = category,
                    children = children.mapNotNull(context::child),
                    multiple = true,
                    range = TextRange(first.range.start, last.range.end),
                    templates = templates,
                ),
            ),
            BlockPart.Field(context.field("close", slice(context, last.range.end, end), editable = false)),
        )
        return context.block(node.kind, node.range, parts, anchor = node, label = label)
    }

    private fun slice(context: ProjectionContext, start: Int, end: Int): String =
        context.source.subSequence(start, end).toString()
}

private val MEMBER_TEMPLATE = BlockTemplate("member", JavaKinds.CLASS_DECLARATION, "class Member {\n\n}\n", "")

private val FIELD_TEMPLATE = BlockTemplate("field", JavaKinds.FIELD_DECLARATION, "int name;\n", "")

private val METHOD_TEMPLATE = BlockTemplate("method", JavaKinds.METHOD_DECLARATION, "void method() {\n\n}\n", "")

private val STATEMENT_TEMPLATE = BlockTemplate("statement", JavaKinds.EXPRESSION_STATEMENT, ";\n", "")

private val LOCAL_TEMPLATE = BlockTemplate("local-variable", JavaKinds.LOCAL_VARIABLE_DECLARATION, "int name;\n", "")

private val ELEMENT_TEMPLATE = BlockTemplate("element", JavaKinds.CLASS_LITERAL, "null", "")

private val WRAP_IN_BLOCK = BlockTemplate("wrap-in-block", JavaKinds.BLOCK, "{ ", " }")

private class CallSegment(
    val name: DomNode,
    val typeArguments: DomNode?,
    val arguments: DomNode?,
)

private val NUMBER_LITERAL_KINDS = setOf(
    JavaKinds.DECIMAL_INTEGER_LITERAL,
    JavaKinds.HEX_INTEGER_LITERAL,
    JavaKinds.OCTAL_INTEGER_LITERAL,
    JavaKinds.BINARY_INTEGER_LITERAL,
    JavaKinds.DECIMAL_FLOATING_POINT_LITERAL,
    JavaKinds.HEX_FLOATING_POINT_LITERAL,
)

private val STRING_LITERAL_KINDS = setOf(JavaKinds.STRING_LITERAL, JavaKinds.CHARACTER_LITERAL)

private val BOOLEAN_BINARY_OPERATORS = setOf("==", "!=", "<", ">", "<=", ">=", "&&", "||")

private val NUMBER_BINARY_OPERATORS = setOf("+", "-", "*", "/", "%")

private val NUMBER_PRIMITIVE_TYPES = setOf("byte", "short", "int", "long", "float", "double")
