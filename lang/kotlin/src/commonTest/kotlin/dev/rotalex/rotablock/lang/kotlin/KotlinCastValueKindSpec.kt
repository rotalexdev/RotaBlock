package dev.rotalex.rotablock.lang.kotlin

import dev.rotalex.rotablock.core.block.BlockNode
import dev.rotalex.rotablock.core.block.ValueKind
import io.kotest.core.spec.style.StringSpec
import io.kotest.matchers.shouldBe

class KotlinCastValueKindSpec : StringSpec({
    fun collect(block: BlockNode, into: MutableList<BlockNode>) {
        into += block
        block.slots.forEach { slot -> slot.children.forEach { child -> collect(child, into) } }
    }
    "castsProduceTheKindOfTheirTargetType" {
        val fixture = KotlinFixture(
            "val a = x as Int\nval b = y as Boolean\nval c = z as String\n" +
                "val d = w as Any\nval e = v as Array<String>\nval f = u as Int?\n",
        )
        val blocks = mutableListOf<BlockNode>()
        collect(fixture.tree.root, blocks)
        val casts = blocks.filter { block -> block.kind.id.substringAfter('.') == "as_expression" }
        fun castTo(type: String): BlockNode = casts.single { block ->
            fixture.text.substring(block.range.start, block.range.end).endsWith(type)
        }

        castTo("Int").valueKind shouldBe ValueKind.NUMBER
        castTo("Boolean").valueKind shouldBe ValueKind.BOOLEAN
        castTo("String").valueKind shouldBe ValueKind.STRING
        castTo("Any").valueKind shouldBe ValueKind.OBJECT
        (castTo("Array<String>").valueKind) shouldBe ValueKind.ARRAY
        castTo("Int?").valueKind shouldBe ValueKind.NUMBER
    }
    "everyNumericLiteralSpellingProducesNumber" {
        val fixture = KotlinFixture("val a = 0xFF\nval b = 0b101\nval c = 42L\nval d = 1u\n")
        val blocks = mutableListOf<BlockNode>()
        collect(fixture.tree.root, blocks)
        val literals = blocks.filter { block ->
            block.kind.id.substringAfter('.') in NUMERIC_LITERAL_KINDS
        }

        (literals.map { block -> block.kind.id.substringAfter('.') }.toSet()) shouldBe NUMERIC_LITERAL_KINDS
        (literals.map { block -> block.valueKind }) shouldBe List(literals.size) { ValueKind.NUMBER }
    }
}) {
    private companion object {
        val NUMERIC_LITERAL_KINDS = setOf("hex_literal", "bin_literal", "long_literal", "unsigned_literal")
    }
}
