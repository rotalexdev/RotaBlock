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
import dev.rotalex.rotablock.core.block.KindNotation
import io.kotest.core.spec.style.StringSpec
import io.kotest.matchers.shouldBe
import io.kotest.matchers.types.shouldBeSameInstanceAs
import io.kotest.matchers.types.shouldNotBeSameInstanceAs
import io.kotest.assertions.throwables.shouldThrow

class BlockProjectorSpec : StringSpec({
    val source = "f(42)"
    val kotlin = LanguageId("test")
    val call = NodeKind("Call")
    val literal = NodeKind("Literal")

    class TestMapping(
        override val languages: Set<LanguageId> = setOf(LanguageId("test")),
        override val handles: Set<NodeKind> = setOf(NodeKind("Call")),
    ) : BlockMapping {
        override val categories: Map<NodeKind, SlotCategory> = handles.associateWith { SlotCategory.EXPRESSION }
        override val layout: LayoutPolicy = LayoutPolicy.NONE
    }

    fun registrations(vararg mappings: BlockMapping): ExtensionPoint<BlockMapping> {
        val point = ExtensionPoint<BlockMapping>("test.mappings")
        mappings.forEach { point.register(it) }
        return point
    }

    fun callNode() = DomNode(
        call,
        TextRange(0, 5),
        source,
        listOf(DomNode(literal, TextRange(2, 4), source)),
    )

    fun parsed(root: DomNode = callNode(), version: Long = 1L) = ParsedFile(source, version, root)

    fun project(
        parsed: ParsedFile = parsed(),
        mapper: BlockMapping = TestMapping(),
        oracle: ValueKindOracle? = null,
    ): BlockNode = BlockProjector(registrations(mapper), oracle).project(parsed, kotlin).root

    fun idsOf(node: BlockNode): List<String> =
        listOf(node.id.value) + node.slots.flatMap { slot -> slot.children.flatMap { idsOf(it) } }



































    fun twoCallSource(second: String, version: Long = 2L): ParsedFile {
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

    fun childrenOf(root: BlockNode): List<BlockNode> = root.slots.flatMap { it.children }

    fun shape(node: BlockNode): List<String> =
        listOf("${node.id.value}|${node.kind.id}|${node.range.start}:${node.range.end}|${node.fields.map { it.text }}") +
            node.slots.flatMap { slot -> slot.children.flatMap { shape(it) } }
    "carvesSourceChromeAroundEachChild" {
        val root = project()
        root.parts.size shouldBe 3
        val open = root.parts[0] as BlockPart.Field
        open.field.text shouldBe "f("
        open.field.range shouldBe TextRange(0, 2)
        (!open.field.editable) shouldBe true
        val close = root.parts[2] as BlockPart.Field
        close.field.text shouldBe ")"
        close.field.range shouldBe TextRange(4, 5)
    }
    "eachChildGetsItsOwnSingleChildSlot" {
        val root = project()
        val slot = (root.parts[1] as BlockPart.Slot).slot
        slot.children.size shouldBe 1
        slot.range shouldBe TextRange(2, 4)
        (!slot.multiple) shouldBe true
        slot.category shouldBe SlotCategory.OPAQUE
    }
    "aHandledChildIsProjectedByItsMapping" {
        val root = project(mapper = TestMapping(handles = setOf(call, literal)))
        val child = (root.parts[1] as BlockPart.Slot).slot.children.single()
        child.kind shouldBe literal
        child.fields.single().text shouldBe "42"
    }
    "anUnhandledChildCollapsesIntoOneEditableField" {
        val child = (project().parts[1] as BlockPart.Slot).slot.children.single()
        child.kind shouldBe literal
        child.parts.size shouldBe 1
        val field = child.fields.single()
        field.text shouldBe "42"
        field.range shouldBe TextRange(2, 4)
        (field.editable) shouldBe true
    }
    "aChildlessNodeBecomesOneEditableField" {
        val root = project(parsed = parsed(DomNode(literal, TextRange(0, 5), source)))
        root.parts.size shouldBe 1
        root.fields.single().text shouldBe "f(42)"
        (root.fields.single().editable) shouldBe true
    }
    "aLanguageWithoutAMappingStillProjectsEveryNodeAsOpaque" {
        val root = BlockProjector(registrations(), null).project(parsed(), kotlin).root
        root.parts.size shouldBe 1
        root.fields.single().text shouldBe "f(42)"
    }
    "theTreeVersionMirrorsTheDocumentVersion" {
        BlockProjector(registrations(TestMapping()), null).project(parsed(version = 7L), kotlin).version shouldBe 7L
    }
    "projectionIsDeterministicIncludingIds" {
        val first = BlockProjector(registrations(TestMapping()), null).project(parsed(), kotlin).root
        val second = BlockProjector(registrations(TestMapping()), null).project(parsed(), kotlin).root
        idsOf(second) shouldBe idsOf(first)
        idsOf(first) shouldBe listOf("Call", "Call/Literal#0")
    }
    "everyIdIsUnique" {
        val ids = idsOf(project())
        ids.toSet().size shouldBe ids.size
    }
    "anOracleRefinesTheProducedKind" {
        val oracle = ValueKindOracle { ValueKind.NUMBER }
        project(oracle = oracle).valueKind shouldBe ValueKind.NUMBER
    }
    "withoutARefiningOracleTheKindClaimsNothing" {
        project().valueKind shouldBe ValueKind.UNKNOWN
        ValueKindOracle { null }.valueKindOf(project()) shouldBe null
    }
    "aSlotTakesItsKindFromTheContentItHolds" {
        val root = project(oracle = ValueKindOracle { ValueKind.STRING })
        (root.parts[1] as BlockPart.Slot).slot.valueKind shouldBe ValueKind.STRING
    }
    "aBlockCarriesTheCategoryItsMappingDeclares" {
        val mapper = object : BlockMapping {
            override val languages: Set<LanguageId> = setOf(kotlin)
            override val handles: Set<NodeKind> = setOf(call)
            override val categories: Map<NodeKind, SlotCategory> = mapOf(call to SlotCategory.DECLARATION)
            override val layout: LayoutPolicy = LayoutPolicy.NONE
        }
        project(mapper = mapper).category shouldBe SlotCategory.DECLARATION
    }
    "aKindTheMappingDoesNotHandleIsOpaque" {
        val child = (project().parts[1] as BlockPart.Slot).slot.children.single()
        child.category shouldBe SlotCategory.OPAQUE
    }
    "aHandledKindWithoutADeclaredCategoryIsNotGuessed" {
        val mapper = object : BlockMapping {
            override val languages: Set<LanguageId> = setOf(kotlin)
            override val handles: Set<NodeKind> = setOf(call)
            override val categories: Map<NodeKind, SlotCategory> = emptyMap()
            override val layout: LayoutPolicy = LayoutPolicy.NONE
        }
        shouldThrow<IllegalStateException> { project(mapper = mapper) }
    }
    "twoMappingsForOneLanguageFailResolutionInsteadOfTheFirstWinning" {
        val point = registrations(TestMapping(), TestMapping())
        val error = shouldThrow<IllegalStateException> {
            BlockProjector(point, null).project(parsed(), kotlin)
        }
        (error.message.orEmpty().contains(kotlin.id)) shouldBe true
    }
    "idsFollowTheParsePathAndNotTheOffsets" {
        val other = ParsedFile("f(99)", 1L, DomNode(call, TextRange(0, 5), "f(99)", listOf(DomNode(literal, TextRange(2, 4), "f(99)"))))
        val first = BlockProjector(registrations(TestMapping()), null).project(parsed(), kotlin).root
        val second = BlockProjector(registrations(TestMapping()), null).project(other, kotlin).root
        idsOf(second) shouldBe idsOf(first)
    }
    "reusingThePreviousTreeMatchesAFullProjection" {
        val projector = BlockProjector(registrations(TestMapping()), null)
        val first = projector.project(twoCallSource("99", version = 1L), kotlin)
        val incremental = projector.project(twoCallSource("43"), kotlin, first)
        val full = projector.project(twoCallSource("43"), kotlin)
        incremental.version shouldBe 2L
        shape(incremental.root) shouldBe shape(full.root)
    }
    "anUnchangedSubtreeIsReusedAsTheSameInstance" {
        val projector = BlockProjector(registrations(TestMapping()), null)
        val first = projector.project(twoCallSource("99", version = 1L), kotlin)
        val incremental = projector.project(twoCallSource("43"), kotlin, first)
        val before = childrenOf(first.root)
        val after = childrenOf(incremental.root)
        after[0] shouldBeSameInstanceAs before[0]
        after[1] shouldNotBeSameInstanceAs before[1]
        after[1].fields.single().text shouldBe "43"
    }
    "aVersionGapFallsBackToAFullProjection" {
        val projector = BlockProjector(registrations(TestMapping()), null)
        val first = projector.project(twoCallSource("99", version = 1L), kotlin)
        val gapped = ParsedFile(twoCallSource("43").text(), 4L, twoCallSource("43").root)
        val projected = projector.project(gapped, kotlin, first)
        childrenOf(projected.root)[0] shouldNotBeSameInstanceAs childrenOf(first.root)[0]
        shape(projected.root) shouldBe shape(projector.project(gapped, kotlin).root)
    }
    "theRootIsTheBlockTheMappingProjects" {
        val root = project()
        root.kind shouldBe call
        root.range shouldBe TextRange(0, 5)
        root.id shouldBe BlockRef(root.id).id
    }

    "adjacentChildrenCarveNoChromeBetweenThem" {
        val text = "abcd"
        val root = DomNode(
            call,
            TextRange(0, 4),
            text,
            listOf(
                DomNode(literal, TextRange(0, 2), text),
                DomNode(literal, TextRange(2, 4), text),
            ),
        )

        val projected = project(parsed = ParsedFile(text, 1L, root))

        (projected.parts.filterIsInstance<BlockPart.Field>().all { it.field.editable }) shouldBe true
    }

    "aZeroLengthErrorChildIsNotProjected" {
        val text = "(a)"
        val root = DomNode(
            call,
            TextRange(0, 3),
            text,
            listOf(
                DomNode(literal, TextRange(1, 2), text),
                DomNode(NodeKind.ERROR, TextRange(2, 2), text),
            ),
        )

        val projected = project(parsed = ParsedFile(text, 1L, root))

        projected.slots.flatMap { it.children }.map { it.kind } shouldBe listOf(literal)
    }

    "unhandledLeavesCarryTheirSyntacticRoles" {
        val text = "abcd"
        val root = DomNode(
            call,
            TextRange(0, 4),
            text,
            listOf(
                DomNode(NodeKind("x.identifier"), TextRange(0, 1), text),
                DomNode(NodeKind("x.type_identifier"), TextRange(1, 2), text),
                DomNode(NodeKind("x.branch"), TextRange(2, 4), text, listOf(DomNode(literal, TextRange(2, 3), text))),
            ),
        )

        val children = project(parsed = ParsedFile(text, 1L, root)).slots.flatMap { it.children }

        children.map { child -> child.fields.single().role } shouldBe listOf("name", "type", "code")
    }

    "aSlotCarriesItsOwnersNotationHole" {
        val mapper = object : BlockMapping {
            override val languages: Set<LanguageId> = setOf(kotlin)
            override val handles: Set<NodeKind> = setOf(call)
            override val categories: Map<NodeKind, SlotCategory> = mapOf(call to SlotCategory.EXPRESSION)
            override val layout: LayoutPolicy = LayoutPolicy.NONE
            override fun notation(kind: NodeKind): KindNotation? =
                if (kind == call) KindNotation("arg") else null
        }

        (project(mapper = mapper).parts[1] as BlockPart.Slot).slot.expects shouldBe "arg"
    }
})
