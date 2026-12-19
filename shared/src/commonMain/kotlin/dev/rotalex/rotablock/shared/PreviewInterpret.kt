package dev.rotalex.rotablock.shared

import dev.rotalex.rotablock.core.block.BlockNode
import dev.rotalex.rotablock.core.block.BlockPart
import dev.rotalex.rotablock.core.block.BlockTree
import dev.rotalex.rotablock.core.block.SlotCategory
import dev.rotalex.rotablock.lang.kotlin.TreeSitterKotlin

/** The render tree of a generated Compose screen, interpreted from the document's blocks. */
sealed interface PreviewNode {
    /** A vertical stack of [children]. */
    class Column(val children: List<PreviewNode>) : PreviewNode

    /** A horizontal stack of [children]. */
    class Row(val children: List<PreviewNode>) : PreviewNode

    /** A box stacking [children] on top of each other. */
    class Box(val children: List<PreviewNode>) : PreviewNode

    /** A line of [text]. */
    class Text(val text: String) : PreviewNode

    /** A button labeled by its body subtree's texts. */
    class Button(val label: String) : PreviewNode

    /** A text field showing [value]. */
    class TextField(val value: String) : PreviewNode

    /** Empty vertical space of [heightDp]. */
    class Spacer(val heightDp: Int) : PreviewNode

    /** A call outside the supported subset, named for the reader. */
    class Unsupported(val name: String) : PreviewNode
}

private fun BlockNode.calleeName(): String? =
    fields.firstOrNull { field -> field.role == "qualifier" || field.role == "name" }
        ?.text?.substringAfterLast('.')?.trim()

private fun BlockNode.firstStringLiteral(): String? {
    fields.firstOrNull { candidate -> candidate.editable && candidate.text.trim().startsWith("\"") }
        ?.let { return it.text.trim().removeSurrounding("\"") }
    slots.forEach { slot ->
        slot.children.forEach { child -> child.firstStringLiteral()?.let { return it } }
    }
    return null
}

private fun BlockNode.childrenOfSlots(): List<BlockNode> =
    slots.flatMap { slot -> slot.children }

/**
 * The statements a block directly holds, seeing through the transparent body containers the
 * Kotlin projection puts between a call and its trailing-lambda statements: a lambda literal,
 * a function body, a statements list or a control-structure body is a holder, never a call.
 */
private fun BlockNode.statementChildren(): List<BlockNode> =
    slots.flatMap { slot ->
        slot.children.flatMap { child ->
            if (child.isBodyContainer()) child.statementChildren() else listOf(child)
        }
    }

private fun BlockNode.isBodyContainer(): Boolean {
    val id = kind.id
    return id.endsWith("function_body") || id.endsWith("lambda_literal") ||
        id.endsWith("statements") || id.endsWith("control_structure_body")
}

private fun BlockNode.labelText(): String {
    firstStringLiteral()?.let { return it }
    fun visit(node: BlockNode): String? {
        node.fields.firstOrNull { field -> field.editable && field.role != "qualifier" }
            ?.let { return it.text }
        node.slots.forEach { slot ->
            slot.children.forEach { child -> visit(child)?.let { return it } }
        }
        return null
    }
    return visit(this).orEmpty()
}

private fun interpret(node: BlockNode): PreviewNode? {
    val name = node.calleeName()
        ?: (node.fields.firstOrNull { field -> field.editable }?.text?.trim()?.takeIf { it.isNotBlank() }
            ?: node.label?.trim()?.takeIf { it.isNotBlank() })
        ?: return PreviewNode.Unsupported("call")
    val kids = node.statementChildren()
    return when (name) {
        "Column" -> PreviewNode.Column(kids.mapNotNull(::interpret))
        "Row" -> PreviewNode.Row(kids.mapNotNull(::interpret))
        "Box" -> PreviewNode.Box(kids.mapNotNull(::interpret))
        "Text" -> PreviewNode.Text(node.labelText())
        "Button" -> PreviewNode.Button(
            kids.firstNotNullOfOrNull { kid -> kid.labelText().ifBlank { null } }
                ?: node.labelText().ifBlank { "Button" },
        )
        "TextField" -> PreviewNode.TextField(node.labelText())
        "Spacer" -> PreviewNode.Spacer(16)
        else -> PreviewNode.Unsupported(name)
    }
}

private fun BlockNode.declaredName(): String? =
    fields.firstOrNull { field -> field.role == "name" }
        ?.text?.trim()?.substringBefore('(')?.trim()
        ?: fields.firstOrNull { field -> field.editable }
            ?.text?.trim()?.substringBefore('(')?.trim()
        ?: label

private val COMPOSE_NAMES = setOf("Column", "Row", "Box", "Text", "Button", "TextField", "Spacer")

private fun BlockNode.containsComposeCall(): Boolean {
    if (calleeName() in COMPOSE_NAMES) return true
    slots.forEach { slot ->
        slot.children.forEach { child -> if (child.containsComposeCall()) return true }
    }
    return false
}

private fun BlockNode.bodyChild(): BlockNode? =
    slots.flatMap { slot -> slot.children }.firstOrNull { child ->
        child.kind.id.endsWith("function_body") || child.containsComposeCall() && child.calleeName() == null
    } ?: slots.flatMap { slot -> slot.children }.firstOrNull { child -> child.containsComposeCall() }

private fun findScreenBody(root: BlockNode): BlockNode? {
    var found: BlockNode? = null
    fun visit(node: BlockNode) {
        if (found != null) return
        val name = node.declaredName() ?: node.calleeName()
        val named = name == "HomeScreen" || name == "setContent"
        if (named || node.kind.id.endsWith("function_declaration") && node.containsComposeCall()) {
            found = node.bodyChild() ?: node
            return
        }
        node.slots.forEach { slot -> slot.children.forEach(::visit) }
    }
    visit(root)
    return found
}

/**
 * The render tree of the generated screen in [tree], or `null` when the document has no
 * screen to show: either it is not Kotlin, or no composable screen can be found in it.
 */
internal fun previewTreeOf(tree: BlockTree): PreviewNode? {
    if (tree.language != TreeSitterKotlin.id) return null
    val screen = findScreenBody(tree.root) ?: return null
    val body = screen.statementChildren()
    val nodes = body.mapNotNull(::interpret)
    if (nodes.isEmpty()) return null
    val single = nodes.singleOrNull()
    return if (single is PreviewNode.Column && body.size == 1) {
        PreviewNode.Column(single.children)
    } else {
        PreviewNode.Column(nodes)
    }
}
