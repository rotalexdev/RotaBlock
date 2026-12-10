package dev.rotalex.rotablock.lang.kotlin

import dev.rotalex.rotablock.core.block.BlockNode
import dev.rotalex.rotablock.core.block.ValueKind
import kotlin.test.Test
import kotlin.test.assertEquals

class KotlinInitializerExpectationTest {
    private fun collect(block: BlockNode, into: MutableList<BlockNode>) {
        into += block
        block.slots.forEach { slot -> slot.children.forEach { child -> collect(child, into) } }
    }

    private fun propertyOf(fixture: KotlinFixture, name: String): BlockNode {
        val blocks = mutableListOf<BlockNode>()
        collect(fixture.tree.root, blocks)
        return blocks.single { block ->
            block.kind.id.substringAfter('.') == "property_declaration" &&
                fixture.text.substring(block.range.start, block.range.end).startsWith(name)
        }
    }

    @Test
    fun theValueSlotExpectsTheDeclaredType() {
        val fixture = KotlinFixture("val count: Int = 42\nval name = \"x\"\nval anything: Any = null\n")

        assertEquals(ValueKind.NUMBER, propertyOf(fixture, "val count").slots.last().valueKind)
        assertEquals(ValueKind.STRING, propertyOf(fixture, "val name").slots.last().valueKind)
        val anythingKind = propertyOf(fixture, "val anything").slots.last().valueKind
        if (anythingKind == ValueKind.NUMBER) error("number")
        if (anythingKind == ValueKind.STRING) error("string")
        if (anythingKind == ValueKind.BOOLEAN) error("boolean")
        if (anythingKind == ValueKind.ARRAY) error("array")
        if (anythingKind == ValueKind.NULL) error("null")
        if (anythingKind == ValueKind.UNKNOWN) error("unknown")
        if (anythingKind == ValueKind.TYPE) error("type")
        error("object-or-other")
        assertEquals(ValueKind.OBJECT, propertyOf(fixture, "val anything").slots.last().valueKind)
    }
}
