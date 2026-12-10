package dev.rotalex.rotablock.shared

import dev.rotalex.rotablock.core.block.BlockNode
import dev.rotalex.rotablock.core.block.BlockTree
import dev.rotalex.rotablock.ui.block.BlockFocus
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class EditorStoreClipboardTest {
    private fun document(tree: BlockTree): BlockNode =
        tree.root.slots.flatMap { slot -> slot.children }.single()

    private fun children(tree: BlockTree): List<BlockNode> =
        document(tree).slots.flatMap { slot -> slot.children }

    private fun elements(tree: BlockTree): List<BlockNode> =
        document(tree).slots.flatMap { slot -> slot.children }

    @Test
    fun copyingHoldsTheBlockText() {
        val store = EditorStore("[1, 2]")
        val first = elements(store.snapshot.tree).first()

        store.copyBlock(first.id)

        assertEquals("1", store.clipboardText)
        assertEquals("[1, 2]", store.snapshot.text)
    }

    @Test
    fun pastingAfterInsertsACopy() {
        val store = EditorStore("[1, 2]")
        val first = elements(store.snapshot.tree).first()
        val second = elements(store.snapshot.tree)[1]
        store.copyBlock(second.id)

        assertTrue(store.canPasteAfter(first.id))
        store.pasteAfter(first.id)

        assertEquals("[1, 2, 2]", store.snapshot.text)
    }

    @Test
    fun cuttingCopiesAndDeletesAsOneInteraction() {
        val store = EditorStore("[1, 2]")
        val first = elements(store.snapshot.tree).first()

        store.cutBlock(first.id)

        assertEquals("[2]", store.snapshot.text)
        assertEquals("1", store.clipboardText)

        store.undo()

        assertEquals("[1, 2]", store.snapshot.text)
    }

    @Test
    fun pastingIntoTheSameArrayKeepsItValid() {
        val store = EditorStore("""{"a": 1}""")
        val member = children(store.snapshot.tree).single()
        store.copyBlock(member.id)

        store.pasteInto(document(store.snapshot.tree).id, 0)

        assertEquals("""{"a": 1, "a": 1}""", store.snapshot.text)
    }

    @Test
    fun pastingTheWrongCategoryDoesNothing() {
        val store = EditorStore("""{"a": 1, "b": [1]}""")
        val members = children(store.snapshot.tree)
        val array = elements(store.snapshot.tree)[1].slots.single().children.single()
        store.copyBlock(array.id)

        val member = members.first()
        assertTrue(!store.canPasteAfter(member.id))
    }

    @Test
    fun pastingWithAnEmptyClipboardDoesNothing() {
        val store = EditorStore("[1, 2]")
        val first = elements(store.snapshot.tree).first()

        store.pasteAfter(first.id)

        assertEquals("[1, 2]", store.snapshot.text)
        assertEquals(1L, store.snapshot.version)
    }

    @Test
    fun thePastedBlockTakesTheFocus() {
        val store = EditorStore("[1, 2]")
        val second = elements(store.snapshot.tree)[1]
        store.copyBlock(second.id)
        val first = elements(store.snapshot.tree).first()

        store.pasteAfter(first.id)

        val focus = store.focus
        assertTrue(focus is BlockFocus.Field)
        val pasted = elements(store.snapshot.tree)[1]
        assertEquals(pasted.id, focus.id)
    }
}
