package dev.rotalex.rotablock.shared

import dev.rotalex.rotablock.core.block.BlockTree
import dev.rotalex.rotablock.lang.java.TreeSitterJava
import dev.rotalex.rotablock.lang.yaml.TreeSitterYaml
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class EditorStoreBlockNoteTest {
    private fun document(tree: BlockTree) =
        tree.root.slots.flatMap { slot -> slot.children }.single()

    private fun members(tree: BlockTree) =
        document(tree).slots.flatMap { slot -> slot.children }

    @Test
    fun aNoteIsInsertedBeforeTheBlockAsAComment() {
        val store = EditorStore("a: 1\nb: 2\n", language = TreeSitterYaml.id)
        val block = members(store.snapshot.tree).last()

        assertTrue(store.canAddNote(block.id))
        store.addNote(block.id)

        assertEquals("a: 1\n# Note\nb: 2\n", store.snapshot.text)
    }

    @Test
    fun addingANoteIsOneUndoStep() {
        val store = EditorStore("a: 1\nb: 2\n", language = TreeSitterYaml.id)
        val block = members(store.snapshot.tree).last()
        store.addNote(block.id)
        store.undo()

        assertEquals("a: 1\nb: 2\n", store.snapshot.text)
    }

    @Test
    fun aJavaNoteUsesTheLineCommentSyntaxAtTheBlocksIndent() {
        val store = EditorStore(
            "class C {\n    int a;\n    int b;\n}\n",
            language = TreeSitterJava.id,
        )
        val blocks = mutableListOf<dev.rotalex.rotablock.core.block.BlockNode>()
        fun collect(block: dev.rotalex.rotablock.core.block.BlockNode) {
            blocks += block
            block.slots.forEach { slot -> slot.children.forEach(::collect) }
        }
        collect(store.snapshot.tree.root)
        val body = blocks.single { it.kind.id.endsWith("class_body") }
        val block = body.slots.flatMap { slot -> slot.children }.last()

        store.addNote(block.id)

        assertEquals("class C {\n    int a;\n    " + "/" + "/ Note\n    int b;\n}\n", store.snapshot.text)
    }

    @Test
    fun aJsonBlockTakesNoNote() {
        val store = EditorStore("""{"a": 1}""")
        val block = members(store.snapshot.tree).single()

        assertFalse(store.canAddNote(block.id))
    }
}
