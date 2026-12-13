package dev.rotalex.rotablock.lang.java

import dev.rotalex.rotablock.core.block.BlockNode
import io.kotest.core.spec.style.StringSpec
import io.kotest.matchers.shouldBe

class JavaJumpSpec : StringSpec({
    fun collect(block: BlockNode, into: MutableList<BlockNode>) {
        into += block
        block.slots.forEach { slot -> slot.children.forEach { child -> collect(child, into) } }
    }

    fun blocksOfKind(fixture: JavaFixture, suffix: String): List<BlockNode> {
        val blocks = mutableListOf<BlockNode>()
        collect(fixture.tree.root, blocks)
        return blocks.filter { block -> block.kind.id.substringAfter('.') == suffix }
    }

    "returnThrowBreakAndContinueProjectAsJumps" {
        val fixture = JavaFixture(
            "class C {\n" +
                "    int m() { int a = 1; return a; }\n" +
                "    void n() { throw new RuntimeException(); }\n" +
                "    void o() { while (true) { break; } }\n" +
                "    void p() { while (true) { continue; } }\n" +
                "}\n",
        )

        blocksOfKind(fixture, "return_statement").single().jump shouldBe true
        blocksOfKind(fixture, "throw_statement").single().jump shouldBe true
        blocksOfKind(fixture, "break_statement").single().jump shouldBe true
        blocksOfKind(fixture, "continue_statement").single().jump shouldBe true
    }

    "anOrdinaryStatementIsNoJump" {
        val fixture = JavaFixture("class C { void m() { g(); } }\n")
        val blocks = mutableListOf<BlockNode>()
        collect(fixture.tree.root, blocks)

        blocks.filter { block -> block.kind.id.substringAfter('.') == "expression_statement" }
            .all { block -> !block.jump } shouldBe true
        JavaBlockMapping().isJump(JavaKinds.RETURN_STATEMENT) shouldBe true
        JavaBlockMapping().isJump(JavaKinds.METHOD_DECLARATION) shouldBe false
    }
})
