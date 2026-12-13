package dev.rotalex.rotablock.shared

import dev.rotalex.rotablock.core.block.BlockNode
import dev.rotalex.rotablock.core.block.BlockTree
import io.kotest.core.spec.style.StringSpec
import io.kotest.matchers.shouldBe

class BrokenDocumentSpec : StringSpec({
    fun blocks(tree: BlockTree): List<BlockNode> {
        val found = mutableListOf<BlockNode>()
        fun walk(node: BlockNode) {
            found += node
            node.slots.forEach { slot -> slot.children.forEach(::walk) }
        }
        tree.root.slots.forEach { slot -> slot.children.forEach(::walk) }
        return found
    }

    fun marked(tree: BlockTree): List<BlockNode> = blocks(tree).filter { block -> block.isError }
    "aMissingTokenIsAnAbsenceAndMarksNothing" {
        (marked(JsonWorkspace.project("""{"a": }""")).isEmpty()) shouldBe true
    }
    "textTheGrammarCannotReadKeepsItsLiteralText" {
        val marked = marked(JsonWorkspace.project("???"))

        marked.size shouldBe 1
        marked.single().fields.single().text shouldBe "???"
        (marked.single().fields.single().editable) shouldBe true
    }
    "aDocumentTheGrammarAcceptsMarksNothing" {
        (marked(JsonWorkspace.project("""{"a": 1}""")).isEmpty()) shouldBe true
    }
})
