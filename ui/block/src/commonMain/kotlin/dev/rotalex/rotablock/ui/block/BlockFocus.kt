package dev.rotalex.rotablock.ui.block

import androidx.compose.ui.geometry.Offset
import dev.rotalex.rotablock.core.block.BlockId
import dev.rotalex.rotablock.core.block.BlockTree

/**
 * Where the user is in a projected document.
 *
 * Focus is one of three things, and it never holds a block: it holds the [BlockId] that names one, plus the
 * index of the field or slot inside it, so a new projection of the same document resolves to the same place
 * without carrying a stale object across an edit.
 */
sealed interface BlockFocus {
    /** The block this focus names. */
    val id: BlockId

    /** A whole block: selectable, draggable and deletable as one unit. */
    data class Block(override val id: BlockId) : BlockFocus

    /** One editable field of a block, named by its position within the block's fields. */
    data class Field(override val id: BlockId, val index: Int) : BlockFocus

    /** One empty slot of a block, named by its position within the block's slots. */
    data class Slot(override val id: BlockId, val index: Int) : BlockFocus
}

/**
 * The focus a click at [point] lands on, or `null` when the point hits nothing.
 *
 * The deepest block under the point wins, so a click inside a mouth addresses the child and not its owner,
 * and inside that block an editable token addresses its field and a ghost addresses its slot. Chrome is not
 * a focus target: a click on the syntax of a block focuses the block, because §9.2 makes a field focusable
 * only when it is editable.
 */
fun focusAt(layout: BlockLayout, point: Offset): BlockFocus? {
    val block = deepestAt(layout.blocks, point)
    if (block != null) {
        block.tokens.firstOrNull { token -> token.chip && token.rect.contains(point) }?.let { token ->
            return BlockFocus.Field(token.blockId, token.fieldIndex)
        }
        block.closingTokens.firstOrNull { token -> token.chip && token.rect.contains(point) }?.let { token ->
            return BlockFocus.Field(token.blockId, token.fieldIndex)
        }
        block.ghost?.takeIf { ghost -> ghost.rect.contains(point) }?.let { ghost ->
            return BlockFocus.Slot(ghost.blockId, ghost.slotIndex)
        }
        return BlockFocus.Block(block.block.id)
    }
    return layout.ghost?.takeIf { ghost -> ghost.rect.contains(point) }?.let { ghost ->
        BlockFocus.Slot(ghost.blockId, ghost.slotIndex)
    }
}

/**
 * The trailing append marker under [point], searching deepest blocks first, or `null` when the
 * point covers none.
 */
internal fun appendAt(layout: BlockLayout, point: Offset): PlacedAppend? {
    fun search(block: PlacedBlock): PlacedAppend? {
        block.children.firstNotNullOfOrNull(::search)?.let { return it }
        return block.append?.takeIf { append -> append.rect.contains(point) }
    }
    return layout.blocks.firstNotNullOfOrNull(::search)
}

/**
 * What `Enter` asks for at a focus, as the interaction model defines it for every language.
 *
 * A field commits and stays open, a block asks for a sibling after it, and an empty slot asks for a child.
 * A host turns each intent into the edit its language can express, so the key means the same thing
 * everywhere and a language cannot override it.
 */
sealed interface EnterIntent {
    /** Fold the open field into the document and keep it open. */
    data object Commit : EnterIntent

    /** Insert a sibling after the block named by [block]. */
    data class InsertAfter(val block: BlockId) : EnterIntent

    /** Insert a child into the empty slot at [slot] of [owner]. */
    data class InsertInto(val owner: BlockId, val slot: Int) : EnterIntent

    /** Nothing is focused, so the key belongs to whatever holds the surface. */
    data object None : EnterIntent
}

/** The intent `Enter` carries at [focus]. */
fun enterIntent(focus: BlockFocus?): EnterIntent = when (focus) {
    null -> EnterIntent.None
    is BlockFocus.Field -> EnterIntent.Commit
    is BlockFocus.Block -> EnterIntent.InsertAfter(focus.id)
    is BlockFocus.Slot -> EnterIntent.InsertInto(focus.id, focus.index)
}

/**
 * What a delete asks for at a focus, as the interaction model defines it for every language.
 *
 * A field keeps the key for its own text and an empty slot has nothing to delete, so both ask for nothing
 * and the key belongs to whatever holds the surface. A block is deleted together with the syntax that
 * existed only to hold it, which the host resolves against the tree the block came from.
 */
sealed interface DeleteIntent {
    /** The key belongs to the field, to the host, or to nothing. */
    data object None : DeleteIntent

