package dev.rotalex.rotablock.shared

import dev.rotalex.rotablock.core.block.BlockNode
import dev.rotalex.rotablock.core.block.BlockTree
import dev.rotalex.rotablock.ui.block.BlockFocus
import io.kotest.core.spec.style.StringSpec
import io.kotest.matchers.shouldBe
import io.kotest.matchers.types.shouldBeInstanceOf

class EditorStoreReplaceWithTextSpec : StringSpec({
    fun document(tree: BlockTree): BlockNode = tree.root.slots.flatMap { slot -> slot.children }.single()

    fun members(tree: BlockTree): List<BlockNode> =
        document(tree).slots.flatMap { slot -> slot.children }
    "textTypedIntoAHoleBecomesItsChild" {
        val store = EditorStore("{}")

        store.replaceWithText(document(store.snapshot.tree).id, 0, "\"k\": 1")

        store.snapshot.text shouldBe """{"k": 1}"""
        store.snapshot.version shouldBe 2L
        members(store.snapshot.tree).size shouldBe 1
    }
    "theCreatedBlockTakesTheFocus" {
        val store = EditorStore("{}")

        store.replaceWithText(document(store.snapshot.tree).id, 0, "\"k\": 1")

        val created = members(store.snapshot.tree).single()
        val focus = store.focus.shouldBeInstanceOf<BlockFocus.Field>()
        focus.id shouldBe created.id
    }
    "emptyTextChangesNothing" {
        val store = EditorStore("{}")

        store.replaceWithText(document(store.snapshot.tree).id, 0, "")

        store.snapshot.text shouldBe "{}"
        store.snapshot.version shouldBe 1L
    }
    "undoRestoresTheEmptySlot" {
        val store = EditorStore("{}")
        store.replaceWithText(document(store.snapshot.tree).id, 0, "\"k\": 1")

        store.undo()

        store.snapshot.text shouldBe "{}"
        members(store.snapshot.tree).size shouldBe 0
    }
})
