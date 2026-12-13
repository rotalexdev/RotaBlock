package dev.rotalex.rotablock.core.engine

import dev.rotalex.rotablock.core.block.BLOCK_MAPPING_EP
import dev.rotalex.rotablock.core.block.BlockEdit
import dev.rotalex.rotablock.core.block.BlockId
import dev.rotalex.rotablock.core.block.BlockMapping
import dev.rotalex.rotablock.core.block.BlockNode
import dev.rotalex.rotablock.core.block.BlockPart
import dev.rotalex.rotablock.core.block.BlockRef
import dev.rotalex.rotablock.core.block.BlockSlot
import dev.rotalex.rotablock.core.block.BlockTree
import dev.rotalex.rotablock.core.block.LayoutContext
import dev.rotalex.rotablock.core.block.LayoutPolicy
import dev.rotalex.rotablock.core.block.SlotRef
import dev.rotalex.rotablock.core.language.DocumentEdit
import dev.rotalex.rotablock.core.language.ExtensionPoint
import dev.rotalex.rotablock.core.language.TextRange

/**
 * Turns one intent into the document edits that realize it against the tree it was derived from.
 *
 * Every variant resolves its references first, so a reference that no longer resolves yields an empty list
 * instead of throwing. The layout rules of the tree's language decide which owned syntax disappears with an
 * element and which separators appear around a new one; the engine itself never computes whitespace, it
 * adds the element's own text and validates the combined list.
 *
 * The result is deterministic and minimal: edits that address the same offset merge, adjacent deletions
 * collapse, and the list descends by offset so applying it invalidates nothing.
 */
