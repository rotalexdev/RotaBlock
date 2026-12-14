package dev.rotalex.rotablock.shared

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import dev.rotalex.rotablock.core.block.BlockEdit
import dev.rotalex.rotablock.core.block.BlockId
import dev.rotalex.rotablock.core.block.BlockNode
import dev.rotalex.rotablock.core.block.BlockRef
import dev.rotalex.rotablock.core.block.BlockMapping
import dev.rotalex.rotablock.core.block.BlockPart
import dev.rotalex.rotablock.core.block.BlockSlot
import dev.rotalex.rotablock.core.block.SlotCategory
import dev.rotalex.rotablock.core.block.BlockTemplate
import dev.rotalex.rotablock.core.block.BlockTree
import dev.rotalex.rotablock.core.block.SlotRef
import dev.rotalex.rotablock.core.language.LanguageId
import dev.rotalex.rotablock.core.language.NodeKind
import dev.rotalex.rotablock.core.language.TextRange
import dev.rotalex.rotablock.lang.json.TreeSitterJson
import dev.rotalex.rotablock.lang.java.TreeSitterJava
import dev.rotalex.rotablock.lang.kotlin.TreeSitterKotlin
import dev.rotalex.rotablock.lang.yaml.TreeSitterYaml
import dev.rotalex.rotablock.ui.block.BlockFocus
import dev.rotalex.rotablock.ui.block.extendedSelection
import dev.rotalex.rotablock.ui.block.reanchor
import dev.rotalex.rotablock.ui.block.siblingRange

/**
 * One consistent view of the document: the text, the version it was parsed at, and the projection of that
 * exact pair.
 *
 * The three travel together because every edit is expressed against the projection and resolved against the
 * text behind it. Keeping them in one value makes it impossible to compile an intent against a tree that
 * belongs to another text.
 *
 * @property text the document source, the only stored representation of the document.
 * @property version the number of commits that produced [text], which the parser records in [tree].
 * @property tree the projection of [text] at [version].
 */
data class Snapshot(
    val text: String,
    val version: Long,
    val tree: BlockTree,
)

/**
 * The editing state of one document: its committed [snapshot], the draft an open field is typing, and where
 * the user is.
 *
 * An insert advances the snapshot on its own: unlike a keystroke it is not a change to a field that is
 * already there, so there is no draft to fold it into.
 *
 * A field that is being typed into does not advance the snapshot. Every keystroke is compiled against the
 * snapshot the field was opened on and replaces the field's whole text in a draft, so a value that is
 * temporarily unparsable cannot move its block, change its identity or drop the caret. [commit] folds the
 * draft into a new snapshot; moving the focus anywhere folds it too, so no keystroke is ever left behind.
 *
 * Every interaction is undoable: a folded field, an insert and a delete each record the text they replaced,
 * so one step of history is one thing the user did, never one keystroke. Undo applies the recorded text as a
 * new commit, which is why its version is higher than the version it restored and why a redo of it is
 * observable in the same way.
 *
 * The two projections are injectable so the same state logic can be exercised without a parser or a screen.
 *
 * @property text the document the store opens on.
 * @property project projects a text at a version and language into the block tree it describes, reusing
 * the previous tree where it can.
 * @property apply resolves one edit against the text and the tree it was projected from.
 */
/** One block parked in the scratch lane: its own text and the category a slot must accept to take it back. */
internal class ParkedEntry(val text: String, val category: SlotCategory)

