package dev.rotalex.rotablock.shared

import dev.rotalex.rotablock.core.block.BlockRef
import dev.rotalex.rotablock.core.block.BlockTemplate
import dev.rotalex.rotablock.core.block.BlockTree
import dev.rotalex.rotablock.core.block.SlotRef
import dev.rotalex.rotablock.core.language.NodeKind
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class EditorStorePaletteDropTest {
    private fun document(tree: BlockTree) =
        tree.root.slots.flatMap { slot -> slot.children }.single()

    private fun memberTemplate() = BlockTemplate("member", NodeKind("json.pair"), "\"key\": null", "")

    @Test
    fun aTemplateDropInsertsAtTheSlotEnd() {
        val store = EditorStore("""{"a": 1}""")
        val document = document(store.snapshot.tree)
        val reference = SlotRef(BlockRef(document.id), 0, 1)

        assertTrue(store.acceptsTemplateAt(reference, memberTemplate()))
        store.insertTemplateAt(reference, memberTemplate())

        assertEquals("""{"a": 1, "key": null}""", store.snapshot.text)
    }

    @Test
    fun aTemplateDropOnAnOccupiedSingleSlotIsRefused() {
        val store = EditorStore("""{"a": 1}""")
        val document = document(store.snapshot.tree)
        val member = document.slots.single().children.single()
        val reference = SlotRef(BlockRef(member.id), 0, 0)

        assertFalse(store.acceptsTemplateAt(reference, memberTemplate()))
        store.insertTemplateAt(reference, memberTemplate())

        assertEquals("""{"a": 1}""", store.snapshot.text)
    }
}
