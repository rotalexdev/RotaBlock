package dev.rotalex.rotablock.shared

import dev.rotalex.rotablock.core.block.BlockNode
import dev.rotalex.rotablock.core.block.SlotCategory
import dev.rotalex.rotablock.lang.java.TreeSitterJava
import dev.rotalex.rotablock.lang.kotlin.TreeSitterKotlin
import dev.rotalex.rotablock.ui.block.BlockFocus
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertTrue

class EditorStoreSymbolsTest {
    @Test
    fun javaIdentifiersAreHarvestedOnceInDocumentOrder() {
        val store = EditorStore(
            "class C {\n    int count;\n\n    int sum(int seed) {\n        return count + seed;\n    }\n}\n",
            language = TreeSitterJava.id,
        )

        val symbols = store.symbols()

        assertTrue(symbols.containsAll(listOf("count", "sum", "seed")))
        assertEquals(symbols.size, symbols.toSet().size)
        assertTrue(symbols.indexOf("count") < symbols.indexOf("sum"))
    }

    @Test
    fun kotlinIdentifiersAreHarvestedOnceInDocumentOrder() {
        val store = EditorStore(
            "class Greeter(val name: String) {\n    fun greet(): String {\n        return name\n    }\n}\n",
            language = TreeSitterKotlin.id,
        )

        val symbols = store.symbols()

        assertTrue(symbols.containsAll(listOf("name", "greet")))
        assertEquals(symbols.size, symbols.toSet().size)
    }

    @Test
    fun jsonKeysNeverBecomeSymbols() {
        val store = EditorStore("{\"theme\": \"teal\"}\n")

        assertTrue(store.symbols().isEmpty())
    }

    @Test
    fun aSymbolInsertsAtTheOfferAndUndoTakesItBack() {
        val original = "class C {\n    void m() {\n    }\n\n    int helper() {\n        return 1;\n    }\n}\n"
        val store = EditorStore(original, language = TreeSitterJava.id)
        val body = mutableListOf<BlockNode>()
        fun collect(block: BlockNode) {
            block.slots.forEach { slot -> slot.children.forEach { child -> body.add(child); collect(child) } }
        }
        collect(store.snapshot.tree.root)
        val owner = body.first { candidate ->
            candidate.kind.id.endsWith("block") && candidate.slots.firstOrNull()?.children?.isEmpty() == true
        }
        store.focusOn(BlockFocus.Slot(owner.id, 0))
        val offer = store.insertOffer()
        assertNotNull(offer)

        store.insertSymbolAt(offer.reference, "helper")

        assertEquals(2, store.snapshot.text.split("helper").size - 1)
        store.undo()
        assertEquals(original, store.snapshot.text)
    }

    @Test
    fun anAssignmentPrefixInsertsAtTheOfferAndUndoTakesItBack() {
        val original = "class C {\n    int count;\n\n    void m() {\n    }\n}\n"
        val store = EditorStore(original, language = TreeSitterJava.id)
        val owner = emptyBodyOwner(store)
        store.focusOn(BlockFocus.Slot(owner.id, 0))
        val offer = store.insertOffer()
        assertNotNull(offer)

        store.insertSymbolAt(offer.reference, "count = ")

        assertTrue(store.snapshot.text.contains("count = "))
        store.undo()
        assertEquals(original, store.snapshot.text)
    }

    @Test
    fun onlyStatementSlotsAcceptSymbolAssignments() {
        assertTrue(symbolSetSlotAccepts(SlotCategory.STATEMENT))
        assertFalse(symbolSetSlotAccepts(SlotCategory.EXPRESSION))
        assertFalse(symbolSetSlotAccepts(SlotCategory.NAME))
        assertFalse(symbolSetSlotAccepts(SlotCategory.OPAQUE))
    }

    private fun emptyBodyOwner(store: EditorStore): BlockNode {
        val found = mutableListOf<BlockNode>()
        fun collect(block: BlockNode) {
            block.slots.forEach { slot -> slot.children.forEach { child -> found.add(child); collect(child) } }
        }
        collect(store.snapshot.tree.root)
        return found.first { candidate ->
            candidate.kind.id.endsWith("block") && candidate.slots.firstOrNull()?.children?.isEmpty() == true
        }
    }

    @Test
    fun onlyValueLikeSlotsAcceptSymbols() {
        assertTrue(symbolSlotAccepts(SlotCategory.NAME))
        assertTrue(symbolSlotAccepts(SlotCategory.EXPRESSION))
        assertTrue(symbolSlotAccepts(SlotCategory.ARGUMENT))
        assertTrue(symbolSlotAccepts(SlotCategory.OPAQUE))
        assertFalse(symbolSlotAccepts(SlotCategory.STATEMENT))
        assertFalse(symbolSlotAccepts(SlotCategory.DECLARATION))
        assertFalse(symbolSlotAccepts(SlotCategory.TYPE))
        assertFalse(symbolSlotAccepts(SlotCategory.PARAMETER))
        assertFalse(symbolSlotAccepts(SlotCategory.MODIFIER))
    }
}
