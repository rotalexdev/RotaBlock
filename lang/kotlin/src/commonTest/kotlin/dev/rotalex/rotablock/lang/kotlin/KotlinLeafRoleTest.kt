package dev.rotalex.rotablock.lang.kotlin

import dev.rotalex.rotablock.core.block.BlockNode
import kotlin.test.Test
import kotlin.test.assertEquals

class KotlinLeafRoleTest {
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
    fun leavesCarryTheirDialectRole() {
        val fixture = KotlinFixture("val count: Int = 42\n")

        assertEquals("name", blocksOfKind(fixture, "simple_identifier").single().fields.single().role)
        assertEquals("type", blocksOfKind(fixture, "user_type").single().fields.single().role)
        assertEquals("literal", blocksOfKind(fixture, "integer_literal").single().fields.single().role)
    }
}
