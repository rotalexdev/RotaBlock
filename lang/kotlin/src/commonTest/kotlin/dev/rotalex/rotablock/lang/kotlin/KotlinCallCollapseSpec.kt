package dev.rotalex.rotablock.lang.kotlin

import dev.rotalex.rotablock.core.block.BlockNode
import io.kotest.core.spec.style.StringSpec
import io.kotest.matchers.shouldBe

class KotlinCallCollapseSpec : StringSpec({
    fun collect(block: BlockNode, into: MutableList<BlockNode>) {
        into += block
        block.slots.forEach { slot -> slot.children.forEach { child -> collect(child, into) } }
    }

    fun calls(fixture: KotlinFixture): List<BlockNode> {
        val blocks = mutableListOf<BlockNode>()
        collect(fixture.tree.root, blocks)
        return blocks.filter { block -> block.kind.id.substringAfter('.') == "call_expression" }
    }
    "aChainCollapsesIntoOneCallBlock" {
        val fixture = KotlinFixture("fun m() { sink.compute(1).apply(2) }\n")
        val call = calls(fixture).single()

        (call.fields.filter { field -> field.editable }.map { field -> field.role + ":" + field.text }) shouldBe listOf("qualifier:sink", "name:compute", "name:apply")
        call.slots.size shouldBe 2
    }
    "aBareCallKeepsItsNameField" {
        val fixture = KotlinFixture("fun m() { go() }\n")
        val call = calls(fixture).single()

        (call.fields.filter { field -> field.editable }.map { field -> field.role + ":" + field.text }) shouldBe listOf("qualifier:go")
    }
    "anIndexingReceiverStaysASlot" {
        val fixture = KotlinFixture("fun m() { getList()[0].run(3) }\n")
        val call = calls(fixture).single()

        call.slots.first().children.single().kind.id.substringAfter('.') shouldBe "indexing_expression"
    }
})