    /** Delete the block named by [block]. */
    data class DeleteBlock(val block: BlockId) : DeleteIntent
}

/** The intent a delete carries at [focus]. */
/** What `Escape` means where the user is. */
enum class EscapeIntent { RevertField, ClearSelection, ClearFocus }

/** What `Escape` does at [focus], given whether a selection is active. */
fun escapeIntent(focus: BlockFocus?, hasSelection: Boolean): EscapeIntent = when {
    focus is BlockFocus.Field -> EscapeIntent.RevertField
    focus is BlockFocus.Slot -> EscapeIntent.ClearFocus
    hasSelection -> EscapeIntent.ClearSelection
    else -> EscapeIntent.ClearFocus
}

/** What `Ctrl+A` means where the user is. */
enum class SelectAllIntent { None, SelectDocument }

/** What `Ctrl+A` does at [focus]: a field owns the key, everything else selects the document. */
fun selectAllIntent(focus: BlockFocus?): SelectAllIntent = when (focus) {
    is BlockFocus.Field -> SelectAllIntent.None
    else -> SelectAllIntent.SelectDocument
}

fun deleteIntent(focus: BlockFocus?): DeleteIntent = when (focus) {
    is BlockFocus.Block -> DeleteIntent.DeleteBlock(focus.id)
    null, is BlockFocus.Field, is BlockFocus.Slot -> DeleteIntent.None
}

/**
 * What a duplicate asks for at a focus, as the interaction model defines it for every language.
 *
 * A block duplicates itself after itself, and a field duplicates the block that owns it once the field is
 * committed. An empty slot has nothing of its own to copy, so it asks for nothing.
 */
sealed interface DuplicateIntent {
    /** The key belongs to the host, or to nothing. */
    data object None : DuplicateIntent

    /** Duplicate the block named by [block]. */
    data class DuplicateBlock(val block: BlockId) : DuplicateIntent
}

/** What `Ctrl+D` does at [focus]. */
fun duplicateIntent(focus: BlockFocus?): DuplicateIntent = when (focus) {
    is BlockFocus.Block, is BlockFocus.Field -> DuplicateIntent.DuplicateBlock(focus.id)
    null, is BlockFocus.Slot -> DuplicateIntent.None
}

/**
 * What a block menu asks for at a focus, as the interaction model defines it for every language.
 *
 * A block or a field names the block it belongs to; an empty slot has nothing of its own to act on, so it
 * asks for nothing.
 */
sealed interface ContextIntent {
    /** The gesture belongs to the host, or to nothing. */
    data object None : ContextIntent

    /** Open the block menu for the block named by [block]. */
    data class OpenBlock(val block: BlockId) : ContextIntent
}

/** What a block menu does at [focus]. */
fun contextIntent(focus: BlockFocus?): ContextIntent = when (focus) {
    is BlockFocus.Block, is BlockFocus.Field -> ContextIntent.OpenBlock(focus.id)
    null, is BlockFocus.Slot -> ContextIntent.None
}

/**
 * What a clipboard shortcut asks for at a focus, as the interaction model defines it for every language.
 *
 * A block or a field names the block it belongs to; a slot names its owner. Text inside an open field keeps
 * the key for itself, so block clipboard only applies outside a field.
 */
sealed interface ClipboardIntent {
    /** The key belongs to the field, to the host, or to nothing. */
    data object None : ClipboardIntent

    /** Copy the block named by [block]. */
    data class CopyBlock(val block: BlockId) : ClipboardIntent

    /** Cut the block named by [block]. */
    data class CutBlock(val block: BlockId) : ClipboardIntent

    /** Paste at the focus: after [block] when there is one, else at the end of [slot]. */
    data class Paste(val block: BlockId?, val slot: Pair<BlockId, Int>?) : ClipboardIntent
}

/** What `Ctrl+C`, `Ctrl+X` and `Ctrl+V` do at [focus]. */
fun clipboardIntent(focus: BlockFocus?, action: ClipboardAction): ClipboardIntent = when (focus) {
    is BlockFocus.Block -> when (action) {
        ClipboardAction.Copy -> ClipboardIntent.CopyBlock(focus.id)
        ClipboardAction.Cut -> ClipboardIntent.CutBlock(focus.id)
        ClipboardAction.Paste -> ClipboardIntent.Paste(focus.id, null)
    }
    is BlockFocus.Field -> ClipboardIntent.None
    is BlockFocus.Slot -> when (action) {
        ClipboardAction.Copy -> ClipboardIntent.CopyBlock(focus.id)
        ClipboardAction.Cut -> ClipboardIntent.CutBlock(focus.id)
        ClipboardAction.Paste -> ClipboardIntent.Paste(null, focus.id to focus.index)
    }
    null -> when (action) {
        ClipboardAction.Paste -> ClipboardIntent.Paste(null, null)
        ClipboardAction.Copy, ClipboardAction.Cut -> ClipboardIntent.None
    }
}

