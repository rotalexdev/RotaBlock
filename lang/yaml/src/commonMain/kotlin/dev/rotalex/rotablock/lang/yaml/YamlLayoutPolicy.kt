package dev.rotalex.rotablock.lang.yaml

import dev.rotalex.rotablock.core.block.IndentStyle
import dev.rotalex.rotablock.core.block.LayoutContext
import dev.rotalex.rotablock.core.block.LayoutPolicy
import dev.rotalex.rotablock.core.block.SeparatorStyle
import dev.rotalex.rotablock.core.language.DocumentEdit
import dev.rotalex.rotablock.core.language.TextRange

/**
 * The layout YAML owns: elements on their own lines at two-space indents, no trailing separator.
 *
 * Removal takes the span to the following element — its line break and indentation — or the span from
 * the preceding element when it is last, so no blank line or stray indent survives the element. Insertion
 * places one line break before the new element when it joins behind a previous one, and after it when it
 * joins at the head. The indentation of the inserted line is the template's own: at the top level a new
 * element starts in column zero, and a nested insertion keeps the shape the user then repairs as text.
 */
object YamlLayoutPolicy : LayoutPolicy {
    override val separator: SeparatorStyle = SeparatorStyle.LineBreak

    override val trailingSeparator: Boolean = false

    override val indent: IndentStyle = IndentStyle.Spaces(2)

    override fun onDelete(elementRange: TextRange, context: LayoutContext): List<DocumentEdit> {
        val next = context.next
        val previous = context.previous
        return when {
            next != null -> listOf(DocumentEdit(elementRange.end, next.start - elementRange.end, ""))
            previous != null -> listOf(DocumentEdit(previous.end, elementRange.start - previous.end, ""))
            else -> emptyList()
        }
    }

    override fun onInsert(offset: Int, elementText: String, context: LayoutContext): List<DocumentEdit> =
        when {
            context.previous != null -> listOf(DocumentEdit(offset, 0, "\n"))
            context.next != null -> listOf(DocumentEdit(offset + elementText.length, 0, "\n"))
            else -> emptyList()
        }
}
