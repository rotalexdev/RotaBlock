package dev.rotalex.rotablock.core.block

import dev.rotalex.rotablock.core.language.DomNode
import dev.rotalex.rotablock.core.language.LanguageId
import dev.rotalex.rotablock.core.language.NodeKind
import dev.rotalex.rotablock.core.language.TextRange
import io.kotest.core.spec.style.StringSpec
import io.kotest.matchers.shouldBe
import io.kotest.matchers.types.shouldBeSameInstanceAs
import io.kotest.assertions.throwables.shouldThrow

class BlockTreeSpec : StringSpec({
    val language = LanguageId("test")

    val source = "a(b)c"

    fun leaf(id: String, start: Int, end: Int) = BlockNode(
        id = BlockId(id),
        kind = NodeKind("Leaf"),
        category = SlotCategory.EXPRESSION,
        anchor = DomNode(NodeKind("Leaf"), TextRange(start, end), source),
        range = TextRange(start, end),
        parts = emptyList(),
    )

    fun wrapping(rootRange: TextRange, child: BlockNode) = BlockNode(
        id = BlockId("root"),
        kind = NodeKind.ROOT,
        category = SlotCategory.STATEMENT,
        anchor = DomNode(NodeKind.ROOT, rootRange, source),
        range = rootRange,
        parts = listOf(BlockPart.Slot(BlockSlot(SlotCategory.STATEMENT, listOf(child), true, null, ValueKind.UNKNOWN))),
    )
    "exposesItsRootAndVersion" {
        val root = leaf("root", 0, 5)
        val tree = BlockTree(root, 9L, language)
        tree.root shouldBeSameInstanceAs root
        tree.version shouldBe 9L
    }
    "findsABlockById" {
        val child = leaf("inner", 1, 4)
        val tree = BlockTree(wrapping(TextRange(0, 5), child), 1L, language)
        tree.block(BlockId("inner")) shouldBeSameInstanceAs child
    }
    "findsNestedBlocksAtAnyDepth" {
        val deepest = leaf("deep", 2, 3)
        val middle = BlockNode(
            id = BlockId("middle"),
            kind = NodeKind("Middle"),
            category = SlotCategory.EXPRESSION,
            anchor = DomNode(NodeKind("Middle"), TextRange(1, 4), source),
            range = TextRange(1, 4),
            parts = listOf(BlockPart.Slot(BlockSlot(SlotCategory.OPAQUE, listOf(deepest), false, null, ValueKind.UNKNOWN))),
        )
        val tree = BlockTree(wrapping(TextRange(0, 5), middle), 1L, language)
        tree.block(BlockId("middle")) shouldBeSameInstanceAs middle
        tree.block(BlockId("deep")) shouldBeSameInstanceAs deepest
    }
    "anUnknownIdResolvesToNothing" {
        BlockTree(leaf("root", 0, 5), 1L, language).block(BlockId("absent")) shouldBe null
    }
    "blockAtReturnsTheDeepestContainingBlock" {
        val child = leaf("inner", 1, 4)
        val tree = BlockTree(wrapping(TextRange(0, 5), child), 1L, language)
        tree.blockAt(2) shouldBeSameInstanceAs child
        tree.blockAt(0) shouldBeSameInstanceAs tree.root
    }
    "blockAtReturnsNothingOutsideTheRoot" {
        BlockTree(leaf("root", 0, 3), 1L, language).blockAt(3) shouldBe null
    }
    "rejectsDuplicateBlockIds" {
        val first = leaf("same", 1, 2)
        val second = leaf("same", 3, 4)
        val root = BlockNode(
            id = BlockId("root"),
            kind = NodeKind.ROOT,
            category = SlotCategory.STATEMENT,
            anchor = DomNode(NodeKind.ROOT, TextRange(0, 5), source),
            range = TextRange(0, 5),
            parts = listOf(
                BlockPart.Slot(BlockSlot(SlotCategory.STATEMENT, listOf(first), true, null, ValueKind.UNKNOWN)),
                BlockPart.Slot(BlockSlot(SlotCategory.STATEMENT, listOf(second), true, null, ValueKind.UNKNOWN)),
            ),
        )
        shouldThrow<IllegalArgumentException> { BlockTree(root, 1L, language) }
    }
})
