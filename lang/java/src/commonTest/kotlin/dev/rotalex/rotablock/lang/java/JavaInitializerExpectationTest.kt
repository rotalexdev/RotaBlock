package dev.rotalex.rotablock.lang.java

import dev.rotalex.rotablock.core.block.BlockNode
import dev.rotalex.rotablock.core.block.ValueKind
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class JavaInitializerExpectationTest {
    private fun collect(block: BlockNode, into: MutableList<BlockNode>) {
        into += block
        block.slots.forEach { slot -> slot.children.forEach { child -> collect(child, into) } }
    }

    private fun declaratorOf(fixture: JavaFixture, name: String): BlockNode {
        val blocks = mutableListOf<BlockNode>()
        collect(fixture.tree.root, blocks)
        return blocks.single { block ->
            block.kind.id.substringAfter('.') == "variable_declarator" &&
                fixture.text.substring(block.range.start, block.range.end).startsWith(name)
        }
    }

    @Test
    fun theValueSlotExpectsTheDeclaredType() {
        val fixture = JavaFixture("class C { int count = 42; String name = \"x\"; Object anything = null; }\n")

        assertEquals(ValueKind.NUMBER, declaratorOf(fixture, "count").slots[1].valueKind)
        assertEquals(ValueKind.STRING, declaratorOf(fixture, "name").slots[1].valueKind)
        assertEquals(ValueKind.OBJECT, declaratorOf(fixture, "anything").slots[1].valueKind)
    }

    @Test
    fun aMissingValueLeavesAnEmptyTypedHole() {
        val fixture = JavaFixture("class C { int count = ; }\n")

        val slot = declaratorOf(fixture, "count").slots[1]

        assertTrue(slot.children.isEmpty())
        assertEquals(ValueKind.NUMBER, slot.valueKind)
    }
}
