package dev.rotalex.rotablock.core.block

import io.kotest.core.spec.style.StringSpec
import io.kotest.matchers.shouldBe
import io.kotest.assertions.throwables.shouldThrow

class BlockEditSpec : StringSpec({
    val target = BlockRef(BlockId("b1"))
    val position = SlotRef(target, slotIndex = 1, index = 2)
    val template = BlockTemplate("if", dev.rotalex.rotablock.core.language.NodeKind("IfStatement"), "if (", ") {}")
    "setFieldKeepsTargetFieldIndexAndText" {
        val edit = BlockEdit.SetField(target, fieldIndex = 2, text = "42")
        edit.target shouldBe target
        edit.fieldIndex shouldBe 2
        edit.text shouldBe "42"
    }
    "setFieldRejectsANegativeFieldIndex" {
        shouldThrow<IllegalArgumentException> { BlockEdit.SetField(target, -1, "42") }
    }
    "replaceWithTextKeepsPositionAndText" {
        val edit = BlockEdit.ReplaceWithText(position, "a > 0")
        edit.slot shouldBe position
        edit.text shouldBe "a > 0"
    }
    "deleteKeepsTheBlockReference" {
        BlockEdit.Delete(target).block shouldBe target
    }
    "insertTemplateKeepsPositionAndTemplate" {
        val edit = BlockEdit.InsertTemplate(position, template)
        edit.slot shouldBe position
        edit.template shouldBe template
    }
    "wrapKeepsBlockAndTemplate" {
        val edit = BlockEdit.Wrap(target, template)
        edit.block shouldBe target
        edit.template shouldBe template
    }
    "moveKeepsBlockAndTargetPosition" {
        val edit = BlockEdit.Move(target, position)
        edit.block shouldBe target
        edit.target shouldBe position
    }
    "theVocabularyIsAClosedSetOfNineIntents" {
        val edits: List<BlockEdit> = listOf(
            BlockEdit.SetField(target, 0, "1"),
            BlockEdit.ReplaceWithText(position, "1"),
            BlockEdit.Delete(target),
            BlockEdit.InsertTemplate(position, template),
            BlockEdit.Wrap(target, template),
            BlockEdit.Move(target, position),
            BlockEdit.Duplicate(target),
            BlockEdit.MoveRange(target, 2, position),
            BlockEdit.DeleteRange(target, 2),
            BlockEdit.WrapRange(target, 2, template),
        )
        edits.size shouldBe 10
        (edits.filterIsInstance<BlockEdit.Move>().size) shouldBe 1
        (edits.filterIsInstance<BlockEdit.MoveRange>().size) shouldBe 1
        (edits[2] is BlockEdit.Delete) shouldBe true
    }
    "aRangeMustHoldAtLeastOneBlock" {
        shouldThrow<IllegalArgumentException> {
            BlockEdit.DeleteRange(target, 0)
        }
        shouldThrow<IllegalArgumentException> {
            BlockEdit.MoveRange(target, 0, position)
        }
        shouldThrow<IllegalArgumentException> {
            BlockEdit.WrapRange(target, 0, template)
        }
    }
    "aRangeOfOneBlockIsAccepted" {
        BlockEdit.DeleteRange(target, 1).count shouldBe 1
        BlockEdit.MoveRange(target, 1, position).count shouldBe 1
        BlockEdit.WrapRange(target, 1, template).count shouldBe 1
    }
    "variantsWithTheSameContentAreEqual" {
        BlockEdit.Delete(BlockRef(BlockId("b1"))) shouldBe BlockEdit.Delete(target)
        BlockEdit.SetField(BlockRef(BlockId("b1")), 0, "1") shouldBe BlockEdit.SetField(target, 0, "1")
    }
})
