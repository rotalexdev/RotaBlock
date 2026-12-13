package dev.rotalex.rotablock.ui.block

import dev.rotalex.rotablock.core.block.BlockId
import dev.rotalex.rotablock.core.block.BlockTemplate
import dev.rotalex.rotablock.core.block.SlotCategory
import dev.rotalex.rotablock.core.language.NodeKind
import io.kotest.core.spec.style.StringSpec
import io.kotest.matchers.shouldBe
import io.kotest.matchers.shouldNotBe

class AppendMarkerSpec : StringSpec({
    val template = BlockTemplate("member", NodeKind("test.leaf"), "x", "")

    "aMultipleSlotWithChildrenAndTemplatesCarriesAnAppendMarker" {
        val owner = owner(
            "statement",
            listOf(leaf("a", id = "a"), leaf("b", id = "b")),
            templates = listOf(template),
        )
        val layout = layoutBlocks(treeOf(listOf(owner)), charSizer, testMetrics)

        val block = layout.blocks.single()
        val append = block.append
        append shouldNotBe null
        append?.blockId shouldBe BlockId("statement")
        append?.slotIndex shouldBe 0
        append?.rect?.left shouldBe block.rect.left + testMetrics.mouthIndent
        append?.rect?.top shouldBe block.children.last().rect.bottom + (testMetrics.barHeight - testMetrics.chipHeight) / 2f
        append?.rect?.height shouldBe testMetrics.chipHeight
        appendAt(layout, append!!.rect.center) shouldBe append
    }

    "anAppendMarkerAddsOneBarRowBelowTheLastChild" {
        val withTemplates = owner(
            "statement",
            listOf(leaf("a", id = "a")),
            templates = listOf(template),
        )
        val withoutTemplates = owner("statement", listOf(leaf("a", id = "a")))
        val heightWith = layoutBlocks(treeOf(listOf(withTemplates)), charSizer, testMetrics).blocks.single().rect.height
        val heightWithout = layoutBlocks(treeOf(listOf(withoutTemplates)), charSizer, testMetrics).blocks.single().rect.height

        (heightWith - heightWithout) shouldBe testMetrics.barHeight
    }

    "aSlotWithoutTemplatesCarriesNoAppendMarker" {
        val ownerWithout = owner("statement", listOf(leaf("a", id = "a")))
        val layout = layoutBlocks(treeOf(listOf(ownerWithout)), charSizer, testMetrics)

        layout.blocks.single().append shouldBe null
    }

    "aSingleSlotCarriesNoAppendMarker" {
        val inner = owner("inner", listOf(leaf("a", id = "a")), templates = listOf(template))
        val outer = owner(
            "statement",
            listOf(inner),
            multiple = false,
            templates = listOf(template),
        )
        val layout = layoutBlocks(treeOf(listOf(outer)), charSizer, testMetrics)

        layout.blocks.single().append shouldBe null
    }

    "anEmptyMultipleSlotShowsAGhostInsteadOfAnAppendMarker" {
        val empty = owner("statement", emptyList(), templates = listOf(template))
        val layout = layoutBlocks(treeOf(listOf(empty)), charSizer, testMetrics)

        val block = layout.blocks.single()
        block.ghost shouldNotBe null
        block.append shouldBe null
    }

    "aCollapsedBlockCarriesNoAppendMarker" {
        val ownerCollapsed = owner(
            "statement",
            listOf(leaf("a", id = "a")),
            templates = listOf(template),
        )
        val layout = layoutBlocks(
            treeOf(listOf(ownerCollapsed)),
            charSizer,
            testMetrics,
            collapsed = setOf(BlockId("statement")),
        )

        layout.blocks.single().append shouldBe null
    }

    "aSlotEndingInAJumpCarriesNoAppendMarker" {
        val ownerJump = owner(
            "statement",
            listOf(
                leaf("a", id = "a"),
                leaf("return", id = "ret", category = SlotCategory.STATEMENT, jump = true),
            ),
            templates = listOf(template),
        )
        val layout = layoutBlocks(treeOf(listOf(ownerJump)), charSizer, testMetrics)

        layout.blocks.single().append shouldBe null
    }

    "theAppendMarkerPublishesASemanticsNodeThatFocusesTheSlot" {
        val ownerWith = owner(
            "statement",
            listOf(leaf("a", id = "a")),
            templates = listOf(template),
        )
        val layout = layoutBlocks(treeOf(listOf(ownerWith)), charSizer, testMetrics)

        val node = semanticNodes(layout).single { it.label == "add block" }
        node.focus shouldBe BlockFocus.Slot(BlockId("statement"), 0)
    }
})
