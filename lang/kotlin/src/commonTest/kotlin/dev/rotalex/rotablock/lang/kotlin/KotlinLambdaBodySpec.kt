package dev.rotalex.rotablock.lang.kotlin

import dev.rotalex.rotablock.core.block.BlockNode
import io.kotest.core.spec.style.StringSpec
import io.kotest.matchers.shouldBe

class KotlinLambdaBodySpec : StringSpec({
    fun collect(block: BlockNode, into: MutableList<BlockNode>) {
        into += block
        block.slots.forEach { slot -> slot.children.forEach { child -> collect(child, into) } }
    }
    "aLambdaBodyExposesItsStatementsDirectly" {
        val fixture = KotlinFixture("val f = { it * 2 }\n")
        val blocks = mutableListOf<BlockNode>()
        collect(fixture.tree.root, blocks)
        val lambda = blocks.single { block -> block.kind.id.substringAfter('.') == "lambda_literal" }

        (lambda.slots.isNotEmpty()) shouldBe true
        (lambda.slots.first().children.any { child ->
            child.kind.id.substringAfter('.') == "multiplicative_expression"
        }) shouldBe true
        (lambda.slots.first().children.none { child ->
            child.kind.id.substringAfter('.') == "statements"
        }) shouldBe true
    }
    "aTrailingLambdaExposesItsStatementsDirectly" {
        val fixture = KotlinFixture("val a = list.map { it * 2 }\n")
        val blocks = mutableListOf<BlockNode>()
        collect(fixture.tree.root, blocks)
        val lambda = blocks.single { block -> block.kind.id.substringAfter('.') == "lambda_literal" }

        (blocks.none { block -> block.kind.id.substringAfter('.') == "annotated_lambda" }) shouldBe true
        (lambda.slots.first().children.any { child ->
            child.kind.id.substringAfter('.') == "multiplicative_expression"
        }) shouldBe true
    }
})
