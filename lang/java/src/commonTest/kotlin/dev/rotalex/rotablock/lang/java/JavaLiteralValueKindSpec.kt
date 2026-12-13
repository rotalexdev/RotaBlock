package dev.rotalex.rotablock.lang.java

import dev.rotalex.rotablock.core.block.BlockNode
import dev.rotalex.rotablock.core.block.ValueKind
import io.kotest.core.spec.style.StringSpec
import io.kotest.matchers.shouldBe

class JavaLiteralValueKindSpec : StringSpec({
    fun collect(block: BlockNode, into: MutableList<BlockNode>) {
        into += block
        block.slots.forEach { slot -> slot.children.forEach { child -> collect(child, into) } }
    }
    "literalValuesCarryTheirKind" {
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

        val byKind = literals.associate { block ->
            block.kind.id.substringAfter('.') to block.valueKind
        }
        byKind["decimal_integer_literal"] shouldBe ValueKind.NUMBER
        byKind["hex_integer_literal"] shouldBe ValueKind.NUMBER
        byKind["decimal_floating_point_literal"] shouldBe ValueKind.NUMBER
        byKind["true"] shouldBe ValueKind.BOOLEAN
        byKind["false"] shouldBe ValueKind.BOOLEAN
        byKind["string_literal"] shouldBe ValueKind.STRING
        byKind["character_literal"] shouldBe ValueKind.STRING
        byKind["null_literal"] shouldBe ValueKind.NULL
        byKind.keys shouldBe LITERAL_KINDS
    }
}) {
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
