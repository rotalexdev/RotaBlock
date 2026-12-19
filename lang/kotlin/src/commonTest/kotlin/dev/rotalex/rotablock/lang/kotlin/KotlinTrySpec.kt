package dev.rotalex.rotablock.lang.kotlin

import dev.rotalex.rotablock.core.block.BlockNode
import io.kotest.core.spec.style.StringSpec
import io.kotest.matchers.shouldBe

class KotlinTrySpec : StringSpec({
    fun collect(block: BlockNode, into: MutableList<BlockNode>) {
        into += block
        block.slots.forEach { slot -> slot.children.forEach { child -> collect(child, into) } }
    }

    "catchAndFinallyBodiesProjectAsBlocks" {
        val fixture = KotlinFixture(
            "fun m() { try { go() } catch (e: IllegalStateException) { handle(e) } finally { done() } }\n",
        )
        val all = mutableListOf<BlockNode>()
        collect(fixture.tree.root, all)

        (all.any { block -> block.kind.id.endsWith("catch_block") }) shouldBe false
        (all.any { block -> block.kind.id.endsWith("finally_block") }) shouldBe false

        val tryBlock = all.single { block -> block.kind.id == "kotlin.try_expression" }
        tryBlock.slots.flatMap { slot -> slot.children }.size shouldBe 3
        (tryBlock.fields.any { field -> field.text.contains("catch (e: IllegalStateException)") }) shouldBe true
        (tryBlock.fields.any { field -> field.text.contains("finally") }) shouldBe true
    }
})