/** The clipboard verb a shortcut names. */
enum class ClipboardAction { Copy, Cut, Paste }

/**
 * What lifting a block asks for at a focus, as the interaction model defines it for every language.
 *
 * A block lifts itself; a field lifts the block it belongs to once committed. An empty slot has no block
 * of its own to lift.
 */
sealed interface LiftIntent {
    /** The key belongs to the field, to the host, or to nothing. */
    data object None : LiftIntent

    /** Lift the block named by [block] into move mode. */
    data class LiftBlock(val block: BlockId) : LiftIntent
}

/** What `M` does at [focus]. */
fun liftIntent(focus: BlockFocus?): LiftIntent = when (focus) {
    is BlockFocus.Block, is BlockFocus.Field -> LiftIntent.LiftBlock(focus.id)
    null, is BlockFocus.Slot -> LiftIntent.None
}

/** The direction an arrow key names. */
enum class ArrowDirection { Up, Down, Left, Right }

/** What an arrow key carries at [focus]. */
sealed interface ArrowIntent {
    /** The key belongs to the open field, or the surface offers nothing in that direction. */
    data object None : ArrowIntent

    /** Move the focus to [target]. */
    data class MoveTo(val target: BlockFocus) : ArrowIntent
}

/**
 * The intent an arrow key carries at [focus].
 *
 * A field keeps the key while the caret can still move: it is a single line, so a vertical arrow always
 * leaves it, and a horizontal one leaves only at the boundary [atStart] or [atEnd] names. A block steps
 * between blocks and an empty slot between holes, which is the walk `Tab` uses.
 */
fun arrowIntent(
    layout: BlockLayout,
    focus: BlockFocus?,
    direction: ArrowDirection,
    atStart: Boolean = false,
    atEnd: Boolean = false,
): ArrowIntent = when (focus) {
    is BlockFocus.Field -> when (direction) {
        ArrowDirection.Left -> moveTo(if (atStart) nextBlock(layout, focus, forward = false) else null)
        ArrowDirection.Right -> moveTo(if (atEnd) nextBlock(layout, focus, forward = true) else null)
        ArrowDirection.Up -> moveTo(nextBlock(layout, focus, forward = false))
        ArrowDirection.Down -> moveTo(nextBlock(layout, focus, forward = true))
    }
    is BlockFocus.Slot -> when (direction) {
        ArrowDirection.Up -> moveTo(nextHole(layout, focus, forward = false))
        ArrowDirection.Down -> moveTo(nextHole(layout, focus, forward = true))
        ArrowDirection.Left, ArrowDirection.Right -> ArrowIntent.None
    }
    else -> when (direction) {
        ArrowDirection.Up -> moveTo(nextBlock(layout, focus, forward = false))
        ArrowDirection.Down -> moveTo(nextBlock(layout, focus, forward = true))
        ArrowDirection.Left, ArrowDirection.Right -> ArrowIntent.None
    }
}

private fun moveTo(target: BlockFocus?): ArrowIntent =
    if (target == null) ArrowIntent.None else ArrowIntent.MoveTo(target)

/** What a backspace carries at [focus] while the open field holds a given text. */
sealed interface BackspaceIntent {
    /** The key belongs to the field, or the block has nothing before it. */
    data object None : BackspaceIntent

    /** Delete the element that precedes the focused block at the same level. */
    data class DeletePreceding(val block: BlockId) : BackspaceIntent
}

/**
 * The intent a backspace carries at [focus] when the open field holds [fieldText].
 *
 * A backspace belongs to the field until that field is empty: with nothing left to erase there, the key
 * reaches past the block and takes the element before it. That element is the previous sibling, never the
 * parent the caret sits in, so the key can never delete the block it is typing into.
 */
fun backspaceIntent(layout: BlockLayout, focus: BlockFocus?, fieldText: String): BackspaceIntent {
    val field = focus as? BlockFocus.Field ?: return BackspaceIntent.None
    if (fieldText.isNotEmpty()) return BackspaceIntent.None
    val preceding = precedingElement(layout.blocks, field.id) ?: return BackspaceIntent.None
    return BackspaceIntent.DeletePreceding(preceding)
}

