package dev.rotalex.rotablock.lang.java

import dev.rotalex.rotablock.core.block.BlockNode
import dev.rotalex.rotablock.core.block.ValueKind
import io.kotest.core.spec.style.StringSpec
import io.kotest.matchers.shouldBe

class JavaReturnExpectationSpec : StringSpec({
    fun collect(block: BlockNode, into: MutableList<BlockNode>) {
        into += block
        block.slots.forEach { slot -> slot.children.forEach { child -> collect(child, into) } }
    }

    fun returnOf(fixture: JavaFixture, value: String): BlockNode {
        val blocks = mutableListOf<BlockNode>()
        collect(fixture.tree.root, blocks)
        return blocks.single { block ->
            block.kind.id.substringAfter('.') == "return_statement" &&
                fixture.text.substring(block.range.start, block.range.end).contains(value)
        }
    }
    "theReturnedSlotExpectsTheMethodReturnType" {
        val fixture = JavaFixture("class C { int m() { return 42; } String s() { return \"x\"; } }\n")

        returnOf(fixture, "42").slots.single().valueKind shouldBe ValueKind.NUMBER
        returnOf(fixture, "\"x\"").slots.single().valueKind shouldBe ValueKind.STRING
    }
})
