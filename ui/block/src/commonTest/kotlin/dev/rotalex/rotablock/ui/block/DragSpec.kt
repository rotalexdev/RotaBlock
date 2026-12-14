package dev.rotalex.rotablock.ui.block

import androidx.compose.ui.geometry.Offset
import dev.rotalex.rotablock.core.block.BlockId
import dev.rotalex.rotablock.core.block.BlockPart
import dev.rotalex.rotablock.core.block.SlotCategory
import io.kotest.core.spec.style.StringSpec
import io.kotest.matchers.shouldBe

class DragSpec : StringSpec({
    val first = leaf("a", id = "a", category = SlotCategory.STATEMENT)
    val second = leaf("bbbb", id = "b", category = SlotCategory.STATEMENT)
    val outer = owner("outer", listOf(first, second), slotCategory = SlotCategory.STATEMENT)
    val tree = treeOf(listOf(outer))
    "aBlockNamesItsOwnPositionInItsParent" {
        targetFor(tree, BlockId("b")) shouldBe DropTarget(BlockId("outer"), 0, 1)
    }
    "theRootNamesNoPosition" {
        targetFor(tree, BlockId("root")) shouldBe null
    }
    "aSlotAcceptsABlockOfItsOwnCategory" {
        (acceptsDrop(tree, DropTarget(BlockId("outer"), 0, 1), BlockId("a"))) shouldBe true
    }
    "aSingularSlotAcceptsNothing" {
        val only = leaf("a", id = "a", category = SlotCategory.STATEMENT)
        val holder = withParts("holder", listOf(BlockPart.Slot(slotOf(SlotCategory.STATEMENT, listOf(only)))))

        (acceptsDrop(treeOf(listOf(holder)), DropTarget(BlockId("holder"), 0, 0), BlockId("b"))) shouldBe false
    }
    "aSlotRefusesAnotherCategory" {
        val expression = leaf("1", id = "1", category = SlotCategory.EXPRESSION)

        (acceptsDrop(treeOf(listOf(expression, outer)), DropTarget(BlockId("outer"), 0, 1), BlockId("1"))) shouldBe false
    }
    "aStatementSlotAcceptsADeclarationBlock" {
        val local = leaf("int x;", id = "local", category = SlotCategory.DECLARATION)

        val hostTree = treeOf(listOf(outer, local))
        (acceptsDrop(hostTree, DropTarget(BlockId("outer"), 0, 2), BlockId("local"))) shouldBe true
    }
    "aDeclarationSlotRefusesAStatementBlock" {
        val holder = owner(
            "decl",
            listOf(leaf("int f;", id = "f", category = SlotCategory.DECLARATION)),
            slotCategory = SlotCategory.DECLARATION,
        )

        (acceptsDrop(treeOf(listOf(holder, first)), DropTarget(BlockId("decl"), 0, 1), BlockId("a"))) shouldBe false
    }
    "aSlotRefusesThePlaceTheBlockAlreadyHas" {
        (acceptsDrop(tree, DropTarget(BlockId("outer"), 0, 0), BlockId("a"))) shouldBe false
    }
    "aJumpBlockRefusesEveryPositionButTheEnd" {
        val jumpLeaf = leaf("return", id = "ret", category = SlotCategory.STATEMENT, jump = true)
        val host = owner("body", listOf(first, jumpLeaf), slotCategory = SlotCategory.STATEMENT)
        val hostTree = treeOf(listOf(host))

        (acceptsDrop(hostTree, DropTarget(BlockId("body"), 0, 0), BlockId("ret"))) shouldBe false
        (acceptsDrop(hostTree, DropTarget(BlockId("body"), 0, 2), BlockId("ret"))) shouldBe true
    }
    "nothingIsAcceptedAfterATrailingJump" {
        val jumpLeaf = leaf("return", id = "ret", category = SlotCategory.STATEMENT, jump = true)
        val host = owner("body", listOf(first, jumpLeaf), slotCategory = SlotCategory.STATEMENT)
        val hostTree = treeOf(listOf(host))

        (acceptsDrop(hostTree, DropTarget(BlockId("body"), 0, 2), BlockId("a"))) shouldBe false
        (acceptsDrop(hostTree, DropTarget(BlockId("body"), 0, 1), BlockId("a"))) shouldBe true
    }
    "aSlotRefusesABlockThatContainsIt" {
        (acceptsDrop(tree, DropTarget(BlockId("outer"), 0, 1), BlockId("outer"))) shouldBe false
    }
    "aPointOverAChildNamesThatChildsPosition" {
        val layout = layoutBlocks(tree, charSizer, testMetrics)
        val point = layout.blocks.single().children[1].rect.center

        dropTargetAt(layout, tree, point) shouldBe DropTarget(BlockId("outer"), 0, 1)
    }
    "aPointOnTheClosingBarAppendsToTheList" {
        val layout = layoutBlocks(tree, charSizer, testMetrics)
        val placed = layout.blocks.single()
        val point = Offset(placed.rect.center.x, placed.rect.bottom - 1f)

        dropTargetAt(layout, tree, point, testMetrics) shouldBe DropTarget(BlockId("outer"), 0, 2)
    }
    "aPointBesideANarrowerChildInsertsAfterIt" {
        val layout = layoutBlocks(tree, charSizer, testMetrics)
        val placed = layout.blocks.single()
        val point = Offset(placed.rect.right - 1f, placed.children[0].rect.center.y)

        dropTargetAt(layout, tree, point, testMetrics) shouldBe DropTarget(BlockId("outer"), 0, 1)
    }
    "aPointOnAGhostNamesTheSlotItStandsFor" {
        val empty = withParts(
            "empty",
            listOf(BlockPart.Slot(slotOf(SlotCategory.DECLARATION, emptyList(), multiple = true, expects = "member"))),
        )
        val ghostTree = treeOf(listOf(empty))
        val layout = layoutBlocks(ghostTree, charSizer, testMetrics)
        val point = layout.blocks.single().ghost!!.rect.center

        dropTargetAt(layout, ghostTree, point, testMetrics) shouldBe DropTarget(BlockId("empty"), 0, 0)
    }
    "aGhostAcceptsABlockOfItsCategory" {
        val member = leaf("k", id = "k", category = SlotCategory.DECLARATION)
        val empty = withParts(
            "empty",
            listOf(BlockPart.Slot(slotOf(SlotCategory.DECLARATION, emptyList(), multiple = true, expects = "member"))),
        )

        (acceptsDrop(treeOf(listOf(empty, member)), DropTarget(BlockId("empty"), 0, 0), BlockId("k"))) shouldBe true
    }
    "aPointOnTheLowerHalfOfAChildInsertsAfterIt" {
        val layout = layoutBlocks(tree, charSizer, testMetrics)
        val placed = layout.blocks.single()
        val point = Offset(placed.children[1].rect.center.x, placed.children[1].rect.bottom - 1f)

        dropTargetAt(layout, tree, point, testMetrics) shouldBe DropTarget(BlockId("outer"), 0, 2)
    }
    "aPointOnTheUpperHalfOfAChildKeepsItsPlace" {
        val layout = layoutBlocks(tree, charSizer, testMetrics)
        val placed = layout.blocks.single()
        val point = Offset(placed.children[1].rect.center.x, placed.children[1].rect.top + 1f)

        dropTargetAt(layout, tree, point, testMetrics) shouldBe DropTarget(BlockId("outer"), 0, 1)
    }
    "aPointOutsideEveryBlockStillNamesTheNearestPosition" {
        val layout = layoutBlocks(tree, charSizer, testMetrics)
        val placed = layout.blocks.single()
        val point = Offset(placed.rect.right + 240f, placed.rect.top + testMetrics.grid)

        dropTargetAt(layout, tree, point, testMetrics) shouldBe DropTarget(BlockId("outer"), 0, 0)
    }
    "aPointFarBelowTheStackNamesTheAppendPosition" {
        val layout = layoutBlocks(tree, charSizer, testMetrics)
        val placed = layout.blocks.single()
        val point = Offset(placed.rect.center.x, placed.rect.bottom + 400f)

        dropTargetAt(layout, tree, point, testMetrics) shouldBe DropTarget(BlockId("outer"), 0, 2)
    }
    "theMarkerSitsBeforeTheNamedChild" {
        val layout = layoutBlocks(tree, charSizer, testMetrics)
        val child = layout.blocks.single().children[1]

        val marker = insertionRectFor(layout, tree, DropTarget(BlockId("outer"), 0, 1), testMetrics)

        marker!!.top shouldBe child.rect.top - testMetrics.grid
        marker.left shouldBe child.rect.left
    }
    "theAppendMarkerSitsAfterTheLastChild" {
        val layout = layoutBlocks(tree, charSizer, testMetrics)
        val last = layout.blocks.single().children.last()

        val marker = insertionRectFor(layout, tree, DropTarget(BlockId("outer"), 0, 2), testMetrics)

        marker!!.top shouldBe last.rect.bottom - testMetrics.grid
    }
    "aSingularSlotHasNoMarker" {
        val holder = withParts("holder", listOf(BlockPart.Slot(slotOf(SlotCategory.STATEMENT, listOf(first)))))
        val holderTree = treeOf(listOf(holder))
        val layout = layoutBlocks(holderTree, charSizer, testMetrics)

        insertionRectFor(layout, holderTree, DropTarget(BlockId("holder"), 0, 0), testMetrics) shouldBe null
    }
    "theRootMarkerSpansTheTopLevelStack" {
        val stacked = treeOf(listOf(outer, leaf("z", id = "z", category = SlotCategory.STATEMENT)))
        val layout = layoutBlocks(stacked, charSizer, testMetrics)

        val marker = insertionRectFor(layout, stacked, DropTarget(stacked.root.id, 0, 1), testMetrics)

        marker!!.top shouldBe layout.blocks[1].rect.top - testMetrics.grid
        marker.left shouldBe layout.blocks.first().rect.left
    }
    "anUnknownOwnerHasNoMarker" {
        val layout = layoutBlocks(tree, charSizer, testMetrics)

        insertionRectFor(layout, tree, DropTarget(BlockId("missing"), 0, 0), testMetrics) shouldBe null
    }
    "aDropEmitsOneMove" {
        val move = moveFor(DropTarget(BlockId("outer"), 0, 1), BlockId("a"))

        move.block.id shouldBe BlockId("a")
        move.target.owner.id shouldBe BlockId("outer")
        move.target.slotIndex shouldBe 0
        move.target.index shouldBe 1
    }
})
