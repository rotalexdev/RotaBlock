package dev.rotalex.rotablock.shared

import dev.rotalex.rotablock.core.block.BlockNode
import dev.rotalex.rotablock.core.block.BlockTemplate
import dev.rotalex.rotablock.core.block.BlockTree
import dev.rotalex.rotablock.core.language.NodeKind
import dev.rotalex.rotablock.ui.block.BlockFocus
import io.kotest.core.spec.style.StringSpec
import io.kotest.matchers.shouldBe

class EditorStoreWrapSpec : StringSpec({
    fun document(tree: BlockTree): BlockNode =
        tree.root.slots.flatMap { slot -> slot.children }.single()

    fun children(tree: BlockTree): List<BlockNode> =
        document(tree).slots.flatMap { slot -> slot.children }

    fun elements(tree: BlockTree): List<BlockNode> =
        document(tree).slots.flatMap { slot -> slot.children }
    "wrappingAnArrayElementInAnArrayKeepsItValid" {
        val store = EditorStore("[1, 2]")
        val first = elements(store.snapshot.tree).first()

        val offer = store.wrapOffer(first.id)
        (offer.isNotEmpty()) shouldBe true

        store.wrap(first.id, offer.first())

        store.snapshot.text shouldBe "[[1], 2]"
        store.snapshot.version shouldBe 2L
    }
    "wrappingAMemberInAnObjectIsNotOffered" {
        val store = EditorStore("""{"a": 1}""")
        val member = children(store.snapshot.tree).single()

        val offer = store.wrapOffer(member.id)

        (offer.none { template -> template.id == "wrap-in-object" }) shouldBe true
    }
    "wrappingWithAnUnknownTemplateDoesNothing" {
        val store = EditorStore("[1, 2]")
        val first = elements(store.snapshot.tree).first()
        store.wrap(first.id, BlockTemplate("elsewhere", NodeKind.ROOT, "[", "]"))

        store.snapshot.text shouldBe "[[1], 2]"
    }
    "theWrappedBlockKeepsTheFocus" {
        val store = EditorStore("[1, 2]")
        val first = elements(store.snapshot.tree).first()
        store.focusOn(BlockFocus.Block(first.id))
        val offer = store.wrapOffer(first.id)

        store.wrap(first.id, offer.first())

        val focus = store.focus
        (focus is BlockFocus.Field) shouldBe true
        val wrapper = elements(store.snapshot.tree).first()
        val inside = wrapper.slots.single().children.single()
        focus.id shouldBe inside.id
        inside.fields[focus.index].text shouldBe "1"
    }
    "theDocumentBlockOffersNoWrap" {
        val store = EditorStore("""{"a": 1}""")

        val offer = store.wrapOffer(document(store.snapshot.tree).id)

        (offer.isEmpty()) shouldBe true
    }
    "canDuplicateReflectsTheSlot" {
        val store = EditorStore("[1, 2]")
        val first = elements(store.snapshot.tree).first()

        (store.canDuplicate(first.id)) shouldBe true
    }
    "canDuplicateRefusesASingleChildSlot" {
        val store = EditorStore("""{"a": 1}""")
        val value = children(store.snapshot.tree).single().slots.single().children.single()

        (!store.canDuplicate(value.id)) shouldBe true
    }
})
