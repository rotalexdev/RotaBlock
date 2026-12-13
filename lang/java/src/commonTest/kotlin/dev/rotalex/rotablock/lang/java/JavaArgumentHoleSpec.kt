package dev.rotalex.rotablock.lang.java

import dev.rotalex.rotablock.core.block.BlockEdit
import dev.rotalex.rotablock.core.block.BlockNode
import dev.rotalex.rotablock.core.block.BlockRef
import dev.rotalex.rotablock.core.block.BlockTemplate
import dev.rotalex.rotablock.core.block.SlotRef
import io.kotest.core.spec.style.StringSpec
import io.kotest.matchers.shouldBe

class JavaArgumentHoleSpec : StringSpec({
    fun collect(block: BlockNode, into: MutableList<BlockNode>) {
        into += block
        block.slots.forEach { slot -> slot.children.forEach { child -> collect(child, into) } }
    }

    fun callOf(fixture: JavaFixture, name: String): BlockNode {
        val blocks = mutableListOf<BlockNode>()
        collect(fixture.tree.root, blocks)
        return blocks.single { block ->
            block.kind.id.substringAfter('.') == "method_invocation" &&
                fixture.text.substring(block.range.start, block.range.end).startsWith(name)
        }
    }
    "missingParametersLeaveNamedHoles" {
        val fixture = JavaFixture(
            "class C { int add(int a, int b) { return a; } void m() { add(1); } }\n",
        )
        val call = callOf(fixture, "add(1)")

        call.slots.size shouldBe 2
        (call.slots[1].children.isEmpty()) shouldBe true
        call.slots[1].expects shouldBe "b"
    }
    "fillingAHoleInsertsTheArgument" {
        val fixture = JavaFixture(
            "class C { int add(int a, int b) { return a; } void m() { add(1); } }\n",
        )
        val call = callOf(fixture, "add(1)")

        val result = fixture.apply(
            BlockEdit.InsertTemplate(
                SlotRef(BlockRef(call.id), 1, 0),
                BlockTemplate("value", JavaKinds.DECIMAL_INTEGER_LITERAL, "2", ""),
            ),
        )

        result shouldBe "class C { int add(int a, int b) { return a; } void m() { add(1\n2); } }\n"
    }
})
