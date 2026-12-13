package dev.rotalex.rotablock.lang.java

import dev.rotalex.rotablock.core.block.BlockNode
import io.kotest.core.spec.style.StringSpec
import io.kotest.matchers.shouldBe

class JavaLeafRoleSpec : StringSpec({
    fun collect(block: BlockNode, into: MutableList<BlockNode>) {
        into += block
        block.slots.forEach { slot -> slot.children.forEach { child -> collect(child, into) } }
    }

    fun blocksOfKind(fixture: JavaFixture, kind: String): List<BlockNode> {
        val blocks = mutableListOf<BlockNode>()
        collect(fixture.tree.root, blocks)
        return blocks.filter { block -> block.kind.id.substringAfter('.') == kind }
    }
    "leavesCarryTheirDialectRole" {
        val fixture = JavaFixture("class C { String count = \"42\"; }\n")
        fun rolesOf(kind: String): List<String?> = blocksOfKind(fixture, kind)
            .map { block -> block.fields.firstOrNull()?.role }
            .distinct()

        rolesOf("type_identifier") shouldBe listOf("type")
        rolesOf("identifier") shouldBe listOf("name")
        rolesOf("string_literal") shouldBe listOf("literal")
    }
})
