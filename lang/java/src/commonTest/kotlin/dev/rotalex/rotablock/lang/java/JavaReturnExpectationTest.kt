package dev.rotalex.rotablock.lang.java

import dev.rotalex.rotablock.core.block.BlockNode
import dev.rotalex.rotablock.core.block.ValueKind
import kotlin.test.Test
import kotlin.test.assertEquals

class JavaReturnExpectationTest {
    private fun collect(block: BlockNode, into: MutableList<BlockNode>) {
        into += block
        block.slots.forEach { slot -> slot.children.forEach { child -> collect(child, into) } }
    }

    private fun returnOf(fixture: JavaFixture, value: String): BlockNode {
        val blocks = mutableListOf<BlockNode>()
        collect(fixture.tree.root, blocks)
        return blocks.single { block ->
            block.kind.id.substringAfter('.') == "return_statement" &&
                fixture.text.substring(block.range.start, block.range.end).contains(value)
        }
    }

    @Test
    fun theReturnedSlotExpectsTheMethodReturnType() {
        val fixture = JavaFixture("class C { int m() { return 42; } String s() { return \"x\"; } }\n")

        assertEquals(ValueKind.NUMBER, returnOf(fixture, "42").slots.single().valueKind)
        assertEquals(ValueKind.STRING, returnOf(fixture, "\"x\"").slots.single().valueKind)
    }
}
