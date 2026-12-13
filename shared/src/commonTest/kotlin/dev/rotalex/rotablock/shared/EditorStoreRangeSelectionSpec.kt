package dev.rotalex.rotablock.shared

import dev.rotalex.rotablock.core.block.BlockNode
import dev.rotalex.rotablock.core.block.BlockTemplate
import dev.rotalex.rotablock.core.block.BlockTree
import dev.rotalex.rotablock.core.block.SlotRef
import dev.rotalex.rotablock.core.language.NodeKind
import dev.rotalex.rotablock.ui.block.BlockFocus
import io.kotest.core.spec.style.StringSpec
import io.kotest.matchers.shouldBe

class EditorStoreRangeSelectionSpec : StringSpec({
    fun document(tree: BlockTree): BlockNode =
        tree.root.slots.flatMap { slot -> slot.children }.single()

    fun children(tree: BlockTree): List<BlockNode> =
        document(tree).slots.flatMap { slot -> slot.children }

    fun elements(tree: BlockTree): List<BlockNode> =
        document(tree).slots.flatMap { slot -> slot.children }
    "extendingDownSelectsConsecutiveSiblings" {
        val store = EditorStore("[1, 2, 3]")
        val first = elements(store.snapshot.tree).first()
        store.focusOn(BlockFocus.Block(first.id))

        store.extendSelection(forward = true)

        val range = store.selectionRange()
        (range != null) shouldBe true
        range.first shouldBe first.id
        range.second shouldBe 2
    }
    "extendingUpFromTheSecondSelectsBoth" {
        val store = EditorStore("[1, 2, 3]")
        val second = elements(store.snapshot.tree)[1]
        store.focusOn(BlockFocus.Block(second.id))

        store.extendSelection(forward = false)

        val range = store.selectionRange()
        (range != null) shouldBe true
        range.second shouldBe 2
    }
    "extendingPastTheEndDoesNothing" {
        val store = EditorStore("[1, 2]")
        val last = elements(store.snapshot.tree).last()
        store.focusOn(BlockFocus.Block(last.id))

        store.extendSelection(forward = true)

        store.selection shouldBe null
    }
    "deletingTheSelectionRangeRemovesItAsOneStep" {
        val store = EditorStore("[1, 2, 3]")
        val first = elements(store.snapshot.tree).first()
        store.focusOn(BlockFocus.Block(first.id))
        store.extendSelection(forward = true)

        store.deleteSelectionRange()

        store.snapshot.text shouldBe "[3]"

        store.undo()

        store.snapshot.text shouldBe "[1, 2, 3]"
    }
    "wrappingTheSelectionRangeKeepsItValid" {
        val store = EditorStore("[1, 2]")
        val first = elements(store.snapshot.tree).first()
        store.focusOn(BlockFocus.Block(first.id))
        store.extendSelection(forward = true)

        store.wrapSelectionRange(BlockTemplate("wrap-in-array", NodeKind("json.array"), "[", "]"))

        store.snapshot.text shouldBe "[[1, 2]]"
    }
    "aPartialSelectionIsNotARange" {
        val store = EditorStore("""{"a": 1, "b": 2}""")
        val member = children(store.snapshot.tree).first()

        store.focusOn(BlockFocus.Block(member.id))
        store.extendSelection(forward = true)

        val range = store.selectionRange()
        (range != null) shouldBe true
        range.second shouldBe 2
    }
})
