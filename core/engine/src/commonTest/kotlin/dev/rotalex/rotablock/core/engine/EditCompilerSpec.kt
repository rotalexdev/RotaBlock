package dev.rotalex.rotablock.core.engine

import dev.rotalex.rotablock.core.block.BlockEdit
import dev.rotalex.rotablock.core.block.BlockField
import dev.rotalex.rotablock.core.block.BlockId
import dev.rotalex.rotablock.core.block.BlockMapping
import dev.rotalex.rotablock.core.block.BlockNode
import dev.rotalex.rotablock.core.block.BlockPart
import dev.rotalex.rotablock.core.block.BlockProjectionService
import dev.rotalex.rotablock.core.block.BlockRef
import dev.rotalex.rotablock.core.block.BlockSlot
import dev.rotalex.rotablock.core.block.BlockTemplate
import dev.rotalex.rotablock.core.block.BlockTree
import dev.rotalex.rotablock.core.block.IndentStyle
import dev.rotalex.rotablock.core.block.LayoutContext
import dev.rotalex.rotablock.core.block.LayoutPolicy
import dev.rotalex.rotablock.core.block.SeparatorStyle
import dev.rotalex.rotablock.core.block.SlotCategory
import dev.rotalex.rotablock.core.block.SlotRef
import dev.rotalex.rotablock.core.block.ValueKind
import dev.rotalex.rotablock.core.language.DocumentEdit
import dev.rotalex.rotablock.core.language.ExtensionPoint
import dev.rotalex.rotablock.core.language.LanguageId
import dev.rotalex.rotablock.core.language.NodeKind
import dev.rotalex.rotablock.core.language.TextRange
import dev.rotalex.rotablock.core.testkit.EditCompilerConformance
import io.kotest.matchers.shouldBe
import io.kotest.assertions.throwables.shouldThrow

class EditCompilerSpec : EditCompilerConformance() {
    private val language = LanguageId("commas")
    private val element = NodeKind("element")
    private val one = field("one", "1", TextRange(1, 2))
    private val two = field("two", "2", TextRange(4, 5))
    private val tree = BlockTree(
        BlockNode(
            BlockId("array"),
            NodeKind("array"),
            SlotCategory.EXPRESSION,
            null,
            TextRange(0, 6),
            listOf(
                BlockPart.Field(BlockField.chrome("open", "[")),
                BlockPart.Slot(
                    BlockSlot(
                        SlotCategory.EXPRESSION,
                        listOf(one, two),
                        multiple = true,
                        range = TextRange(1, 5),
                        valueKind = ValueKind.NUMBER,
                    ),
                ),
                BlockPart.Field(BlockField.chrome("close", "]")),
            ),
        ),
        1L,
        language,
    )
    private val mapping = object : BlockMapping {
        override val languages: Set<LanguageId> = setOf(language)
        override val handles: Set<NodeKind> = setOf(element)
        override val categories: Map<NodeKind, SlotCategory> = mapOf(element to SlotCategory.EXPRESSION)
        override val layout: LayoutPolicy = CommaLayout
    }
    private val point = ExtensionPoint<BlockMapping>("test.mappings").apply { register(mapping) }
    private val compiler = EditCompiler(point)



    override fun service(): BlockProjectionService = EngineProjectionService(point)

    override fun scenario(): EditScenario = EditScenario(
        text = "[1, 2]",
        tree = tree,
        edits = listOf(
            BlockEdit.SetField(BlockRef(BlockId("one")), 0, "3"),
            BlockEdit.Delete(BlockRef(BlockId("one"))),
            BlockEdit.Delete(BlockRef(BlockId("two"))),
            BlockEdit.Wrap(BlockRef(BlockId("two")), BlockTemplate("group", NodeKind("group"), "(", ")")),
            BlockEdit.Move(BlockRef(BlockId("one")), SlotRef(BlockRef(BlockId("array")), 0, 2)),
            BlockEdit.InsertTemplate(SlotRef(BlockRef(BlockId("array")), 0, 2), BlockTemplate("nine", element, "9", "")),
            BlockEdit.ReplaceWithText(SlotRef(BlockRef(BlockId("array")), 0, 2), "9"),
            BlockEdit.Duplicate(BlockRef(BlockId("one"))),
        ),
    )













































