package dev.rotalex.rotablock.shared

import dev.rotalex.rotablock.core.block.BlockNode
import dev.rotalex.rotablock.core.block.SlotCategory
import dev.rotalex.rotablock.lang.java.TreeSitterJava
import dev.rotalex.rotablock.lang.kotlin.TreeSitterKotlin
import dev.rotalex.rotablock.ui.block.BlockFocus
import io.kotest.core.spec.style.StringSpec
import io.kotest.matchers.shouldBe
import io.kotest.matchers.shouldNotBe

class EditorStoreSymbolsSpec : StringSpec({












    fun emptyBodyOwner(store: EditorStore): BlockNode {
        val found = mutableListOf<BlockNode>()
        fun collect(block: BlockNode) {
            block.slots.forEach { slot -> slot.children.forEach { child -> found.add(child); collect(child) } }
        }
        collect(store.snapshot.tree.root)
        return found.first { candidate ->
            candidate.kind.id.endsWith("block") && candidate.slots.firstOrNull()?.children?.isEmpty() == true
        }
    }
    "javaIdentifiersAreHarvestedOnceInDocumentOrder" {
        val store = EditorStore(
            "class C {\n    int count;\n\n    int sum(int seed) {\n        return count + seed;\n    }\n}\n",
            language = TreeSitterJava.id,
        )

        val symbols = store.symbols()

        (symbols.containsAll(listOf("count", "sum", "seed"))) shouldBe true
        symbols.toSet().size shouldBe symbols.size
        (symbols.indexOf("count") < symbols.indexOf("sum")) shouldBe true
    }
    "kotlinIdentifiersAreHarvestedOnceInDocumentOrder" {
        val store = EditorStore(
            "class Greeter(val name: String) {\n    fun greet(): String {\n        return name\n    }\n}\n",
            language = TreeSitterKotlin.id,
        )

        val symbols = store.symbols()

        (symbols.containsAll(listOf("name", "greet"))) shouldBe true
        symbols.toSet().size shouldBe symbols.size
    }
    "jsonKeysNeverBecomeSymbols" {
        val store = EditorStore("{\"theme\": \"teal\"}\n")

        (store.symbols().isEmpty()) shouldBe true
    }
    "aSymbolInsertsAtTheOfferAndUndoTakesItBack" {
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
        offer shouldNotBe null

        store.insertSymbolAt(offer.reference, "helper")

        store.snapshot.text.split("helper").size - 1 shouldBe 2
        store.undo()
        store.snapshot.text shouldBe original
    }
    "anAssignmentPrefixInsertsAtTheOfferAndUndoTakesItBack" {
        val original = "class C {\n    int count;\n\n    void m() {\n    }\n}\n"
        val store = EditorStore(original, language = TreeSitterJava.id)
        val owner = emptyBodyOwner(store)
        store.focusOn(BlockFocus.Slot(owner.id, 0))
        val offer = store.insertOffer()
        offer shouldNotBe null

        store.insertSymbolAt(offer.reference, "count = ")

        (store.snapshot.text.contains("count = ")) shouldBe true
        store.undo()
        store.snapshot.text shouldBe original
    }
    "onlyStatementSlotsAcceptSymbolAssignments" {
        (symbolSetSlotAccepts(SlotCategory.STATEMENT)) shouldBe true
        (symbolSetSlotAccepts(SlotCategory.EXPRESSION)) shouldBe false
        (symbolSetSlotAccepts(SlotCategory.NAME)) shouldBe false
        (symbolSetSlotAccepts(SlotCategory.OPAQUE)) shouldBe false
    }
    "onlyValueLikeSlotsAcceptSymbols" {
        (symbolSlotAccepts(SlotCategory.NAME)) shouldBe true
        (symbolSlotAccepts(SlotCategory.EXPRESSION)) shouldBe true
        (symbolSlotAccepts(SlotCategory.ARGUMENT)) shouldBe true
        (symbolSlotAccepts(SlotCategory.OPAQUE)) shouldBe true
        (symbolSlotAccepts(SlotCategory.STATEMENT)) shouldBe false
        (symbolSlotAccepts(SlotCategory.DECLARATION)) shouldBe false
        (symbolSlotAccepts(SlotCategory.TYPE)) shouldBe false
        (symbolSlotAccepts(SlotCategory.PARAMETER)) shouldBe false
        (symbolSlotAccepts(SlotCategory.MODIFIER)) shouldBe false
    }
})
