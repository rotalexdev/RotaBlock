package dev.rotalex.rotablock.lang.kotlin

import dev.rotalex.rotablock.core.block.BlockNode
import dev.rotalex.rotablock.core.block.ValueKind
import io.kotest.core.spec.style.StringSpec
import io.kotest.matchers.shouldBe

class KotlinLiteralValueKindSpec : StringSpec({
    fun collect(block: BlockNode, into: MutableList<BlockNode>) {
        into += block
        block.slots.forEach { slot -> slot.children.forEach { child -> collect(child, into) } }
    }
    "literalValuesCarryTheirKind" {
        val fixture = KotlinFixture(
            """
            val n = 42
            val d = 1.5
            val b = true
            val s = "x"
            val c = 'a'
            val z = null
            """.trimIndent() + "\n",
        )
        val blocks = mutableListOf<BlockNode>()
        collect(fixture.tree.root, blocks)
        val literals = blocks.filter { block ->
            block.kind.id.substringAfter('.') in LITERAL_KINDS
        }

        (literals.associate { block -> block.kind.id.substringAfter('.') to block.valueKind }) shouldBe mapOf(
                "integer_literal" to ValueKind.NUMBER,
                "real_literal" to ValueKind.NUMBER,
                "boolean_literal" to ValueKind.BOOLEAN,
                "string_literal" to ValueKind.STRING,
                "character_literal" to ValueKind.STRING,
                "null_literal" to ValueKind.NULL,
            )
    }
}) {
    private companion object {
        val LITERAL_KINDS = setOf(
            "integer_literal",
            "real_literal",
            "boolean_literal",
            "string_literal",
            "character_literal",
            "null_literal",
        )
    }
}
