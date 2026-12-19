package dev.rotalex.rotablock.lang.java

import dev.rotalex.rotablock.core.block.BlockNode
import io.kotest.core.spec.style.StringSpec
import io.kotest.matchers.shouldBe

class JavaTrySpec : StringSpec({
    fun collect(block: BlockNode, into: MutableList<BlockNode>) {
        into += block
        block.slots.forEach { slot -> slot.children.forEach { child -> collect(child, into) } }
    }

    "catchAndFinallyBodiesProjectAsBlocks" {
        val fixture = JavaFixture(
            "class C { void m() { try { go(); } catch (IllegalStateException e) { handle(e); } finally { done(); } } }\n",
        )
        val all = mutableListOf<BlockNode>()
        collect(fixture.tree.root, all)

        (all.any { block -> block.kind.id.endsWith("catch_clause") }) shouldBe false
        (all.any { block -> block.kind.id.endsWith("finally_clause") }) shouldBe false

        val tryBlock = all.single { block -> block.kind.id == "java.try_statement" }
        tryBlock.slots.flatMap { slot -> slot.children }.size shouldBe 3
        (tryBlock.fields.any { field -> field.text.contains("catch (IllegalStateException e)") }) shouldBe true
        (tryBlock.fields.any { field -> field.text.contains("finally") }) shouldBe true
    }
})
