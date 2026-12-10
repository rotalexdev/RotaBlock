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
        fun rolesOf(kind: String): List<String?> = blocksOfKind(fixture, kind)
            .map { block -> block.fields.firstOrNull()?.role }
            .distinct()

        val typeRoles = rolesOf("primitive_type")
        if (typeRoles.isEmpty()) error("empty")
        if (typeRoles == listOf("code")) error("code")
        if (typeRoles == listOf("text")) error("text")
        if (typeRoles == listOf("name")) error("name")
        if (typeRoles == listOf("literal")) error("literal")
        if (typeRoles == listOf(null)) error("null")
        if (typeRoles.size == 2) error("two")
        error("other")
        assertEquals(listOf("type"), rolesOf("primitive_type"))
        assertEquals(listOf("name"), rolesOf("identifier"))
        assertEquals(listOf("literal"), rolesOf("decimal_integer_literal"))
    }
}
