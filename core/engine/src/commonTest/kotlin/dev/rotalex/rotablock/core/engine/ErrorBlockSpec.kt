package dev.rotalex.rotablock.core.engine

import dev.rotalex.rotablock.core.block.BlockMapping
import dev.rotalex.rotablock.core.block.BlockNode
import dev.rotalex.rotablock.core.block.LayoutPolicy
import dev.rotalex.rotablock.core.block.SlotCategory
import dev.rotalex.rotablock.core.language.DomNode
import dev.rotalex.rotablock.core.language.ExtensionPoint
import dev.rotalex.rotablock.core.language.LanguageId
import dev.rotalex.rotablock.core.language.NodeKind
import dev.rotalex.rotablock.core.language.ParsedFile
import dev.rotalex.rotablock.core.language.TextRange
import io.kotest.core.spec.style.StringSpec
import io.kotest.matchers.shouldBe

class ErrorBlockSpec : StringSpec({
    val source = "f(??)"
    val kotlin = LanguageId("test")
    val call = NodeKind("Call")

    class TestMapping : BlockMapping {
        override val languages: Set<LanguageId> = setOf(LanguageId("test"))
        override val handles: Set<NodeKind> = setOf(NodeKind("Call"))
        override val categories: Map<NodeKind, SlotCategory> = handles.associateWith { SlotCategory.EXPRESSION }
        override val layout: LayoutPolicy = LayoutPolicy.NONE
    }

    fun project(root: DomNode): BlockNode {
        val point = ExtensionPoint<BlockMapping>("test.mappings")
        point.register(TestMapping())
        return BlockProjector(point, null).project(ParsedFile(source, 1L, root), kotlin).root
    }

    fun childrenOf(node: BlockNode): List<BlockNode> = node.slots.flatMap { slot -> slot.children }
    "aRegionTheParserCouldNotReadIsFlaggedAsAnError" {
        val error = DomNode(NodeKind.ERROR, TextRange(2, 4), source)
        val root = DomNode(call, TextRange(0, 5), source, listOf(error))

        val block = childrenOf(project(root)).single()

        (block.isError) shouldBe true
        block.kind shouldBe NodeKind.ERROR
        block.fields.single().text shouldBe "??"
    }
    "aKindWithoutAMappingIsOpaqueButNotAnError" {
        val unknown = DomNode(NodeKind("Unmapped"), TextRange(2, 4), source)
        val root = DomNode(call, TextRange(0, 5), source, listOf(unknown))

        val block = childrenOf(project(root)).single()

        (block.isError) shouldBe false
        block.category shouldBe SlotCategory.OPAQUE
    }
})
