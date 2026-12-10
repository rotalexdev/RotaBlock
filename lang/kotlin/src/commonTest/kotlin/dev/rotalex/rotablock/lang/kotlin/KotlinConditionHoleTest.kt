package dev.rotalex.rotablock.lang.kotlin

import dev.rotalex.rotablock.core.block.BlockNode
import dev.rotalex.rotablock.core.block.SlotCategory
import dev.rotalex.rotablock.core.block.ValueKind
import dev.rotalex.rotablock.core.language.NodeKind
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class KotlinConditionHoleTest {
    private fun collect(block: BlockNode, into: MutableList<BlockNode>) {
        into += block
        block.slots.forEach { slot -> slot.children.forEach { child -> collect(child, into) } }
    }

    private fun blocksOfKind(fixture: KotlinFixture, kind: String): List<BlockNode> {
        val blocks = mutableListOf<BlockNode>()
        collect(fixture.tree.root, blocks)
        return blocks.filter { block -> block.kind.id.substringAfter('.') == kind }
    }

    @Test
    fun theConditionSlotExpectsABoolean() {
        val fixture = KotlinFixture("fun m() { if (ok) { go() }; while (run) { step() } }\n")

        val ifSlot = blocksOfKind(fixture, "if_expression").single().slots.first()
        assertEquals(SlotCategory.EXPRESSION, ifSlot.category)
        assertEquals(ValueKind.BOOLEAN, ifSlot.valueKind)
        assertEquals("condition", ifSlot.expects)
        assertEquals(1, ifSlot.children.size)

        val whileSlot = blocksOfKind(fixture, "while_statement").single().slots.first()
        assertEquals(ValueKind.BOOLEAN, whileSlot.valueKind)
        assertEquals("condition", whileSlot.expects)
    }

    @Test
    fun probeMissingConditionShape() {
        val fixture = KotlinFixture("fun m() { if () { go() } }\n")
        val slot = blocksOfKind(fixture, "if_expression").single().slots.first()
        assertTrue(slot.children.size == 1)
        assertTrue(slot.children[0].kind == NodeKind.ERROR)
        assertTrue(slot.children[0].kind.id == "kotlin.control_structure_body")
        assertTrue(slot.children[0].kind.id == "kotlin.statements")
        assertTrue(slot.children[0].kind.id == "kotlin.block")
        assertTrue(slot.children[0].kind.id == "kotlin.parenthesized_expression")
        assertTrue(slot.children[0].kind.id == "kotlin.call_expression")
        assertTrue(slot.children[0].kind.id == "kotlin.lambda_literal")
        assertTrue(slot.children[0].kind.id == "kotlin.function_body")
    }

    @Test
    fun aMissingConditionLeavesAnEmptyBooleanHole() {
        val fixture = KotlinFixture("fun m() { if () { go() } }\n")

        val slot = blocksOfKind(fixture, "if_expression").single().slots.first()

        assertTrue(slot.children.isEmpty())
        assertEquals(ValueKind.BOOLEAN, slot.valueKind)
        assertEquals("condition", slot.expects)
    }
}
