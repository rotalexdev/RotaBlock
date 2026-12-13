package dev.rotalex.rotablock.core.block

import dev.rotalex.rotablock.core.language.DomNode
import dev.rotalex.rotablock.core.language.NodeKind
import dev.rotalex.rotablock.core.language.TextRange
import io.kotest.core.spec.style.StringSpec
import io.kotest.matchers.shouldBe

class BlockSlotSpec : StringSpec({
    "keepsCategoryChildrenMultiplicityRangeAndValueKind" {
        val slot = BlockSlot(
            category = SlotCategory.STATEMENT,
            children = emptyList(),
            multiple = true,
            range = TextRange(0, 4),
            valueKind = ValueKind.OBJECT,
        )
        slot.category shouldBe SlotCategory.STATEMENT
        (slot.children.isEmpty()) shouldBe true
        (slot.multiple) shouldBe true
        slot.range shouldBe TextRange(0, 4)
        slot.valueKind shouldBe ValueKind.OBJECT
    }
    "aSyntheticSlotMayHaveNoRange" {
        val slot = BlockSlot(SlotCategory.OPAQUE, emptyList(), multiple = false, range = null, valueKind = ValueKind.UNKNOWN)
        slot.range shouldBe null
        (slot.multiple) shouldBe false
    }
    "offersNoTemplateByDefault" {
        val slot = BlockSlot(SlotCategory.STATEMENT, emptyList(), multiple = true, range = null, valueKind = ValueKind.UNKNOWN)
        (slot.templates.isEmpty()) shouldBe true
    }
    "keepsTheTemplatesItOffers" {
        val template = BlockTemplate("statement", NodeKind.ROOT, "", "")
        val slot = BlockSlot(
            category = SlotCategory.STATEMENT,
            children = emptyList(),
            multiple = true,
            range = null,
            valueKind = ValueKind.UNKNOWN,
            templates = listOf(template),
        )
        slot.templates shouldBe listOf(template)
    }
    "keepsItsChildrenInOrder" {
        val first = syntheticBlock("first")
        val second = syntheticBlock("second")
        val slot = BlockSlot(SlotCategory.STATEMENT, listOf(first, second), true, null, ValueKind.UNKNOWN)
        slot.children shouldBe listOf(first, second)
    }
})


private fun syntheticBlock(id: String) = BlockNode(
    id = BlockId(id),
    kind = NodeKind.ROOT,
    category = SlotCategory.OPAQUE,
    anchor = null,
    range = TextRange(0, 0),
    parts = emptyList(),
)
