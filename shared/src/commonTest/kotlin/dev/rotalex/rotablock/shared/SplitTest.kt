package dev.rotalex.rotablock.shared

import dev.rotalex.rotablock.core.block.BlockTree
import dev.rotalex.rotablock.ui.block.BlockFocus
import kotlin.test.Test
import kotlin.test.assertEquals

class SplitTest {
    @Test
    fun aLanguageThatDoesNotSplitLeavesTheCommitAlone() {
        val store = EditorStore("""{"a": 1}""")
        val member = document(store.snapshot.tree).slots.first().children.single()

        store.focusOn(BlockFocus.Field(member.id, 1))
        store.splitAt(2)

        assertEquals("""{"a": 1}""", store.snapshot.text)
    }

    @Test
    fun aLayoutRuleSplitsThroughTheFocusedField() {
        val store = EditorStore("""{"a": 1}""", split = { _, _, _, text -> "$text," })
        val member = document(store.snapshot.tree).slots.first().children.single()

        store.focusOn(BlockFocus.Field(member.id, 1))
        store.splitAt(0)

        assertEquals("""{"a": 1},""", store.snapshot.text)
    }

    @Test
    fun aSplitWithoutAFocusedFieldChangesNothing() {
        val store = EditorStore("""{"a": 1}""", split = { _, _, _, text -> "$text," })

        store.splitAt(0)

        assertEquals("""{"a": 1}""", store.snapshot.text)
    }

    private fun document(tree: BlockTree) = tree.root.slots.flatMap { slot -> slot.children }.single()
}
