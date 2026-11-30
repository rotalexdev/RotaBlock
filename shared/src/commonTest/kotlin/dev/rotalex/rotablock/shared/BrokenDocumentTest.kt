package dev.rotalex.rotablock.shared

import dev.rotalex.rotablock.core.block.BlockNode
import dev.rotalex.rotablock.core.block.BlockTree
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class BrokenDocumentTest {
    private fun blocks(tree: BlockTree): List<BlockNode> {
        val found = mutableListOf<BlockNode>()
        fun walk(node: BlockNode) {
            found += node
            node.slots.forEach { slot -> slot.children.forEach(::walk) }
        }
        tree.root.slots.forEach { slot -> slot.children.forEach(::walk) }
        return found
    }

    private fun marked(tree: BlockTree): List<BlockNode> = blocks(tree).filter { block -> block.isError }

    @Test
    fun aMissingTokenIsAnAbsenceAndMarksNothing() {
        assertTrue(marked(JsonWorkspace.project("""{"a": }""")).isEmpty())
    }

    @Test
    fun textTheGrammarCannotReadKeepsItsLiteralText() {
        val marked = marked(JsonWorkspace.project("???"))

        assertEquals(1, marked.size)
        assertEquals("???", marked.single().fields.single().text)
        assertTrue(marked.single().fields.single().editable)
    }

    @Test
    fun aDocumentTheGrammarAcceptsMarksNothing() {
        assertTrue(marked(JsonWorkspace.project("""{"a": 1}""")).isEmpty())
    }
}
