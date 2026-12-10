package dev.rotalex.rotablock.shared

import dev.rotalex.rotablock.core.block.BlockNode
import dev.rotalex.rotablock.core.block.BlockTree
import dev.rotalex.rotablock.ui.block.BlockFocus
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs

class EditorStoreDuplicateTest {
    private fun document(tree: BlockTree): BlockNode =
        tree.root.slots.flatMap { slot -> slot.children }.single()

    private fun children(tree: BlockTree): List<BlockNode> =
        document(tree).slots.flatMap { slot -> slot.children }

    private fun BlockNode.keyText(): String =
        fields.first { field -> field.editable }.text

    @Test
    fun duplicatingAnArrayElementInsertsItsCopyAfterIt() {
        val store = EditorStore("[1, 2]")
        val first = children(store.snapshot.tree).first()

        store.duplicate(first.id)

        assertEquals("[1, 1, 2]", store.snapshot.text)
        assertEquals(2L, store.snapshot.version)
        assertEquals(3, children(store.snapshot.tree).size)
    }

    @Test
    fun duplicatingAMemberCopiesItsKeyAndValue() {
        val store = EditorStore("""{"a": 1}""")
        val member = children(store.snapshot.tree).single()

        store.duplicate(member.id)

        val members = children(store.snapshot.tree)
        assertEquals(2, members.size)
        assertEquals(members[0].keyText(), members[1].keyText())
        assertEquals(2L, store.snapshot.version)
    }

    @Test
    fun theCopyTakesTheFocus() {
        val store = EditorStore("[1, 2]")
        store.duplicate(children(store.snapshot.tree).first().id)

        val copy = children(store.snapshot.tree)[1]
        val focus = assertIs<BlockFocus.Field>(store.focus)
        assertEquals(copy.id, focus.id)
    }

    @Test
    fun duplicatingTheDocumentInsertsNothing() {
        val store = EditorStore("""{"a": 1}""")

        store.duplicate(document(store.snapshot.tree).id)

        assertEquals("""{"a": 1}""", store.snapshot.text)
        assertEquals(1, children(store.snapshot.tree).size)
    }

    @Test
    fun duplicatingIntoASingleChildSlotInsertsNothing() {
        val store = EditorStore("""{"a": 1}""")
        val value = children(store.snapshot.tree).single().slots.single().children.single()

        store.duplicate(value.id)

        assertEquals("""{"a": 1}""", store.snapshot.text)
    }
}