/** What a document-level undo shortcut means at [focus]. */
sealed interface UndoIntent {
    /** The key belongs to the open field. */
    data object None : UndoIntent

    /** Take back the last interaction. */
    data object Undo : UndoIntent

    /** Apply again the last interaction an undo took back. */
    data object Redo : UndoIntent
}

/** The intent an undo shortcut carries at [focus], in the direction [redo] names. */
fun undoIntent(focus: BlockFocus?, redo: Boolean): UndoIntent = when {
    focus is BlockFocus.Field -> UndoIntent.None
    redo -> UndoIntent.Redo
    else -> UndoIntent.Undo
}

/** The empty slots of the surface, in the order a reader walks them. */
fun holesOf(layout: BlockLayout): List<BlockFocus.Slot> {
    val holes = mutableListOf<BlockFocus.Slot>()
    fun visit(block: PlacedBlock) {
        block.ghost?.let { ghost -> holes += BlockFocus.Slot(ghost.blockId, ghost.slotIndex) }
        block.children.forEach(::visit)
    }
    layout.blocks.forEach(::visit)
    layout.ghost?.let { ghost -> holes += BlockFocus.Slot(ghost.blockId, ghost.slotIndex) }
    return holes
}

/** The blocks of the surface, in the order a reader walks them. */
fun blocksOf(layout: BlockLayout): List<BlockFocus.Block> {
    val blocks = mutableListOf<BlockFocus.Block>()
    fun visit(block: PlacedBlock) {
        blocks += BlockFocus.Block(block.block.id)
        block.children.forEach(::visit)
    }
    layout.blocks.forEach(::visit)
    return blocks
}

/**
 * The hole `Tab` reaches from [focus], or `null` when the surface offers none.
 *
 * A hole steps to the next or previous hole and wraps around. Any other focus starts the walk at its own
 * block, so leaving a field lands on the first hole that block still offers instead of jumping to the top of
 * the document.
 */
fun nextHole(layout: BlockLayout, focus: BlockFocus?, forward: Boolean = true): BlockFocus.Slot? {
    val holes = ownedHoles(layout)
    if (holes.isEmpty()) return null
    if (focus is BlockFocus.Slot) {
        val index = holes.indexOfFirst { it.first == focus }
        if (index >= 0) {
            val step = if (forward) (index + 1) % holes.size else (index - 1 + holes.size) % holes.size
            return holes[step].first
        }
    }
    val owner = focus?.let { current -> blocksOf(layout).indexOfFirst { it.id == current.id } } ?: 0
    val anchor = if (owner < 0) 0 else owner
    val candidate = if (forward) {
        holes.firstOrNull { it.second >= anchor } ?: holes.first()
    } else {
        holes.lastOrNull { it.second <= anchor } ?: holes.last()
    }
    return candidate.first
}

/** The block an arrow key reaches from [focus], or `null` when the surface holds none. */
fun nextBlock(layout: BlockLayout, focus: BlockFocus?, forward: Boolean = true): BlockFocus.Block? {
    val blocks = blocksOf(layout)
    if (blocks.isEmpty()) return null
    val current = focus?.let { focused -> blocks.indexOfFirst { it.id == focused.id } } ?: -1
    if (current < 0) return if (forward) blocks.first() else blocks.last()
    val step = if (forward) (current + 1) % blocks.size else (current - 1 + blocks.size) % blocks.size
    return blocks[step]
}

/**
 * [focus] resolved against [tree], or `null` when neither it nor an ancestor survives.
 *
 * A block id is the parse path of its node, so matching the path is matching the id. When the block is gone
 * the nearest surviving ancestor takes the focus as a whole block, and an index the block no longer offers, or
 * one that names chrome instead of an editable field, falls back to the block itself, so a projection never
 * leaves the focus pointing at nothing.
 */
fun reanchor(focus: BlockFocus, tree: BlockTree): BlockFocus? {
    val block = tree.block(focus.id) ?: return ancestorOf(focus.id, tree)?.let { id -> BlockFocus.Block(id) }
    return when (focus) {
        is BlockFocus.Block -> BlockFocus.Block(block.id)
        is BlockFocus.Field ->
            if (block.fields.getOrNull(focus.index)?.editable == true) {
                BlockFocus.Field(block.id, focus.index)
            } else {
                BlockFocus.Block(block.id)
            }
        is BlockFocus.Slot ->
            if (focus.index in block.slots.indices) BlockFocus.Slot(block.id, focus.index) else BlockFocus.Block(block.id)
    }
}

