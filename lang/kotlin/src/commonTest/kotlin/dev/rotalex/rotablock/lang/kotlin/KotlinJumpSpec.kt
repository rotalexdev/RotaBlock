package dev.rotalex.rotablock.lang.kotlin

import dev.rotalex.rotablock.core.block.BlockNode
import io.kotest.core.spec.style.StringSpec
import io.kotest.matchers.shouldBe

class KotlinJumpSpec : StringSpec({
    fun collect(block: BlockNode, into: MutableList<BlockNode>) {
        into += block
        block.slots.forEach { slot -> slot.children.forEach { child -> collect(child, into) } }
    }

    fun jumpsOf(fixture: KotlinFixture): List<BlockNode> {
        val blocks = mutableListOf<BlockNode>()
        collect(fixture.tree.root, blocks)
        return blocks.filter { block -> block.kind == KotlinKinds.JUMP_EXPRESSION }
    }

    "returnThrowBreakAndContinueProjectAsJumps" {
        val fixture = KotlinFixture(
            "fun m(): Int { val a = 1; return a }\n" +
                "fun n() { throw RuntimeException() }\n" +
                "fun o() { while (true) { break } }\n" +
                "fun p() { while (true) { continue } }\n",
        )

        jumpsOf(fixture).size shouldBe 4
        jumpsOf(fixture).all { block -> block.jump } shouldBe true
    }

    "anOrdinaryDeclarationIsNoJump" {
        val fixture = KotlinFixture("fun m() { g() }\n")
        val blocks = mutableListOf<BlockNode>()
        collect(fixture.tree.root, blocks)

        blocks.filter { block -> block.kind == KotlinKinds.FUNCTION_DECLARATION }
            .all { block -> !block.jump } shouldBe true
        KotlinBlockMapping().isJump(KotlinKinds.JUMP_EXPRESSION) shouldBe true
        KotlinBlockMapping().isJump(KotlinKinds.FUNCTION_DECLARATION) shouldBe false
    }
})
