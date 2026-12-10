package dev.rotalex.rotablock.lang.kotlin

import dev.rotalex.rotablock.core.block.BlockNode
import kotlin.test.Test
import kotlin.test.assertEquals

class KotlinHeaderLabelTest {
    private fun collect(block: BlockNode, into: MutableList<BlockNode>) {
        into += block
        block.slots.forEach { slot -> slot.children.forEach { child -> collect(child, into) } }
    }

    @Test
    fun statementAndDeclarationKindsCarryTheirHeaderLabel() {
        val fixture = KotlinFixture(
            """
            class C {
                fun run(): Int {
                    if (ok) { go() }
                    while (more) { step() }
                    for (i in items) { tick() }
                    return total()
                }
            }
            """.trimIndent() + "\n",
        )
        val blocks = mutableListOf<BlockNode>()
        collect(fixture.tree.root, blocks)
        fun labelsOf(kind: String): List<String?> = blocks
            .filter { block -> block.kind.id.substringAfter('.') == kind }
            .map { block -> block.label }
            .distinct()

        assertEquals(listOf("class"), labelsOf("class_declaration"))
        assertEquals(listOf("function"), labelsOf("function_declaration"))
        assertEquals(listOf("if"), labelsOf("if_expression"))
        assertEquals(listOf("while"), labelsOf("while_statement"))
        assertEquals(listOf("for"), labelsOf("for_statement"))
        fun callLabels(call: String): List<String?> = blocks
            .filter { block ->
                block.kind.id.substringAfter('.') == "call_expression" &&
                    fixture.text.substring(block.range.start, block.range.end).contains(call)
            }
            .map { block -> block.label }
            .distinct()

        assertEquals(listOf("call"), callLabels("go()"))
        assertEquals(listOf("call"), callLabels("step()"))
        assertEquals(listOf("call"), callLabels("tick()"))
        assertEquals(listOf("call"), callLabels("total()"))
    }
}
