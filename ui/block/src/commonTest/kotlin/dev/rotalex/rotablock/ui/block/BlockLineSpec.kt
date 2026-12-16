package dev.rotalex.rotablock.ui.block

import dev.rotalex.rotablock.core.block.BlockPart
import dev.rotalex.rotablock.core.block.SlotCategory
import io.kotest.core.spec.style.StringSpec
import io.kotest.matchers.shouldBe
import io.kotest.matchers.types.shouldBeInstanceOf

class BlockLineSpec : StringSpec({
    "consecutiveFieldsShareOneLine" {
        val block = withParts(
            id = "pair",
            parts = listOf(BlockPart.Field(field("a")), BlockPart.Field(field("b"))),
        )

        val lines = linesOf(block)

        lines.size shouldBe 1
        (lines.single().shouldBeInstanceOf<BlockLine.Tokens>().fields.map { it.text }) shouldBe listOf("a", "b")
    }
    "anEmptySlotBecomesAHole" {
        val block = withParts(
            id = "statement",
            parts = listOf(
                BlockPart.Field(field("if", editable = false)),
                BlockPart.Slot(slotOf(SlotCategory.EXPRESSION, emptyList())),
            ),
        )

        val lines = linesOf(block)

        lines.size shouldBe 2
        lines[0].shouldBeInstanceOf<BlockLine.Tokens>()
        val hole = lines[1].shouldBeInstanceOf<BlockLine.Hole>()
        hole.slotIndex shouldBe 0
        hole.ghost.label shouldBe "expression"
        hole.ghost.category shouldBe SlotCategory.EXPRESSION
    }
    "aFilledSlotBecomesItsChildren" {
        val child = leaf("x", id = "child")
        val withMouth = owner("nested", listOf(leaf("y", id = "y")))
        val block = withParts(
            id = "statement",
            parts = listOf(BlockPart.Slot(slotOf(SlotCategory.STATEMENT, listOf(withMouth)))),
        )

        val lines = linesOf(block)

        val children = lines.single().shouldBeInstanceOf<BlockLine.Children>()
        children.slotIndex shouldBe 0
        children.blocks shouldBe listOf(withMouth)
    }
    "aSingleLeafChildReadsInline" {
        val child = leaf("x", id = "child")
        val block = withParts(
            id = "statement",
            parts = listOf(
                BlockPart.Field(field("before", editable = false)),
                BlockPart.Slot(slotOf(SlotCategory.STATEMENT, listOf(child))),
                BlockPart.Field(field("after", editable = false)),
            ),
        )

        val lines = linesOf(block)

        lines.size shouldBe 1
        (lines.single().shouldBeInstanceOf<BlockLine.Tokens>().fields.map { it.text }) shouldBe
            listOf("before", "x", "after")
    }
    "linesKeepPartOrderAroundSlots" {
        val nested = owner("nested", listOf(leaf("inner", id = "inner")))
        val block = withParts(
            id = "mixed",
            parts = listOf(
                BlockPart.Field(field("open", editable = false)),
                BlockPart.Slot(slotOf(SlotCategory.STATEMENT, listOf(nested))),
                BlockPart.Field(field("close", editable = false)),
            ),
        )

        val lines = linesOf(block)

        lines.size shouldBe 3
        (lines[0].shouldBeInstanceOf<BlockLine.Tokens>().fields.single().text) shouldBe "open"
        lines[1].shouldBeInstanceOf<BlockLine.Children>()
        (lines[2].shouldBeInstanceOf<BlockLine.Tokens>().fields.single().text) shouldBe "close"
    }
    "slotIndexesCountSlotsOnly" {
        val mouthChild = owner("nested", listOf(leaf("inner", id = "inner")))
        val block = withParts(
            id = "twoSlots",
            parts = listOf(
                BlockPart.Field(field("open", editable = false)),
                BlockPart.Slot(slotOf(SlotCategory.STATEMENT, emptyList())),
                BlockPart.Field(field("separator", editable = false)),
                BlockPart.Slot(slotOf(SlotCategory.EXPRESSION, listOf(mouthChild))),
            ),
        )

        val lines = linesOf(block).filterIsInstance<BlockLine.Hole>() +
            linesOf(block).filterIsInstance<BlockLine.Children>()

        (lines.map { line ->
            when (line) {
                is BlockLine.Hole -> line.slotIndex
                is BlockLine.Children -> line.slotIndex
                is BlockLine.Tokens -> error("A field line carries no slot index.")
            }
        }) shouldBe listOf(0, 1)
        (lines.all { it !is BlockLine.Tokens }) shouldBe true
    }
})
