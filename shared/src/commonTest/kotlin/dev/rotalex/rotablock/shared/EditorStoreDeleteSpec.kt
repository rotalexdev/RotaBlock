package dev.rotalex.rotablock.shared

import dev.rotalex.rotablock.core.block.BlockEdit
import dev.rotalex.rotablock.core.block.BlockNode
import dev.rotalex.rotablock.core.block.BlockRef
import dev.rotalex.rotablock.core.block.BlockTree
import dev.rotalex.rotablock.ui.block.BlockFocus
import io.kotest.core.spec.style.StringSpec
import io.kotest.matchers.shouldBe
import io.kotest.matchers.types.shouldBeInstanceOf

class EditorStoreDeleteSpec : StringSpec({
    fun document(tree: BlockTree): BlockNode = tree.root.slots.flatMap { slot -> slot.children }.single()

    fun members(tree: BlockTree): List<BlockNode> =
        document(tree).slots.flatMap { slot -> slot.children }

    fun BlockNode.keyIndex(): Int = fields.indexOfFirst { field -> field.editable }
    "aMemberTakesItsSeparatorWithIt" {
        val store = EditorStore("""{"a": 1, "b": 2}""")

        store.delete(members(store.snapshot.tree).first().id)

        store.snapshot.text shouldBe """{"b": 2}"""
        store.snapshot.version shouldBe 2L
    }
    "deletingTheLastMemberFocusesThePreviousOne" {
        val store = EditorStore("""{"a": 1, "b": 2}""")

        store.delete(members(store.snapshot.tree).last().id)

        store.snapshot.text shouldBe """{"a": 1}"""
        val survivor = members(store.snapshot.tree).single()
        val focus = store.focus.shouldBeInstanceOf<BlockFocus.Field>()
        focus.id shouldBe survivor.id
        focus.index shouldBe survivor.keyIndex()
    }
    "deletingTheOnlyContentOfASingularSlotDeletesTheOwner" {
        val store = EditorStore("""{"a": 1}""")
        val value = members(store.snapshot.tree).single().slots.single().children.single()

        store.delete(value.id)

        store.snapshot.text shouldBe "{}"
        val container = document(store.snapshot.tree)
        store.focus shouldBe BlockFocus.Block(container.id)
    }
    "theRootIsNeverDeleted" {
        val store = EditorStore("""{"a": 1}""")

        store.delete(store.snapshot.tree.root.id)

        store.snapshot.text shouldBe """{"a": 1}"""
        store.snapshot.version shouldBe 1L
        store.focus shouldBe null
    }
    "deletingFoldsTheOpenDraftFirst" {
        val store = EditorStore("""{"a": 1, "b": 2}""")
        val first = members(store.snapshot.tree).first()
        val second = members(store.snapshot.tree).last()
        store.focusOn(BlockFocus.Field(first.id, first.keyIndex()))
        store.edit(BlockEdit.SetField(BlockRef(first.id), first.keyIndex(), "aa"))

        store.delete(second.id)

        store.snapshot.text shouldBe """{"aa": 1}"""
        store.draftText shouldBe null
    }
})
