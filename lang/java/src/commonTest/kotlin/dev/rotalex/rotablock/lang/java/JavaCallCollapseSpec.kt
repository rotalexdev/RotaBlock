package dev.rotalex.rotablock.lang.java

import dev.rotalex.rotablock.core.block.BlockNode
import io.kotest.core.spec.style.StringSpec
import io.kotest.matchers.shouldBe

class JavaCallCollapseSpec : StringSpec({
    fun collect(block: BlockNode, into: MutableList<BlockNode>) {
        into += block
        block.slots.forEach { slot -> slot.children.forEach { child -> collect(child, into) } }
    }

    fun invocations(fixture: JavaFixture): List<BlockNode> {
        val blocks = mutableListOf<BlockNode>()
        collect(fixture.tree.root, blocks)
        return blocks.filter { block -> block.kind.id.substringAfter('.') == "method_invocation" }
    }
    "aChainCollapsesIntoOneCallBlock" {
        val fixture = JavaFixture("class C { void m() { sink.compute(1).apply(2); } }\n")
        val call = invocations(fixture).single()

        (call.fields.filter { field -> field.editable }.map { field -> field.role + ":" + field.text }) shouldBe listOf("qualifier:sink", "name:compute", "name:apply")
        call.slots.size shouldBe 2
    }
    "aBareCallKeepsItsNameField" {
        val fixture = JavaFixture("class C { void m() { go(); } }\n")
        val call = invocations(fixture).single()

        (call.fields.filter { field -> field.editable }.map { field -> field.text }) shouldBe listOf("go")
    }
    "aCallReceiverStaysASlot" {
        val fixture = JavaFixture("class C { void m() { new Maker().run(3); } }\n")
        val call = invocations(fixture).single()

        call.slots.size shouldBe 2
        call.slots[0].children.single().kind.id.substringAfter('.') shouldBe "object_creation_expression"
    }
})
