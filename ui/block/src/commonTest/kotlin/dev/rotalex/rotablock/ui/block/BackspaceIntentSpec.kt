package dev.rotalex.rotablock.ui.block

import io.kotest.core.spec.style.StringSpec
import io.kotest.matchers.shouldBe
import io.kotest.matchers.types.shouldBeInstanceOf

class BackspaceIntentSpec : StringSpec({
    val layout = layoutBlocks(treeOf(listOf(leaf("a", "a"), leaf("b", "b"))), charSizer, testMetrics)

    val nested = layoutBlocks(
        treeOf(listOf(owner("o", listOf(leaf("x", "x"), leaf("y", "y"))))),
        charSizer,
        testMetrics,
    )
    "anEmptyFieldTakesThePrecedingElementWithIt" {
        backspaceIntent(layout, BlockFocus.Field(leaf("b", "b").id, 0), fieldText = "") shouldBe BackspaceIntent.DeletePreceding(leaf("a", "a").id)
    }
    "aFieldWithTextKeepsTheKey" {
        backspaceIntent(layout, BlockFocus.Field(leaf("b", "b").id, 0), fieldText = "b") shouldBe BackspaceIntent.None
    }
    "theFirstElementHasNothingBeforeIt" {
        backspaceIntent(layout, BlockFocus.Field(leaf("a", "a").id, 0), fieldText = "") shouldBe BackspaceIntent.None
    }
    "aFocusedBlockKeepsTheDeleteItAlreadyHad" {
        backspaceIntent(layout, BlockFocus.Block(leaf("b", "b").id), fieldText = "") shouldBe BackspaceIntent.None
    }
    "theParentIsNeverThePrecedingElement" {
        val first = leaf("x", "x").id
        val intent = backspaceIntent(nested, BlockFocus.Field(first, 0), fieldText = "")

        intent shouldBe BackspaceIntent.None
        intent.shouldBeInstanceOf<BackspaceIntent.None>()
    }
})
