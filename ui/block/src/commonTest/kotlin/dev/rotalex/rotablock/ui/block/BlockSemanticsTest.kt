package dev.rotalex.rotablock.ui.block

import androidx.compose.ui.geometry.Rect
import dev.rotalex.rotablock.core.block.BlockId
import dev.rotalex.rotablock.core.block.BlockPart
import dev.rotalex.rotablock.core.block.ValueKind

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class BlockSemanticsTest {
    private val layout = layoutBlocks(treeOf(listOf(leaf("a", "a"), leaf("b", "b"))), charSizer, testMetrics)

    private val withGhost = layoutBlocks(treeOf(listOf(owner("o", emptyList()))), charSizer, testMetrics)

    @Test
    fun aBlockReadsItsCategory() {
        assertEquals("expression block", blockLabel(leaf("a")))
    }

    @Test
    fun aBlockWithAMappingLabelReadsItFirst() {
        assertEquals("item, expression block", blockLabel(leaf("a", label = "item")))
    }

    @Test
    fun aFieldReadsItsRole() {
        assertEquals("text", fieldLabel(field("abc")))
    }

    @Test
    fun everyBlockAndFieldBecomesANode() {
        val labels = semanticNodes(layout).map { node -> node.label }

        assertEquals(listOf("expression block", "text", "expression block", "text"), labels)
    }

    @Test
    fun anEditableFieldFocusesAsAField() {
        val node = semanticNodes(layout).first { it.label == "text" }

        assertEquals(BlockFocus.Field(BlockId("a"), 0), node.focus)
    }

    @Test
    fun chromeIsNeverAFocusableField() {
        val node = semanticNodes(withGhost).first { it.label == "syntax" }

        assertEquals(BlockFocus.Block(BlockId("o")), node.focus)
    }

    @Test
    fun aChromeTokenFocusesItsBlock() {
        val node = tokenNode(token(role = "openQuote", chip = false))

        assertEquals("openQuote", node.label)
        assertEquals(BlockFocus.Block(BlockId("decl")), node.focus)
    }

    @Test
    fun anEditableTokenFocusesItsField() {
        val node = tokenNode(token(role = "key", chip = true))

        assertEquals("key", node.label)
        assertEquals(BlockFocus.Field(BlockId("decl"), 0), node.focus)
    }

    @Test
    fun aGhostReadsAsAnEmptySlot() {
        val node = semanticNodes(withGhost).single { it.focus is BlockFocus.Slot }

        assertTrue(node.label.endsWith("empty slot"))
        assertEquals(BlockFocus.Slot(BlockId("o"), 0), node.focus)
    }
}

private fun token(role: String, chip: Boolean) = PlacedToken(
    text = "x",
    rect = Rect.Zero,
    style = if (chip) BlockTextStyle.CHIP else BlockTextStyle.TOKEN,
    chip = chip,
    valueKind = ValueKind.UNKNOWN,
    blockId = BlockId("decl"),
    fieldIndex = 0,
    role = role,
)
