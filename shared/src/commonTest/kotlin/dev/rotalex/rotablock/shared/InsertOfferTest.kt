package dev.rotalex.rotablock.shared

import dev.rotalex.rotablock.core.block.BlockNode
import dev.rotalex.rotablock.core.block.BlockTemplate
import dev.rotalex.rotablock.core.block.BlockTree
import dev.rotalex.rotablock.core.language.NodeKind
import dev.rotalex.rotablock.lang.yaml.TreeSitterYaml
import dev.rotalex.rotablock.ui.block.BlockFocus
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertNull

class InsertOfferTest {
    private fun document(tree: BlockTree): BlockNode =
        tree.root.slots.flatMap { slot -> slot.children }.single()

    private fun members(tree: BlockTree): List<BlockNode> =
        document(tree).slots.flatMap { slot -> slot.children }

    @Test
    fun withoutFocusTheDocumentContainerOffersItsTemplates() {
        val store = EditorStore("""{"a": 1}""")

        val offer = assertNotNull(store.insertOffer())
        assertEquals(listOf("member"), offer.templates.map { template -> template.id })

        store.insertTemplate(offer, offer.templates.single())

        assertEquals("""{"a": 1, "key": null}""", store.snapshot.text)
        assertEquals(2L, store.snapshot.version)
    }

    @Test
    fun aFocusedBlockInsertsItsSiblingRightAfterIt() {
        val store = EditorStore("""{"a": 1, "b": 2}""")
        store.focusOn(BlockFocus.Block(members(store.snapshot.tree).first().id))

        val offer = assertNotNull(store.insertOffer())
        store.insertTemplate(offer, offer.templates.single())

        assertEquals("""{"a": 1, "key": null, "b": 2}""", store.snapshot.text)
    }

    @Test
    fun aFocusedDocumentBlockOffersItsOwnContainer() {
        val store = EditorStore("""{"a": 1}""")
        store.focusOn(BlockFocus.Block(document(store.snapshot.tree).id))

        val offer = assertNotNull(store.insertOffer())
        store.insertTemplate(offer, offer.templates.single())

        assertEquals("""{"a": 1, "key": null}""", store.snapshot.text)
    }

    @Test
    fun aFocusedValueOffersNothing() {
        val store = EditorStore("""{"a": 1}""")
        val value = members(store.snapshot.tree).single().slots.single().children.single()
        store.focusOn(BlockFocus.Block(value.id))

        assertNull(store.insertOffer())
    }

    @Test
    fun aTemplateTheOfferDoesNotCarryInsertsNothing() {
        val store = EditorStore("""{"a": 1}""")
        val offer = assertNotNull(store.insertOffer())

        store.insertTemplate(offer, BlockTemplate("elsewhere", NodeKind.ROOT, "[", "]"))

        assertEquals("""{"a": 1}""", store.snapshot.text)
        assertEquals(1L, store.snapshot.version)
    }

    @Test
    fun yamlDocumentsOfferTheirOwnTemplate() {
        val store = EditorStore("a: 1\n", language = TreeSitterYaml.id)

        val offer = assertNotNull(store.insertOffer())

        assertEquals(listOf("pair"), offer.templates.map { template -> template.id })
        assertEquals("key: value", offer.templates.single().insertionText)
    }
}
