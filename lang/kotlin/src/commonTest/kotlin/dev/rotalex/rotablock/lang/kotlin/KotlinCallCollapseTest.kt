package dev.rotalex.rotablock.lang.kotlin

import dev.rotalex.rotablock.core.block.BlockNode
import kotlin.test.Test
import kotlin.test.assertEquals

class KotlinCallCollapseTest {
    private fun collect(block: BlockNode, into: MutableList<BlockNode>) {
        into += block
        block.slots.forEach { slot -> slot.children.forEach { child -> collect(child, into) } }
    }

    private fun calls(fixture: KotlinFixture): List<BlockNode> {
        val blocks = mutableListOf<BlockNode>()
        collect(fixture.tree.root, blocks)
        return blocks.filter { block -> block.kind.id.substringAfter('.') == "call_expression" }
    }

    @Test
    fun aChainCollapsesIntoOneCallBlock() {
        val fixture = KotlinFixture("fun m() { sink.compute(1).apply(2) }\n")
        val call = calls(fixture).single()

        assertEquals(
            listOf("qualifier:sink", "name:compute", "name:apply"),
            call.fields.filter { field -> field.editable }.map { field -> field.role + ":" + field.text },
        )
        assertEquals(2, call.slots.size)
    }

    @Test
    fun aBareCallKeepsItsNameField() {
        val fixture = KotlinFixture("fun m() { go() }\n")
        val call = calls(fixture).single()

        assertEquals(
            listOf("qualifier:go"),
            call.fields.filter { field -> field.editable }.map { field -> field.role + ":" + field.text },
        )
    }

    @Test
    fun anIndexingReceiverStaysASlot() {
        val fixture = KotlinFixture("fun m() { getList()[0].run(3) }\n")
        val call = calls(fixture).single()

        assertEquals(
            "indexing_expression",
            call.slots.first().children.single().kind.id.substringAfter('.'),
        )
    }
}
