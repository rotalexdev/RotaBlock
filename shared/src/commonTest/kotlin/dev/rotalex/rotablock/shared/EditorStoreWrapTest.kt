package dev.rotalex.rotablock.shared

import dev.rotalex.rotablock.core.block.BlockNode
import dev.rotalex.rotablock.core.block.BlockTemplate
import dev.rotalex.rotablock.core.block.BlockTree
import dev.rotalex.rotablock.core.language.NodeKind
import dev.rotalex.rotablock.ui.block.BlockFocus
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class EditorStoreWrapTest {
    private fun document(tree: BlockTree): BlockNode =
        tree.root.slots.flatMap { slot -> slot.children }.single()

    private fun children(tree: BlockTree): List<BlockNode> =
        document(tree).slots.flatMap { slot -> slot.children }

    private fun elements(tree: BlockTree): List<BlockNode> =
        document(tree).slots.flatMap { slot -> slot.children }

    @Test
    fun wrappingAnArrayElementInAnArrayKeepsItValid() {
        val store = EditorStore("[1, 2]")
        val first = elements(store.snapshot.tree).first()

        val offer = store.wrapOffer(first.id)
        assertTrue(offer.isNotEmpty())

        store.wrap(first.id, offer.first())

        assertEquals("[[1], 2]", store.snapshot.text)
        assertEquals(2L, store.snapshot.version)
    }

    @Test
    fun wrappingAMemberInAnObjectIsNotOffered() {
        val store = EditorStore("""{"a": 1}""")
        val member = children(store.snapshot.tree).single()

        val offer = store.wrapOffer(member.id)

        assertTrue(offer.none { template -> template.id == "wrap-in-object" })
    }

    @Test
    fun wrappingWithAnUnknownTemplateDoesNothing() {
        val store = EditorStore("[1, 2]")
        val first = elements(store.snapshot.tree).first()
        store.wrap(first.id, BlockTemplate("elsewhere", NodeKind.ROOT, "[", "]"))

        assertEquals("[[1], 2]", store.snapshot.text)
    }

    @Test
    fun theWrappedBlockKeepsTheFocus() {
        val store = EditorStore("[1, 2]")
        val first = elements(store.snapshot.tree).first()
        store.focusOn(BlockFocus.Block(first.id))
        val offer = store.wrapOffer(first.id)

        store.wrap(first.id, offer.first())

        val focus = store.focus
        assertTrue(focus is BlockFocus.Field)
        val wrapper = elements(store.snapshot.tree).first()
        val inside = wrapper.slots.single().children.single()
        assertEquals(inside.id, focus.id)
        assertEquals("1", inside.fields[focus.index].text)
    }

    @Test
    fun theDocumentBlockOffersNoWrap() {
        val store = EditorStore("""{"a": 1}""")

        val offer = store.wrapOffer(document(store.snapshot.tree).id)

        assertTrue(offer.isEmpty())
    }

    @Test
    fun canDuplicateReflectsTheSlot() {
        val store = EditorStore("[1, 2]")
        val first = elements(store.snapshot.tree).first()

        assertTrue(store.canDuplicate(first.id))
    }

    @Test
    fun canDuplicateRefusesASingleChildSlot() {
        val store = EditorStore("""{"a": 1}""")
        val value = children(store.snapshot.tree).single().slots.single().children.single()

        assertTrue(!store.canDuplicate(value.id))
    }
}
