package dev.rotalex.rotablock.shared

import dev.rotalex.rotablock.core.block.BlockNode
import dev.rotalex.rotablock.core.block.BlockTemplate
import dev.rotalex.rotablock.core.block.BlockTree
import dev.rotalex.rotablock.core.language.NodeKind
import dev.rotalex.rotablock.lang.yaml.TreeSitterYaml
import dev.rotalex.rotablock.ui.block.BlockFocus
import io.kotest.core.spec.style.StringSpec
import io.kotest.matchers.shouldBe
import io.kotest.matchers.shouldNotBe

class InsertOfferSpec : StringSpec({
    fun document(tree: BlockTree): BlockNode =
        tree.root.slots.flatMap { slot -> slot.children }.single()

    fun members(tree: BlockTree): List<BlockNode> =
        document(tree).slots.flatMap { slot -> slot.children }
    "withoutFocusTheDocumentContainerOffersItsTemplates" {
        val store = EditorStore("""{"a": 1}""")

        val offer = store.insertOffer()!!
        (offer.templates.map { template -> template.id }) shouldBe listOf("member")

        store.insertTemplate(offer, offer.templates.single())

        store.snapshot.text shouldBe """{"a": 1, "key": null}"""
        store.snapshot.version shouldBe 2L
    }
    "aFocusedBlockInsertsItsSiblingRightAfterIt" {
        val store = EditorStore("""{"a": 1, "b": 2}""")
        store.focusOn(BlockFocus.Block(members(store.snapshot.tree).first().id))

        val offer = store.insertOffer()!!
        store.insertTemplate(offer, offer.templates.single())

        store.snapshot.text shouldBe """{"a": 1, "key": null, "b": 2}"""
    }
    "aFocusedDocumentBlockOffersItsOwnContainer" {
        val store = EditorStore("""{"a": 1}""")
        store.focusOn(BlockFocus.Block(document(store.snapshot.tree).id))

        val offer = store.insertOffer()!!
        store.insertTemplate(offer, offer.templates.single())

        store.snapshot.text shouldBe """{"a": 1, "key": null}"""
    }
    "aFocusedValueOffersNothing" {
        val store = EditorStore("""{"a": 1}""")
        val value = members(store.snapshot.tree).single().slots.single().children.single()
        store.focusOn(BlockFocus.Block(value.id))

        store.insertOffer() shouldBe null
    }
    "aTemplateTheOfferDoesNotCarryInsertsNothing" {
        val store = EditorStore("""{"a": 1}""")
        val offer = store.insertOffer()!!

        store.insertTemplate(offer, BlockTemplate("elsewhere", NodeKind.ROOT, "[", "]"))

        store.snapshot.text shouldBe """{"a": 1}"""
        store.snapshot.version shouldBe 1L
    }
    "yamlDocumentsOfferTheirOwnTemplate" {
        val store = EditorStore("a: 1\n", language = TreeSitterYaml.id)

        val offer = store.insertOffer()!!

        (offer.templates.map { template -> template.id }) shouldBe listOf("pair")
        offer.templates.single().insertionText shouldBe "key: value"
    }
})
