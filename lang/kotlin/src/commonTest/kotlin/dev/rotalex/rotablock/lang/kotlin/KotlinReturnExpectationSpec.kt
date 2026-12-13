package dev.rotalex.rotablock.lang.kotlin

import dev.rotalex.rotablock.core.block.BlockNode
import dev.rotalex.rotablock.core.block.ValueKind
import io.kotest.core.spec.style.StringSpec
import io.kotest.matchers.shouldBe

class KotlinReturnExpectationSpec : StringSpec({
    fun collect(block: BlockNode, into: MutableList<BlockNode>) {
        into += block
        block.slots.forEach { slot -> slot.children.forEach { child -> collect(child, into) } }
    }

    fun returnOf(fixture: KotlinFixture, value: String): BlockNode {
        val blocks = mutableListOf<BlockNode>()
        collect(fixture.tree.root, blocks)
        return blocks.single { block ->
            block.kind.id.substringAfter('.') == "jump_expression" &&
                fixture.text.substring(block.range.start, block.range.end).contains(value)
        }
    }
    "theReturnedSlotExpectsTheFunctionReturnType" {
        val fixture = KotlinFixture("fun m(): Int { return 42 }\nfun s(): String { return \"x\" }\n")

        returnOf(fixture, "42").slots.single().valueKind shouldBe ValueKind.NUMBER
        returnOf(fixture, "\"x\"").slots.single().valueKind shouldBe ValueKind.STRING
    }
})