class EditorStore(
    text: String,
    private val mapping: BlockMapping? = null,
    private val project: (text: String, version: Long, previous: BlockTree?, language: LanguageId) -> BlockTree =
        JsonWorkspace::project,
    private val apply: (edit: BlockEdit, tree: BlockTree, text: String) -> String = JsonWorkspace::apply,
    private val split: (BlockId, Int, BlockTree, String) -> String? = JsonWorkspace::split,
    private val language: LanguageId = TreeSitterJson.id,
) {
    /**
     * The committed document. Reading it inside a composition subscribes that composition to every commit.
     */
    var snapshot by mutableStateOf(Snapshot(text, INITIAL_VERSION, project(text, INITIAL_VERSION, null, language)))
        private set

    /**
     * Where the user is, kept anchored to the committed snapshot. Reading it inside a composition
     * subscribes that composition to every focus move.
     */
    var focus by mutableStateOf<BlockFocus?>(null)
        private set

    /**
     * The text an open field has typed, or `null` when nothing is being typed.
     */
    var draftText: String? = null
        private set

    /**
     * The selected range of document offsets, or `null` when nothing is selected.
     *
     * Offsets rather than block ids keep a selection meaningful across a reprojection; an edit that shortens
     * the document clamps it instead of dropping it.
     */
    var selection: TextRange? by mutableStateOf(null)
        private set

    /**
     * The block the clipboard holds: its own text and the category a slot must accept to take it.
     */
    var clipboardText: String? = null
        private set

    var clipboardCategory: SlotCategory? = null
        private set

    /**
     * Blocks parked outside the document: their own texts, in the order they were parked.
     *
     * The lane is not part of the snapshot: parking a block deletes it from the document as one
     * undoable interaction, and undoing that interaction brings the document back without touching
     * the lane. A parked block is never compiled as part of the document or saved into its text —
     * the lane lives beside the document, kept between sessions by the host — and putting one back
     * is [insertFromScratch], which validates it like a paste.
     */
    val scratchBlocks: List<String>
        get() = parkedBlocks.map { parked -> parked.text }

    /** The parked blocks with their categories, in the order they were parked. */
    val parkedEntries: List<ParkedEntry>
        get() = parkedBlocks

    private var parkedBlocks by mutableStateOf<List<ParkedEntry>>(emptyList())

    private val past = ArrayDeque<String>()

    private val future = ArrayDeque<String>()

    /**
     * Requests [edit] without advancing the snapshot, replacing whatever the open field had typed.
     *
     * An edit that no longer resolves leaves the draft equal to the committed text, which [commit] then
     * treats as no change.
     */
    /** Selects the whole document. */
    fun selectAll() {
        selection = TextRange(0, snapshot.text.length)
    }

    /** Drops the selection. */
    fun clearSelection() {
        selection = null
    }

    fun edit(edit: BlockEdit) {
        draftText = apply(edit, snapshot.tree, snapshot.text)
    }

    /**
     * Folds the draft into a new snapshot and re-anchors the focus to it.
     *
     * A draft that matches the committed text is dropped without a version bump, so opening and closing a
     * field costs no repaint.
     */
    fun commit() {
        val pending = draftText ?: return
        draftText = null
        if (pending == snapshot.text) return
        remember(snapshot.text)
        val version = snapshot.version + 1
        val tree = project(pending, version, snapshot.tree, language)
        settle(Snapshot(pending, version, tree))
        focus = focus?.let { current -> reanchor(current, tree) }
    }

    /**
     * Whether a note line can be attached before [block] as a comment in this document's syntax.
     *
     * A note needs two things: the language has a comment syntax, and the block starts its own line so
     * the comment can own the line above it by the trivia rules.
     */
    fun canAddNote(block: BlockId): Boolean {
        commentMarker() ?: return false
        val target = snapshot.tree.block(block) ?: return false
        val lineStart = lineStartOf(target.range.start)
        return snapshot.text.substring(lineStart, target.range.start).all { character ->
            character == ' ' || character == '\t'
        }
    }

    /**
     * Attaches a note line before [block] as one undoable interaction.
     *
     * The note is real comment text in the block's own indentation, so the trivia ownership rules move
     * and delete it with the block. Nothing happens when [canAddNote] refuses.
     */
    fun addNote(block: BlockId) {
        if (!canAddNote(block)) return
        commit()
        val marker = commentMarker() ?: return
        val target = snapshot.tree.block(block) ?: return
        val lineStart = lineStartOf(target.range.start)
        val indent = snapshot.text.substring(lineStart, target.range.start)
        val note = indent + marker + " Note\n"
        replaceAllText(
            snapshot.text.substring(0, lineStart) + note + snapshot.text.substring(lineStart),
        )
    }

    private fun lineStartOf(offset: Int): Int =
        if (offset == 0) 0 else snapshot.text.lastIndexOf('\n', offset - 1) + 1

    private fun commentMarker(): String? = when (snapshot.tree.language) {
        TreeSitterYaml.id -> "#"
        TreeSitterJava.id, TreeSitterKotlin.id -> "/" + "/"
        else -> null
    }

    /**
     * Replaces the whole committed document with [text] as one undoable interaction.
     *
     * This is the text surface's commit: whatever was typed into the text pane enters the document
     * here and is reprojected, errors included, exactly as a file opened with that content would be.
     * Nothing happens when [text] is the committed text already.
     */
    fun replaceAllText(text: String) {
        commit()
        if (text == snapshot.text) return
        remember(snapshot.text)
        val version = snapshot.version + 1
        val tree = project(text, version, snapshot.tree, language)
        settle(Snapshot(text, version, tree))
        focus = focus?.let { current -> reanchor(current, tree) }
    }

    /**
     * Splits the element under the focused field at [caret], which counts characters into that field.
     *
     * Called after a commit, so the tree and the focus already describe the committed text: the layout policy
     * sees the element as the document now reads. A language that does not split leaves it as the commit left
     * it.
     */
    fun splitAt(caret: Int) {
        val target = focus as? BlockFocus.Field ?: return
        val block = snapshot.tree.block(target.id) ?: return
        val start = block.fields.getOrNull(target.index)?.range?.start ?: return
        val text = split(target.id, start + caret, snapshot.tree, snapshot.text) ?: return
        if (text == snapshot.text) return
        remember(snapshot.text)
        val version = snapshot.version + 1
        settle(Snapshot(text, version, project(text, version, snapshot.tree, language)))
        focus = focus?.let { current -> reanchor(current, snapshot.tree) }
    }

    /**
     * Moves [edit]'s block to its target slot position as one committed interaction.
     *
     * A move is not a draft: nothing is typed, so the document advances at once and the drop is undoable as
     * one step. A move the compiler cannot express leaves the document as it was.
     */
    fun move(edit: BlockEdit.Move) {
        advance(edit)
    }

    /**
     * Restores the text of the interaction before the last one, folding whatever the open field has typed.
     *
     * Undo is itself a commit: the restored text gets a new version, so the change is projected and
     * observable exactly like any other. Nothing happens when no interaction is recorded.
     */
    fun undo() {
        commit()
        val previous = past.removeLastOrNull() ?: return
        future.addLast(snapshot.text)
        restore(previous)
    }

    /**
     * Applies again the interaction [undo] took back, folding whatever the open field has typed.
     *
     * The redo trail is dropped by the next interaction that changes the document. Nothing happens when
     * nothing was undone.
     */
    fun redo() {
        commit()
        val next = future.removeLastOrNull() ?: return
        push(snapshot.text)
        restore(next)
    }

    /**
     * Moves the focus to [next], folding whatever the field that is being left had typed.
     */
    fun focusOn(next: BlockFocus?) {
        if (next != focus) commit()
        focus = next
    }

    /**
     * Inserts the next sibling of [block] and focuses what it created, as `Enter` on a block does.
     *
     * Nothing happens when the block has no position in the tree, when its slot holds a single child, or
     * when that slot offers no template: a position that cannot take another child has nothing to insert.
     */
    fun insertAfter(block: BlockId) {
        commit()
        val position = positionOf(block) ?: return
        if (!position.slot.multiple) return
        val template = position.slot.templates.firstOrNull() ?: return
        insert(SlotRef(BlockRef(position.owner), position.slotIndex, position.index + 1), template)
    }

    /**
     * Appends the template of the slot at [slotIndex] of [owner] and focuses what it created, as `Enter` on
     * an empty slot does.
     *
     * Nothing happens when the slot does not exist or offers no template.
     */
    fun insertInto(owner: BlockId, slotIndex: Int) {
        commit()
        val slot = snapshot.tree.block(owner)?.slots?.getOrNull(slotIndex) ?: return
        val template = slot.templates.firstOrNull() ?: return
        insert(SlotRef(BlockRef(owner), slotIndex, slot.children.size), template)
    }

    /**
     * Whether [block] can be duplicated after itself.
     */
    fun canDuplicate(block: BlockId): Boolean {
        val position = positionOf(block) ?: return false
        return position.slot.multiple && position.owner != snapshot.tree.root.id
    }

    /**
     * Whether [block] can be deleted.
     */
    fun canDelete(block: BlockId): Boolean = deletable(block) != null

    /**
     * The styles [block] can be wrapped in right now, or an empty list when none parse.
     */
    fun wrapOffer(block: BlockId): List<BlockTemplate> {
        val target = snapshot.tree.block(block) ?: return emptyList()
        if (positionOf(block)?.owner == snapshot.tree.root.id) return emptyList()
        val activeMapping = activeMapping()
        if (snapshot.tree.language !in activeMapping.languages) return emptyList()
        val before = errorIds(snapshot.tree.root)
        return activeMapping.wrapTemplates(target).filter { template ->
            val text = apply(BlockEdit.Wrap(BlockRef(block), template), snapshot.tree, snapshot.text)
            if (text == snapshot.text) {
                false
            } else {
                val reparsed = project(text, snapshot.version + 1, snapshot.tree, language)
                errorIds(reparsed.root).all { it in before }
            }
        }
    }

    /**
     * Wraps [block] in [template] and focuses what it created inside.
     */
    fun wrap(block: BlockId, template: BlockTemplate) {
        commit()
        val position = positionOf(block) ?: return
        val tree = advance(BlockEdit.Wrap(BlockRef(block), template)) ?: return
        val wrapper = tree.block(position.owner)?.slots?.getOrNull(position.slotIndex)
            ?.children?.getOrNull(position.index) ?: return
        val inside = wrapper.slots.firstOrNull { slot -> slot.children.isNotEmpty() }
            ?.children?.firstOrNull()
        focus = inside?.let(::focusInside) ?: BlockFocus.Block(wrapper.id)
    }

    private fun errorIds(node: BlockNode): Set<BlockId> {
        val ids = mutableSetOf<BlockId>()
        fun visit(block: BlockNode) {
            if (block.isError) ids += block.id
            block.slots.forEach { slot -> slot.children.forEach(::visit) }
        }
        visit(node)
        return ids
    }

    /**
     * Copies [block]'s own text into the clipboard.
     *
     * Nothing happens when the block is not in the tree.
     */
    fun copyBlock(block: BlockId) {
        val target = snapshot.tree.block(block) ?: return
        clipboardCategory = target.category
        clipboardText = textOf(target)
    }

    /**
     * Cuts [block]: copies it and deletes it as one undoable interaction.
     */
    fun cutBlock(block: BlockId) {
        copyBlock(block)
        delete(block)
    }

    /**
     * Whether the clipboard can be pasted after [block].
     */
    fun canPasteAfter(block: BlockId): Boolean {
        val text = clipboardText ?: return false
        val category = clipboardCategory ?: return false
        val position = positionOf(block) ?: return false
        if (!position.slot.multiple) return false
        if (position.owner == snapshot.tree.root.id) return false
        if (!position.slot.category.accepts(category)) return false
        return pasteParses(position.owner, position.slotIndex, position.index + 1, text, category)
    }

    /**
     * Whether the clipboard can be pasted at the end of the slot at [slotIndex] of [owner].
     */
    fun canPasteInto(owner: BlockId, slotIndex: Int): Boolean {
        val text = clipboardText ?: return false
        val category = clipboardCategory ?: return false
        val slot = snapshot.tree.block(owner)?.slots?.getOrNull(slotIndex) ?: return false
        if (!slot.multiple) return false
        if (!slot.category.accepts(category)) return false
        return pasteParses(owner, slotIndex, slot.children.size, text, category)
    }

    /**
     * Pastes the clipboard after [block], focusing what it created.
     *
     * Nothing happens when the clipboard is empty, the slot cannot hold another child, the categories
     * differ, or the pasted text would reproject with a new error.
     */
    fun pasteAfter(block: BlockId) {
        val text = clipboardText ?: return
        val position = positionOf(block) ?: return
        if (!canPasteAfter(block)) return
        commit()
        val reference = SlotRef(BlockRef(position.owner), position.slotIndex, position.index + 1)
        pasteAt(reference, text)
    }

    /**
     * Pastes the clipboard at the end of the slot at [slotIndex] of [owner], focusing what it created.
     */
    fun pasteInto(owner: BlockId, slotIndex: Int) {
        val text = clipboardText ?: return
        if (!canPasteInto(owner, slotIndex)) return
        commit()
        val slot = snapshot.tree.block(owner)?.slots?.getOrNull(slotIndex) ?: return
        val reference = SlotRef(BlockRef(owner), slotIndex, slot.children.size)
        pasteAt(reference, text)
    }

    private fun pasteAt(reference: SlotRef, text: String): Boolean {
        val template = BlockTemplate("clipboard", NodeKind("clipboard"), text, "")
        val tree = advance(BlockEdit.InsertTemplate(reference, template)) ?: return false
        val created = tree.block(reference.owner.id)?.slots?.getOrNull(reference.slotIndex)
            ?.children?.getOrNull(reference.index)
        focusOn(created?.let(::focusInside))
        return true
    }

    private fun pasteParses(owner: BlockId, slotIndex: Int, index: Int, text: String, category: SlotCategory): Boolean {
        val reference = SlotRef(BlockRef(owner), slotIndex, index)
        val template = BlockTemplate("clipboard", NodeKind("clipboard"), text, "")
        val pasted = apply(BlockEdit.InsertTemplate(reference, template), snapshot.tree, snapshot.text)
        if (pasted == snapshot.text) return false
        val before = errorIds(snapshot.tree.root)
        val reparsed = project(pasted, snapshot.version + 1, snapshot.tree, language)
        return errorIds(reparsed.root).all { it in before }
    }

    private fun textOf(block: BlockNode): String = buildString {
        block.parts.forEach { part ->
            when (part) {
                is BlockPart.Field -> append(part.field.text)
                is BlockPart.Slot -> part.slot.children.forEach { append(textOf(it)) }
            }
        }
    }

    /**
     * The sibling range the current selection covers, as the first block and how many follow it, or
     * `null` when the selection is not whole consecutive siblings of one list slot.
     */
    fun selectionRange(): Pair<BlockId, Int>? =
        selection?.let { current -> siblingRange(snapshot.tree, current) }

    /**
     * Extends the selection by one sibling of the focused block in [forward] direction.
     *
     * Nothing happens outside a multiple slot, or past its first or last child.
     */
    fun extendSelection(forward: Boolean) {
        val anchor = when (val current = focus) {
            is BlockFocus.Block -> current.id
            is BlockFocus.Field -> current.id
            else -> selectionRange()?.first ?: return
        }
        val next = extendedSelection(snapshot.tree, selection, anchor, forward) ?: return
        selection = next
    }

    /**
     * Deletes the selected sibling range as one undoable interaction.
     */
    fun deleteSelectionRange() {
        val range = selectionRange() ?: return
        commit()
        val tree = advance(BlockEdit.DeleteRange(BlockRef(range.first), range.second)) ?: return
        selection = null
        focus = reanchor(BlockFocus.Block(range.first), tree)
    }

    /**
     * Moves the sibling [range] (first block and how many follow it) to [target] as one undoable
     * interaction.
     *
     * A range onto its own place compiles to nothing and leaves the document as it was.
     */
    fun moveRange(range: Pair<BlockId, Int>, target: SlotRef) {
        commit()
        val tree = advance(BlockEdit.MoveRange(BlockRef(range.first), range.second, target)) ?: return
        focus = reanchor(BlockFocus.Block(range.first), tree)
    }

    /**
     * Wraps the selected sibling range in [template] as one undoable interaction.
     */
    fun wrapSelectionRange(template: BlockTemplate) {
        val range = selectionRange() ?: return
        commit()
        advance(BlockEdit.WrapRange(BlockRef(range.first), range.second, template)) ?: return
        selection = null
    }

    /**
     * Duplicates [block] after itself and focuses the copy.
     *
     * Nothing happens when the block has no position in the tree or its slot holds a single child: a copy
     * would give that slot a second child it cannot hold, and the document block never takes a sibling.
     */
    fun duplicate(block: BlockId) {
        commit()
        val position = positionOf(block) ?: return
        if (!position.slot.multiple) return
        if (position.owner == snapshot.tree.root.id) return
        val tree = advance(BlockEdit.Duplicate(BlockRef(block))) ?: return
        val created = tree.block(position.owner)?.slots?.getOrNull(position.slotIndex)
            ?.children?.getOrNull(position.index + 1)
        focusOn(created?.let(::focusInside))
    }

    /**
     * The templates an insert affordance may offer for the current focus, with the reference that places
     * them, or `null` when the focused position cannot take another child.
     *
     * A focused empty slot takes the templates of that slot at the end of its children. A focused block or
     * field takes the templates of the slot that holds it, as a sibling after it; a focused document block
     * takes its own container slot instead, because a document holds one value and never takes a sibling.
     * With no focus the document's container takes its own templates at the end, so content can be added
     * before anything is focused.
     */
    internal fun insertOffer(): InsertOffer? {
        val templates: List<BlockTemplate>
        val reference: SlotRef
        when (val focus = focus) {
            null -> {
                val document = snapshot.tree.root.slots.firstOrNull()?.children?.singleOrNull() ?: return null
                val slot = document.slots.firstOrNull() ?: return null
                if (!slot.multiple) return null
                templates = slot.templates
                reference = SlotRef(BlockRef(document.id), 0, slot.children.size)
            }
            is BlockFocus.Slot -> {
                val slot = snapshot.tree.block(focus.id)?.slots?.getOrNull(focus.index) ?: return null
                if (!slot.multiple && slot.children.isNotEmpty()) return null
                templates = slot.templates
                reference = SlotRef(BlockRef(focus.id), focus.index, slot.children.size)
            }
            is BlockFocus.Block, is BlockFocus.Field -> {
                val position = positionOf(focus.id)
                val target = if (position != null && position.owner != snapshot.tree.root.id) {
                    position.slot to SlotRef(BlockRef(position.owner), position.slotIndex, position.index + 1)
                } else {
                    val slot = snapshot.tree.block(focus.id)?.slots?.firstOrNull() ?: return null
                    slot to SlotRef(BlockRef(focus.id), 0, slot.children.size)
                }
                if (!target.first.multiple) return null
                templates = target.first.templates
                reference = target.second
            }
        }
        if (templates.isEmpty()) return null
        val offerSlot = snapshot.tree.block(reference.owner.id)?.slots?.getOrNull(reference.slotIndex)
        if (reference.index > 0 && offerSlot?.children?.getOrNull(reference.index - 1)?.jump == true) return null
        return InsertOffer(reference, templates)
    }

    /**
     * Places [template] at [offer]'s reference and focuses what it created.
     *
     * Nothing happens when the offer does not accept that template, so a stale sheet can never insert a
     * shape the language does not allow at that position.
     */
    internal fun insertTemplate(offer: InsertOffer, template: BlockTemplate) {
        if (offer.templates.none { offered -> offered.id == template.id }) return
        commit()
        insert(offer.reference, template)
    }

    /**
     * Whether [template] may be inserted at [reference] by dropping it there.
     *
     * The slot must be able to take another child and accept the template's category, and the inserted
     * text must reproject without a new error: the same checks a paste makes.
     */
    fun acceptsTemplateAt(reference: SlotRef, template: BlockTemplate): Boolean {
        val category = activeMapping().categories[template.kind] ?: return false
        return slotAccepts(reference, template.insertionText, category, activeMapping().isJump(template.kind))
    }

    /**
     * The category of the parked block at [index], or `null` outside the lane's bounds.
     */
    fun parkedCategory(index: Int): SlotCategory? = parkedBlocks.getOrNull(index)?.category

    /**
     * Whether a block with [text] and [category] may go back into the document at [reference].
     *
     * The slot must be able to take another child and accept the category, and the text must reproject
     * without a new error: the same checks a paste makes.
     */
    fun acceptsParkedAt(reference: SlotRef, text: String, category: SlotCategory): Boolean =
        slotAccepts(reference, text, category)

    /**
     * Puts the parked block matching [text] and [category] back at [reference] as one undoable
     * interaction, removing it from the lane.
     *
     * Nothing happens, and the block stays parked, when [acceptsParkedAt] refuses the drop or no parked
     * block matches.
     */
    fun insertParkedAt(reference: SlotRef, text: String, category: SlotCategory): Boolean {
        val index = parkedBlocks.indexOfFirst { parked ->
            parked.text == text && parked.category == category
        }
        if (index < 0 || !acceptsParkedAt(reference, text, category)) return false
        commit()
        if (!pasteAt(reference, text)) return false
        parkedBlocks = parkedBlocks.toMutableList().also { it.removeAt(index) }
        return true
    }

    /**
     * Inserts free [text] at the current focus offer as one undoable interaction.
     *
     * This is the system-clipboard landing: the text enters the document at the place an insert would
     * go and is reconciled by the projection, whatever it turns out to parse as.
     */
    fun pasteTextAtFocus(text: String): Boolean {
        val offer = insertOffer() ?: return false
        commit()
        val reference = offer.reference
        val tree = advance(BlockEdit.ReplaceWithText(reference, text)) ?: return false
        val created = tree.block(reference.owner.id)?.slots?.getOrNull(reference.slotIndex)
            ?.children?.getOrNull(reference.index)
        focusOn(created?.let(::focusInside))
        return true
    }

    /**
     * Inserts [template] at the current focus offer when the slot accepts it.
     */
    fun insertTemplateAtFocus(template: BlockTemplate): Boolean {
        val offer = insertOffer() ?: return false
        if (!acceptsTemplateAt(offer.reference, template)) return false
        insertTemplate(offer, template)
        return true
    }

    private fun slotAccepts(
        reference: SlotRef,
        text: String,
        category: SlotCategory,
        insertedJump: Boolean = false,
    ): Boolean {
        val slot = snapshot.tree.block(reference.owner.id)?.slots?.getOrNull(reference.slotIndex)
            ?: return false
        if (reference.index > slot.children.size) return false
        if (insertedJump && reference.index < slot.children.size) return false
        if (reference.index > 0 && slot.children.getOrNull(reference.index - 1)?.jump == true) return false
        if (!slot.multiple && slot.children.isNotEmpty()) return false
        if (!slot.category.accepts(category)) return false
        return pasteParses(reference.owner.id, reference.slotIndex, reference.index, text, category)
    }

    /**
     * Inserts [template] at [reference] as one undoable interaction and focuses what it created.
     *
     * Nothing happens when [acceptsTemplateAt] refuses the drop.
     */
    fun insertTemplateAt(reference: SlotRef, template: BlockTemplate) {
        if (!acceptsTemplateAt(reference, template)) return
        commit()
        insert(reference, template)
    }

    /** The category [template]'s kind satisfies in this document's language, when it declares one. */
    internal fun templateCategory(template: BlockTemplate): SlotCategory? =
        activeMapping().categories[template.kind]

    private fun activeMapping(): BlockMapping = mapping ?: when (snapshot.tree.language) {
        TreeSitterYaml.id -> JsonWorkspace.yamlMapping
        TreeSitterJava.id -> JsonWorkspace.javaMapping
        TreeSitterKotlin.id -> JsonWorkspace.kotlinMapping
        else -> JsonWorkspace.jsonMapping
    }

    /**
     * Replaces the content of the slot at [slotIndex] of [owner] with [text], which is reparsed afterwards.
     *
     * Text typed into a hole is accepted as text and reconciled by the projection, so nothing is refused.
     * Focus moves into what the slot holds once the edit is applied, and nothing happens when the edit
     * leaves the document unchanged.
     */
    fun replaceWithText(owner: BlockId, slotIndex: Int, text: String) {
        commit()
        val slot = snapshot.tree.block(owner)?.slots?.getOrNull(slotIndex) ?: return
        val reference = SlotRef(BlockRef(owner), slotIndex, slot.children.size)
        val tree = advance(BlockEdit.ReplaceWithText(reference, text)) ?: return
        val created = tree.block(owner)?.slots?.getOrNull(slotIndex)?.children?.getOrNull(reference.index)
        focusOn(created?.let(::focusInside))
    }

    /**
     * The names this document declares and uses, in the order they first appear.
     *
     * A name is every editable identifier field of the projection, so languages whose identifiers
     * carry another role (JSON and YAML keys are `key`) contribute no symbols.
     */
    fun symbols(): List<String> {
        val found = LinkedHashSet<String>()
        fun visit(block: BlockNode) {
            block.fields.forEach { field ->
                if (field.editable && field.role == "name" && field.text.isNotBlank()) {
                    found.add(field.text)
                }
            }
            block.slots.forEach { slot -> slot.children.forEach(::visit) }
        }
        visit(snapshot.tree.root)
        return found.toList()
    }

    /**
     * The type names this document uses, in the order they first appear.
     *
     * A type name is every editable `type`-role field of the projection, harvested the way
     * [symbols] harvests names, so a variable form can complete a type from the document itself.
     */
    fun typeSymbols(): List<String> {
        val found = LinkedHashSet<String>()
        fun visit(block: BlockNode) {
            block.fields.forEach { field ->
                if (field.editable && field.role == "type" && field.text.isNotBlank()) {
                    found.add(field.text)
                }
            }
            block.slots.forEach { slot -> slot.children.forEach(::visit) }
        }
        visit(snapshot.tree.root)
        return found.toList()
    }

    /**
     * Inserts the symbol [name] at [reference] as one undoable interaction, through the same
     * replace-with-text path a typed hole takes, and focuses what it created.
     *
     * Nothing happens when the edit leaves the document unchanged.
     */
    fun insertSymbolAt(reference: SlotRef, name: String) {
        commit()
        val tree = advance(BlockEdit.ReplaceWithText(reference, name)) ?: return
        val created = tree.block(reference.owner.id)?.slots?.getOrNull(reference.slotIndex)
            ?.children?.getOrNull(reference.index)
        focusOn(created?.let(::focusInside))
    }

    /**
     * Parks [block] in the scratch lane: copies its text there and deletes it from the document as
     * one undoable interaction.
     *
     * Nothing happens when the block is not in the tree or cannot be deleted.
     */
    fun parkBlock(block: BlockId) {
        val target = snapshot.tree.block(block) ?: return
        if (deletable(block) == null) return
        val text = textOf(target)
        val category = target.category
        delete(block)
        parkedBlocks = parkedBlocks + ParkedEntry(text, category)
    }

    /**
     * Removes the parked block at [index] from the lane without putting it back. Nothing happens
     * outside its bounds.
     */
    fun takeFromScratch(index: Int) {
        if (index !in parkedBlocks.indices) return
        parkedBlocks = parkedBlocks.toMutableList().also { it.removeAt(index) }
    }

    /**
     * Replaces the parked block at [index] with edited [text] and [category], as fragment editing
     * syncing its page back into the lane does. Nothing happens outside the lane's bounds.
     */
    fun replaceParked(index: Int, text: String, category: SlotCategory) {
        if (index !in parkedBlocks.indices) return
        parkedBlocks = parkedBlocks.toMutableList().also { it[index] = ParkedEntry(text, category) }
    }

    /**
     * Seeds the lane with [entries] kept from an earlier session of this document.
     *
     * The host calls this once when the editor opens, before anything is parked; it replaces
     * whatever the lane holds, so a second call would drop blocks parked since.
     */
    fun restoreScratch(entries: List<ParkedEntry>) {
        parkedBlocks = entries
    }

    /**
     * Whether the parked block at [index] can go back into the document where the focus is.
     *
     * A focused block or field takes it as the next sibling, a focused slot takes it at the end of
     * that slot, and with no focus the document's own container takes it at the end: the same places
     * an insert goes. Nothing is offered when the place holds a single child, when its category
     * differs, or when the text would reproject with a new error.
     */
    fun canInsertFromScratch(index: Int): Boolean {
        val entry = parkedBlocks.getOrNull(index) ?: return false
        val reference = scratchReference(entry) ?: return false
        return pasteParses(reference.owner.id, reference.slotIndex, reference.index, entry.text, entry.category)
    }

    /**
     * Puts the parked block at [index] back into the document where the focus is, as one undoable
     * interaction, and removes it from the lane.
     *
     * Nothing happens, and the lane keeps the block, when the place cannot take it: see
     * [canInsertFromScratch].
     */
    fun insertFromScratch(index: Int) {
        val entry = parkedBlocks.getOrNull(index) ?: return
        if (!canInsertFromScratch(index)) return
        commit()
        val reference = scratchReference(entry) ?: return
        if (!pasteAt(reference, entry.text)) return
        parkedBlocks = parkedBlocks.toMutableList().also { it.removeAt(index) }
    }

    private fun scratchReference(entry: ParkedEntry): SlotRef? {
        fun placed(slot: BlockSlot, reference: SlotRef): SlotRef? =
            if (slot.multiple && slot.category.accepts(entry.category)) reference else null
        return when (val current = focus) {
            null -> {
                val document = snapshot.tree.root.slots.firstOrNull()?.children?.singleOrNull() ?: return null
                val slot = document.slots.firstOrNull() ?: return null
                placed(slot, SlotRef(BlockRef(document.id), 0, slot.children.size))
            }
            is BlockFocus.Slot -> {
                val slot = snapshot.tree.block(current.id)?.slots?.getOrNull(current.index) ?: return null
                placed(slot, SlotRef(BlockRef(current.id), current.index, slot.children.size))
            }
            is BlockFocus.Block, is BlockFocus.Field -> {
                val position = positionOf(current.id) ?: return null
                if (position.owner != snapshot.tree.root.id) {
                    placed(
                        position.slot,
                        SlotRef(BlockRef(position.owner), position.slotIndex, position.index + 1),
                    )
                } else {
                    val slot = snapshot.tree.block(current.id)?.slots?.firstOrNull() ?: return null
                    placed(slot, SlotRef(BlockRef(current.id), 0, slot.children.size))
                }
            }
        }
    }

    /**
     * Deletes [block] and the syntax that existed only to hold it, then focuses the nearest survivor.
     *
     * A block that is the only content of a slot holding a single child is not deletable on its own, because
     * removing it would leave behind the syntax that needed it. The delete then applies to the nearest
     * ancestor whose slot holds several children; the root has no such ancestor and is never deleted.
     */
    fun delete(block: BlockId) {
        commit()
        val target = deletable(block) ?: return
        val position = positionOf(target) ?: return
        val tree = advance(BlockEdit.Delete(BlockRef(target))) ?: return
        focusOn(survivorOf(tree, position))
    }

    private fun deletable(block: BlockId): BlockId? {
        var current = block
        while (true) {
            val position = positionOf(current) ?: return null
            if (position.slot.multiple) return current
            current = position.owner
        }
    }

    private fun survivorOf(tree: BlockTree, position: Position): BlockFocus? {
        val siblings = tree.block(position.owner)?.slots?.getOrNull(position.slotIndex)?.children
            ?: return null
        val neighbour = siblings.getOrNull(position.index - 1) ?: siblings.getOrNull(position.index)
        if (neighbour != null) return focusInside(neighbour)
        return tree.block(position.owner)?.let { owner -> BlockFocus.Block(owner.id) }
    }

    private fun insert(reference: SlotRef, template: BlockTemplate) {
        val tree = advance(BlockEdit.InsertTemplate(reference, template)) ?: return
        val created = tree.block(reference.owner.id)?.slots?.getOrNull(reference.slotIndex)
            ?.children?.getOrNull(reference.index)
        focusOn(created?.let(::focusInside))
    }

    private fun advance(edit: BlockEdit): BlockTree? {
        val next = apply(edit, snapshot.tree, snapshot.text)
        if (next == snapshot.text) return null
        remember(snapshot.text)
        val version = snapshot.version + 1
        val tree = project(next, version, snapshot.tree, language)
        settle(Snapshot(next, version, tree))
        return tree
    }

    private fun remember(text: String) {
        push(text)
        future.clear()
    }

    private fun settle(next: Snapshot) {
        snapshot = next
        selection = selection?.let { TextRange(minOf(it.start, next.text.length), minOf(it.end, next.text.length)) }
    }

    private fun push(text: String) {
        if (past.size == HISTORY_LIMIT) past.removeFirst()
        past.addLast(text)
    }

    private fun restore(text: String) {
        if (text == snapshot.text) return
        val version = snapshot.version + 1
        val tree = project(text, version, snapshot.tree, language)
        settle(Snapshot(text, version, tree))
        focus = focus?.let { current -> reanchor(current, tree) }
    }

    private fun focusInside(block: BlockNode): BlockFocus =
        block.fields.indexOfFirst { field -> field.editable }
            .takeIf { index -> index >= 0 }
            ?.let { index -> BlockFocus.Field(block.id, index) }
            ?: BlockFocus.Block(block.id)

    private fun positionOf(block: BlockId): Position? {
        var found: Position? = null
        fun visit(node: BlockNode) {
            node.slots.forEachIndexed { slotIndex, slot ->
                slot.children.forEachIndexed { index, child ->
                    if (child.id == block) found = Position(node.id, slotIndex, index, slot)
                    visit(child)
                }
            }
        }
        visit(snapshot.tree.root)
        return found
    }

    private class Position(val owner: BlockId, val slotIndex: Int, val index: Int, val slot: BlockSlot)

    private companion object {
        const val INITIAL_VERSION = 1L

        const val HISTORY_LIMIT = 100
    }
}

/**
 * What an insert affordance offers at one moment: the reference that places the next template and the
 * shapes the target slot accepts.
 *
 * @property reference the slot position a chosen template goes into.
 * @property templates the accepted shapes, in the order the language declares them.
 */
internal class InsertOffer(val reference: SlotRef, val templates: List<BlockTemplate>)

/** Whether a slot of [category] may take an inserted symbol assignment. */
internal fun symbolSetSlotAccepts(category: SlotCategory): Boolean = category == SlotCategory.STATEMENT

/** Whether a slot of [category] may take an inserted symbol name. */
internal fun symbolSlotAccepts(category: SlotCategory): Boolean =
    category == SlotCategory.NAME ||
        category == SlotCategory.EXPRESSION ||
        category == SlotCategory.ARGUMENT ||
        category == SlotCategory.OPAQUE
