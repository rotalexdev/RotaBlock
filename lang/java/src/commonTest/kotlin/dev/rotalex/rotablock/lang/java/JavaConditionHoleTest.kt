package dev.rotalex.rotablock.lang.java

import dev.rotalex.rotablock.core.block.BlockNode
import dev.rotalex.rotablock.core.block.SlotCategory
import dev.rotalex.rotablock.core.block.ValueKind
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class JavaConditionHoleTest {
    private fun collect(block: BlockNode, into: MutableList<BlockNode>) {
        into += block
        block.slots.forEach { slot -> slot.children.forEach { child -> collect(child, into) } }
    }

    private fun blocksOfKind(fixture: JavaFixture, kind: String): List<BlockNode> {
        val blocks = mutableListOf<BlockNode>()
        collect(fixture.tree.root, blocks)
        return blocks.filter { block -> block.kind.id.substringAfter('.') == kind }
    }

    @Test
    fun theConditionSlotExpectsABoolean() {
        val fixture = JavaFixture("class C { void m() { if (ok) { go(); } while (run) { step(); } } }\n")

        val ifSlot = blocksOfKind(fixture, "if_statement").single().slots.first()
        assertEquals(SlotCategory.EXPRESSION, ifSlot.category)
        assertEquals(ValueKind.BOOLEAN, ifSlot.valueKind)
        assertEquals("condition", ifSlot.expects)
        assertEquals(1, ifSlot.children.size)

        val whileSlot = blocksOfKind(fixture, "while_statement").single().slots.first()
        assertEquals(ValueKind.BOOLEAN, whileSlot.valueKind)
        assertEquals("condition", whileSlot.expects)
    }

    @Test
    fun aMissingConditionLeavesAnEmptyBooleanHole() {
        val fixture = JavaFixture("class C { void m() { if () { go(); } } }\n")

        val slot = blocksOfKind(fixture, "if_statement").single().slots.first()

        assertTrue(slot.children.isEmpty())
        assertEquals(ValueKind.BOOLEAN, slot.valueKind)
        assertEquals("condition", slot.expects)
    }
}
