package dev.rotalex.rotablock.lang.java

import dev.rotalex.rotablock.core.block.BlockNode
import io.kotest.core.spec.style.StringSpec
import io.kotest.matchers.shouldBe

class JavaHeaderLabelSpec : StringSpec({
    fun collect(block: BlockNode, into: MutableList<BlockNode>) {
        into += block
        block.slots.forEach { slot -> slot.children.forEach { child -> collect(child, into) } }
    }
    "statementAndDeclarationKindsCarryTheirHeaderLabel" {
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

        labelOf("class_declaration") shouldBe "class"
        labelOf("method_declaration") shouldBe "method"
        labelOf("if_statement") shouldBe "if"
        labelOf("while_statement") shouldBe "while"
        labelOf("for_statement") shouldBe "for"
        (blocks.filter { block -> block.kind.id.substringAfter('.') == "method_invocation" }
                .map { block -> block.label }
                .distinct()) shouldBe listOf("call")
    }
})
