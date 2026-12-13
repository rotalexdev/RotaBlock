package dev.rotalex.rotablock.lang.java

import dev.rotalex.rotablock.core.block.BlockNode
import dev.rotalex.rotablock.core.block.ValueKind
import io.kotest.core.spec.style.StringSpec
import io.kotest.matchers.shouldBe

class JavaInitializerExpectationSpec : StringSpec({
    fun collect(block: BlockNode, into: MutableList<BlockNode>) {
        into += block
        block.slots.forEach { slot -> slot.children.forEach { child -> collect(child, into) } }
    }

    fun declaratorOf(fixture: JavaFixture, name: String): BlockNode {
        val blocks = mutableListOf<BlockNode>()
        collect(fixture.tree.root, blocks)
        return blocks.single { block ->
            block.kind.id.substringAfter('.') == "variable_declarator" &&
                fixture.text.substring(block.range.start, block.range.end).startsWith(name)
        }
    }
    "theValueSlotExpectsTheDeclaredType" {
        val fixture = JavaFixture("class C { int count = 42; String name = \"x\"; Object anything = null; }\n")

        declaratorOf(fixture, "count").slots[1].valueKind shouldBe ValueKind.NUMBER
        declaratorOf(fixture, "name").slots[1].valueKind shouldBe ValueKind.STRING
        declaratorOf(fixture, "anything").slots[1].valueKind shouldBe ValueKind.OBJECT
    }
    "aMissingValueLeavesAnEmptyTypedHole" {
        val fixture = JavaFixture("class C { int count = ; }\n")

        val slot = declaratorOf(fixture, "count").slots[1]

        (slot.children.isEmpty()) shouldBe true
        slot.valueKind shouldBe ValueKind.NUMBER
    }
})
