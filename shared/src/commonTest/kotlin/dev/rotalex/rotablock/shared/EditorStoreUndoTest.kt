package dev.rotalex.rotablock.shared

import dev.rotalex.rotablock.core.block.BlockEdit
import dev.rotalex.rotablock.core.block.BlockNode
import dev.rotalex.rotablock.core.block.BlockRef
import dev.rotalex.rotablock.core.block.BlockTree
import dev.rotalex.rotablock.ui.block.BlockFocus

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class EditorStoreUndoTest {
    private fun members(tree: BlockTree): List<BlockNode> =
        tree.root.slots.flatMap { slot -> slot.children }.single().slots.flatMap { slot -> slot.children }

    private fun BlockNode.keyIndex(): Int = fields.indexOfFirst { field -> field.editable }

    private fun typing(store: EditorStore, text: String) {
        val member = members(store.snapshot.tree).first()
        store.focusOn(BlockFocus.Field(member.id, member.keyIndex()))
        store.edit(BlockEdit.SetField(BlockRef(member.id), member.keyIndex(), text))
        store.commit()
    }

    @Test
    fun undoRestoresTheTextAnInteractionProduced() {
        val store = EditorStore("""{"a": 1}""")
        typing(store, "aa")
        assertEquals("""{"aa": 1}""", store.snapshot.text)

        store.undo()

        assertEquals("""{"a": 1}""", store.snapshot.text)
        assertEquals(3L, store.snapshot.version)
        assertEquals("a", members(store.snapshot.tree).first().fields.first { field -> field.editable }.text)
    }

    @Test
    fun undoBringsBackADeletedBlock() {
        val store = EditorStore("""{"a": 1}""")
        store.delete(members(store.snapshot.tree).single().id)
        assertEquals("{}", store.snapshot.text)

        store.undo()

        assertEquals("""{"a": 1}""", store.snapshot.text)
        assertEquals(1, members(store.snapshot.tree).size)
        assertEquals(3L, store.snapshot.version)
    }

    @Test
    fun undoRemovesAnInsertedSibling() {
        val store = EditorStore("""{"a": 1}""")
        store.insertAfter(members(store.snapshot.tree).single().id)
        assertEquals("""{"a": 1, "key": null}""", store.snapshot.text)

        store.undo()

        assertEquals("""{"a": 1}""", store.snapshot.text)
        assertEquals(1, members(store.snapshot.tree).size)
    }

    @Test
    fun redoReappliesWhatUndoRemoved() {
        val store = EditorStore("""{"a": 1}""")
        store.delete(members(store.snapshot.tree).single().id)
        store.undo()

        store.redo()

        assertEquals("{}", store.snapshot.text)
        assertEquals(0, members(store.snapshot.tree).size)
        assertEquals(4L, store.snapshot.version)
    }

    @Test
    fun anInteractionAfterUndoDropsTheRedoTrail() {
        val store = EditorStore("""{"a": 1}""")
        store.delete(members(store.snapshot.tree).single().id)
        store.undo()
        typing(store, "bb")
        val text = store.snapshot.text
        val version = store.snapshot.version

        store.redo()

        assertEquals(text, store.snapshot.text)
        assertEquals(version, store.snapshot.version)
    }

    @Test
    fun undoWithoutHistoryChangesNothing() {
        val store = EditorStore("""{"a": 1}""")

        store.undo()
        store.redo()

        assertEquals("""{"a": 1}""", store.snapshot.text)
        assertEquals(1L, store.snapshot.version)
        assertNull(store.focus)
    }

    @Test
    fun historyIsBounded() {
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

        assertEquals(100, undone)
    }
}
