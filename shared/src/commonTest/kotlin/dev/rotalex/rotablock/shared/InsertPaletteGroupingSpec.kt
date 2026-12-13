package dev.rotalex.rotablock.shared

import dev.rotalex.rotablock.core.block.BlockTemplate
import dev.rotalex.rotablock.core.block.SlotCategory
import dev.rotalex.rotablock.core.language.NodeKind
import io.kotest.core.spec.style.StringSpec
import io.kotest.matchers.shouldBe

class InsertPaletteGroupingSpec : StringSpec({
    val member = BlockTemplate("member", NodeKind("json.pair"), "\"key\": null", "")
    val value = BlockTemplate("value", NodeKind("json.null"), "null", "")
    val mystery = BlockTemplate("mystery", NodeKind("json.unknown"), "?", "")

    val categories = mapOf(
        member to SlotCategory.DECLARATION,
        value to SlotCategory.EXPRESSION,
    )
    "templatesGroupByCategoryWithUnknownLast" {
        val groups = groupTemplates(listOf(value, mystery, member), "", categories)

        (groups.map { group -> group.first }) shouldBe listOf(SlotCategory.EXPRESSION, SlotCategory.DECLARATION, null)
    }
    "theQueryOnlyNarrowsTheOffer" {
        groupTemplates(listOf(member, value), "key", categories) shouldBe listOf(SlotCategory.DECLARATION to listOf(member))
        groupTemplates(listOf(member, value), "absent", categories) shouldBe emptyList()
    }
})
