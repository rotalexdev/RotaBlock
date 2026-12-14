package dev.rotalex.rotablock.core.block

import io.kotest.core.spec.style.StringSpec
import io.kotest.matchers.shouldBe
import io.kotest.assertions.throwables.shouldThrow

class ReferencesSpec : StringSpec({
    "aBlockReferenceNamesItsBlock" {
        BlockRef(BlockId("b1")).id shouldBe BlockId("b1")
    }
    "aSlotReferenceNamesOwnerSlotAndIndex" {
        val reference = SlotRef(BlockRef(BlockId("owner")), slotIndex = 2, index = 3)
        reference.owner shouldBe BlockRef(BlockId("owner"))
        reference.slotIndex shouldBe 2
        reference.index shouldBe 3
    }
    "aSlotReferenceAcceptsTheAppendPosition" {
        val children = listOf(BlockId("a"), BlockId("b"))
        SlotRef(BlockRef(BlockId("owner")), 0, children.size).index shouldBe children.size
    }
    "aSlotReferenceAcceptsZeroSlotAndZeroIndex" {
        val reference = SlotRef(BlockRef(BlockId("owner")), 0, 0)
        reference.slotIndex shouldBe 0
        reference.index shouldBe 0
    }
    "aSlotReferenceRejectsANegativeSlotIndex" {
        shouldThrow<IllegalArgumentException> { SlotRef(BlockRef(BlockId("owner")), -1, 0) }
    }
    "aSlotReferenceRejectsANegativeIndex" {
        shouldThrow<IllegalArgumentException> { SlotRef(BlockRef(BlockId("owner")), 0, -1) }
    }
})
