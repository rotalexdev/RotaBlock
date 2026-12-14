package dev.rotalex.rotablock.core.block

import io.kotest.core.spec.style.StringSpec
import io.kotest.matchers.shouldBe

class SlotCategorySpec : StringSpec({
    "theGrammarIsClosed" {
        SlotCategory.entries.map { it.name } shouldBe listOf(
                "STATEMENT",
                "EXPRESSION",
                "TYPE",
                "DECLARATION",
                "NAME",
                "MODIFIER",
                "PARAMETER",
                "ARGUMENT",
                "OPAQUE",
            )
    }
    "opaqueAcceptsEveryCategory" {
        val everything = SlotCategory.entries.filter { SlotCategory.OPAQUE.accepts(it) }
        everything shouldBe SlotCategory.entries.toList()
    }
    "aCategoryAcceptsItself" {
        (SlotCategory.STATEMENT.accepts(SlotCategory.STATEMENT)) shouldBe true
    }
    "aStatementSlotAlsoAcceptsADeclaration" {
        (SlotCategory.STATEMENT.accepts(SlotCategory.DECLARATION)) shouldBe true
        (SlotCategory.DECLARATION.accepts(SlotCategory.STATEMENT)) shouldBe false
    }
    "aCategoryRejectsAnotherCategory" {
        (SlotCategory.STATEMENT.accepts(SlotCategory.EXPRESSION)) shouldBe false
        (SlotCategory.NAME.accepts(SlotCategory.OPAQUE)) shouldBe false
    }
})
