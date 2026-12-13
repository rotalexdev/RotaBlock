package dev.rotalex.rotablock.shared

import dev.rotalex.rotablock.core.block.BlockTree
import dev.rotalex.rotablock.ui.block.BlockFocus
import io.kotest.core.spec.style.StringSpec
import io.kotest.matchers.shouldBe

class SplitSpec : StringSpec({






    fun document(tree: BlockTree) = tree.root.slots.flatMap { slot -> slot.children }.single()
    "aLanguageThatDoesNotSplitLeavesTheCommitAlone" {
        val store = EditorStore("""{"a": 1}""")
        val member = document(store.snapshot.tree).slots.first().children.single()

        store.focusOn(BlockFocus.Field(member.id, 1))
        store.splitAt(2)

        store.snapshot.text shouldBe """{"a": 1}"""
    }
    "aLayoutRuleSplitsThroughTheFocusedField" {
        val store = EditorStore("""{"a": 1}""", split = { _, _, _, text -> "$text," })
        val member = document(store.snapshot.tree).slots.first().children.single()

        store.focusOn(BlockFocus.Field(member.id, 1))
        store.splitAt(0)

        store.snapshot.text shouldBe """{"a": 1},"""
    }
    "aSplitWithoutAFocusedFieldChangesNothing" {
        val store = EditorStore("""{"a": 1}""", split = { _, _, _, text -> "$text," })

        store.splitAt(0)

        store.snapshot.text shouldBe """{"a": 1}"""
    }
})
