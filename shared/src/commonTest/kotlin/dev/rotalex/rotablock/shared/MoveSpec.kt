package dev.rotalex.rotablock.shared

import dev.rotalex.rotablock.core.block.BlockEdit
import dev.rotalex.rotablock.core.block.BlockId
import dev.rotalex.rotablock.core.block.BlockRef
import dev.rotalex.rotablock.core.block.BlockTree
import dev.rotalex.rotablock.core.block.SlotRef
import io.kotest.core.spec.style.StringSpec
import io.kotest.matchers.shouldBe

class MoveSpec : StringSpec({
    val document = """{"a": 1, "b": 2, "c": 3}"""







    fun owner(tree: BlockTree) = tree.root.slots.flatMap { slot -> slot.children }.single().id

    fun members(tree: BlockTree) =
        tree.root.slots.flatMap { slot -> slot.children }.single().slots.first().children
    "aMoveAppliesWithoutACommit" {
        val store = EditorStore(document)
        val members = members(store.snapshot.tree)

        store.move(BlockEdit.Move(BlockRef(members[2].id), SlotRef(BlockRef(owner(store.snapshot.tree)), 0, 0)))

        store.snapshot.text shouldBe """{"c": 3, "a": 1, "b": 2}"""
    }
    "aMoveToThePlaceTheBlockAlreadyHasChangesNothing" {
        val store = EditorStore(document)
        val members = members(store.snapshot.tree)

        store.move(BlockEdit.Move(BlockRef(members[0].id), SlotRef(BlockRef(owner(store.snapshot.tree)), 0, 0)))

        store.snapshot.text shouldBe document
    }
    "aMoveIsOneUndoStep" {
        val store = EditorStore(document)
        val members = members(store.snapshot.tree)

        store.move(BlockEdit.Move(BlockRef(members[2].id), SlotRef(BlockRef(owner(store.snapshot.tree)), 0, 0)))
        store.undo()

        store.snapshot.text shouldBe document
    }
})
