package dev.rotalex.rotablock.lang.kotlin

import dev.rotalex.rotablock.core.block.BlockNode
import dev.rotalex.rotablock.core.block.ValueKind
import kotlin.test.Test
import kotlin.test.assertEquals

class KotlinOperatorValueKindTest {
    private fun collect(block: BlockNode, into: MutableList<BlockNode>) {
        into += block
        block.slots.forEach { slot -> slot.children.forEach { child -> collect(child, into) } }
    }

    private fun blocksOfKind(fixture: KotlinFixture, kind: String): List<BlockNode> {
        val blocks = mutableListOf<BlockNode>()
        collect(fixture.tree.root, blocks)
        return blocks.filter { block -> block.kind.id.substringAfter('.') == kind }
    }

    @Test
    fun comparisonKindsProduceBoolean() {
        val fixture = KotlinFixture("val a = 1 < 2\nval b = x == y\nval c = p && q\nval d = \"a\" in list\n")

        assertEquals(ValueKind.BOOLEAN, blocksOfKind(fixture, "comparison_expression").single().valueKind)
        assertEquals(ValueKind.BOOLEAN, blocksOfKind(fixture, "equality_expression").single().valueKind)
        assertEquals(ValueKind.BOOLEAN, blocksOfKind(fixture, "conjunction_expression").single().valueKind)
        assertEquals(ValueKind.BOOLEAN, blocksOfKind(fixture, "check_expression").single().valueKind)
    }

    @Test
    fun arithmeticKindsProduceNumber() {
        val fixture = KotlinFixture("val s = 1 + 2\nval m = 3 * 4\n")

        assertEquals(ValueKind.NUMBER, blocksOfKind(fixture, "additive_expression").single().valueKind)
        assertEquals(ValueKind.NUMBER, blocksOfKind(fixture, "multiplicative_expression").single().valueKind)
    }

    @Test
    fun unaryOperatorsProduceTheirKind() {
        val fixture = KotlinFixture("val n = !flag\nval u = -x\nval p = (1 + 2)\n")
        val unary = blocksOfKind(fixture, "prefix_expression")

        assertEquals(ValueKind.BOOLEAN, unary.single { block ->
            fixture.text.substring(block.range.start, block.range.end).startsWith("!")
        }.valueKind)
        assertEquals(ValueKind.NUMBER, unary.single { block ->
            fixture.text.substring(block.range.start, block.range.end).startsWith("-")
        }.valueKind)
        assertEquals(ValueKind.NUMBER, blocksOfKind(fixture, "parenthesized_expression").single().valueKind)
    }
}
