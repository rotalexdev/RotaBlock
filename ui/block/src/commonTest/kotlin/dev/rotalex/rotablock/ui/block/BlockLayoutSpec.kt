package dev.rotalex.rotablock.ui.block

import dev.rotalex.rotablock.core.block.BlockField
import dev.rotalex.rotablock.core.block.BlockId
import dev.rotalex.rotablock.core.block.BlockNode
import dev.rotalex.rotablock.core.block.BlockPart
import dev.rotalex.rotablock.core.block.FieldSpacing
import dev.rotalex.rotablock.core.block.SlotCategory
import dev.rotalex.rotablock.core.block.ValueKind
import dev.rotalex.rotablock.core.language.NodeKind
import dev.rotalex.rotablock.core.language.TextRange
import io.kotest.core.spec.style.StringSpec
import io.kotest.matchers.shouldBe
import io.kotest.matchers.shouldNotBe

class BlockLayoutSpec : StringSpec({
    "aLeafIsOneBarSizedByItsChip" {
        val layout = layoutBlocks(treeOf(listOf(leaf("abcdefghij"))), charSizer, testMetrics)

        val block = layout.blocks.single()
        block.rect.width shouldBe 128f
        block.rect.height shouldBe 48f
        layout.width shouldBe 128f
        block.rect.top shouldBe 16.5f
        layout.height shouldBe 64.5f
    }
    "topLevelBlocksMeetAtTheNotch" {
        val layout = layoutBlocks(
            treeOf(listOf(leaf("a", id = "a"), leaf("b", id = "b"))),
            charSizer,
            testMetrics,
        )

        val first = layout.blocks[0]
        val second = layout.blocks[1]
        second.rect.top shouldBe first.rect.bottom
        second.notch shouldBe true
        first.notch shouldBe false
        first.tab shouldBe true
        second.tab shouldBe false
        layout.height shouldBe 112.5f
    }
    "theRootBlockCarriesAHat" {
        val layout = layoutBlocks(
            treeOf(listOf(leaf("a", id = "a"), leaf("b", id = "b"))),
            charSizer,
            testMetrics,
        )

        layout.blocks[0].hat shouldBe true
        layout.blocks[1].hat shouldBe false
    }
    "nestedBlocksSitInsideTheMouthOfTheirOwner" {
        val inner = owner("inner", listOf(leaf("abcd", id = "child")))
        val layout = layoutBlocks(treeOf(listOf(owner("statement", listOf(inner)))), charSizer, testMetrics)

        val block = layout.blocks.single()
        val nested = block.children.single()
        nested.rect.left - block.rect.left shouldBe testMetrics.mouthIndent
        nested.rect.top shouldBe block.rect.top + block.openHeight
        nested.rect.height shouldBe 144f
        nested.notch shouldBe false
    }
    "tokensBetweenTwoSlotsHeadTheSecondSlotChild" {
        val thenBody = owner("then", listOf(leaf("a", id = "a")), syntax = "{")
        val elseBody = owner("elseBody", listOf(leaf("b", id = "b")), syntax = "{")
        val conditional = withParts(
            "if",
            listOf(
                BlockPart.Field(BlockField.chrome("syntax", "if")),
                BlockPart.Slot(slotOf(SlotCategory.STATEMENT, listOf(thenBody), multiple = true)),
                BlockPart.Field(BlockField.chrome("syntax", "else")),
                BlockPart.Slot(slotOf(SlotCategory.STATEMENT, listOf(elseBody), multiple = true)),
            ),
        )
        val layout = layoutBlocks(treeOf(listOf(conditional)), charSizer, testMetrics)

        val block = layout.blocks.single()
        block.children.size shouldBe 2
        block.children[0].tokens.first().text shouldBe "{"
        block.children[1].tokens.first().text shouldBe "else"
        block.closingTokens.isEmpty() shouldBe true
    }
    "onlyChildrenBelowTheFirstCarryANotch" {
        val layout = layoutBlocks(
            treeOf(listOf(owner("statement", listOf(leaf("a", id = "a"), leaf("b", id = "b"))))),
            charSizer,
            testMetrics,
        )

        val children = layout.blocks.single().children
        children[0].notch shouldBe false
        children[1].notch shouldBe true
    }
    "anOwnerClosesItsMouthWithABar" {
        val layout = layoutBlocks(
            treeOf(listOf(owner("statement", listOf(leaf("a", id = "a"), leaf("b", id = "b"))))),
            charSizer,
            testMetrics,
        )

        val block = layout.blocks.single()
        val nested = block.children
        block.openHeight shouldBe 48f
        block.closeHeight shouldBe 48f
        block.rect.bottom - block.closeHeight shouldBe nested.last().rect.bottom
        block.rect.height shouldBe 48f + 48f + 48f + 48f
    }
    "anEmptySlotPlacesAGhostOnItsBar" {
        val block = withParts(
            id = "hole",
            parts = listOf(
                BlockPart.Field(field("[]", editable = false)),
                BlockPart.Slot(slotOf(SlotCategory.EXPRESSION, emptyList())),
            ),
        )

        val layout = layoutBlocks(treeOf(listOf(block)), charSizer, testMetrics)

        val placed = layout.blocks.single()
        val ghost = placed.ghost!!
        ghost.label shouldBe "expression"
        (placed.rect.contains(ghost.rect.topLeft) && placed.rect.contains(ghost.rect.bottomRight)) shouldBe true
        layout.ghost shouldBe null
    }
    "anEmptyDocumentPlacesOneGhost" {
        val layout = layoutBlocks(treeOf(emptyList()), charSizer, testMetrics)

        (layout.blocks.isEmpty()) shouldBe true
        val ghost = layout.ghost!!
        ghost.label shouldBe "value"
        layout.height shouldBe testMetrics.chipHeight
        layout.width shouldBe ghost.rect.right
    }
    "aSingleLeafValueSharesItsOwnersBar" {
        val value = leaf("\"/greeting\"", id = "value", valueKind = ValueKind.STRING)
        val pair = withParts(
            id = "pair",
            category = SlotCategory.DECLARATION,
            parts = listOf(
                BlockPart.Field(field("path")),
                BlockPart.Field(field("\":\"", editable = false)),
                BlockPart.Slot(slotOf(SlotCategory.EXPRESSION, listOf(value), ValueKind.STRING)),
            ),
        )

        val layout = layoutBlocks(treeOf(listOf(pair)), charSizer, testMetrics)

        val placed = layout.blocks.single()
        (placed.children.isEmpty()) shouldBe true
        placed.tokens.size shouldBe 3
        (placed.tokens.all { it.rect.center.y == placed.tokens[0].rect.center.y }) shouldBe true
        (placed.tokens[2].chip) shouldBe true
        placed.rect.height shouldBe 48f
    }
    "aMemberLendsItsLabelToTheContainerItIntroduces" {
        val member = withParts(
            id = "member",
            category = SlotCategory.DECLARATION,
            parts = listOf(
                BlockPart.Field(field("inner")),
                BlockPart.Field(field(":", editable = false)),
                BlockPart.Slot(slotOf(SlotCategory.EXPRESSION, listOf(leaf("1", id = "value", valueKind = ValueKind.NUMBER)))),
            ),
        )
        val container = withParts(
            id = "object",
            category = SlotCategory.EXPRESSION,
            valueKind = ValueKind.OBJECT,
            parts = listOf(
                BlockPart.Field(field("{", editable = false)),
                BlockPart.Slot(slotOf(SlotCategory.DECLARATION, listOf(member), multiple = true)),
                BlockPart.Field(field("}", editable = false)),
            ),
        )
        val pair = withParts(
            id = "pair",
            category = SlotCategory.DECLARATION,
            parts = listOf(
                BlockPart.Field(field("body")),
                BlockPart.Field(field(":", editable = false)),
                BlockPart.Slot(slotOf(SlotCategory.EXPRESSION, listOf(container), ValueKind.OBJECT)),
            ),
        )

        val layout = layoutBlocks(treeOf(listOf(pair)), charSizer, testMetrics)

        val placed = layout.blocks.single()
        placed.block.id.value shouldBe "object"
        placed.tokens.size shouldBe 3
        placed.tokens.last().text shouldBe "{"
        placed.children.size shouldBe 1
        placed.closingTokens.map { it.text }.toSet() shouldBe setOf("}")
    }
    "stackedMembersFillEachOthersNotches" {
        val container = withParts(
            id = "object",
            category = SlotCategory.EXPRESSION,
            valueKind = ValueKind.OBJECT,
            parts = listOf(
                BlockPart.Field(field("{", editable = false)),
                BlockPart.Slot(
                    slotOf(
                        SlotCategory.DECLARATION,
                        listOf(leaf("1", id = "a", valueKind = ValueKind.NUMBER), leaf("2", id = "b", valueKind = ValueKind.NUMBER)),
                        multiple = true,
                    ),
                ),
                BlockPart.Field(field("}", editable = false)),
            ),
        )

        val layout = layoutBlocks(treeOf(listOf(container)), charSizer, testMetrics)
        val placed = layout.blocks.single()
        val first = placed.children[0]
        val second = placed.children[1]

        second.rect.top shouldBe first.rect.bottom
        first.tab shouldBe true
        second.tab shouldBe false
        second.rect.bottom shouldBe placed.rect.bottom - placed.closeHeight
    }
    "aBlockIsNeverNarrowerThanTheMinimum" {
        val layout = layoutBlocks(treeOf(listOf(withParts(id = "bare", parts = emptyList()))), charSizer, testMetrics)

        val block = layout.blocks.single()
        block.rect.width shouldBe testMetrics.minWidth
        block.rect.height shouldBe testMetrics.minBarHeight
    }
    "theSurfaceCoversItsWidestBlock" {
        val layout = layoutBlocks(
            treeOf(listOf(leaf("a", id = "short"), leaf("abcdefghijklmnop", id = "long"))),
            charSizer,
            testMetrics,
        )

        layout.width shouldBe layout.blocks.maxOf { it.rect.right }
    }
    "aBooleanEndsInAPoint" {
        val layout = layoutBlocks(
            treeOf(listOf(leaf("true", valueKind = ValueKind.BOOLEAN))),
            charSizer,
            testMetrics,
        )

        val block = layout.blocks.single()
        block.rect.width shouldBe 2 * testMetrics.hexCut + 2 * testMetrics.barPadding + 32f + 2 * testMetrics.chipPaddingX
        val corners = outlineOf(block, testMetrics)
        corners.size shouldBe 6
        corners[0].point.x shouldBe block.rect.left + testMetrics.hexCut
        corners[2].point.x shouldBe block.rect.right
        corners[2].point.y shouldBe block.rect.center.y
        corners[5].point.x shouldBe block.rect.left
    }
    "aBooleanSlotDrawsAHexagonalGhost" {
        val block = withParts(
            id = "hole",
            parts = listOf(
                BlockPart.Field(field("[", editable = false)),
                BlockPart.Slot(slotOf(SlotCategory.EXPRESSION, emptyList(), ValueKind.BOOLEAN)),
            ),
        )

        val layout = layoutBlocks(treeOf(listOf(block)), charSizer, testMetrics)

        val ghost = layout.blocks.single().ghost!!
        ghost.label shouldBe "boolean"
        (ghost.boolean) shouldBe true
    }
    "aNotchedBlockCutsItsTopEdgeByOneGridStep" {
        val layout = layoutBlocks(
            treeOf(listOf(leaf("a", id = "a"), leaf("b", id = "b"))),
            charSizer,
            testMetrics,
        )

        val notched = layout.blocks[1]
        val corners = outlineOf(notched, testMetrics)
        corners.size shouldBe 8
        val cut = corners.filter { it.point.y > notched.rect.top && it.point.y < notched.rect.bottom }
        cut.size shouldBe 2
        cut[0].point.y - notched.rect.top shouldBe testMetrics.notchHeight
        cut[1].point.x - cut[0].point.x shouldBe testMetrics.notchWidth - 2 * testMetrics.notchSlope
    }
    "anInlineBooleanKeepsItsPointedShape" {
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

        val layout = layoutBlocks(treeOf(listOf(pair)), charSizer, testMetrics)

        val placed = layout.blocks.single()
        placed.boolean shouldBe false
        val booleanToken = placed.tokens.single { token -> token.blockId == BlockId("value") }
        booleanToken.lead shouldBe testMetrics.hexCut
        placed.rect.right - testMetrics.barPadding shouldBe booleanToken.rect.left + booleanToken.rect.width
    }
})

