package dev.rotalex.rotablock.ui.block

import androidx.compose.ui.geometry.Offset
import dev.rotalex.rotablock.core.block.BlockId
import dev.rotalex.rotablock.core.block.BlockPart
import dev.rotalex.rotablock.core.block.SlotCategory
import dev.rotalex.rotablock.core.block.ValueKind
import io.kotest.core.spec.style.StringSpec
import io.kotest.matchers.shouldBe
import io.kotest.matchers.shouldNotBe

class BlockFocusSpec : StringSpec({
    val statement = owner("statement", listOf(leaf("abcd", id = "child")))

    fun layoutOf(blocks: List<dev.rotalex.rotablock.core.block.BlockNode>) =
        layoutBlocks(treeOf(blocks), charSizer, testMetrics)
    "aClickOnAChipFocusesItsField" {
        val layout = layoutOf(listOf(statement))

        val token = layout.blocks.single().children.single().tokens.single()

        focusAt(layout, token.rect.center) shouldBe BlockFocus.Field(BlockId("child"), 0)
    }
    "aClickOnChromeFocusesTheBlock" {
        val layout = layoutOf(listOf(statement))

        focusAt(layout, Offset(8f, 40f)) shouldBe BlockFocus.Block(BlockId("statement"))
    }
    "aClickOnChromeFocusesTheBlockAndNotAReadOnlyField" {
        val layout = layoutOf(listOf(statement))

        val chrome = layout.blocks.single().tokens.single()

        focusAt(layout, chrome.rect.center) shouldBe BlockFocus.Block(BlockId("statement"))
    }
    "aClickInsideTheMouthFocusesTheChildAndNotItsOwner" {
        val layout = layoutOf(listOf(statement))

        val child = layout.blocks.single().children.single()
        val point = Offset(child.rect.left + 4f, child.rect.top + 4f)

        focusAt(layout, point) shouldBe BlockFocus.Block(BlockId("child"))
    }
    "aClickOnAGhostFocusesItsSlot" {
        val layout = layoutOf(listOf(owner("statement", listOf(leaf("a")), slots = 2)))

        val ghost = layout.blocks.single().ghost!!

        focusAt(layout, ghost.rect.center) shouldBe BlockFocus.Slot(BlockId("statement"), 1)
    }
    "aClickOutsideEveryBlockFocusesNothing" {
        val layout = layoutOf(listOf(statement))

        focusAt(layout, Offset(4000f, 4000f)) shouldBe null
    }
    "tabWalksTheHolesInOrderAndWraps" {
        val layout = layoutOf(
            listOf(
                owner("first", listOf(leaf("a")), slots = 2),
                owner("second", listOf(leaf("b")), slots = 2),
            ),
        )
        val first = BlockFocus.Slot(BlockId("first"), 1)
        val second = BlockFocus.Slot(BlockId("second"), 1)

        nextHole(layout, null) shouldBe first
        nextHole(layout, first) shouldBe second
        nextHole(layout, second) shouldBe first
        nextHole(layout, first, forward = false) shouldBe second
    }
    "tabStartsAtTheBlockItLeaves" {
        val layout = layoutOf(
            listOf(
                owner("first", listOf(leaf("a")), slots = 2),
                owner("second", listOf(leaf("b")), slots = 2),
            ),
        )

        nextHole(layout, BlockFocus.Block(BlockId("second"))) shouldBe BlockFocus.Slot(BlockId("second"), 1)
    }
    "arrowsWalkTheBlocksInReadingOrder" {
        val layout = layoutOf(listOf(statement, leaf("z", id = "last")))

        nextBlock(layout, null) shouldBe BlockFocus.Block(BlockId("statement"))
        nextBlock(layout, BlockFocus.Block(BlockId("statement"))) shouldBe BlockFocus.Block(BlockId("child"))
        nextBlock(layout, BlockFocus.Block(BlockId("child"))) shouldBe BlockFocus.Block(BlockId("last"))
        nextBlock(layout, BlockFocus.Block(BlockId("last"))) shouldBe BlockFocus.Block(BlockId("statement"))
        nextBlock(layout, BlockFocus.Block(BlockId("statement")), forward = false) shouldBe BlockFocus.Block(BlockId("last"))
    }
    "aFocusThatStillResolvesKeepsItsPlace" {
        val tree = treeOf(listOf(statement))

        reanchor(BlockFocus.Field(BlockId("child"), 0), tree) shouldBe BlockFocus.Field(BlockId("child"), 0)
        reanchor(BlockFocus.Slot(BlockId("statement"), 0), tree) shouldBe BlockFocus.Slot(BlockId("statement"), 0)
    }
    "aFocusOnAVanishedBlockFallsBackToTheNearestSurvivingAncestor" {
        val tree = treeOf(
            listOf(
                owner("object#0", listOf(leaf("abcd", id = "object#0/value#0"))),
            ),
        )
        val gone = BlockFocus.Field(BlockId("object#0/value#0/deeper#1"), 0)

        reanchor(gone, tree) shouldBe BlockFocus.Block(BlockId("object#0/value#0"))
    }
    "aFocusOnAVanishedTreeResolvesToNothing" {
        val tree = treeOf(listOf(statement))

        reanchor(BlockFocus.Block(BlockId("elsewhere#0")), tree) shouldBe null
    }
    "aFocusOnChromeFallsBackToTheBlock" {
        val tree = treeOf(listOf(statement))

        reanchor(BlockFocus.Field(BlockId("statement"), 0), tree) shouldBe BlockFocus.Block(BlockId("statement"))
    }
    "anIndexTheBlockNoLongerOffersFallsBackToTheBlock" {
        val tree = treeOf(listOf(statement))

        reanchor(BlockFocus.Field(BlockId("child"), 9), tree) shouldBe BlockFocus.Block(BlockId("child"))
        reanchor(BlockFocus.Slot(BlockId("child"), 9), tree) shouldBe BlockFocus.Block(BlockId("child"))
    }
    "aHoistedKeyKeepsTheBlockItWasProjectedFrom" {
        val container = owner("container", listOf(leaf("x", id = "inner")))
        val pair = withParts(
            id = "pair",
            category = SlotCategory.DECLARATION,
            parts = listOf(
                BlockPart.Field(field("cached")),
                BlockPart.Field(field(":", editable = false)),
                BlockPart.Slot(slotOf(SlotCategory.EXPRESSION, listOf(container))),
            ),
        )

        val layout = layoutOf(listOf(pair))

        val placed = layout.blocks.single()
        placed.block.id shouldBe BlockId("container")
        placed.tokens.first().blockId shouldBe BlockId("pair")
        focusAt(layout, placed.tokens.first().rect.center) shouldBe BlockFocus.Field(BlockId("pair"), 0)
    }
    "aBooleanKeepsItsFieldAttribution" {
        val value = leaf("true", id = "value", valueKind = ValueKind.BOOLEAN)
        val pair = withParts(
            id = "pair",
            category = SlotCategory.DECLARATION,
            parts = listOf(
                BlockPart.Field(field("cached")),
                BlockPart.Field(field(":", editable = false)),
                BlockPart.Slot(slotOf(SlotCategory.EXPRESSION, listOf(value), ValueKind.BOOLEAN)),
            ),
        )

        val layout = layoutOf(listOf(pair))

        val booleanToken = layout.blocks.single().tokens.single { token -> token.blockId == BlockId("value") }
        booleanToken.blockId shouldBe BlockId("value")
        focusAt(layout, booleanToken.rect.center) shouldBe BlockFocus.Field(BlockId("value"), 0)
    }
    "aFocusedFieldResolvesToTheTokenItIsPaintedIn" {
        val value = leaf("greeting", id = "value")
        val pair = withParts(
            id = "pair",
            category = SlotCategory.DECLARATION,
            parts = listOf(
                BlockPart.Field(field("path")),
                BlockPart.Field(field(":", editable = false)),
                BlockPart.Slot(slotOf(SlotCategory.EXPRESSION, listOf(value), ValueKind.STRING)),
            ),
        )

        val layout = layoutOf(listOf(pair))

        val token = focusedToken(layout, BlockFocus.Field(BlockId("value"), 0))!!
        token.text shouldBe "greeting"
        token.blockId shouldBe BlockId("value")
        layout.blocks.single().block.id shouldBe BlockId("pair")
    }
    "aFieldNoBarPaintsResolvesToNothing" {
        val layout = layoutOf(listOf(statement))

        focusedToken(layout, BlockFocus.Field(BlockId("child"), 3)) shouldBe null
        focusedToken(layout, BlockFocus.Field(BlockId("absent"), 0)) shouldBe null
    }
})
