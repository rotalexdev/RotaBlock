package dev.rotalex.rotablock.shared

import dev.rotalex.rotablock.core.block.BlockRef
import dev.rotalex.rotablock.core.block.BlockTemplate
import dev.rotalex.rotablock.core.block.BlockTree
import dev.rotalex.rotablock.core.block.SlotRef
import dev.rotalex.rotablock.core.language.NodeKind
import io.kotest.core.spec.style.StringSpec
import io.kotest.matchers.shouldBe

class EditorStorePaletteDropSpec : StringSpec({
    fun document(tree: BlockTree) =
        tree.root.slots.flatMap { slot -> slot.children }.single()

    fun memberTemplate() = BlockTemplate("member", NodeKind("json.pair"), "\"key\": null", "")
    "aTemplateDropInsertsAtTheSlotEnd" {
        val store = EditorStore("""{"a": 1}""")
        val document = document(store.snapshot.tree)
        val reference = SlotRef(BlockRef(document.id), 0, 1)

        (store.acceptsTemplateAt(reference, memberTemplate())) shouldBe true
        store.insertTemplateAt(reference, memberTemplate())

        store.snapshot.text shouldBe """{"a": 1, "key": null}"""
    }
    "aParkedBlockDropsBackIntoTheDocument" {
        val store = EditorStore("[1, 2, 3]")
        val array = document(store.snapshot.tree)
        val first = array.slots.single().children.first()
        store.parkBlock(first.id)
        val category = store.parkedCategory(0)!!
        val afterParking = document(store.snapshot.tree)
        val reference = SlotRef(BlockRef(afterParking.id), 0, 2)

        (store.acceptsParkedAt(reference, "1", category)) shouldBe true
        (store.insertParkedAt(reference, "1", category)) shouldBe true

        store.snapshot.text shouldBe "[2, 3, 1]"
        (store.scratchBlocks.isEmpty()) shouldBe true
    }
    "aParkedBlockRefusedByTheSlotStaysParked" {
        val store = EditorStore("""{"a": [1, 2]}""")
        val document = document(store.snapshot.tree)
        val array = document.slots.single().children.single().slots.single().children.single()
        store.parkBlock(array.slots.single().children.first().id)
        val category = store.parkedCategory(0)!!
        val reference = SlotRef(BlockRef(document.id), 0, 1)

        (store.acceptsParkedAt(reference, "1", category)) shouldBe false
        (store.insertParkedAt(reference, "1", category)) shouldBe false

        store.scratchBlocks shouldBe listOf("1")
    }
    "aTemplateDropOnAnOccupiedSingleSlotIsRefused" {
        val store = EditorStore("""{"a": 1}""")
        val document = document(store.snapshot.tree)
        val member = document.slots.single().children.single()
        val reference = SlotRef(BlockRef(member.id), 0, 0)

        (store.acceptsTemplateAt(reference, memberTemplate())) shouldBe false
        store.insertTemplateAt(reference, memberTemplate())

        store.snapshot.text shouldBe """{"a": 1}"""
    }
})
