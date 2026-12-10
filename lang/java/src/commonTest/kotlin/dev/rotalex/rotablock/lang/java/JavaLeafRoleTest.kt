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
        val fixture = JavaFixture("class C { String count = \"42\"; }\n")
        fun rolesOf(kind: String): List<String?> = blocksOfKind(fixture, kind)
            .map { block -> block.fields.firstOrNull()?.role }
            .distinct()

        assertEquals(listOf("type"), rolesOf("type_identifier"))
        assertEquals(listOf("name"), rolesOf("identifier"))
        assertEquals(listOf("literal"), rolesOf("string_literal"))
    }
}
