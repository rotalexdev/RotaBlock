package dev.rotalex.rotablock.lang.kotlin

import dev.rotalex.rotablock.core.block.BlockEdit
import dev.rotalex.rotablock.core.block.BlockNode
import dev.rotalex.rotablock.core.block.BlockRef
import dev.rotalex.rotablock.core.block.BlockTemplate
import dev.rotalex.rotablock.core.block.SlotRef
import io.kotest.core.spec.style.StringSpec
import io.kotest.matchers.shouldBe

class KotlinArgumentHoleSpec : StringSpec({
    fun collect(block: BlockNode, into: MutableList<BlockNode>) {
        into += block
        block.slots.forEach { slot -> slot.children.forEach { child -> collect(child, into) } }
    }

    fun callOf(fixture: KotlinFixture, prefix: String): BlockNode {
        val blocks = mutableListOf<BlockNode>()
        collect(fixture.tree.root, blocks)
        return blocks.single { block ->
            block.kind.id.substringAfter('.') == "call_expression" &&
                fixture.text.substring(block.range.start, block.range.end).startsWith(prefix)
        }
    }
    "missingParametersLeaveNamedHoles" {
        val fixture = KotlinFixture("fun add(a: Int, b: Int): Int { return a }\nfun m() { add(1) }\n")
        val call = callOf(fixture, "add(1)")

        call.slots.size shouldBe 2
        (call.slots[1].children.isEmpty()) shouldBe true
        call.slots[1].expects shouldBe "b"
    }
    "fillingAHoleInsertsTheArgument" {
        val fixture = KotlinFixture("fun add(a: Int, b: Int): Int { return a }\nfun m() { add(1) }\n")
        val call = callOf(fixture, "add(1)")

        val result = fixture.apply(
            BlockEdit.InsertTemplate(
                SlotRef(BlockRef(call.id), 1, 0),
                BlockTemplate("value", KotlinKinds.INTEGER_LITERAL, "2", ""),
            ),
        )

        result shouldBe "fun add(a: Int, b: Int): Int { return a }\nfun m() { add(1\n2) }\n"
    }
})