    private fun emptyTree(): BlockTree = BlockTree(
        BlockNode(
            BlockId("array"),
            NodeKind("array"),
            SlotCategory.EXPRESSION,
            null,
            TextRange(0, 2),
            listOf(
                BlockPart.Field(BlockField.chrome("open", "[")),
                BlockPart.Slot(
                    BlockSlot(
                        SlotCategory.EXPRESSION,
                        emptyList(),
                        multiple = true,
                        range = TextRange(1, 1),
                        valueKind = ValueKind.UNKNOWN,
                    ),
                ),
                BlockPart.Field(BlockField.chrome("close", "]")),
            ),
        ),
        1L,
        language,
    )

    private fun field(id: String, text: String, range: TextRange): BlockNode = BlockNode(
        BlockId(id),
        element,
        SlotCategory.EXPRESSION,
        null,
        range,
        listOf(BlockPart.Field(BlockField("text", text, true, range))),
    )





    private object CommaLayout : LayoutPolicy {
        override val separator: SeparatorStyle = SeparatorStyle.Comma
        override val trailingSeparator: Boolean = false
        override val indent: IndentStyle = IndentStyle.None

        override fun onDelete(elementRange: TextRange, context: LayoutContext): List<DocumentEdit> {
            val next = context.next
            val previous = context.previous
            return when {
                next != null -> listOf(DocumentEdit(elementRange.end, next.start - elementRange.end, ""))
                previous != null -> listOf(DocumentEdit(previous.end, elementRange.start - previous.end, ""))
                else -> emptyList()
            }
        }

        override fun onInsert(offset: Int, elementText: String, context: LayoutContext): List<DocumentEdit> = when {
            context.next != null -> listOf(DocumentEdit(offset + elementText.length, 0, ", "))
            context.previous != null -> listOf(DocumentEdit(offset, 0, ", "))
            else -> emptyList()
        }

        override fun onSplit(elementRange: TextRange, offset: Int, context: LayoutContext): List<DocumentEdit> =
            if (offset == elementRange.end) listOf(DocumentEdit(offset, 0, ", ")) else emptyList()
    }

