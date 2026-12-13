package dev.rotalex.rotablock.lang.kotlin

import dev.rotalex.rotablock.core.block.BlockNode
import dev.rotalex.rotablock.core.block.ValueKind
import io.kotest.core.spec.style.StringSpec
import io.kotest.matchers.shouldBe

class KotlinInitializerExpectationSpec : StringSpec({
    fun collect(block: BlockNode, into: MutableList<BlockNode>) {
        into += block
        block.slots.forEach { slot -> slot.children.forEach { child -> collect(child, into) } }
    }

    fun propertyOf(fixture: KotlinFixture, name: String): BlockNode {
        val blocks = mutableListOf<BlockNode>()
        collect(fixture.tree.root, blocks)
        return blocks.single { block ->
            block.kind.id.substringAfter('.') == "property_declaration" &&
                fixture.text.substring(block.range.start, block.range.end).startsWith(name)
        }
    }
    "theValueSlotExpectsTheDeclaredType" {
        val fixture = KotlinFixture("val count: Int = 42\nval name = \"x\"\nval anything: Any = null\n")

        propertyOf(fixture, "val count").slots.last().valueKind shouldBe ValueKind.NUMBER
        propertyOf(fixture, "val name").slots.last().valueKind shouldBe ValueKind.STRING
        propertyOf(fixture, "val anything").slots.last().valueKind shouldBe ValueKind.OBJECT
    }
})
