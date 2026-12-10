package dev.rotalex.rotablock.lang.java

import dev.rotalex.rotablock.core.block.BlockNode
import kotlin.test.Test
import kotlin.test.assertEquals

class JavaLeafRoleTest {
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
    fun leavesCarryTheirDialectRole() {
        val fixture = JavaFixture("class C { int count = 42; }\n")

        assertEquals("type", blocksOfKind(fixture, "primitive_type").single().fields.single().role)
        assertEquals("name", blocksOfKind(fixture, "identifier").single().fields.single().role)
        assertEquals(
            "literal",
            blocksOfKind(fixture, "decimal_integer_literal").single().fields.single().role,
        )
    }
}