class EditCompiler(
    private val mappings: ExtensionPoint<BlockMapping> = BLOCK_MAPPING_EP,
) {
    /** Compiles [edit] against [tree], returning the edits in descending offset order. */
    fun compile(edit: BlockEdit, tree: BlockTree): List<DocumentEdit> = compile(edit, tree, null)

    /**
     * Compiles [edit] against [tree] and the exact [source] text it was projected from, when given.
     *
     * Range edits take their text verbatim from [source]; without it they reconstruct the span from
     * the tree's ranged fields, which never invents a separator the source did not have.
     */
    fun compile(edit: BlockEdit, tree: BlockTree, source: CharSequence?): List<DocumentEdit> {
        val layout = layoutOf(tree)
        val edits = when (edit) {
            is BlockEdit.SetField -> setField(edit, tree)
            is BlockEdit.ReplaceWithText -> replaceWithText(edit, tree, layout)
            is BlockEdit.Delete -> remove(edit.block.id, tree, layout, source)
            is BlockEdit.InsertTemplate -> insert(
                edit.slot,
                edit.template.insertionText,
                tree,
                layout,
                insertedJump = mappingOf(tree)?.isJump(edit.template.kind) == true,
            )
            is BlockEdit.Wrap -> wrap(edit.block.id, edit.template.prefix, edit.template.suffix, tree)
            is BlockEdit.Move -> move(edit, tree, layout, source)
            is BlockEdit.Duplicate -> duplicate(edit.block.id, tree, layout)
            is BlockEdit.MoveRange -> moveRange(edit, tree, layout, source)
            is BlockEdit.DeleteRange -> deleteRange(edit, tree, layout, source)
            is BlockEdit.WrapRange -> wrapRange(edit, tree, layout, source)
        }
        return TextEdits.normalize(edits, tree.root.range.end)
    }

    /**
     * The edits that split the element [id] at [offset], or none when its layout policy does not split.
     *
     * A split is the layout's answer to committing a field with `Enter` (§9.4). The policy may only edit
     * inside the element, so it cannot move text the element does not own.
     */
    fun split(id: BlockId, offset: Int, tree: BlockTree): List<DocumentEdit> {
        val block = tree.block(id) ?: return emptyList()
        if (offset < block.range.start || offset > block.range.end) return emptyList()
        val layout = layoutOf(tree)
        val edits = layout.onSplit(block.range, offset, LayoutContext(element = block.range, previous = null, next = null))
        edits.forEach { edit ->
            if (edit.offset < block.range.start || edit.offset > block.range.end) {
                throw IllegalStateException("A layout policy may only split inside ${block.range}, but placed an edit at ${edit.offset}.")
            }
        }
        return TextEdits.normalize(edits, tree.root.range.end)
    }

    private fun mappingOf(tree: BlockTree): BlockMapping? =
        MappingResolver.mappingFor(mappings, tree.language)

    private fun layoutOf(tree: BlockTree): LayoutPolicy =
        mappingOf(tree)?.layout ?: LayoutPolicy.NONE

    private fun setField(edit: BlockEdit.SetField, tree: BlockTree): List<DocumentEdit> {
        val block = tree.block(edit.target.id) ?: return emptyList()
        val field = block.fields.getOrNull(edit.fieldIndex) ?: return emptyList()
        if (!field.editable) return emptyList()
        val range = field.range ?: return emptyList()
        return listOf(DocumentEdit(range.start, range.length, edit.text))
    }

    private fun replaceWithText(
        edit: BlockEdit.ReplaceWithText,
        tree: BlockTree,
        layout: LayoutPolicy,
    ): List<DocumentEdit> {
        val target = slotOf(edit.slot, tree) ?: return emptyList()
        if (edit.slot.index > target.children.size) return emptyList()
        if (edit.slot.index == target.children.size) return insert(edit.slot, edit.text, tree, layout)
        val child = target.children[edit.slot.index]
        return listOf(DocumentEdit(child.range.start, child.range.length, edit.text))
    }

    private fun remove(id: BlockId, tree: BlockTree, layout: LayoutPolicy, source: CharSequence?): List<DocumentEdit> {
        val run = runOf(id, 1, tree) ?: return emptyList()
        return removeRun(withLeadingTrivia(run, tree, source, whitespaceOnly = true), layout)
    }

    private fun removeRun(run: Run, layout: LayoutPolicy): List<DocumentEdit> {
        val siblings = run.slot.children
        val context = LayoutContext(
            element = run.span,
            previous = siblings.getOrNull(run.index - 1)?.range,
            next = siblings.getOrNull(run.index + run.blocks.size)?.range,
        )
        return layout.onDelete(run.span, context) +
            DocumentEdit(run.span.start, run.span.length, "")
    }

    private fun deleteRange(
        edit: BlockEdit.DeleteRange,
        tree: BlockTree,
        layout: LayoutPolicy,
        source: CharSequence?,
    ): List<DocumentEdit> {
        val run = runOf(edit.first.id, edit.count, tree) ?: return emptyList()
        return removeRun(withLeadingTrivia(run, tree, source, whitespaceOnly = true), layout)
    }

    private fun wrapRange(
        edit: BlockEdit.WrapRange,
        tree: BlockTree,
        layout: LayoutPolicy,
        source: CharSequence?,
    ): List<DocumentEdit> {
        val run = runOf(edit.first.id, edit.count, tree) ?: return emptyList()
        val wrapped = edit.template.prefix + textOf(run.span, tree, source) + edit.template.suffix
        return listOf(DocumentEdit(run.span.start, run.span.length, wrapped))
    }

    private fun moveRange(
        edit: BlockEdit.MoveRange,
        tree: BlockTree,
        layout: LayoutPolicy,
        source: CharSequence?,
    ): List<DocumentEdit> {
        val run = runOf(edit.first.id, edit.count, tree) ?: return emptyList()
        val target = slotOf(edit.target, tree) ?: return emptyList()
        if (edit.target.index > target.children.size) return emptyList()
        val expanded = if (source != null) withLeadingTrivia(run, tree, source, whitespaceOnly = false) else run
        val stays = expanded.slot === target &&
            edit.target.index in expanded.index..(expanded.index + expanded.blocks.size)
        if (stays) return emptyList()
        if (target !== expanded.slot && expanded.blocks.any { block -> block.jump } &&
            !(expanded.blocks.last().jump &&
                expanded.blocks.dropLast(1).none { block -> block.jump } &&
                edit.target.index == target.children.size)
        ) {
            return emptyList()
        }
        val moved = textOf(expanded.span, tree, source)
        val insertion = insert(
            edit.target,
            moved,
            tree,
            layout,
            insertedJump = expanded.blocks.any { block -> block.jump },
        )
        if (insertion.isEmpty()) return emptyList()
        val removal = removeRun(expanded, layout)
        return removal + insertion
    }

    private fun withLeadingTrivia(run: Run, tree: BlockTree, source: CharSequence?, whitespaceOnly: Boolean): Run {
        val trivia = mappingOf(tree)?.triviaKinds.orEmpty()
        if (trivia.isEmpty()) return run
        val siblings = run.slot.children
        var start = run.index
        while (start > 0 && siblings[start - 1].kind in trivia) start--
        if (start == run.index) return run
        if (whitespaceOnly && source != null) {
            val previous = siblings.getOrNull(start - 1)
            if (previous != null) {
                val gapEnd = siblings[start].range.start
                if (previous.range.end in 0..gapEnd && gapEnd <= source.length) {
                    val gap = source.subSequence(previous.range.end, gapEnd)
                    if (gap.any { character -> !character.isWhitespace() }) return run
                }
            }
        }
        val blocks = siblings.subList(start, run.index + run.blocks.size)
        return Run(run.slot, start, blocks, TextRange(blocks.first().range.start, blocks.last().range.end))
    }

    private fun runOf(id: BlockId, count: Int, tree: BlockTree): Run? {
        val position = positionsOf(tree)[id] ?: return null
        val end = if (position.slot.multiple) {
            (position.index + count.coerceAtLeast(1)).coerceAtMost(position.slot.children.size)
        } else {
            position.index + 1
        }
        val blocks = position.slot.children.subList(position.index, end)
        if (blocks.isEmpty()) return null
        return Run(position.slot, position.index, blocks, TextRange(blocks.first().range.start, blocks.last().range.end))
    }

    private class Run(val slot: BlockSlot, val index: Int, val blocks: List<BlockNode>, val span: TextRange)

    private fun insert(
        slot: SlotRef,
        text: String,
        tree: BlockTree,
        layout: LayoutPolicy,
        insertedJump: Boolean = false,
    ): List<DocumentEdit> {
        val target = slotOf(slot, tree) ?: return emptyList()
        if (slot.index > target.children.size) return emptyList()
        if (insertedJump && slot.index < target.children.size) return emptyList()
        if (slot.index > 0 && target.children[slot.index - 1].jump) return emptyList()
        val offset = insertionOffset(slot, target) ?: return emptyList()
        val owner = tree.block(slot.owner.id)
        val emptySingle = target.children.isEmpty() && !target.multiple
        val context = LayoutContext(
            element = TextRange(offset, offset),
            previous = if (slot.index == 0) {
                if (emptySingle) owner?.slots?.getOrNull(slot.slotIndex - 1)?.children?.lastOrNull()?.range else null
            } else {
                target.children[slot.index - 1].range
            },
            next = target.children.getOrNull(slot.index)?.range
                ?: if (emptySingle) {
                    owner?.slots?.getOrNull(slot.slotIndex + 1)?.children?.firstOrNull()?.range
                } else {
                    null
                },
        )
        val separators = layout.onInsert(offset, text, context)
        separators.forEach { edit ->
            if (edit.offset != offset && edit.offset != offset + text.length) {
                throw IllegalStateException("A layout policy may only place a separator at ${offset} or ${offset + text.length}, but placed one at ${edit.offset}.")
            }
        }
        val leading = separators.filter { it.offset == offset }.joinToString("") { separator(it) }
        val trailing = separators.filter { it.offset == offset + text.length }.joinToString("") { separator(it) }
        return listOf(DocumentEdit(offset, 0, leading + text + trailing))
    }

    private fun wrap(id: BlockId, prefix: String, suffix: String, tree: BlockTree): List<DocumentEdit> {
        val block = tree.block(id) ?: return emptyList()
        val wrapped = prefix + textOf(block) + suffix
        return listOf(DocumentEdit(block.range.start, block.range.length, wrapped))
    }

    private fun move(
        edit: BlockEdit.Move,
        tree: BlockTree,
        layout: LayoutPolicy,
        source: CharSequence?,
    ): List<DocumentEdit> =
        moveRange(BlockEdit.MoveRange(edit.block, 1, edit.target), tree, layout, source)

    private fun duplicate(id: BlockId, tree: BlockTree, layout: LayoutPolicy): List<DocumentEdit> {
        val block = tree.block(id) ?: return emptyList()
        val position = positionsOf(tree)[id] ?: return emptyList()
        if (!position.slot.multiple) return emptyList()
        val reference = SlotRef(BlockRef(position.owner), position.slotIndex, position.index + 1)
        return insert(reference, textOf(block), tree, layout, insertedJump = block.jump)
    }

    private fun separator(edit: DocumentEdit): String {
        if (edit.oldLength != 0) {
            throw IllegalStateException("A layout policy may only insert around a new element, but asked to remove at ${edit.offset}.")
        }
        return edit.newText
    }

    private fun slotOf(reference: SlotRef, tree: BlockTree): BlockSlot? =
        tree.block(reference.owner.id)?.slots?.getOrNull(reference.slotIndex)

    private fun insertionOffset(slot: SlotRef, target: BlockSlot): Int? = when {
        slot.index == target.children.size ->
            target.children.lastOrNull()?.range?.end ?: target.range?.start
        else -> target.children[slot.index].range.start
    }

    private fun positionsOf(tree: BlockTree): Map<BlockId, Position> {
        val positions = mutableMapOf<BlockId, Position>()
        fun visit(node: BlockNode) {
            node.slots.forEachIndexed { slotIndex, slot ->
                slot.children.forEachIndexed { index, child ->
                    positions[child.id] = Position(node.id, slotIndex, slot, index)
                    visit(child)
                }
            }
        }
        visit(tree.root)
        return positions
    }


    private fun textOf(span: TextRange, tree: BlockTree, source: CharSequence?): String {
        if (source != null && span.start >= 0 && span.end <= source.length && span.start <= span.end) {
            return source.subSequence(span.start, span.end).toString()
        }
        val pieces = mutableListOf<Pair<Int, String>>()
        fun visit(block: BlockNode) {
            block.parts.forEach { part ->
                when (part) {
                    is BlockPart.Field -> {
                        val range = part.field.range
                        if (range != null && range.start >= span.start && range.end <= span.end) {
                            pieces += range.start to part.field.text
                        }
                    }
                    is BlockPart.Slot -> part.slot.children.forEach(::visit)
                }
            }
        }
        visit(tree.root)
        return pieces.sortedBy { it.first }.joinToString("") { it.second }
    }

    private fun textOf(block: BlockNode): String = buildString {
        block.parts.forEach { part ->
            when (part) {
                is BlockPart.Field -> append(part.field.text)
                is BlockPart.Slot -> part.slot.children.forEach { append(textOf(it)) }
            }
        }
    }

    private class Position(val owner: BlockId, val slotIndex: Int, val slot: BlockSlot, val index: Int)
}
