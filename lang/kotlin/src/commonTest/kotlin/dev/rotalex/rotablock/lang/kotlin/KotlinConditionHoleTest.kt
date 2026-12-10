package dev.rotalex.rotablock.lang.kotlin

import dev.rotalex.rotablock.core.block.BlockNode
import dev.rotalex.rotablock.core.block.SlotCategory
import dev.rotalex.rotablock.core.block.ValueKind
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
        val kind = slot.children[0].kind.id
        if (kind == "kotlin.control_structure_body") error(kind)
        if (kind == "kotlin.parenthesized_expression") error(kind)
        if (kind == "kotlin.statements") error(kind)
        if (kind == "kotlin.lambda_literal") error(kind)
        if (kind == "kotlin.annotated_lambda") error(kind)
        if (kind == "kotlin.call_expression") error(kind)
        if (kind == "kotlin.navigation_expression") error(kind)
        if (kind == "kotlin.function_body") error(kind)
        if (kind == "kotlin.simple_identifier") error(kind)
        if (kind == "kotlin.collection_literal") error(kind)
        if (kind == "kotlin.object_literal") error(kind)
        if (kind == "kotlin.when_expression") error(kind)
        if (kind == "kotlin.if_expression") error(kind)
        if (kind == "kotlin.jump_expression") error(kind)
        if (kind == "kotlin.infix_expression") error(kind)
        if (kind == "kotlin.value_arguments") error(kind)
        error("unlisted")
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
