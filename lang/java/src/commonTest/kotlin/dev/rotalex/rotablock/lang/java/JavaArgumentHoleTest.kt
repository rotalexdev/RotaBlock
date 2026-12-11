package dev.rotalex.rotablock.lang.java

import dev.rotalex.rotablock.core.block.BlockEdit
import dev.rotalex.rotablock.core.block.BlockNode
import dev.rotalex.rotablock.core.block.BlockRef
import dev.rotalex.rotablock.core.block.BlockTemplate
import dev.rotalex.rotablock.core.block.SlotRef
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class JavaArgumentHoleTest {
    private fun collect(block: BlockNode, into: MutableList<BlockNode>) {
        into += block
        block.slots.forEach { slot -> slot.children.forEach { child -> collect(child, into) } }
    }

    private fun callOf(fixture: JavaFixture, name: String): BlockNode {
        val blocks = mutableListOf<BlockNode>()
        collect(fixture.tree.root, blocks)
        return blocks.single { block ->
            block.kind.id.substringAfter('.') == "method_invocation" &&
                fixture.text.substring(block.range.start, block.range.end).startsWith(name)
        }
    }

    @Test
    fun missingParametersLeaveNamedHoles() {
        val fixture = JavaFixture(
            "class C { int add(int a, int b) { return a; } void m() { add(1); } }\n",
        )
        val call = callOf(fixture, "add(1)")

        assertEquals(2, call.slots.size)
        assertTrue(call.slots[1].children.isEmpty())
        assertEquals("b", call.slots[1].expects)
    }

    @Test
    fun fillingAHoleInsertsTheArgument() {
        val fixture = JavaFixture(
            "class C { int add(int a, int b) { return a; } void m() { add(1); } }\n",
        )
        val call = callOf(fixture, "add(1)")

        val result = fixture.apply(
            BlockEdit.InsertTemplate(
                SlotRef(BlockRef(call.id), 1, 0),
                BlockTemplate("value", JavaKinds.DECIMAL_INTEGER_LITERAL, "2", ""),
            ),
        )

        assertEquals("class C { int add(int a, int b) { return a; } void m() { add(1\n2); } }\n", result)
    }
}
