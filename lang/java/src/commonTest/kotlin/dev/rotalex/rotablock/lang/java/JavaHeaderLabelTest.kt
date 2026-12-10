package dev.rotalex.rotablock.lang.java

import dev.rotalex.rotablock.core.block.BlockNode
import kotlin.test.Test
import kotlin.test.assertEquals

class JavaHeaderLabelTest {
    private fun collect(block: BlockNode, into: MutableList<BlockNode>) {
        into += block
        block.slots.forEach { slot -> slot.children.forEach { child -> collect(child, into) } }
    }

    @Test
    fun statementAndDeclarationKindsCarryTheirHeaderLabel() {
        val fixture = JavaFixture(
            """
            class C {
                int run() {
                    if (ok) { go(); }
                    while (more) { step(); }
                    for (int i = 0; i < 3; i++) { tick(); }
                    return total();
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
        assertEquals("method", labelOf("method_declaration"))
        assertEquals("if", labelOf("if_statement"))
        assertEquals("while", labelOf("while_statement"))
        assertEquals("for", labelOf("for_statement"))
        assertEquals(
            listOf("call"),
            blocks.filter { block -> block.kind.id.substringAfter('.') == "method_invocation" }
                .map { block -> block.label }
                .distinct(),
        )
    }
}
