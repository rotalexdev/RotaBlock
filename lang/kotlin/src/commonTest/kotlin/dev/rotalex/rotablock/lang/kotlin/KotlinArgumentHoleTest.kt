package dev.rotalex.rotablock.lang.kotlin

import dev.rotalex.rotablock.core.block.BlockEdit
import dev.rotalex.rotablock.core.block.BlockNode
import dev.rotalex.rotablock.core.block.BlockRef
import dev.rotalex.rotablock.core.block.BlockTemplate
import dev.rotalex.rotablock.core.block.SlotRef
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class KotlinArgumentHoleTest {
    private fun collect(block: BlockNode, into: MutableList<BlockNode>) {
        into += block
        block.slots.forEach { slot -> slot.children.forEach { child -> collect(child, into) } }
    }

    private fun callOf(fixture: KotlinFixture, prefix: String): BlockNode {
        val blocks = mutableListOf<BlockNode>()
        collect(fixture.tree.root, blocks)
        return blocks.single { block ->
            block.kind.id.substringAfter('.') == "call_expression" &&
                fixture.text.substring(block.range.start, block.range.end).startsWith(prefix)
        }
    }

    @Test
    fun missingParametersLeaveNamedHoles() {
        val fixture = KotlinFixture("fun add(a: Int, b: Int): Int { return a }\nfun m() { add(1) }\n")
        val call = callOf(fixture, "add(1)")

        assertEquals(2, call.slots.size)
        assertTrue(call.slots[1].children.isEmpty())
        assertEquals("b", call.slots[1].expects)
    }

    @Test
    fun fillingAHoleInsertsTheArgument() {
        val fixture = KotlinFixture("fun add(a: Int, b: Int): Int { return a }\nfun m() { add(1) }\n")
        val call = callOf(fixture, "add(1)")

        val result = fixture.apply(
            BlockEdit.InsertTemplate(
                SlotRef(BlockRef(call.id), 1, 0),
                BlockTemplate("value", KotlinKinds.INTEGER_LITERAL, "2", ""),
            ),
        )

        assertEquals("fun add(a: Int, b: Int): Int { return a }\nfun m() { add(1\n2) }\n", result)
    }
}
