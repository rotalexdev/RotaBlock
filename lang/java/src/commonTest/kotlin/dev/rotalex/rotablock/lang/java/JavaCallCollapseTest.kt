package dev.rotalex.rotablock.lang.java

import dev.rotalex.rotablock.core.block.BlockNode
import kotlin.test.Test
import kotlin.test.assertEquals

class JavaCallCollapseTest {
    private fun collect(block: BlockNode, into: MutableList<BlockNode>) {
        into += block
        block.slots.forEach { slot -> slot.children.forEach { child -> collect(child, into) } }
    }

    private fun invocations(fixture: JavaFixture): List<BlockNode> {
        val blocks = mutableListOf<BlockNode>()
        collect(fixture.tree.root, blocks)
        return blocks.filter { block -> block.kind.id.substringAfter('.') == "method_invocation" }
    }

    @Test
    fun aChainCollapsesIntoOneCallBlock() {
        val fixture = JavaFixture("class C { void m() { sink.compute(1).apply(2); } }\n")
        val call = invocations(fixture).single()

        assertEquals(
            listOf("qualifier:sink", "name:compute", "name:apply"),
            call.fields.filter { field -> field.editable }.map { field -> field.role + ":" + field.text },
        )
        assertEquals(2, call.slots.size)
    }

    @Test
    fun aBareCallKeepsItsNameField() {
        val fixture = JavaFixture("class C { void m() { go(); } }\n")
        val call = invocations(fixture).single()

        assertEquals(listOf("go"), call.fields.filter { field -> field.editable }.map { field -> field.text })
    }

    @Test
    fun aCallReceiverStaysASlot() {
        val fixture = JavaFixture("class C { void m() { new Maker().run(3); } }\n")
        val call = invocations(fixture).single()

        assertEquals(2, call.slots.size)
        assertEquals(
            "object_creation_expression",
            call.slots[0].children.single().kind.id.substringAfter('.'),
        )
    }
}
