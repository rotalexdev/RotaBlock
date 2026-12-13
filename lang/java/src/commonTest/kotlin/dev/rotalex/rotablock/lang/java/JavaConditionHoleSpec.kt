package dev.rotalex.rotablock.lang.java

import dev.rotalex.rotablock.core.block.BlockNode
import dev.rotalex.rotablock.core.block.SlotCategory
import dev.rotalex.rotablock.core.block.ValueKind
import io.kotest.core.spec.style.StringSpec
import io.kotest.matchers.shouldBe

class JavaConditionHoleSpec : StringSpec({
    fun collect(block: BlockNode, into: MutableList<BlockNode>) {
        into += block
        block.slots.forEach { slot -> slot.children.forEach { child -> collect(child, into) } }
    }

    fun blocksOfKind(fixture: JavaFixture, kind: String): List<BlockNode> {
        val blocks = mutableListOf<BlockNode>()
        collect(fixture.tree.root, blocks)
        return blocks.filter { block -> block.kind.id.substringAfter('.') == kind }
    }
    "theConditionSlotExpectsABoolean" {
        val fixture = JavaFixture("class C { void m() { if (ok) { go(); } while (run) { step(); } } }\n")

        val ifSlot = blocksOfKind(fixture, "if_statement").single().slots.first()
        ifSlot.category shouldBe SlotCategory.EXPRESSION
        ifSlot.valueKind shouldBe ValueKind.BOOLEAN
        ifSlot.expects shouldBe "condition"
        ifSlot.children.size shouldBe 1

        val whileSlot = blocksOfKind(fixture, "while_statement").single().slots.first()
        whileSlot.valueKind shouldBe ValueKind.BOOLEAN
        whileSlot.expects shouldBe "condition"
    }
    "aMissingConditionLeavesAnEmptyBooleanHole" {
        val fixture = JavaFixture("class C { void m() { if () { go(); } } }\n")

        val slot = blocksOfKind(fixture, "if_statement").single().slots.first()

        (slot.children.isEmpty()) shouldBe true
        slot.valueKind shouldBe ValueKind.BOOLEAN
        slot.expects shouldBe "condition"
    }
})
