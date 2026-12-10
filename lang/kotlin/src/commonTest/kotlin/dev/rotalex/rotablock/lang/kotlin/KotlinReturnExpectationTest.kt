package dev.rotalex.rotablock.lang.kotlin

import dev.rotalex.rotablock.core.block.BlockNode
import dev.rotalex.rotablock.core.block.ValueKind
import kotlin.test.Test
import kotlin.test.assertEquals

class KotlinReturnExpectationTest {
    private fun collect(block: BlockNode, into: MutableList<BlockNode>) {
        into += block
        block.slots.forEach { slot -> slot.children.forEach { child -> collect(child, into) } }
    }

    private fun returnOf(fixture: KotlinFixture, value: String): BlockNode {
        val blocks = mutableListOf<BlockNode>()
        collect(fixture.tree.root, blocks)
        return blocks.single { block ->
            block.kind.id.substringAfter('.') == "jump_expression" &&
                fixture.text.substring(block.range.start, block.range.end).contains(value)
        }
    }

    @Test
    fun theReturnedSlotExpectsTheFunctionReturnType() {
        val fixture = KotlinFixture("fun m(): Int { return 42 }\nfun s(): String { return \"x\" }\n")

        assertEquals(ValueKind.NUMBER, returnOf(fixture, "42").slots.single().valueKind)
        assertEquals(ValueKind.STRING, returnOf(fixture, "\"x\"").slots.single().valueKind)
    }
}
