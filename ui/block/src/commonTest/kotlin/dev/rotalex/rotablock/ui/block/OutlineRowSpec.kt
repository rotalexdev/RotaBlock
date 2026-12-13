package dev.rotalex.rotablock.ui.block

import dev.rotalex.rotablock.core.block.BlockPart
import dev.rotalex.rotablock.core.block.SlotCategory
import io.kotest.core.spec.style.StringSpec
import io.kotest.matchers.shouldBe

class OutlineRowSpec : StringSpec({
    "theOutlineListsTheBlocksBelowTheRoot" {
        val first = leaf("a", id = "a")
        val second = leaf("b", id = "b")

        val rows = outlineRows(treeOf(listOf(first, second)).root)

        rows.map { it.block } shouldBe listOf(first, second)
        (rows.all { it.children.isEmpty() }) shouldBe true
    }
    "aRowCountsItsWholeSubtree" {
        val rows = outlineRows(treeOf(listOf(owner("statement", listOf(leaf("a", id = "a"), leaf("b", id = "b"))))).root)

        rows.single().descendantCount shouldBe 3
    }
    "nestedRowsFollowTheirOwner" {
        val nested = leaf("nested", id = "nested")
        val rows = outlineRows(treeOf(listOf(owner("outer", listOf(owner("inner", listOf(nested)))))).root)

        val outer = rows.single()
        val inner = outer.children.single()
        inner.children.map { it.block } shouldBe listOf(nested)
        outer.descendantCount shouldBe 3
        inner.descendantCount shouldBe 2
    }
    "aLabelPrefersTheBlocksOwnLabel" {
        val block = withParts(
            id = "labelled",
            parts = listOf(BlockPart.Field(field("visible text"))),
            label = "own label",
        )

        displayLabel(block) shouldBe "own label"
    }
    "aLabelFallsBackToEditableText" {
        val block = withParts(
            id = "editable",
            parts = listOf(
                BlockPart.Field(field("syntax", editable = false)),
                BlockPart.Field(field("editable text")),
            ),
        )

        displayLabel(block) shouldBe "editable text"
    }
    "aLabelFallsBackToTheKind" {
        val block = withParts(
            id = "bare",
            parts = listOf(BlockPart.Slot(slotOf(SlotCategory.STATEMENT, emptyList()))),
            kind = "json.member",
        )

        displayLabel(block) shouldBe "member"
    }
    "aLongLabelIsCutToTwentyFourCharacters" {
        val block = withParts(id = "long", parts = listOf(BlockPart.Field(field("a".repeat(30)))))

        displayLabel(block) shouldBe "a".repeat(24) + "…"
    }
    "anEmptyDocumentHasNoRows" {
        (outlineRows(treeOf(emptyList()).root).isEmpty()) shouldBe true
    }
})
