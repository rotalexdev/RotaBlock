package dev.rotalex.rotablock.lang.kotlin

import dev.rotalex.rotablock.core.block.IndentStyle
import dev.rotalex.rotablock.core.block.LayoutContext
import dev.rotalex.rotablock.core.block.LayoutPolicy
import dev.rotalex.rotablock.core.block.SeparatorStyle
import dev.rotalex.rotablock.core.language.DocumentEdit
import dev.rotalex.rotablock.core.language.TextRange

/**
 * The layout Kotlin owns: statements and members on their own lines, no trailing separator.
 *
 * Removal takes the span to the following element — its line break and indentation — or the span
 * from the preceding element when it is last, so no blank line survives the element. Insertion
 * places one line break before the new element when it joins behind a previous one, and after it
 * when it joins at the head. Indentation of inserted lines is the template's own; the policy never
 * re-indents surviving code.
 */
object KotlinLayoutPolicy : LayoutPolicy {
    override val separator: SeparatorStyle = SeparatorStyle.LineBreak

    override val trailingSeparator: Boolean = false

    override val indent: IndentStyle = IndentStyle.Spaces(4)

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
            context.next != null -> listOf(DocumentEdit(offset + elementText.length, 0, "\n"))
            context.previous != null -> listOf(DocumentEdit(offset, 0, "\n"))
            else -> emptyList()
        }
}
