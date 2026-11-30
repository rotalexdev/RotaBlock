package dev.rotalex.rotablock.shared

import dev.rotalex.rotablock.core.block.BlockEdit
import dev.rotalex.rotablock.core.block.BlockNode
import dev.rotalex.rotablock.core.block.BlockRef
import dev.rotalex.rotablock.core.block.BlockTree
import dev.rotalex.rotablock.ui.block.BlockFocus
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.test.assertTrue

class ReconciliationTest {
    private fun document(tree: BlockTree): BlockNode = tree.root.slots.flatMap { slot -> slot.children }.single()

    private fun members(tree: BlockTree): List<BlockNode> =
        document(tree).slots.flatMap { slot -> slot.children }

    private fun valueOf(member: BlockNode): List<BlockNode> = member.slots.flatMap { slot -> slot.children }

    private fun marked(tree: BlockTree): List<BlockNode> {
        val found = mutableListOf<BlockNode>()
        fun walk(node: BlockNode) {
            if (node.isError) found += node
            node.slots.forEach { slot -> slot.children.forEach(::walk) }
        }
        tree.root.slots.forEach { slot -> slot.children.forEach(::walk) }
        return found
    }

    @Test
    fun aSlotThatHoldsSeveralAcceptsEverythingTyped() {
        val store = EditorStore("{}")

        store.replaceWithText(document(store.snapshot.tree).id, 0, "\"a\": 1, \"b\": 2")

        assertEquals("""{"a": 1, "b": 2}""", store.snapshot.text)
        assertEquals(2, members(store.snapshot.tree).size)
        assertTrue(marked(store.snapshot.tree).isEmpty())
    }

    @Test
    fun theFirstOfSeveralTypedNodesTakesTheFocus() {
        val store = EditorStore("{}")

        store.replaceWithText(document(store.snapshot.tree).id, 0, "\"a\": 1, \"b\": 2")

        val first = members(store.snapshot.tree).first()
        val focus = assertIs<BlockFocus.Field>(store.focus)
        assertEquals(first.id, focus.id)
    }

    @Test
    fun theLayoutPolicyOwnsTheSeparatorBetweenTypedNodes() {
        val store = EditorStore("""{"a": 1}""")

        store.replaceWithText(document(store.snapshot.tree).id, 0, "\"b\": 2")

        assertEquals("""{"a": 1, "b": 2}""", store.snapshot.text)
    }

    @Test
    fun typingIntoAnUnreadableBlockKeepsTheFirstNodeAndSiblingsTheRest() {
        val store = EditorStore("""{"a": }""")
        val broken = members(store.snapshot.tree).single().slots.flatMap { slot -> slot.children }.single()
        assertTrue(broken.isError)
        val field = broken.fields.indexOfFirst { candidate -> candidate.editable }

        store.edit(BlockEdit.SetField(BlockRef(broken.id), field, "1, 2"))
        store.commit()

        assertEquals("""{"a":1, 2 }""", store.snapshot.text)
        val after = members(store.snapshot.tree)
        assertEquals(2, after.size)
        assertEquals("json.number", valueOf(after.first()).single().kind.id)
        assertTrue(after.last().isError)
    }

    @Test
    fun anUnreadableBlockReparsesIntoStructureOnceItsTextIsCommitted() {
        val store = EditorStore("""{"a": }""")
        val broken = members(store.snapshot.tree).single().slots.flatMap { slot -> slot.children }.single()

        store.edit(BlockEdit.SetField(BlockRef(broken.id), 0, """{"b": 2}"""))
        store.commit()

        assertEquals("""{"a":{"b": 2} }""", store.snapshot.text)
        assertTrue(marked(store.snapshot.tree).isEmpty())
        assertEquals("json.object", valueOf(members(store.snapshot.tree).single()).single().kind.id)
    }
}
