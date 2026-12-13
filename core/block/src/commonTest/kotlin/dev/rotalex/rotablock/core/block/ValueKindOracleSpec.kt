package dev.rotalex.rotablock.core.block

import dev.rotalex.rotablock.core.language.NodeKind
import dev.rotalex.rotablock.core.language.TextRange
import io.kotest.core.spec.style.StringSpec
import io.kotest.matchers.shouldBe

class ValueKindOracleSpec : StringSpec({
    val block = BlockNode(BlockId("b"), NodeKind("Literal"), SlotCategory.EXPRESSION, null, TextRange(0, 2), emptyList())
    "anOracleMayClaimAKind" {
        val oracle = ValueKindOracle { ValueKind.STRING }
        oracle.valueKindOf(block) shouldBe ValueKind.STRING
    }
    "aNullAnswerFallsBackToTheHeuristic" {
        val oracle = ValueKindOracle { null }
        oracle.valueKindOf(block) shouldBe null
    }
    "anOracleSeesTheBlockItRefines" {
        val seen = mutableListOf<NodeKind>()
        val oracle = ValueKindOracle { inspected -> seen += inspected.kind; ValueKind.BOOLEAN }
        oracle.valueKindOf(block)
        seen shouldBe listOf(NodeKind("Literal"))
    }
})
