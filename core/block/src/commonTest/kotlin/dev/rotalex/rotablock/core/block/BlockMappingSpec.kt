package dev.rotalex.rotablock.core.block

import dev.rotalex.rotablock.core.language.DomNode
import dev.rotalex.rotablock.core.language.LanguageId
import dev.rotalex.rotablock.core.language.NodeKind
import dev.rotalex.rotablock.core.language.TextRange
import io.kotest.core.spec.style.StringSpec
import io.kotest.matchers.shouldBe

class BlockMappingSpec : StringSpec({
    val source = "f(42)"
    val kind = NodeKind("Call")
    val node = DomNode(kind, TextRange(0, 5), source)

    class CallMapping : BlockMapping {
        override val languages: Set<LanguageId> = setOf(LanguageId("kotlin"))
        override val handles: Set<NodeKind> = setOf(NodeKind("Call"), NodeKind("Literal"))
        override val categories: Map<NodeKind, SlotCategory> = mapOf(
            NodeKind("Call") to SlotCategory.EXPRESSION,
            NodeKind("Literal") to SlotCategory.EXPRESSION,
        )
        override val layout: LayoutPolicy = LayoutPolicy.NONE
    }
    "declaresTheLanguagesItServes" {
        CallMapping().languages shouldBe setOf(LanguageId("kotlin"))
    }
    "declaresTheKindsItDecomposes" {
        (NodeKind("Call") in CallMapping().handles) shouldBe true
        (NodeKind("Unlike") in CallMapping().handles) shouldBe false
    }
    "projectDefaultsToCarvingTheNode" {
        val context = FakeProjectionContext(source)
        val block = CallMapping().project(node, context)
        context.carved shouldBe listOf(node)
        block.kind shouldBe kind
        block.range shouldBe TextRange(0, 5)
        block.fields.size shouldBe 2
    }
    "aMappingMayOverrideProjection" {
        val custom = object : BlockMapping {
            override val languages: Set<LanguageId> = setOf(LanguageId("kotlin"))
            override val handles: Set<NodeKind> = emptySet()
            override val categories: Map<NodeKind, SlotCategory> = emptyMap()
            override val layout: LayoutPolicy = LayoutPolicy.NONE
            override fun project(node: DomNode, context: ProjectionContext): BlockNode =
                context.block(NodeKind("Opaque"), node.range, listOf(BlockPart.Field(context.field("text", context.textOf(node), true, node.range))), node)
        }
        val block = custom.project(node, FakeProjectionContext(source))
        block.kind shouldBe NodeKind("Opaque")
        block.fields.single().text shouldBe "f(42)"
    }
    "serializeConcatenatesPartsInOrder" {
        val mapping = CallMapping()
        val open = BlockField.chrome("open", "f(")
        val value = BlockField("value", "42", editable = true, range = TextRange(2, 4))
        val close = BlockField.chrome("close", ")")
        val block = BlockNode(
            BlockId("call"),
            kind,
            SlotCategory.EXPRESSION,
            null,
            TextRange(0, 5),
            listOf(BlockPart.Field(open), BlockPart.Field(value), BlockPart.Field(close)),
        )
        mapping.serialize(block) shouldBe "f(42)"
    }
    "serializeRecursesIntoSlotChildren" {
        val mapping = CallMapping()
        val inner = BlockNode(BlockId("inner"), kind, SlotCategory.EXPRESSION, null, TextRange(2, 4), listOf(BlockPart.Field(BlockField.chrome("text", "42"))))
        val slot = BlockSlot(SlotCategory.EXPRESSION, listOf(inner), false, null, ValueKind.NUMBER)
        val block = BlockNode(
            BlockId("outer"),
            kind,
            SlotCategory.EXPRESSION,
            null,
            TextRange(0, 5),
            listOf(BlockPart.Field(BlockField.chrome("open", "f(")), BlockPart.Slot(slot), BlockPart.Field(BlockField.chrome("close", ")"))),
        )
        mapping.serialize(block) shouldBe "f(42)"
    }
    "serializeOfALeafIsItsFieldText" {
        val leaf = BlockNode(BlockId("leaf"), kind, SlotCategory.EXPRESSION, null, TextRange(0, 2), listOf(BlockPart.Field(BlockField("text", "42", false, null))))
        CallMapping().serialize(leaf) shouldBe "42"
    }
})
