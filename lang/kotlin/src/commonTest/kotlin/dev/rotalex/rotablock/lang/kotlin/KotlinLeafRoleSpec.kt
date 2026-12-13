package dev.rotalex.rotablock.lang.kotlin

import dev.rotalex.rotablock.core.block.BlockNode
import io.kotest.core.spec.style.StringSpec
import io.kotest.matchers.shouldBe

class KotlinLeafRoleSpec : StringSpec({
    fun collect(block: BlockNode, into: MutableList<BlockNode>) {
        into += block
        block.slots.forEach { slot -> slot.children.forEach { child -> collect(child, into) } }
    }

    fun blocksOfKind(fixture: KotlinFixture, kind: String): List<BlockNode> {
        val blocks = mutableListOf<BlockNode>()
        collect(fixture.tree.root, blocks)
        return blocks.filter { block -> block.kind.id.substringAfter('.') == kind }
    }
    "leavesCarryTheirDialectRole" {
        val fixture = KotlinFixture("val count: Int = 42\n")
        fun rolesOf(kind: String): List<String?> = blocksOfKind(fixture, kind)
            .map { block -> block.fields.firstOrNull()?.role }
            .distinct()

        rolesOf("simple_identifier") shouldBe listOf("name")
        rolesOf("user_type") shouldBe listOf("type")
        rolesOf("integer_literal") shouldBe listOf("literal")
    }
})
