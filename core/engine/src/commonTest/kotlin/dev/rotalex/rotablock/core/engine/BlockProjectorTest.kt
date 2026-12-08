package dev.rotalex.rotablock.core.engine

import dev.rotalex.rotablock.core.block.BlockMapping
import dev.rotalex.rotablock.core.block.LayoutPolicy
import dev.rotalex.rotablock.core.block.BlockNode
import dev.rotalex.rotablock.core.block.BlockPart
import dev.rotalex.rotablock.core.block.BlockRef
import dev.rotalex.rotablock.core.block.SlotCategory
import dev.rotalex.rotablock.core.block.ValueKind
import dev.rotalex.rotablock.core.block.ValueKindOracle
import dev.rotalex.rotablock.core.language.DomNode
import dev.rotalex.rotablock.core.language.ExtensionPoint
import dev.rotalex.rotablock.core.language.LanguageId
import dev.rotalex.rotablock.core.language.NodeKind
import dev.rotalex.rotablock.core.language.ParsedFile
import dev.rotalex.rotablock.core.language.TextRange
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertNotSame
import kotlin.test.assertNull
import kotlin.test.assertSame
import kotlin.test.assertTrue

class BlockProjectorTest {
    private val source = "f(42)"
    private val kotlin = LanguageId("test")
    private val call = NodeKind("Call")
    private val literal = NodeKind("Literal")

    private class TestMapping(
        override val languages: Set<LanguageId> = setOf(LanguageId("test")),
        override val handles: Set<NodeKind> = setOf(NodeKind("Call")),
    ) : BlockMapping {
        override val categories: Map<NodeKind, SlotCategory> = handles.associateWith { SlotCategory.EXPRESSION }
        override val layout: LayoutPolicy = LayoutPolicy.NONE
    }

    private fun registrations(vararg mappings: BlockMapping): ExtensionPoint<BlockMapping> {
        val point = ExtensionPoint<BlockMapping>("test.mappings")
        mappings.forEach { point.register(it) }
        return point
    }

    private fun callNode() = DomNode(
        call,
        TextRange(0, 5),
        source,
        listOf(DomNode(literal, TextRange(2, 4), source)),
    )

    private fun parsed(root: DomNode = callNode(), version: Long = 1L) = ParsedFile(source, version, root)

    private fun project(
        parsed: ParsedFile = parsed(),
        mapper: BlockMapping = TestMapping(),
        oracle: ValueKindOracle? = null,
    ): BlockNode = BlockProjector(registrations(mapper), oracle).project(parsed, kotlin).root

    private fun idsOf(node: BlockNode): List<String> =
        listOf(node.id.value) + node.slots.flatMap { slot -> slot.children.flatMap { idsOf(it) } }

    @Test
    fun carvesSourceChromeAroundEachChild() {
        val root = project()
        assertEquals(3, root.parts.size)
        val open = root.parts[0] as BlockPart.Field
        assertEquals("f(", open.field.text)
        assertEquals(TextRange(0, 2), open.field.range)
        assertTrue(!open.field.editable)
        val close = root.parts[2] as BlockPart.Field
        assertEquals(")", close.field.text)
        assertEquals(TextRange(4, 5), close.field.range)
    }

    @Test
    fun eachChildGetsItsOwnSingleChildSlot() {
        val root = project()
        val slot = (root.parts[1] as BlockPart.Slot).slot
        assertEquals(1, slot.children.size)
        assertEquals(TextRange(2, 4), slot.range)
        assertTrue(!slot.multiple)
        assertEquals(SlotCategory.OPAQUE, slot.category)
    }

    @Test
    fun aHandledChildIsProjectedByItsMapping() {
        val root = project(mapper = TestMapping(handles = setOf(call, literal)))
        val child = (root.parts[1] as BlockPart.Slot).slot.children.single()
        assertEquals(literal, child.kind)
        assertEquals("42", child.fields.single().text)
    }

    @Test
    fun anUnhandledChildCollapsesIntoOneEditableField() {
        val child = (project().parts[1] as BlockPart.Slot).slot.children.single()
        assertEquals(literal, child.kind)
        assertEquals(1, child.parts.size)
        val field = child.fields.single()
        assertEquals("42", field.text)
        assertEquals(TextRange(2, 4), field.range)
        assertTrue(field.editable)
    }

    @Test
    fun aChildlessNodeBecomesOneEditableField() {
        val root = project(parsed = parsed(DomNode(literal, TextRange(0, 5), source)))
        assertEquals(1, root.parts.size)
        assertEquals("f(42)", root.fields.single().text)
        assertTrue(root.fields.single().editable)
    }

    @Test
    fun aLanguageWithoutAMappingStillProjectsEveryNodeAsOpaque() {
        val root = BlockProjector(registrations(), null).project(parsed(), kotlin).root
        assertEquals(1, root.parts.size)
        assertEquals("f(42)", root.fields.single().text)
    }

    @Test
    fun theTreeVersionMirrorsTheDocumentVersion() {
        assertEquals(7L, BlockProjector(registrations(TestMapping()), null).project(parsed(version = 7L), kotlin).version)
    }

    @Test
    fun projectionIsDeterministicIncludingIds() {
        val first = BlockProjector(registrations(TestMapping()), null).project(parsed(), kotlin).root
        val second = BlockProjector(registrations(TestMapping()), null).project(parsed(), kotlin).root
        assertEquals(idsOf(first), idsOf(second))
        assertEquals(listOf("Call", "Call/Literal#0"), idsOf(first))
    }

