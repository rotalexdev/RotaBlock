package dev.rotalex.rotablock.ui.block

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class CompletionSuggestionsTest {
    private val symbols = listOf("count", "counter", "sum", "seed", "Count2")

    @Test
    fun prefixMatchesComeFirstInDocumentOrder() {
        assertEquals(listOf("count", "counter", "Count2"), completionSuggestions(symbols, "coun"))
        assertEquals(listOf("seed"), completionSuggestions(symbols, "eed"))
    }

    @Test
    fun anExactNameIsNotSuggestedBack() {
        assertEquals(listOf("counter", "Count2"), completionSuggestions(symbols, "count"))
        assertTrue(completionSuggestions(symbols, "sum").isEmpty())
    }

    @Test
    fun matchingIgnoresCase() {
        assertEquals(listOf("Count2"), completionSuggestions(symbols, "count2"))
        assertEquals(listOf("count", "counter", "Count2"), completionSuggestions(symbols, "COUN"))
    }

    @Test
    fun aBlankPrefixOffersTheFirstSymbols() {
        assertEquals(symbols, completionSuggestions(symbols, ""))
        assertEquals(listOf("count", "counter"), completionSuggestions(symbols, " ", limit = 2))
    }

    @Test
    fun theLimitCapsAndNonPositiveLimitsOfferNothing() {
        assertEquals(2, completionSuggestions(symbols, "c", limit = 2).size)
        assertTrue(completionSuggestions(symbols, "c", limit = 0).isEmpty())
        assertTrue(completionSuggestions(emptyList(), "c").isEmpty())
    }
}
