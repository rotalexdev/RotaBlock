package dev.rotalex.rotablock.ui.block

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs

class BackspaceIntentTest {
    private val layout = layoutBlocks(treeOf(listOf(leaf("a", "a"), leaf("b", "b"))), charSizer, testMetrics)

    private val nested = layoutBlocks(
        treeOf(listOf(owner("o", listOf(leaf("x", "x"), leaf("y", "y"))))),
        charSizer,
        testMetrics,
    )

    @Test
    fun anEmptyFieldTakesThePrecedingElementWithIt() {
        assertEquals(
            BackspaceIntent.DeletePreceding(leaf("a", "a").id),
            backspaceIntent(layout, BlockFocus.Field(leaf("b", "b").id, 0), fieldText = ""),
        )
    }

    @Test
    fun aFieldWithTextKeepsTheKey() {
        assertEquals(
            BackspaceIntent.None,
            backspaceIntent(layout, BlockFocus.Field(leaf("b", "b").id, 0), fieldText = "b"),
        )
    }

    @Test
    fun theFirstElementHasNothingBeforeIt() {
        assertEquals(
            BackspaceIntent.None,
            backspaceIntent(layout, BlockFocus.Field(leaf("a", "a").id, 0), fieldText = ""),
        )
    }

    @Test
    fun aFocusedBlockKeepsTheDeleteItAlreadyHad() {
        assertEquals(BackspaceIntent.None, backspaceIntent(layout, BlockFocus.Block(leaf("b", "b").id), fieldText = ""))
    }

    @Test
    fun theParentIsNeverThePrecedingElement() {
        val first = leaf("x", "x").id
        val intent = backspaceIntent(nested, BlockFocus.Field(first, 0), fieldText = "")

        assertEquals(BackspaceIntent.None, intent)
        assertIs<BackspaceIntent.None>(intent)
    }
}