private fun precedingElement(blocks: List<PlacedBlock>, id: BlockId): BlockId? {
    val index = blocks.indexOfFirst { placed -> placed.block.id == id }
    if (index >= 0) return blocks.getOrNull(index - 1)?.block?.id
    for (placed in blocks) {
        precedingElement(placed.children, id)?.let { return it }
    }
    return null
}

private fun ownedHoles(layout: BlockLayout): List<Pair<BlockFocus.Slot, Int>> {
    val holes = mutableListOf<Pair<BlockFocus.Slot, Int>>()
    var owner = 0
    fun visit(block: PlacedBlock) {
        block.ghost?.let { ghost -> holes += BlockFocus.Slot(ghost.blockId, ghost.slotIndex) to owner }
        owner += 1
        block.children.forEach(::visit)
    }
    layout.blocks.forEach(::visit)
    layout.ghost?.let { ghost -> holes += BlockFocus.Slot(ghost.blockId, ghost.slotIndex) to 0 }
    return holes
}

internal fun deepestAt(blocks: List<PlacedBlock>, point: Offset): PlacedBlock? {
    for (block in blocks) {
        if (!block.rect.contains(point)) continue
        return deepestAt(block.children, point) ?: block
    }
    return null
}

private fun ancestorOf(id: BlockId, tree: BlockTree): BlockId? {
    var path = id.value
    while (true) {
        val cut = path.lastIndexOf('/')
        if (cut <= 0) return null
        path = path.substring(0, cut)
        tree.block(BlockId(path))?.let { block -> return block.id }
    }
}

/**
 * The token [focus] names, or `null` when no bar paints it.
 *
 * The token is searched for in every bar, not only in the bar of the block that owns the field, because
 * hoisting and inlining paint a borrowed field on the bar of the block that borrows it.
 */
internal fun focusedToken(layout: BlockLayout, focus: BlockFocus.Field): PlacedToken? {
    fun search(block: PlacedBlock): PlacedToken? {
        val owned = block.tokens.firstOrNull { it.names(focus) } ?: block.closingTokens.firstOrNull { it.names(focus) }
        if (owned != null) return owned
        block.children.forEach { child -> search(child)?.let { return it } }
        return null
    }
    layout.blocks.forEach { block -> search(block)?.let { return it } }
    return null
}

/** The ghost of the slot [focus] addresses, wherever the layout paints it. */
internal fun focusedGhost(layout: BlockLayout, focus: BlockFocus.Slot): PlacedGhost? {
    fun search(block: PlacedBlock): PlacedGhost? {
        block.ghost?.takeIf { ghost -> ghost.names(focus) }?.let { return it }
        block.children.forEach { child -> search(child)?.let { return it } }
        return null
    }
    layout.blocks.forEach { block -> search(block)?.let { return it } }
    return layout.ghost?.takeIf { ghost -> ghost.names(focus) }
}

/** Whether this ghost paints [focus]. */
internal fun PlacedGhost.names(focus: BlockFocus.Slot): Boolean =
    blockId == focus.id && slotIndex == focus.index

/** Whether this token paints [focus]. */
internal fun PlacedToken.names(focus: BlockFocus.Field): Boolean =
    blockId == focus.id && fieldIndex == focus.index

/** Whether this block or one block inside it carries [id]. */
internal fun PlacedBlock.subtreeContains(id: BlockId): Boolean =
    block.id == id || children.any { child -> child.subtreeContains(id) }

/**
 * The offset an editing input must follow while its block is being dragged: [dragOffset] when
 * [targetId] rides inside one of the dragged [roots], and nothing otherwise, so the input stays
 * glued to the block it edits instead of marking the place the block was taken from.
 */
internal fun inputDragOffset(roots: List<PlacedBlock>, targetId: BlockId, dragOffset: Offset): Offset =
    if (dragOffset == Offset.Zero || roots.none { root -> root.subtreeContains(targetId) }) {
        Offset.Zero
    } else {
        dragOffset
    }

/**
 * Whether the slot text input may show: only for the slot the user explicitly asked to edit, never
 * for a slot focus that merely arrived by navigation or by being re-anchored after an edit, so an
 * emptied document is left with its ghost and no stray input.
 */
internal fun slotInputVisible(
    editingFor: BlockFocus.Slot?,
    slotFocus: BlockFocus.Slot?,
    hasGhost: Boolean,
): Boolean = editingFor != null && editingFor == slotFocus && hasGhost