    @Test
    fun everyIdIsUnique() {
        val ids = idsOf(project())
        assertEquals(ids.size, ids.toSet().size)
    }

    @Test
    fun anOracleRefinesTheProducedKind() {
        val oracle = ValueKindOracle { ValueKind.NUMBER }
        assertEquals(ValueKind.NUMBER, project(oracle = oracle).valueKind)
    }

    @Test
    fun withoutARefiningOracleTheKindClaimsNothing() {
        assertEquals(ValueKind.UNKNOWN, project().valueKind)
        assertNull(ValueKindOracle { null }.valueKindOf(project()))
    }

    @Test
    fun aSlotTakesItsKindFromTheContentItHolds() {
        val root = project(oracle = ValueKindOracle { ValueKind.STRING })
        assertEquals(ValueKind.STRING, (root.parts[1] as BlockPart.Slot).slot.valueKind)
    }

    @Test
    fun aBlockCarriesTheCategoryItsMappingDeclares() {
        val mapper = object : BlockMapping {
            override val languages: Set<LanguageId> = setOf(kotlin)
            override val handles: Set<NodeKind> = setOf(call)
            override val categories: Map<NodeKind, SlotCategory> = mapOf(call to SlotCategory.DECLARATION)
            override val layout: LayoutPolicy = LayoutPolicy.NONE
        }
        assertEquals(SlotCategory.DECLARATION, project(mapper = mapper).category)
    }

    @Test
    fun aKindTheMappingDoesNotHandleIsOpaque() {
        val child = (project().parts[1] as BlockPart.Slot).slot.children.single()
        assertEquals(SlotCategory.OPAQUE, child.category)
    }

    @Test
    fun aHandledKindWithoutADeclaredCategoryIsNotGuessed() {
        val mapper = object : BlockMapping {
            override val languages: Set<LanguageId> = setOf(kotlin)
            override val handles: Set<NodeKind> = setOf(call)
            override val categories: Map<NodeKind, SlotCategory> = emptyMap()
            override val layout: LayoutPolicy = LayoutPolicy.NONE
        }
        assertFailsWith<IllegalStateException> { project(mapper = mapper) }
    }

    @Test
    fun twoMappingsForOneLanguageFailResolutionInsteadOfTheFirstWinning() {
        val point = registrations(TestMapping(), TestMapping())
        val error = assertFailsWith<IllegalStateException> {
            BlockProjector(point, null).project(parsed(), kotlin)
        }
        assertTrue(error.message.orEmpty().contains(kotlin.id))
    }

    @Test
    fun idsFollowTheParsePathAndNotTheOffsets() {
        val other = ParsedFile("f(99)", 1L, DomNode(call, TextRange(0, 5), "f(99)", listOf(DomNode(literal, TextRange(2, 4), "f(99)"))))
        val first = BlockProjector(registrations(TestMapping()), null).project(parsed(), kotlin).root
        val second = BlockProjector(registrations(TestMapping()), null).project(other, kotlin).root
        assertEquals(idsOf(first), idsOf(second))
    }

    private fun twoCallSource(second: String, version: Long = 2L): ParsedFile {
        val text = "f(42,$second)"
        return ParsedFile(
            text,
            version,
            DomNode(
                call,
                TextRange(0, 8),
                text,
                listOf(
                    DomNode(literal, TextRange(2, 4), text),
                    DomNode(literal, TextRange(5, 7), text),
                ),
            ),
        )
    }

    private fun childrenOf(root: BlockNode): List<BlockNode> = root.slots.flatMap { it.children }

    private fun shape(node: BlockNode): List<String> =
        listOf("${node.id.value}|${node.kind.id}|${node.range.start}:${node.range.end}|${node.fields.map { it.text }}") +
            node.slots.flatMap { slot -> slot.children.flatMap { shape(it) } }

    @Test
    fun reusingThePreviousTreeMatchesAFullProjection() {
        val projector = BlockProjector(registrations(TestMapping()), null)
        val first = projector.project(twoCallSource("99", version = 1L), kotlin)
        val incremental = projector.project(twoCallSource("43"), kotlin, first)
        val full = projector.project(twoCallSource("43"), kotlin)
        assertEquals(2L, incremental.version)
        assertEquals(shape(full.root), shape(incremental.root))
    }

    @Test
    fun anUnchangedSubtreeIsReusedAsTheSameInstance() {
        val projector = BlockProjector(registrations(TestMapping()), null)
        val first = projector.project(twoCallSource("99", version = 1L), kotlin)
        val incremental = projector.project(twoCallSource("43"), kotlin, first)
        val before = childrenOf(first.root)
        val after = childrenOf(incremental.root)
        assertSame(before[0], after[0])
        assertNotSame(before[1], after[1])
        assertEquals("43", after[1].fields.single().text)
    }

    @Test
    fun aVersionGapFallsBackToAFullProjection() {
        val projector = BlockProjector(registrations(TestMapping()), null)
        val first = projector.project(twoCallSource("99", version = 1L), kotlin)
        val gapped = ParsedFile(twoCallSource("43").text(), 4L, twoCallSource("43").root)
        val projected = projector.project(gapped, kotlin, first)
        assertNotSame(childrenOf(first.root)[0], childrenOf(projected.root)[0])
        assertEquals(shape(projector.project(gapped, kotlin).root), shape(projected.root))
    }

    @Test
    fun theRootIsTheBlockTheMappingProjects() {
        val root = project()
        assertEquals(call, root.kind)
        assertEquals(TextRange(0, 5), root.range)
        assertEquals(BlockRef(root.id).id, root.id)
    }
}
