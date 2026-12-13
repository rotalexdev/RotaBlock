package dev.rotalex.rotablock.shared

import dev.rotalex.rotablock.core.block.BlockEdit
import dev.rotalex.rotablock.core.block.BlockNode
import dev.rotalex.rotablock.core.block.BlockRef
import dev.rotalex.rotablock.core.block.BlockTree
import dev.rotalex.rotablock.ui.block.BlockFocus
import io.kotest.core.spec.style.StringSpec
import io.kotest.matchers.shouldBe

class EditorStoreUndoSpec : StringSpec({
    fun members(tree: BlockTree): List<BlockNode> =
        tree.root.slots.flatMap { slot -> slot.children }.single().slots.flatMap { slot -> slot.children }

    fun BlockNode.keyIndex(): Int = fields.indexOfFirst { field -> field.editable }

    fun typing(store: EditorStore, text: String) {
        val member = members(store.snapshot.tree).first()
        store.focusOn(BlockFocus.Field(member.id, member.keyIndex()))
        store.edit(BlockEdit.SetField(BlockRef(member.id), member.keyIndex(), text))
        store.commit()
    }
    "undoRestoresTheTextAnInteractionProduced" {
        val store = EditorStore("""{"a": 1}""")
        typing(store, "aa")
        store.snapshot.text shouldBe """{"aa": 1}"""

        store.undo()

        store.snapshot.text shouldBe """{"a": 1}"""
        store.snapshot.version shouldBe 3L
        (members(store.snapshot.tree).first().fields.first { field -> field.editable }.text) shouldBe "a"
    }
    "undoBringsBackADeletedBlock" {
        val store = EditorStore("""{"a": 1}""")
        store.delete(members(store.snapshot.tree).single().id)
        store.snapshot.text shouldBe "{}"

        store.undo()

        store.snapshot.text shouldBe """{"a": 1}"""
        members(store.snapshot.tree).size shouldBe 1
        store.snapshot.version shouldBe 3L
    }
    "undoRemovesAnInsertedSibling" {
        val store = EditorStore("""{"a": 1}""")
        store.insertAfter(members(store.snapshot.tree).single().id)
        store.snapshot.text shouldBe """{"a": 1, "key": null}"""

        store.undo()

        store.snapshot.text shouldBe """{"a": 1}"""
        members(store.snapshot.tree).size shouldBe 1
    }
    "redoReappliesWhatUndoRemoved" {
        val store = EditorStore("""{"a": 1}""")
        store.delete(members(store.snapshot.tree).single().id)
        store.undo()

        store.redo()

        store.snapshot.text shouldBe "{}"
        members(store.snapshot.tree).size shouldBe 0
        store.snapshot.version shouldBe 4L
    }
    "anInteractionAfterUndoDropsTheRedoTrail" {
        val store = EditorStore("""{"a": 1}""")
        store.delete(members(store.snapshot.tree).single().id)
        store.undo()
        typing(store, "bb")
        val text = store.snapshot.text
        val version = store.snapshot.version

        store.redo()

        store.snapshot.text shouldBe text
        store.snapshot.version shouldBe version
    }
    "undoWithoutHistoryChangesNothing" {
        val store = EditorStore("""{"a": 1}""")

        store.undo()
        store.redo()

        store.snapshot.text shouldBe """{"a": 1}"""
        store.snapshot.version shouldBe 1L
        store.focus shouldBe null
    }
    "historyIsBounded" {
        val store = EditorStore("""{"a": 1}""")
        repeat(105) { index -> typing(store, "v$index") }

        var undone = 0
        var last = store.snapshot.text
        while (true) {
            store.undo()
            if (store.snapshot.text == last) break
            last = store.snapshot.text
            undone++
        }

        undone shouldBe 100
    }
})
