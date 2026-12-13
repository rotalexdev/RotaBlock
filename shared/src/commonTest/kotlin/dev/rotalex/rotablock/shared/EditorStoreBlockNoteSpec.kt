package dev.rotalex.rotablock.shared

import dev.rotalex.rotablock.core.block.BlockTree
import dev.rotalex.rotablock.lang.java.TreeSitterJava
import dev.rotalex.rotablock.lang.yaml.TreeSitterYaml
import io.kotest.core.spec.style.StringSpec
import io.kotest.matchers.shouldBe

class EditorStoreBlockNoteSpec : StringSpec({
    fun document(tree: BlockTree) =
        tree.root.slots.flatMap { slot -> slot.children }.single()

    fun members(tree: BlockTree) =
        document(tree).slots.flatMap { slot -> slot.children }
    "aNoteIsInsertedBeforeTheBlockAsAComment" {
        val store = EditorStore("a: 1\nb: 2\n", language = TreeSitterYaml.id)
        val block = members(store.snapshot.tree).last()

        (store.canAddNote(block.id)) shouldBe true
        store.addNote(block.id)

        store.snapshot.text shouldBe "a: 1\n# Note\nb: 2\n"
    }
    "addingANoteIsOneUndoStep" {
        val store = EditorStore("a: 1\nb: 2\n", language = TreeSitterYaml.id)
        val block = members(store.snapshot.tree).last()
        store.addNote(block.id)
        store.undo()

        store.snapshot.text shouldBe "a: 1\nb: 2\n"
    }
    "aJavaNoteUsesTheLineCommentSyntaxAtTheBlocksIndent" {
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

        store.snapshot.text shouldBe "class C {\n    int a;\n    " + "/" + "/ Note\n    int b;\n}\n"
    }
    "aJsonBlockTakesNoNote" {
        val store = EditorStore("""{"a": 1}""")
        val block = members(store.snapshot.tree).single()

        (store.canAddNote(block.id)) shouldBe false
    }
})
