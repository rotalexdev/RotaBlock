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
        fun labelOf(kind: String): String? = blocks.single { block ->
            block.kind.id.substringAfter('.') == kind
        }.label

        assertEquals("class", labelOf("class_declaration"))
        assertEquals("function", labelOf("function_declaration"))
        assertEquals("if", labelOf("if_expression"))
        assertEquals("while", labelOf("while_statement"))
        assertEquals("for", labelOf("for_statement"))
        assertEquals(
            listOf("call"),
            blocks.filter { block -> block.kind.id.substringAfter('.') == "call_expression" }
                .map { block -> block.label }
                .distinct(),
        )
    }
}
