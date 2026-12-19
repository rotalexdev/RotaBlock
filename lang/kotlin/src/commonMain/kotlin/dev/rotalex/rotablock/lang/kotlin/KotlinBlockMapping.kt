package dev.rotalex.rotablock.lang.kotlin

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
 * The Kotlin decomposition: a source file, a class body and a function body become one multiple
 * slot of declarations or statements between chrome, wrappers stay transparent so a value projects
 * as itself, and everything else decomposes through the generic carve.
 *
 * The dialect reading lives next to the decomposition, as §8.8 requires: which category a kind
 * satisfies, which notation a hole carries, and which templates a slot offers are decided here,
 * per kind, never in the engine.
 */
class KotlinBlockMapping : BlockMapping {
    override val languages: Set<LanguageId> = setOf(TreeSitterKotlin.id)

    override val handles: Set<NodeKind> = KotlinKinds.handled

    override val categories: Map<NodeKind, SlotCategory> = KotlinKinds.handled.associateWith { kind ->
        when (kind) {
            NodeKind.ROOT, KotlinKinds.SOURCE_FILE -> SlotCategory.DECLARATION
            in KotlinKinds.declarations -> SlotCategory.DECLARATION
            in KotlinKinds.containers -> SlotCategory.STATEMENT
            in KotlinKinds.statements -> SlotCategory.STATEMENT
            in KotlinKinds.expressions -> SlotCategory.EXPRESSION
            else -> SlotCategory.EXPRESSION
        }
    }

    override val triviaKinds: Set<NodeKind> = setOf(KotlinKinds.LINE_COMMENT, KotlinKinds.MULTILINE_COMMENT)

    override val layout: LayoutPolicy = KotlinLayoutPolicy

    override fun isJump(kind: NodeKind): Boolean = kind == KotlinKinds.JUMP_EXPRESSION

    override fun notation(kind: NodeKind): KindNotation? = when (kind) {
        KotlinKinds.CLASS_BODY, KotlinKinds.ENUM_CLASS_BODY -> KindNotation("member")
        KotlinKinds.FUNCTION_BODY, KotlinKinds.LAMBDA_LITERAL -> KindNotation("statement")
        KotlinKinds.WHEN_EXPRESSION -> KindNotation("branch")
        KotlinKinds.CLASS_DECLARATION -> KindNotation("member")
        KotlinKinds.FUNCTION_DECLARATION, KotlinKinds.PROPERTY_DECLARATION -> KindNotation("statement")
        else -> null
    }

    override fun project(node: DomNode, context: ProjectionContext): BlockNode = when (node.kind) {
        NodeKind.ROOT -> container(node, context, SlotCategory.DECLARATION, listOf(MEMBER_TEMPLATE, PROPERTY_TEMPLATE, FUNCTION_TEMPLATE), label = "Kotlin file")
        KotlinKinds.SOURCE_FILE -> container(node, context, SlotCategory.DECLARATION, listOf(MEMBER_TEMPLATE, PROPERTY_TEMPLATE, FUNCTION_TEMPLATE))
        KotlinKinds.CLASS_BODY, KotlinKinds.ENUM_CLASS_BODY -> {
            container(node, context, SlotCategory.DECLARATION, listOf(MEMBER_TEMPLATE, PROPERTY_TEMPLATE, FUNCTION_TEMPLATE))
        }
        KotlinKinds.FUNCTION_BODY, KotlinKinds.CONTROL_STRUCTURE_BODY,
        KotlinKinds.LAMBDA_LITERAL -> bodyContainer(node, context)
        KotlinKinds.IF_EXPRESSION, KotlinKinds.WHILE_STATEMENT -> conditional(node, context)
        KotlinKinds.TRY_EXPRESSION -> tryExpression(node, context)
        KotlinKinds.PROPERTY_DECLARATION -> property(node, context)
        KotlinKinds.CALL_EXPRESSION, KotlinKinds.NAVIGATION_EXPRESSION -> collapsedCall(node, context)
        KotlinKinds.ANNOTATED_LAMBDA -> annotatedLambda(node, context)
        KotlinKinds.JUMP_EXPRESSION -> jump(node, context)
        KotlinKinds.IMPORT_LIST -> container(node, context, SlotCategory.DECLARATION, emptyList())
        KotlinKinds.STATEMENTS -> {
            container(node, context, SlotCategory.STATEMENT, listOf(STATEMENT_TEMPLATE, LOCAL_PROPERTY_TEMPLATE))
        }
        in KotlinKinds.literals -> context.block(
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
            label = headerLabel(node.kind) ?: jumpLabel(node, context),
            valueKind = valueKindOf(node, context),
            jump = node.kind == KotlinKinds.JUMP_EXPRESSION,
        )
    }

