package dev.rotalex.rotablock.lang.kotlin

import dev.rotalex.rotablock.core.block.BlockNode
import dev.rotalex.rotablock.core.block.ValueKind
import kotlin.test.Test
import kotlin.test.assertEquals

class KotlinTrailingLambdaValueKindTest {
    private fun collect(block: BlockNode, into: MutableList<BlockNode>) {
        into += block
        block.slots.forEach { slot -> slot.children.forEach { child -> collect(child, into) } }
    }

    @Test
    fun aCallWithATrailingLambdaReadsAsItsLambda() {
        val fixture = KotlinFixture(
            "val a = list.map { 42 }\n" +
                "val b = list.filter { it > 0 }\n" +
                "val c = items.fold(0) { acc, x -> \"done\" }\n" +
                "val d = run { label }\n",
        )
        val blocks = mutableListOf<BlockNode>()
        collect(fixture.tree.root, blocks)
        fun callLabels(call: String): List<ValueKind> = blocks
            .filter { block ->
                block.kind.id.substringAfter('.') == "call_expression" &&
                    fixture.text.substring(block.range.start, block.range.end).contains(call)
            }
            .map { block -> block.valueKind }
            .distinct()

        assertEquals(listOf(ValueKind.NUMBER), callLabels("list.map"))
        assertEquals(listOf(ValueKind.BOOLEAN), callLabels("list.filter"))
        assertEquals(listOf(ValueKind.STRING), callLabels("items.fold"))
        assertEquals(listOf(ValueKind.UNKNOWN), callLabels("run {"))
    }
}
