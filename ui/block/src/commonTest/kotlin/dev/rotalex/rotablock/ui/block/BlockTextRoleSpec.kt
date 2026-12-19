package dev.rotalex.rotablock.ui.block

import dev.rotalex.rotablock.core.block.BlockField
import dev.rotalex.rotablock.core.block.BlockPart
import dev.rotalex.rotablock.core.block.SlotCategory
import dev.rotalex.rotablock.core.block.ValueKind
import dev.rotalex.rotablock.core.language.TextRange
import io.kotest.core.spec.style.StringSpec
import io.kotest.matchers.shouldBe

class BlockTextRoleSpec : StringSpec({
    "aKeywordChromeReadsAsKeywordAndPunctuationAsChrome" {
        val block = owner("if", listOf(leaf("body", id = "body")), syntax = "if")
        val token = layoutBlocks(treeOf(listOf(block)), charSizer, testMetrics).blocks.single().tokens.first()

        token.text shouldBe "if"
        token.textRole shouldBe BlockTextRole.Keyword
    }
    "aBraceReadsAsChrome" {
        val block = owner("open", listOf(leaf("body", id = "body")), syntax = "{")
        val token = layoutBlocks(treeOf(listOf(block)), charSizer, testMetrics).blocks.single().tokens.first()

        token.textRole shouldBe BlockTextRole.Chrome
    }
    "anEditableNameReadsAsName" {
        val token = layoutBlocks(treeOf(listOf(leaf("grade"))), charSizer, testMetrics).blocks.single().tokens.single()

        token.textRole shouldBe BlockTextRole.Name
    }
    "aQualifierReadsAsQualifier" {
        val range = TextRange(0, 4)
        val block = withParts(
            "call",
            listOf(BlockPart.Field(BlockField(role = "qualifier", text = "sink", editable = true, range = range))),
            category = SlotCategory.EXPRESSION,
            valueKind = ValueKind.OBJECT,
        )
        val token = layoutBlocks(treeOf(listOf(block)), charSizer, testMetrics).blocks.single().tokens.single()

        token.textRole shouldBe BlockTextRole.Qualifier
    }
    "aLiteralReadsAsLiteral" {
        val range = TextRange(0, 4)
        val block = withParts(
            "literal",
            listOf(BlockPart.Field(BlockField(role = "literal", text = "\"hi\"", editable = true, range = range))),
            kind = "test.string_literal",
            category = SlotCategory.EXPRESSION,
            valueKind = ValueKind.STRING,
        )
        val token = layoutBlocks(treeOf(listOf(block)), charSizer, testMetrics).blocks.single().tokens.single()

        token.textRole shouldBe BlockTextRole.Literal
    }
})
