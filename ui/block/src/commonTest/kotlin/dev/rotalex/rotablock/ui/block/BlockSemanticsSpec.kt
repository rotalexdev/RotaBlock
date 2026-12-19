package dev.rotalex.rotablock.ui.block

import androidx.compose.ui.geometry.Rect
import dev.rotalex.rotablock.core.block.BlockId
import dev.rotalex.rotablock.core.block.BlockPart
import dev.rotalex.rotablock.core.block.ValueKind
import io.kotest.core.spec.style.StringSpec
import io.kotest.matchers.shouldBe

class BlockSemanticsSpec : StringSpec({
    val layout = layoutBlocks(treeOf(listOf(leaf("a", "a"), leaf("b", "b"))), charSizer, testMetrics)

    val withGhost = layoutBlocks(treeOf(listOf(owner("o", emptyList()))), charSizer, testMetrics)
    "aBlockReadsItsCategory" {
        blockLabel(leaf("a")) shouldBe "expression block"
    }
    "aBlockWithAMappingLabelReadsItFirst" {
        blockLabel(leaf("a", label = "item")) shouldBe "item, expression block"
    }
    "aFieldReadsItsRole" {
        fieldLabel(field("abc")) shouldBe "text"
    }
    "everyBlockAndFieldBecomesANode" {
        val labels = semanticNodes(layout).map { node -> node.label }

        labels shouldBe listOf("expression block", "text", "expression block", "text")
    }
    "anEditableFieldFocusesAsAField" {
        val node = semanticNodes(layout).first { it.label == "text" }

        node.focus shouldBe BlockFocus.Field(BlockId("a"), 0)
    }
    "chromeIsNeverAFocusableField" {
        val node = semanticNodes(withGhost).first { it.label == "syntax" }

        node.focus shouldBe BlockFocus.Block(BlockId("o"))
    }
    "aChromeTokenFocusesItsBlock" {
        val node = tokenNode(token(role = "openQuote", chip = false))

        node.label shouldBe "openQuote"
        node.focus shouldBe BlockFocus.Block(BlockId("decl"))
    }
    "anEditableTokenFocusesItsField" {
        val node = tokenNode(token(role = "key", chip = true))

        node.label shouldBe "key"
        node.focus shouldBe BlockFocus.Field(BlockId("decl"), 0)
    }
    "aGhostReadsAsAnEmptySlot" {
        val node = semanticNodes(withGhost).single { it.focus is BlockFocus.Slot }

        (node.label.endsWith("empty slot")) shouldBe true
        node.focus shouldBe BlockFocus.Slot(BlockId("o"), 0)
    }
})


private fun token(role: String, chip: Boolean) = PlacedToken(
    text = "x",
    rect = Rect.Zero,
    textRole = if (chip) BlockTextRole.Name else BlockTextRole.Chrome,
    chip = chip,
    valueKind = ValueKind.UNKNOWN,
    blockId = BlockId("decl"),
    fieldIndex = 0,
    role = role,
)
