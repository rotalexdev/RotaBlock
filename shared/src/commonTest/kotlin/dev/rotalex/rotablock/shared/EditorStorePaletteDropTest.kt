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
    fun aParkedBlockDropsBackIntoTheDocument() {
        val store = EditorStore("[1, 2, 3]")
        val array = document(store.snapshot.tree)
        val first = array.slots.single().children.first()
        store.parkBlock(first.id)
        val category = store.parkedCategory(0)!!
        val afterParking = document(store.snapshot.tree)
        val reference = SlotRef(BlockRef(afterParking.id), 0, 2)

        assertTrue(store.acceptsParkedAt(reference, "1", category))
        assertTrue(store.insertParkedAt(reference, "1", category))

        assertEquals("[2, 3, 1]", store.snapshot.text)
        assertTrue(store.scratchBlocks.isEmpty())
    }

    @Test
    fun aParkedBlockRefusedByTheSlotStaysParked() {
        val store = EditorStore("""{"a": [1, 2]}""")
        val document = document(store.snapshot.tree)
        val array = document.slots.single().children.single().slots.single().children.single()
        store.parkBlock(array.slots.single().children.first().id)
        val category = store.parkedCategory(0)!!
        val reference = SlotRef(BlockRef(document.id), 0, 1)

        assertFalse(store.acceptsParkedAt(reference, "1", category))
        assertFalse(store.insertParkedAt(reference, "1", category))

        assertEquals(listOf("1"), store.scratchBlocks)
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