class DelimiterSpacingSpec : StringSpec({
    fun block(tight: Boolean): BlockNode {
        val open = if (tight) FieldSpacing.TightRight else FieldSpacing.Normal
        val close = if (tight) FieldSpacing.TightLeft else FieldSpacing.Normal
        return BlockNode(
            id = BlockId("keyed"),
            kind = NodeKind("test.keyed"),
            category = SlotCategory.EXPRESSION,
            anchor = null,
            range = TextRange(0, 3),
            parts = listOf(
                BlockPart.Field(BlockField("openQuote", "\"", editable = false, range = TextRange(0, 1), spacing = open)),
                BlockPart.Field(BlockField("key", "d", editable = true, range = TextRange(1, 2))),
                BlockPart.Field(BlockField("closeQuote", "\"", editable = false, range = TextRange(2, 3), spacing = close)),
            ),
            label = null,
            valueKind = ValueKind.STRING,
        )
    }

    fun keyed(tight: Boolean) =
        layoutBlocks(treeOf(listOf(block(tight))), charSizer, testMetrics).blocks.single().tokens


    "aDelimiterHugsTheFieldItDelimits" {
        val tokens = keyed(tight = true)

        (tokens[1].rect.left - tokens[0].rect.right) shouldBe 0f
        (tokens[2].rect.left - tokens[1].rect.right) shouldBe 0f
    }

    "aPeerFieldKeepsTheTokenGap" {
        val tokens = keyed(tight = false)

        (tokens[1].rect.left - tokens[0].rect.right) shouldBe testMetrics.tokenGap
        (tokens[2].rect.left - tokens[1].rect.right) shouldBe testMetrics.tokenGap
    }

    "theHugShortensTheBar" {
        val tight = layoutBlocks(treeOf(listOf(block(tight = true))), charSizer, testMetrics).width
        val loose = layoutBlocks(treeOf(listOf(block(tight = false))), charSizer, testMetrics).width

        (loose - tight) shouldBe testMetrics.tokenGap * 2
    }
})
