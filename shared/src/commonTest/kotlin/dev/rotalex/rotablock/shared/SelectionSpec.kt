package dev.rotalex.rotablock.shared

import dev.rotalex.rotablock.core.block.BlockTree
import dev.rotalex.rotablock.core.language.TextRange
import io.kotest.core.spec.style.StringSpec
import io.kotest.matchers.shouldBe

class SelectionSpec : StringSpec({






    fun document(tree: BlockTree) = tree.root.slots.flatMap { slot -> slot.children }.single()
    "selectingAllCoversTheWholeDocument" {
        val store = EditorStore("""{"a": 1}""")

        store.selectAll()

        store.selection shouldBe TextRange(0, store.snapshot.text.length)
    }
    "anEditClampsTheSelectionToTheShorterText" {
        val store = EditorStore("""{"a": 1}""")
        val member = document(store.snapshot.tree).slots.first().children.single()

        store.selectAll()
        store.delete(member.id)

        store.selection shouldBe TextRange(0, store.snapshot.text.length)
    }
    "clearingLeavesNoSelection" {
        val store = EditorStore("""{"a": 1}""")

        store.selectAll()
        store.clearSelection()

        store.selection shouldBe null
    }
})
