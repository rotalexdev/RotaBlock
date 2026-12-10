package dev.rotalex.rotablock.lang.java

import dev.rotalex.rotablock.core.block.BlockNode
import dev.rotalex.rotablock.core.block.ValueKind
import kotlin.test.Test
import kotlin.test.assertEquals

class JavaLiteralValueKindTest {
    private fun collect(block: BlockNode, into: MutableList<BlockNode>) {
        into += block
        block.slots.forEach { slot -> slot.children.forEach { child -> collect(child, into) } }
    }

    @Test
    fun literalValuesCarryTheirKind() {
        val fixture = JavaFixture(
            """
            class C {
                int n = 42;
                long h = 0xFF;
                double d = 1.5;
                boolean b = true;
                boolean f = false;
                String s = "x";
                char c = 'a';
                Object z = null;
            }
            """.trimIndent() + "\n",
        )
        val blocks = mutableListOf<BlockNode>()
        collect(fixture.tree.root, blocks)
        val literals = blocks.filter { block ->
            block.kind.id.substringAfter('.') in LITERAL_KINDS
        }

        assertEquals(
            mapOf(
                "decimal_integer_literal" to ValueKind.NUMBER,
                "hex_integer_literal" to ValueKind.NUMBER,
                "decimal_floating_point_literal" to ValueKind.NUMBER,
                "true" to ValueKind.BOOLEAN,
                "false" to ValueKind.BOOLEAN,
                "string_literal" to ValueKind.STRING,
                "character_literal" to ValueKind.STRING,
                "null_literal" to ValueKind.NULL,
            ),
            literals.associate { block -> block.kind.id.substringAfter('.') to block.valueKind },
        )
    }

    private companion object {
        val LITERAL_KINDS = setOf(
            "decimal_integer_literal",
            "hex_integer_literal",
            "decimal_floating_point_literal",
            "true",
            "false",
            "string_literal",
            "character_literal",
            "null_literal",
        )
    }
}
