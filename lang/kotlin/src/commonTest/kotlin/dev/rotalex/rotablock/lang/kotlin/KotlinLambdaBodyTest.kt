package dev.rotalex.rotablock.lang.kotlin

import dev.rotalex.rotablock.core.block.BlockNode
import kotlin.test.Test
import kotlin.test.assertTrue

class KotlinLambdaBodyTest {
    private fun collect(block: BlockNode, into: MutableList<BlockNode>) {
        into += block
        block.slots.forEach { slot -> slot.children.forEach { child -> collect(child, into) } }
    }

    @Test
    fun aLambdaBodyExposesItsStatementsDirectly() {
        val fixture = KotlinFixture("val f = { it * 2 }\n")
        val blocks = mutableListOf<BlockNode>()
        collect(fixture.tree.root, blocks)
        val lambda = blocks.single { block -> block.kind.id.substringAfter('.') == "lambda_literal" }

        assertTrue(lambda.slots.isNotEmpty())
        assertTrue(lambda.slots.first().children.any { child ->
            child.kind.id.substringAfter('.') == "multiplicative_expression"
        })
        assertTrue(lambda.slots.first().children.none { child ->
            child.kind.id.substringAfter('.') == "statements"
        })
    }

    @Test
    fun aTrailingLambdaExposesItsStatementsDirectly() {
        val fixture = KotlinFixture("val a = list.map { it * 2 }\n")
        val blocks = mutableListOf<BlockNode>()
        collect(fixture.tree.root, blocks)
        val lambda = blocks.single { block -> block.kind.id.substringAfter('.') == "lambda_literal" }

        assertTrue(blocks.none { block -> block.kind.id.substringAfter('.') == "annotated_lambda" })
        assertTrue(lambda.slots.first().children.any { child ->
            child.kind.id.substringAfter('.') == "multiplicative_expression"
        })
    }
}
