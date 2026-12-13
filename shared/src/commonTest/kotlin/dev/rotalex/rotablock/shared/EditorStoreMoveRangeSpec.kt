package dev.rotalex.rotablock.shared

import dev.rotalex.rotablock.core.block.BlockRef
import dev.rotalex.rotablock.core.block.BlockTree
import dev.rotalex.rotablock.core.block.SlotRef
import io.kotest.core.spec.style.StringSpec
import io.kotest.matchers.shouldBe

class EditorStoreMoveRangeSpec : StringSpec({
    fun document(tree: BlockTree) =
        tree.root.slots.flatMap { slot -> slot.children }.single()

    fun elements(tree: BlockTree) =
        document(tree).slots.flatMap { slot -> slot.children }
    "movingARangeMovesWholeSiblingsAsOneStep" {
        val store = EditorStore("[1, 2, 3, 4]")
        val array = document(store.snapshot.tree)
        val third = elements(store.snapshot.tree)[2]

        store.moveRange(third.id to 2, SlotRef(BlockRef(array.id), 0, 0))

        store.snapshot.text shouldBe "[3, 4, 1, 2]"

        store.undo()
        store.snapshot.text shouldBe "[1, 2, 3, 4]"
    }
})
