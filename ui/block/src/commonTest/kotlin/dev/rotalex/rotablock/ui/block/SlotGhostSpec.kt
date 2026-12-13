package dev.rotalex.rotablock.ui.block

import dev.rotalex.rotablock.core.block.SlotCategory
import dev.rotalex.rotablock.core.block.ValueKind
import io.kotest.core.spec.style.StringSpec
import io.kotest.matchers.shouldBe

class SlotGhostSpec : StringSpec({
    "aFilledSlotHasNoGhost" {
        ghostOf(slotOf(SlotCategory.STATEMENT, listOf(leaf("x", id = "x")))) shouldBe null
    }
    "anExpectationNamesTheGhostOverItsCategory" {
        val ghost = ghostOf(slotOf(SlotCategory.EXPRESSION, emptyList(), expects = "value"))

        ghost?.label shouldBe "value"
    }
    "anEmptySlotOfUnknownShapeNamesItsGrammar" {
        val ghost = ghostOf(slotOf(SlotCategory.EXPRESSION, emptyList()))

        ghost?.label shouldBe "expression"
        ghost?.category shouldBe SlotCategory.EXPRESSION
    }
    "aSlotShapedByAValueNamesTheShape" {
        ghostOf(slotOf(SlotCategory.EXPRESSION, emptyList(), ValueKind.STRING))?.label shouldBe "text"
        ghostOf(slotOf(SlotCategory.EXPRESSION, emptyList(), ValueKind.OBJECT))?.label shouldBe "object"
        ghostOf(slotOf(SlotCategory.OPAQUE, emptyList(), ValueKind.ARRAY))?.label shouldBe "array"
        ghostOf(slotOf(SlotCategory.OPAQUE, emptyList(), ValueKind.NUMBER))?.label shouldBe "number"
    }
    "everyCategoryNamesItself" {
        labelOf(SlotCategory.STATEMENT, ValueKind.UNKNOWN) shouldBe "statement"
        labelOf(SlotCategory.DECLARATION, ValueKind.UNKNOWN) shouldBe "declaration"
        labelOf(SlotCategory.TYPE, ValueKind.UNKNOWN) shouldBe "type"
        labelOf(SlotCategory.NAME, ValueKind.UNKNOWN) shouldBe "name"
        labelOf(SlotCategory.MODIFIER, ValueKind.UNKNOWN) shouldBe "modifier"
        labelOf(SlotCategory.PARAMETER, ValueKind.UNKNOWN) shouldBe "parameter"
        labelOf(SlotCategory.ARGUMENT, ValueKind.UNKNOWN) shouldBe "argument"
        labelOf(SlotCategory.OPAQUE, ValueKind.UNKNOWN) shouldBe "value"
    }
})