    init {
        "aConflictingMappingRegistrationFailsCompilation" {
        val conflicting = ExtensionPoint<BlockMapping>("test.conflicting").apply {
            register(mapping)
            register(mapping)
        }
        shouldThrow<IllegalStateException> {
            EditCompiler(conflicting).compile(BlockEdit.SetField(BlockRef(BlockId("one")), 0, "3"), tree)
        }
        }
        "aFieldEditReplacesTheAddressedFieldRange" {
        compiler.compile(BlockEdit.SetField(BlockRef(BlockId("one")), 0, "3"), tree) shouldBe listOf(DocumentEdit(1, 1, "3"))
        }
        "aFieldIndexThatIsNotEditableYieldsNoEdit" {
        (compiler.compile(BlockEdit.SetField(BlockRef(BlockId("array")), 0, "x"), tree).isEmpty()) shouldBe true
        (compiler.compile(BlockEdit.SetField(BlockRef(BlockId("one")), 7, "x"), tree).isEmpty()) shouldBe true
        }
        "deletingTheFirstElementTakesItsTrailingSeparator" {
        compiler.compile(BlockEdit.Delete(BlockRef(BlockId("one"))), tree) shouldBe listOf(DocumentEdit(1, 3, ""))
        }
        "deletingTheLastElementTakesThePrecedingSeparator" {
        compiler.compile(BlockEdit.Delete(BlockRef(BlockId("two"))), tree) shouldBe listOf(DocumentEdit(2, 3, ""))
        }
        "theRootCannotBeDeleted" {
        (compiler.compile(BlockEdit.Delete(BlockRef(BlockId("array"))), tree).isEmpty()) shouldBe true
        }
        "anInsertIntoAnEmptySlotCarriesNoSeparator" {
        EditCompiler(point).compile(
                BlockEdit.InsertTemplate(SlotRef(BlockRef(BlockId("array")), 0, 0), BlockTemplate("nine", element, "9", "")),
                emptyTree(),
            ) shouldBe listOf(DocumentEdit(1, 0, "9"))
        }
        "anAppendPlacesTheSeparatorBeforeTheElement" {
        compiler.compile(
                BlockEdit.InsertTemplate(SlotRef(BlockRef(BlockId("array")), 0, 2), BlockTemplate("nine", element, "9", "")),
                tree,
            ) shouldBe listOf(DocumentEdit(5, 0, ", 9"))
        }
        "anInsertBeforeAnElementPlacesTheSeparatorAfterIt" {
        compiler.compile(
                BlockEdit.InsertTemplate(SlotRef(BlockRef(BlockId("array")), 0, 0), BlockTemplate("nine", element, "9", "")),
                tree,
            ) shouldBe listOf(DocumentEdit(1, 0, "9, "))
        }
        "aSiblingInsertedBetweenTwoElementsIsSeparatedAfterIt" {
        compiler.compile(
                BlockEdit.InsertTemplate(SlotRef(BlockRef(BlockId("array")), 0, 1), BlockTemplate("nine", element, "9", "")),
                tree,
            ) shouldBe listOf(DocumentEdit(4, 0, "9, "))
        }
        "aTextReplacementInsideASlotAddressesTheChildItReplaces" {
        compiler.compile(BlockEdit.ReplaceWithText(SlotRef(BlockRef(BlockId("array")), 0, 1), "9"), tree) shouldBe listOf(DocumentEdit(4, 1, "9"))
        }
        "duplicatingTheFirstElementInsertsItsCopyBeforeTheExistingSeparator" {
        compiler.compile(BlockEdit.Duplicate(BlockRef(BlockId("one"))), tree) shouldBe listOf(DocumentEdit(4, 0, "1, "))
        }
        "duplicatingTheLastElementAppendsItsCopyAfterASeparator" {
        compiler.compile(BlockEdit.Duplicate(BlockRef(BlockId("two"))), tree) shouldBe listOf(DocumentEdit(5, 0, ", 2"))
        }
        "duplicatingAnUnknownBlockYieldsNoEdit" {
        (compiler.compile(BlockEdit.Duplicate(BlockRef(BlockId("missing"))), tree).isEmpty()) shouldBe true
        }
        "wrappingReplacesTheBlockWithItsWrappedText" {
        compiler.compile(
                BlockEdit.Wrap(BlockRef(BlockId("two")), BlockTemplate("group", NodeKind("group"), "(", ")")),
                tree,
            ) shouldBe listOf(DocumentEdit(4, 1, "(2)"))
        }
        "deletingARangeTakesItsSpanAndItsSeparator" {
        compiler.compile(BlockEdit.DeleteRange(BlockRef(BlockId("one")), 2), tree) shouldBe listOf(DocumentEdit(1, 4, ""))
        }
        "wrappingARangeReplacesItsSpan" {
        compiler.compile(
                BlockEdit.WrapRange(BlockRef(BlockId("one")), 2, BlockTemplate("group", NodeKind("group"), "(", ")")),
                tree,
                "[1, 2]",
            ) shouldBe listOf(DocumentEdit(1, 4, "(1, 2)"))
        }
        "movingARangeBeforeItselfYieldsNoEdit" {
        (compiler.compile(
                BlockEdit.MoveRange(BlockRef(BlockId("one")), 2, SlotRef(BlockRef(BlockId("array")), 0, 0)),
                tree,
            ).isEmpty()) shouldBe true
        }
        "aRangePastTheEndIsClampedToTheSlot" {
        compiler.compile(
                BlockEdit.WrapRange(BlockRef(BlockId("one")), 9, BlockTemplate("group", NodeKind("group"), "(", ")")),
                tree,
                "[1, 2]",
            ) shouldBe listOf(DocumentEdit(1, 4, "(1, 2)"))
        }
        "movingTheFirstElementAfterTheLastYieldsTwoDisjointEdits" {
        compiler.compile(BlockEdit.Move(BlockRef(BlockId("one")), SlotRef(BlockRef(BlockId("array")), 0, 2)), tree) shouldBe listOf(DocumentEdit(5, 0, ", 1"), DocumentEdit(1, 3, ""))
        }
        "movingAnElementWhereItAlreadyIsYieldsNoEdit" {
        (compiler.compile(BlockEdit.Move(BlockRef(BlockId("one")), SlotRef(BlockRef(BlockId("array")), 0, 0)), tree).isEmpty()) shouldBe true
        (compiler.compile(BlockEdit.Move(BlockRef(BlockId("one")), SlotRef(BlockRef(BlockId("array")), 0, 1)), tree).isEmpty()) shouldBe true
        }
        "aSlotThatDoesNotExistYieldsNoEdit" {
        (compiler.compile(
                BlockEdit.InsertTemplate(SlotRef(BlockRef(BlockId("array")), 4, 0), BlockTemplate("nine", element, "9", "")),
                tree,
            ).isEmpty()) shouldBe true
        (compiler.compile(
                BlockEdit.InsertTemplate(SlotRef(BlockRef(BlockId("one")), 0, 0), BlockTemplate("nine", element, "9", "")),
                tree,
            ).isEmpty()) shouldBe true
        }
        "aTreeWithoutAMappingUsesTheNaiveLayout" {
        val naive = EditCompiler(ExtensionPoint<BlockMapping>("test.empty"))
        naive.compile(BlockEdit.Delete(BlockRef(BlockId("one"))), tree) shouldBe listOf(DocumentEdit(1, 1, ""))
        }
        "aLayoutPolicyMaySplitAnElementAtTheCaret" {
        val split = compiler.split(BlockId("one"), 2, tree)

        split shouldBe listOf(DocumentEdit(2, 0, ", "))
        }
        "aPolicyThatDoesNotSplitLeavesTheElementWhole" {
        val split = compiler.split(BlockId("one"), 1, tree)

        split shouldBe emptyList()
        }
    "replacingTextAtTheSlotEndAppendsWithASeparator" {
        compiler.compile(
            BlockEdit.ReplaceWithText(SlotRef(BlockRef(BlockId("array")), 0, 2), "9"),
            tree,
        ) shouldBe listOf(DocumentEdit(5, 0, ", 9"))
    }

    "deletingANestedBlockCompilesItsRemoval" {
        val nestedTree = BlockTree(
            BlockNode(
                BlockId("array"),
                NodeKind("array"),
                SlotCategory.EXPRESSION,
                null,
                TextRange(0, 3),
                listOf(
                    BlockPart.Field(BlockField.chrome("open", "[")),
                    BlockPart.Slot(
                        BlockSlot(
                            SlotCategory.EXPRESSION,
                            listOf(
                                BlockNode(
                                    BlockId("nested"),
                                    NodeKind("wrap"),
                                    SlotCategory.EXPRESSION,
                                    null,
                                    TextRange(1, 2),
                                    listOf(
                                        BlockPart.Slot(
                                            BlockSlot(
                                                SlotCategory.EXPRESSION,
                                                listOf(field("inner", "1", TextRange(1, 2))),
                                                multiple = true,
                                                range = TextRange(1, 2),
                                                valueKind = ValueKind.NUMBER,
                                            ),
                                        ),
                                    ),
                                ),
                            ),
                            multiple = true,
                            range = TextRange(1, 2),
                            valueKind = ValueKind.UNKNOWN,
                        ),
                    ),
                    BlockPart.Field(BlockField.chrome("close", "]")),
                ),
            ),
            1L,
            language,
        )

        compiler.compile(BlockEdit.Delete(BlockRef(BlockId("inner"))), nestedTree) shouldBe
            listOf(DocumentEdit(1, 1, ""))
    }

    "insertingIntoAnEmptySingleSlotUsesItsNeighbours" {
        val spaced = BlockTree(
            BlockNode(
                BlockId("array"),
                NodeKind("array"),
                SlotCategory.EXPRESSION,
                null,
                TextRange(0, 8),
                listOf(
                    BlockPart.Field(BlockField.chrome("open", "[")),
                    BlockPart.Slot(
                        BlockSlot(
                            SlotCategory.EXPRESSION,
                            listOf(field("one", "1", TextRange(1, 2))),
                            multiple = true,
                            range = TextRange(1, 2),
                            valueKind = ValueKind.NUMBER,
                        ),
                    ),
                    BlockPart.Field(BlockField.chrome("comma", ", ")),
                    BlockPart.Slot(
                        BlockSlot(
                            SlotCategory.EXPRESSION,
                            emptyList(),
                            multiple = false,
                            range = TextRange(4, 4),
                            valueKind = ValueKind.UNKNOWN,
                        ),
                    ),
                    BlockPart.Field(BlockField.chrome("comma", ", ")),
                    BlockPart.Slot(
                        BlockSlot(
                            SlotCategory.EXPRESSION,
                            listOf(field("two", "2", TextRange(6, 7))),
                            multiple = true,
                            range = TextRange(6, 7),
                            valueKind = ValueKind.NUMBER,
                        ),
                    ),
                    BlockPart.Field(BlockField.chrome("close", "]")),
                ),
            ),
            1L,
            language,
        )

        compiler.compile(
            BlockEdit.InsertTemplate(
                SlotRef(BlockRef(BlockId("array")), 1, 0),
                BlockTemplate("nine", element, "9", ""),
            ),
            spaced,
        ) shouldBe listOf(DocumentEdit(4, 0, "9, "))
    }

    "duplicatingInTheSecondSlotStaysInThatSlot" {
        val layered = BlockTree(
            BlockNode(
                BlockId("array"),
                NodeKind("array"),
                SlotCategory.EXPRESSION,
                null,
                TextRange(0, 9),
                listOf(
                    BlockPart.Field(BlockField.chrome("open", "[")),
                    BlockPart.Slot(
                        BlockSlot(
                            SlotCategory.EXPRESSION,
                            listOf(field("a", "1", TextRange(1, 2))),
                            multiple = true,
                            range = TextRange(1, 2),
                            valueKind = ValueKind.NUMBER,
                        ),
                    ),
                    BlockPart.Field(BlockField.chrome("comma", ", ")),
                    BlockPart.Slot(
                        BlockSlot(
                            SlotCategory.EXPRESSION,
                            listOf(field("b", "2", TextRange(4, 5)), field("c", "3", TextRange(7, 8))),
                            multiple = true,
                            range = TextRange(4, 8),
                            valueKind = ValueKind.NUMBER,
                        ),
                    ),
                    BlockPart.Field(BlockField.chrome("close", "]")),
                ),
            ),
            1L,
            language,
        )

        compiler.compile(BlockEdit.Duplicate(BlockRef(BlockId("b"))), layered) shouldBe
            listOf(DocumentEdit(7, 0, "2, "))
    }

    "theServiceCompilesThroughTheEngine" {
        EngineProjectionService(point).compile(
            BlockEdit.SetField(BlockRef(BlockId("one")), 0, "3"),
            tree,
        ) shouldBe listOf(DocumentEdit(1, 1, "3"))
    }

    "wrappingTheWholeSlotTextIncludesItsSeparators" {
        val whole = BlockTree(
            BlockNode(
                BlockId("array"),
                NodeKind("array"),
                SlotCategory.EXPRESSION,
                null,
                TextRange(0, 3),
                listOf(
                    BlockPart.Slot(
                        BlockSlot(
                            SlotCategory.EXPRESSION,
                            listOf(field("one", "1", TextRange(0, 1)), field("two", "2", TextRange(2, 3))),
                            multiple = true,
                            range = TextRange(0, 3),
                            valueKind = ValueKind.NUMBER,
                        ),
                    ),
                ),
            ),
            1L,
            language,
        )

        EngineProjectionService(point).compile(
            BlockEdit.WrapRange(BlockRef(BlockId("one")), 2, BlockTemplate("group", NodeKind("group"), "(", ")")),
            whole,
            "1,2",
        ) shouldBe listOf(DocumentEdit(0, 3, "(1,2)"))
    }
    }
}
