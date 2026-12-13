package dev.rotalex.rotablock.shared

import dev.rotalex.rotablock.core.block.BlockNode
import dev.rotalex.rotablock.core.block.BlockTree
import dev.rotalex.rotablock.ui.block.BlockFocus
import io.kotest.core.spec.style.StringSpec
import io.kotest.matchers.shouldBe

class EditorStoreClipboardSpec : StringSpec({
    fun document(tree: BlockTree): BlockNode =
        tree.root.slots.flatMap { slot -> slot.children }.single()

    fun children(tree: BlockTree): List<BlockNode> =
        document(tree).slots.flatMap { slot -> slot.children }

    fun elements(tree: BlockTree): List<BlockNode> =
        document(tree).slots.flatMap { slot -> slot.children }
    "copyingHoldsTheBlockText" {
        val store = EditorStore("[1, 2]")
        val first = elements(store.snapshot.tree).first()

        store.copyBlock(first.id)

        store.clipboardText shouldBe "1"
        store.snapshot.text shouldBe "[1, 2]"
    }
    "pastingAfterInsertsACopy" {
        val store = EditorStore("[1, 2]")
        val first = elements(store.snapshot.tree).first()
        val second = elements(store.snapshot.tree)[1]
        store.copyBlock(second.id)

        (store.canPasteAfter(first.id)) shouldBe true
        store.pasteAfter(first.id)

        store.snapshot.text shouldBe "[1, 2, 2]"
    }
    "cuttingCopiesAndDeletesAsOneInteraction" {
        val store = EditorStore("[1, 2]")
        val first = elements(store.snapshot.tree).first()

        store.cutBlock(first.id)

        store.snapshot.text shouldBe "[2]"
        store.clipboardText shouldBe "1"

        store.undo()

        store.snapshot.text shouldBe "[1, 2]"
    }
    "pastingIntoTheSameArrayKeepsItValid" {
        val store = EditorStore("""{"a": 1}""")
        val member = children(store.snapshot.tree).single()
        store.copyBlock(member.id)

        store.pasteInto(document(store.snapshot.tree).id, 0)

        store.snapshot.text shouldBe """{"a": 1, "a": 1}"""
    }
    "pastingTheWrongCategoryDoesNothing" {
        val store = EditorStore("""{"a": 1, "b": [1]}""")
        val members = children(store.snapshot.tree)
        val array = elements(store.snapshot.tree)[1].slots.single().children.single()
        store.copyBlock(array.id)

        val member = members.first()
        (!store.canPasteAfter(member.id)) shouldBe true
    }
    "pastingWithAnEmptyClipboardDoesNothing" {
        val store = EditorStore("[1, 2]")
        val first = elements(store.snapshot.tree).first()

        store.pasteAfter(first.id)

        store.snapshot.text shouldBe "[1, 2]"
        store.snapshot.version shouldBe 1L
    }
    "thePastedBlockTakesTheFocus" {
        val store = EditorStore("[1, 2]")
        val second = elements(store.snapshot.tree)[1]
        store.copyBlock(second.id)
        val first = elements(store.snapshot.tree).first()

        store.pasteAfter(first.id)

        val focus = store.focus
        (focus is BlockFocus.Field) shouldBe true
        val pasted = elements(store.snapshot.tree)[1]
        focus.id shouldBe pasted.id
    }
})