    private fun annotatedLambda(node: DomNode, context: ProjectionContext): BlockNode {
        val literal = node.children.singleOrNull { child -> child.kind == KotlinKinds.LAMBDA_LITERAL }
        if (literal != null && literal.range.start == node.range.start) {
            context.child(literal)?.let { return it }
        }
        return context.block(
            node.kind,
            node.range,
            context.carve(node),
            anchor = node,
            label = headerLabel(node.kind),
            valueKind = valueKindOf(node, context),
        )
    }

    private fun collapsedCall(node: DomNode, context: ProjectionContext): BlockNode {
        fun carved(): BlockNode = context.block(
            node.kind,
            node.range,
            context.carve(node),
            anchor = node,
            label = headerLabel(node.kind) ?: jumpLabel(node, context),
            valueKind = valueKindOf(node, context),
            jump = node.kind == KotlinKinds.JUMP_EXPRESSION,
        )
        val chain = mutableListOf<DomNode>()
        var receiver: DomNode? = null
        var current: DomNode? = node
        while (current != null && (current.kind == KotlinKinds.CALL_EXPRESSION ||
                current.kind == KotlinKinds.NAVIGATION_EXPRESSION)) {
            chain += current
            val next = current.children.firstOrNull() ?: return carved()
            if (next.kind == KotlinKinds.CALL_EXPRESSION || next.kind == KotlinKinds.NAVIGATION_EXPRESSION) {
                current = next
            } else {
                receiver = next
                current = null
            }
        }
        if (chain.isEmpty()) return carved()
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
        fun slotOf(child: DomNode) {
            gap("separator", child.range.start)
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
        if (receiver != null && receiver.kind == KotlinKinds.SIMPLE_IDENTIFIER) {
            gap("open", receiver.range.start)
            parts += BlockPart.Field(
                context.field(
                    "qualifier",
                    slice(context, receiver.range.start, receiver.range.end),
                    editable = true,
                    range = receiver.range,
                ),
            )
            cursor = receiver.range.end
        } else if (receiver != null) {
            slotOf(receiver)
        }
        var lastName: DomNode? = null
        chain.asReversed().forEach { link ->
            val suffix = link.children.getOrNull(1) ?: return@forEach
            if (link.kind == KotlinKinds.NAVIGATION_EXPRESSION) {
                suffix.children.forEach { part ->
                    if (part.kind == KotlinKinds.SIMPLE_IDENTIFIER) {
                        lastName = part
                        gap("separator", part.range.start)
                        parts += BlockPart.Field(
                            context.field(
                                "name",
                                slice(context, part.range.start, part.range.end),
                                editable = true,
                                range = part.range,
                            ),
                        )
                        cursor = part.range.end
                    } else {
                        slotOf(part)
                    }
                }
            } else {
                suffix.children.forEach { part ->
                    if (part.kind.id.endsWith("value_arguments")) {
                        part.children.forEach { wrapped ->
                            val arg = wrapped.children.lastOrNull { child ->
                                child.kind.id != "kotlin.annotation"
                            } ?: wrapped
                            slotOf(arg)
                        }
                    } else {
                        slotOf(part)
                    }
                }
                val valueArgs = suffix.children.firstOrNull { part ->
                    part.kind.id.endsWith("value_arguments")
                }
                val nameNode = lastName ?: receiver?.takeIf { it.kind == KotlinKinds.SIMPLE_IDENTIFIER }
                if (valueArgs != null && nameNode != null) {
                    missingParameterNames(nameNode, valueArgs.children.size, node, context).forEach { param ->
                        val at = maxOf(valueArgs.range.end - 1, cursor)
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
                }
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
            if (current.kind == KotlinKinds.FUNCTION_DECLARATION) {
                val declared = current.children.firstOrNull { child ->
                    child.kind == KotlinKinds.SIMPLE_IDENTIFIER
                }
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

    private fun parameterNamesOf(function: DomNode, context: ProjectionContext): List<String> {
        val params = function.children.firstOrNull { child ->
            child.kind.id.endsWith("function_value_parameters")
        } ?: return emptyList()
        return params.children.mapNotNull { param ->
            val identifier = param.children.firstOrNull { child ->
                child.kind == KotlinKinds.SIMPLE_IDENTIFIER
            } ?: return@mapNotNull null
            slice(context, identifier.range.start, identifier.range.end).trim()
        }
    }

    private fun jump(node: DomNode, context: ProjectionContext): BlockNode {
        if (jumpLabel(node, context) != "return") {
            return context.block(
                node.kind,
                node.range,
                context.carve(node),
                anchor = node,
                label = jumpLabel(node, context),
                valueKind = valueKindOf(node, context),
                jump = true,
            )
        }
        val value = node.children.lastOrNull { child -> child.kind.id != "kotlin.label" }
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
                    valueKind = enclosingReturnKind(node, context, value),
                ),
            )
            if (value.range.end < node.range.end) {
                parts += BlockPart.Field(
                    context.field("close", slice(context, value.range.end, node.range.end), editable = false),
                )
            }
        } else {
            parts += BlockPart.Field(
                context.field("open", slice(context, node.range.start, node.range.end), editable = false),
            )
            parts += BlockPart.Slot(
                context.slot(
                    category = SlotCategory.EXPRESSION,
                    children = emptyList(),
                    multiple = false,
                    range = TextRange(node.range.end, node.range.end),
                    valueKind = enclosingReturnKind(node, context, null),
                ),
            )
        }
        return context.block(
            node.kind,
            node.range,
            parts,
            anchor = node,
            label = "return",
            valueKind = valueKindOf(node, context),
            jump = true,
        )
    }

    private fun enclosingReturnKind(node: DomNode, context: ProjectionContext, value: DomNode?): ValueKind {
        var cursor = node.parent
        while (cursor != null && cursor.kind != KotlinKinds.FUNCTION_DECLARATION) {
            cursor = cursor.parent
        }
        val fn = cursor ?: return ValueKind.UNKNOWN
        val paramsIndex = fn.children.indexOfFirst { child ->
            child.kind.id.endsWith("function_value_parameters")
        }
        val type = fn.children.drop(if (paramsIndex >= 0) paramsIndex + 1 else 1)
            .firstOrNull { child -> child.kind in TYPE_KINDS }
        return when {
            type != null -> kindOfType(type, context)
            value != null -> valueKindOf(value, context)
            else -> ValueKind.UNKNOWN
        }
    }

    private fun property(node: DomNode, context: ProjectionContext): BlockNode {
        val declarationIndex = node.children.indexOfFirst { child ->
            child.kind == KotlinKinds.VARIABLE_DECLARATION
        }
        val declaredType = if (declarationIndex >= 0) {
            node.children[declarationIndex].children.drop(1)
                .lastOrNull { child -> child.kind in TYPE_KINDS }
        } else {
            null
        }
        val valueIndex = node.children.lastIndex.takeIf { last ->
            declarationIndex >= 0 && last > declarationIndex
        }
        val parts = mutableListOf<BlockPart>()
        var cursor = node.range.start
        node.children.forEachIndexed { index, child ->
            if (child.range.start > cursor) {
                parts += BlockPart.Field(
                    context.field(
                        if (index == 0) "open" else "separator",
                        slice(context, cursor, child.range.start),
                        editable = false,
                        range = TextRange(cursor, child.range.start),
                    ),
                )
            }
            val slotKind = when {
                index != valueIndex -> ValueKind.UNKNOWN
                declaredType != null -> kindOfType(declaredType, context)
                else -> valueKindOf(child, context)
            }
            parts += BlockPart.Slot(
                context.slot(
                    category = SlotCategory.OPAQUE,
                    children = listOfNotNull(context.child(child)),
                    multiple = false,
                    range = child.range,
                    valueKind = slotKind,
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
            variable = true,
        )
    }

    private fun kindOfType(type: DomNode, context: ProjectionContext): ValueKind {
        val text = slice(context, type.range.start, type.range.end).trim().trimEnd('?')
        return when {
            text in NUMBER_TYPE_NAMES -> ValueKind.NUMBER
            text == "Boolean" -> ValueKind.BOOLEAN
            text in STRING_TYPE_NAMES -> ValueKind.STRING
            text.startsWith("Array") -> ValueKind.ARRAY
            text.isEmpty() -> ValueKind.UNKNOWN
            else -> ValueKind.OBJECT
        }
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

    private fun tryExpression(node: DomNode, context: ProjectionContext): BlockNode {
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
                child.kind.id.endsWith("catch_block") || child.kind.id.endsWith("finally_block") ->
                    child.children.lastOrNull { it.kind == KotlinKinds.STATEMENTS }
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

    private fun jumpLabel(node: DomNode, context: ProjectionContext): String? {
        if (node.kind != KotlinKinds.JUMP_EXPRESSION) return null
        val head = slice(context, node.range.start, minOf(node.range.end, node.range.start + 9)).trimStart()
        return when {
            head.startsWith("return") -> "return"
            head.startsWith("throw") -> "throw"
            head.startsWith("break") -> "break"
            head.startsWith("continue") -> "continue"
            else -> null
        }
    }

    private fun headerLabel(kind: NodeKind): String? = when (kind) {
        KotlinKinds.CLASS_DECLARATION -> "class"
        KotlinKinds.OBJECT_DECLARATION, KotlinKinds.COMPANION_OBJECT -> "object"
        KotlinKinds.FUNCTION_DECLARATION -> "function"
        KotlinKinds.SECONDARY_CONSTRUCTOR -> "constructor"
        KotlinKinds.TYPE_ALIAS -> "typealias"
        KotlinKinds.IF_EXPRESSION -> "if"
        KotlinKinds.WHILE_STATEMENT -> "while"
        KotlinKinds.DO_WHILE_STATEMENT -> "do"
        KotlinKinds.FOR_STATEMENT -> "for"
        KotlinKinds.TRY_EXPRESSION -> "try"
        KotlinKinds.WHEN_EXPRESSION -> "when"
        KotlinKinds.CALL_EXPRESSION -> "call"
        else -> null
    }

    private fun valueKindOf(node: DomNode, context: ProjectionContext): ValueKind = when (node.kind) {
        KotlinKinds.INTEGER_LITERAL, KotlinKinds.HEX_LITERAL, KotlinKinds.BIN_LITERAL,
        KotlinKinds.LONG_LITERAL, KotlinKinds.UNSIGNED_LITERAL,
        KotlinKinds.REAL_LITERAL -> ValueKind.NUMBER
        KotlinKinds.STRING_LITERAL, KotlinKinds.CHARACTER_LITERAL -> ValueKind.STRING
        KotlinKinds.BOOLEAN_LITERAL -> ValueKind.BOOLEAN
        KotlinKinds.NULL_LITERAL -> ValueKind.NULL
        KotlinKinds.COMPARISON, KotlinKinds.EQUALITY, KotlinKinds.CONJUNCTION,
        KotlinKinds.DISJUNCTION, KotlinKinds.CHECK_EXPRESSION -> ValueKind.BOOLEAN
        KotlinKinds.ADDITIVE, KotlinKinds.MULTIPLICATIVE -> ValueKind.NUMBER
        KotlinKinds.PREFIX_EXPRESSION -> unaryValueKind(node, context)
        KotlinKinds.POSTFIX_EXPRESSION -> postfixValueKind(node, context)
        KotlinKinds.AS_EXPRESSION -> castValueKind(node, context)
        KotlinKinds.CALL_EXPRESSION -> trailingLambdaValueKind(node, context)
        KotlinKinds.PARENTHESIZED ->
            node.children.singleOrNull()?.let { child -> valueKindOf(child, context) } ?: ValueKind.UNKNOWN
        else -> ValueKind.UNKNOWN
    }

    private fun trailingLambdaValueKind(node: DomNode, context: ProjectionContext): ValueKind {
        val suffix = node.children.lastOrNull() ?: return ValueKind.UNKNOWN
        val lambda = suffix.children.lastOrNull { child -> child.kind == KotlinKinds.ANNOTATED_LAMBDA }
            ?: return ValueKind.UNKNOWN
        val literal = lambda.children.lastOrNull { child -> child.kind == KotlinKinds.LAMBDA_LITERAL }
            ?: return ValueKind.UNKNOWN
        val statements = literal.children.singleOrNull { child -> child.kind == KotlinKinds.STATEMENTS }
            ?: return ValueKind.UNKNOWN
        val last = statements.children.lastOrNull() ?: return ValueKind.UNKNOWN
        return valueKindOf(last, context)
    }

    private fun castValueKind(node: DomNode, context: ProjectionContext): ValueKind {
        val type = node.children.getOrNull(1) ?: return ValueKind.UNKNOWN
        val text = slice(context, type.range.start, type.range.end).trim().trimEnd('?')
        return when {
            text in NUMBER_TYPE_NAMES -> ValueKind.NUMBER
            text == "Boolean" -> ValueKind.BOOLEAN
            text in STRING_TYPE_NAMES -> ValueKind.STRING
            text.startsWith("Array") -> ValueKind.ARRAY
            else -> ValueKind.OBJECT
        }
    }

    private fun unaryValueKind(node: DomNode, context: ProjectionContext): ValueKind {
        val operand = node.children.firstOrNull() ?: return ValueKind.UNKNOWN
        return when (slice(context, node.range.start, operand.range.start).trim()) {
            "!" -> ValueKind.BOOLEAN
            "-", "+" -> ValueKind.NUMBER
            else -> ValueKind.UNKNOWN
        }
    }

    private fun postfixValueKind(node: DomNode, context: ProjectionContext): ValueKind {
        val operand = node.children.firstOrNull() ?: return ValueKind.UNKNOWN
        return when (slice(context, operand.range.end, node.range.end).trim()) {
            "++", "--" -> ValueKind.NUMBER
            else -> ValueKind.UNKNOWN
        }
    }

    private fun bodyContainer(node: DomNode, context: ProjectionContext): BlockNode {
        val statements = node.children.singleOrNull { child -> child.kind == KotlinKinds.STATEMENTS }
        return if (statements == null) {
            container(node, context, SlotCategory.STATEMENT, listOf(STATEMENT_TEMPLATE, LOCAL_PROPERTY_TEMPLATE) + COMPOSE_TEMPLATES)
        } else {
            container(
                node,
                context,
                SlotCategory.STATEMENT,
                listOf(STATEMENT_TEMPLATE, LOCAL_PROPERTY_TEMPLATE) + COMPOSE_TEMPLATES,
                members = statements.children,
            )
        }
    }

    private fun container(
        node: DomNode,
        context: ProjectionContext,
        category: SlotCategory,
        templates: List<BlockTemplate>,
        members: List<DomNode> = node.children,
        label: String? = null,
    ): BlockNode {
        val children = members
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

private val MEMBER_TEMPLATE = BlockTemplate("member", KotlinKinds.CLASS_DECLARATION, "class Member\n", "")

private val PROPERTY_TEMPLATE = BlockTemplate("property", KotlinKinds.PROPERTY_DECLARATION, "val name: Int = 0\n", "")

private val FUNCTION_TEMPLATE = BlockTemplate("function", KotlinKinds.FUNCTION_DECLARATION, "fun function() {\n\n}\n", "")

private val STATEMENT_TEMPLATE = BlockTemplate("statement", KotlinKinds.JUMP_EXPRESSION, "return\n", "")

private val LOCAL_PROPERTY_TEMPLATE = BlockTemplate("local-property", KotlinKinds.PROPERTY_DECLARATION, "val name: Int = 0\n", "")

private val COMPOSE_TEMPLATES = listOf(
    BlockTemplate("column", KotlinKinds.CALL_EXPRESSION, "Column {\n\n}\n", ""),
    BlockTemplate("row", KotlinKinds.CALL_EXPRESSION, "Row {\n\n}\n", ""),
    BlockTemplate("box", KotlinKinds.CALL_EXPRESSION, "Box {\n\n}\n", ""),
    BlockTemplate("text", KotlinKinds.CALL_EXPRESSION, "Text(text = \"\")\n", ""),
    BlockTemplate("button", KotlinKinds.CALL_EXPRESSION, "Button(onClick = {}) {\n\n}\n", ""),
    BlockTemplate("text-field", KotlinKinds.CALL_EXPRESSION, "TextField(value = \"\", onValueChange = {})\n", ""),
    BlockTemplate("spacer", KotlinKinds.CALL_EXPRESSION, "Spacer(modifier = Modifier)\n", ""),
)

private val NUMBER_TYPE_NAMES = setOf(
    "Byte", "Short", "Int", "Long", "Float", "Double", "UByte", "UShort", "UInt", "ULong",
)

private val STRING_TYPE_NAMES = setOf("String", "Char")

private val TYPE_KINDS = setOf(
    NodeKind("kotlin.user_type"),
    NodeKind("kotlin.nullable_type"),
    NodeKind("kotlin.not_nullable_type"),
    NodeKind("kotlin.parenthesized_type"),
    NodeKind("kotlin.simple_identifier"),
)
