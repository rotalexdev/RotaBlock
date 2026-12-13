package dev.rotalex.rotablock.lang.kotlin

import dev.rotalex.rotablock.core.block.BlockNode
import io.kotest.core.spec.style.StringSpec
import io.kotest.matchers.shouldBe

class KotlinHeaderLabelSpec : StringSpec({
    fun collect(block: BlockNode, into: MutableList<BlockNode>) {
        into += block
        block.slots.forEach { slot -> slot.children.forEach { child -> collect(child, into) } }
    }
    "statementAndDeclarationKindsCarryTheirHeaderLabel" {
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

        labelsOf("class_declaration") shouldBe listOf("class")
        labelsOf("function_declaration") shouldBe listOf("function")
        labelsOf("if_expression") shouldBe listOf("if")
        labelsOf("while_statement") shouldBe listOf("while")
        labelsOf("for_statement") shouldBe listOf("for")
        fun callLabels(call: String): List<String?> = blocks
            .filter { block ->
                block.kind.id.substringAfter('.') == "call_expression" &&
                    fixture.text.substring(block.range.start, block.range.end).contains(call)
            }
            .map { block -> block.label }
            .distinct()

        callLabels("go()") shouldBe listOf("call")
        callLabels("step()") shouldBe listOf("call")
        callLabels("tick()") shouldBe listOf("call")
        callLabels("total()") shouldBe listOf("call")
    }
})
