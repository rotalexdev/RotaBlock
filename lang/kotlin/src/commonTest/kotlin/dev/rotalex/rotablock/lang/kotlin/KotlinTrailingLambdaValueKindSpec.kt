package dev.rotalex.rotablock.lang.kotlin

import dev.rotalex.rotablock.core.block.BlockNode
import dev.rotalex.rotablock.core.block.ValueKind
import io.kotest.core.spec.style.StringSpec
import io.kotest.matchers.shouldBe

class KotlinTrailingLambdaValueKindSpec : StringSpec({
    fun collect(block: BlockNode, into: MutableList<BlockNode>) {
        into += block
        block.slots.forEach { slot -> slot.children.forEach { child -> collect(child, into) } }
    }
    "aCallWithATrailingLambdaReadsAsItsLambda" {
        val fixture = KotlinFixture(
            "val a = list.map { 42 }\n" +
                "val b = list.filter { it > 0 }\n" +
                "val c = items.fold(0) { acc, x -> \"done\" }\n" +
                "val d = run { label }\n",
        )
        val blocks = mutableListOf<BlockNode>()
        collect(fixture.tree.root, blocks)
        fun callLabels(call: String): List<ValueKind> = blocks
            .filter { block ->
                block.kind.id.substringAfter('.') == "call_expression" &&
                    fixture.text.substring(block.range.start, block.range.end).contains(call)
            }
            .map { block -> block.valueKind }
            .distinct()

        callLabels("list.map") shouldBe listOf(ValueKind.NUMBER)
        callLabels("list.filter") shouldBe listOf(ValueKind.BOOLEAN)
        callLabels("items.fold") shouldBe listOf(ValueKind.STRING)
        callLabels("run {") shouldBe listOf(ValueKind.UNKNOWN)
    }
})
