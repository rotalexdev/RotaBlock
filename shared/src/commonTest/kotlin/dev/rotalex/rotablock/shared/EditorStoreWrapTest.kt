package dev.rotalex.rotablock.shared

import dev.rotalex.rotablock.core.block.BlockNode
import dev.rotalex.rotablock.core.block.BlockTree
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
    fun wrappingAMemberInAnObjectKeepsItValid() {
        val store = EditorStore("""{"a": 1}""")
        val member = children(store.snapshot.tree).single()

        val offer = store.wrapOffer(member.id)
        val asObject = offer.firstOrNull { template -> template.id == "wrap-in-object" }
        assertTrue(asObject != null)

        store.wrap(member.id, asObject!!)

        assertEquals("""{"key": {"a": 1}}""", store.snapshot.text)
    }

    @Test
    fun wrappingWithAnUnknownTemplateDoesNothing() {
        val store = EditorStore("[1, 2]")
        val first = elements(store.snapshot.tree).first()
        val offer = store.wrapOffer(first.id)
        val foreign = offer.firstOrNull { template -> template.id != "wrap-in-array" }

        if (foreign != null) {
            store.wrap(first.id, foreign)
        }

        assertEquals("[1, 2]", store.snapshot.text)
    }

    @Test
    fun theWrappedBlockKeepsTheFocus() {
        val store = EditorStore("[1, 2]")
        val first = elements(store.snapshot.tree).first()
        store.focusOn(BlockFocus.Block(first.id))
        val offer = store.wrapOffer(first.id)

        store.wrap(first.id, offer.first())

        val focus = store.focus
        assertTrue(focus is BlockFocus.Block)
        assertEquals(first.id, focus.id)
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
        val value = children(store.snapshot.tree).single()

        assertTrue(store.canDuplicate(first.id))
        assertTrue(!store.canDuplicate(value.id))
    }
}
