package dev.rotalex.rotablock.lang.java

import dev.rotalex.rotablock.core.block.BlockNode
import io.kotest.core.spec.style.StringSpec
import io.kotest.matchers.shouldBe

class JavaVariableSpec : StringSpec({
    fun collect(block: BlockNode, into: MutableList<BlockNode>) {
        into += block
        block.slots.forEach { slot -> slot.children.forEach { child -> collect(child, into) } }
    }

    fun blocksOfKind(fixture: JavaFixture, suffix: String): List<BlockNode> {
        val blocks = mutableListOf<BlockNode>()
        collect(fixture.tree.root, blocks)
        return blocks.filter { block -> block.kind.id.substringAfter('.') == suffix }
    }

    "fieldAndLocalDeclarationsProjectAsVariables" {
        val fixture = JavaFixture("class C { int field; int m() { int local = 1; return local; } }\n")

        blocksOfKind(fixture, "field_declaration").single().variable shouldBe true
        blocksOfKind(fixture, "local_variable_declaration").single().variable shouldBe true
        blocksOfKind(fixture, "method_declaration").single().variable shouldBe false
    }

    "aMethodBodyOffersALocalTemplate" {
        val fixture = JavaFixture("class C { void m() { g(); } }\n")

        blocksOfKind(fixture, "block").single().slots.single().templates.map { it.id } shouldBe
            listOf("statement", "local-variable")
    }

    "aClassBodyOffersAFieldTemplate" {
        val fixture = JavaFixture("class C { int existing; }\n")

        blocksOfKind(fixture, "class_body").single().slots.single().templates.map { it.id } shouldBe
            listOf("member", "field", "method")
    }
})
