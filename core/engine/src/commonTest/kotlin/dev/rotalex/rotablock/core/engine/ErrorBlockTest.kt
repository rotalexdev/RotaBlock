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
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class ErrorBlockTest {
    private val source = "f(??)"
    private val kotlin = LanguageId("test")
    private val call = NodeKind("Call")

    private class TestMapping : BlockMapping {
        override val languages: Set<LanguageId> = setOf(LanguageId("test"))
        override val handles: Set<NodeKind> = setOf(NodeKind("Call"))
        override val categories: Map<NodeKind, SlotCategory> = handles.associateWith { SlotCategory.EXPRESSION }
        override val layout: LayoutPolicy = LayoutPolicy.NONE
    }

    private fun project(root: DomNode): BlockNode {
        val point = ExtensionPoint<BlockMapping>("test.mappings")
        point.register(TestMapping())
        return BlockProjector(point, null).project(ParsedFile(source, 1L, root), kotlin).root
    }

    private fun childrenOf(node: BlockNode): List<BlockNode> = node.slots.flatMap { slot -> slot.children }

    @Test
    fun aRegionTheParserCouldNotReadIsFlaggedAsAnError() {
        val error = DomNode(NodeKind.ERROR, TextRange(2, 4), source)
        val root = DomNode(call, TextRange(0, 5), source, listOf(error))

        val block = childrenOf(project(root)).single()

        assertTrue(block.isError)
        assertEquals(NodeKind.ERROR, block.kind)
        assertEquals("??", block.fields.single().text)
    }

    @Test
    fun aKindWithoutAMappingIsOpaqueButNotAnError() {
        val unknown = DomNode(NodeKind("Unmapped"), TextRange(2, 4), source)
        val root = DomNode(call, TextRange(0, 5), source, listOf(unknown))

        val block = childrenOf(project(root)).single()

        assertFalse(block.isError)
        assertEquals(SlotCategory.OPAQUE, block.category)
    }
}
