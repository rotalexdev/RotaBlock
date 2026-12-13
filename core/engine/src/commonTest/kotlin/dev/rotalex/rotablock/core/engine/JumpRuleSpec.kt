package dev.rotalex.rotablock.core.engine

import dev.rotalex.rotablock.core.block.BlockEdit
import dev.rotalex.rotablock.core.block.BlockField
import dev.rotalex.rotablock.core.block.BlockId
import dev.rotalex.rotablock.core.block.BlockMapping
import dev.rotalex.rotablock.core.block.BlockNode
import dev.rotalex.rotablock.core.block.BlockPart
import dev.rotalex.rotablock.core.block.BlockRef
import dev.rotalex.rotablock.core.block.BlockSlot
import dev.rotalex.rotablock.core.block.BlockTemplate
import dev.rotalex.rotablock.core.block.BlockTree
import dev.rotalex.rotablock.core.block.LayoutPolicy
import dev.rotalex.rotablock.core.block.SlotCategory
import dev.rotalex.rotablock.core.block.SlotRef
import dev.rotalex.rotablock.core.block.ValueKind
import dev.rotalex.rotablock.core.language.DocumentEdit
import dev.rotalex.rotablock.core.language.ExtensionPoint
import dev.rotalex.rotablock.core.language.LanguageId
import dev.rotalex.rotablock.core.language.NodeKind
import dev.rotalex.rotablock.core.language.TextRange
import io.kotest.core.spec.style.StringSpec
import io.kotest.matchers.shouldBe

class JumpRuleSpec : StringSpec() {
    private val language = LanguageId("jumps")
    private val exprKind = NodeKind("call")
    private val jumpKind = NodeKind("jump")

    private fun statement(id: String, kind: NodeKind, range: TextRange, text: String, jump: Boolean = false): BlockNode =
        BlockNode(
            BlockId(id),
            kind,
            SlotCategory.STATEMENT,
            null,
            range,
            listOf(BlockPart.Field(BlockField(role = "text", text = text, editable = true, range = range))),
            jump = jump,
        )

    private fun body(id: String, children: List<BlockNode>, range: TextRange): BlockNode =
        BlockNode(
            BlockId(id),
            NodeKind("body"),
            SlotCategory.STATEMENT,
            null,
            range,
            listOf(
                BlockPart.Slot(
                    BlockSlot(
                        category = SlotCategory.STATEMENT,
                        children = children,
                        multiple = true,
                        range = range,
                        valueKind = ValueKind.UNKNOWN,
                    ),
                ),
            ),
        )

    private val a = statement("a", exprKind, TextRange(0, 4), "a();")
    private val ret = statement("ret", jumpKind, TextRange(5, 12), "return;", jump = true)
    private val x = statement("x", exprKind, TextRange(15, 19), "x();")
    private val holder = body("holder", listOf(x), TextRange(13, 21))
    private val tree = BlockTree(body("body", listOf(a, ret), TextRange(0, 12)), 1L, language)
    private val onlyA = BlockTree(body("body", listOf(a), TextRange(0, 4)), 1L, language)
    private val nested = BlockTree(body("body", listOf(a, ret, holder), TextRange(0, 21)), 1L, language)

    private val mapping = object : BlockMapping {
        override val languages: Set<LanguageId> = setOf(language)
        override val handles: Set<NodeKind> = setOf(exprKind, jumpKind)
        override val categories: Map<NodeKind, SlotCategory> = mapOf(
            exprKind to SlotCategory.STATEMENT,
            jumpKind to SlotCategory.STATEMENT,
        )
        override val layout: LayoutPolicy = LayoutPolicy.NONE

        override fun isJump(kind: NodeKind): Boolean = kind == jumpKind
    }
    private val point = ExtensionPoint<BlockMapping>("test.jumps").apply { register(mapping) }
    private val compiler = EditCompiler(point)
    private val entry = BlockTemplate("entry", exprKind, "b();", "")
    private val jumpTemplate = BlockTemplate("ret", jumpKind, "return;", "")

    init {
        "appendingAnOrdinaryTemplateAfterATrailingJumpYieldsNoEdit" {
            (compiler.compile(BlockEdit.InsertTemplate(SlotRef(BlockRef(BlockId("body")), 0, 2), entry), tree).isEmpty()) shouldBe true
        }
        "insertingAJumpTemplateBeforeTheLastChildYieldsNoEdit" {
            (compiler.compile(BlockEdit.InsertTemplate(SlotRef(BlockRef(BlockId("body")), 0, 1), jumpTemplate), tree).isEmpty()) shouldBe true
        }
        "appendingAJumpTemplateAfterAnOrdinaryStatementWorks" {
            compiler.compile(BlockEdit.InsertTemplate(SlotRef(BlockRef(BlockId("body")), 0, 1), jumpTemplate), onlyA) shouldBe
                listOf(DocumentEdit(4, 0, "return;"))
        }
        "insertingAnOrdinaryTemplateBeforeAJumpWorks" {
            compiler.compile(BlockEdit.InsertTemplate(SlotRef(BlockRef(BlockId("body")), 0, 1), entry), tree) shouldBe
                listOf(DocumentEdit(5, 0, "b();"))
        }
        "movingAJumpToTheFrontYieldsNoEdit" {
            (compiler.compile(BlockEdit.Move(BlockRef(BlockId("ret")), SlotRef(BlockRef(BlockId("body")), 0, 0)), tree).isEmpty()) shouldBe true
        }
        "movingAnOrdinaryStatementAfterATrailingJumpYieldsNoEdit" {
            (compiler.compile(BlockEdit.Move(BlockRef(BlockId("a")), SlotRef(BlockRef(BlockId("body")), 0, 2)), tree).isEmpty()) shouldBe true
        }
        "duplicatingATrailingJumpYieldsNoEdit" {
            (compiler.compile(BlockEdit.Duplicate(BlockRef(BlockId("ret"))), tree).isEmpty()) shouldBe true
        }
        "movingAJumpToTheEndOfAnotherListWorks" {
            compiler.compile(
                BlockEdit.Move(BlockRef(BlockId("ret")), SlotRef(BlockRef(BlockId("holder")), 0, 1)),
                nested,
            ) shouldBe listOf(DocumentEdit(19, 0, "return;"), DocumentEdit(5, 7, ""))
        }
    }
}
