package dev.rotalex.rotablock.core.block

import dev.rotalex.rotablock.core.language.DomNode
import dev.rotalex.rotablock.core.language.NodeKind
import dev.rotalex.rotablock.core.language.TextRange
import io.kotest.core.spec.style.StringSpec
import io.kotest.matchers.shouldBe

class BlockNodeSpec : StringSpec({
    val range = TextRange(0, 4)
    val source = "f(42)"
    "keepsIdKindCategoryAnchorRangePartsLabelAndValueKind" {
        val anchor = DomNode(NodeKind.ROOT, range, source)
        val node = BlockNode(
            id = BlockId("call"),
            kind = NodeKind("CallExpression"),
            category = SlotCategory.EXPRESSION,
            anchor = anchor,
            range = range,
            parts = emptyList(),
            label = "call",
            valueKind = ValueKind.NUMBER,
        )
        node.id shouldBe BlockId("call")
        node.kind shouldBe NodeKind("CallExpression")
        node.category shouldBe SlotCategory.EXPRESSION
        node.anchor shouldBe anchor
        node.range shouldBe range
        node.label shouldBe "call"
        node.valueKind shouldBe ValueKind.NUMBER
    }
    "aSyntheticChromeBlockHasNoAnchor" {
        val node = BlockNode(BlockId("chrome"), NodeKind.ROOT, SlotCategory.OPAQUE, null, range, emptyList())
        node.anchor shouldBe null
    }
    "labelIsAbsentByDefault" {
        BlockNode(BlockId("node"), NodeKind.ROOT, SlotCategory.OPAQUE, null, range, emptyList()).label shouldBe null
    }
    "valueKindDefaultsToUnknown" {
        BlockNode(BlockId("node"), NodeKind.ROOT, SlotCategory.OPAQUE, null, range, emptyList()).valueKind shouldBe ValueKind.UNKNOWN
    }
    "fieldsAndSlotsAreViewsOverPartsInOrder" {
        val first = BlockField.chrome("open", "(")
        val slot = BlockSlot(SlotCategory.EXPRESSION, emptyList(), false, null, ValueKind.NUMBER)
        val second = BlockField.chrome("close", ")")
        val node = BlockNode(
            BlockId("call"),
            NodeKind.ROOT,
            SlotCategory.OPAQUE,
            null,
            range,
            listOf(BlockPart.Field(first), BlockPart.Slot(slot), BlockPart.Field(second)),
        )
        node.fields shouldBe listOf(first, second)
        node.slots shouldBe listOf(slot)
        node.parts.size shouldBe 3
    }
})
