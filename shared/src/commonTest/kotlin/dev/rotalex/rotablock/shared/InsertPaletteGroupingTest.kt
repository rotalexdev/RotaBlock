package dev.rotalex.rotablock.shared

import dev.rotalex.rotablock.core.block.BlockTemplate
import dev.rotalex.rotablock.core.block.SlotCategory
import dev.rotalex.rotablock.core.language.NodeKind
import kotlin.test.Test
import kotlin.test.assertEquals

class InsertPaletteGroupingTest {
    private val member = BlockTemplate("member", NodeKind("json.pair"), "\"key\": null", "")
    private val value = BlockTemplate("value", NodeKind("json.null"), "null", "")
    private val mystery = BlockTemplate("mystery", NodeKind("json.unknown"), "?", "")

    private val categories = mapOf(
        member to SlotCategory.DECLARATION,
        value to SlotCategory.EXPRESSION,
    )

    @Test
    fun templatesGroupByCategoryWithUnknownLast() {
        val groups = groupTemplates(listOf(value, mystery, member), "", categories)

        assertEquals(
            listOf(SlotCategory.EXPRESSION, SlotCategory.DECLARATION, null),
            groups.map { group -> group.first },
        )
    }

    @Test
    fun theQueryOnlyNarrowsTheOffer() {
        assertEquals(
            listOf(SlotCategory.DECLARATION to listOf(member)),
            groupTemplates(listOf(member, value), "key", categories),
        )
        assertEquals(emptyList(), groupTemplates(listOf(member, value), "absent", categories))
    }
}
