package dev.rotalex.rotablock.ui.block

import io.kotest.core.spec.style.StringSpec
import io.kotest.matchers.shouldBe

class CompletionSuggestionsSpec : StringSpec({
    val symbols = listOf("count", "counter", "sum", "seed", "Count2")
    "prefixMatchesComeFirstInDocumentOrder" {
        completionSuggestions(symbols, "coun") shouldBe listOf("count", "counter", "Count2")
        completionSuggestions(symbols, "eed") shouldBe listOf("seed")
    }
    "anExactNameIsNotSuggestedBack" {
        completionSuggestions(symbols, "count") shouldBe listOf("counter", "Count2")
        (completionSuggestions(symbols, "sum").isEmpty()) shouldBe true
    }
    "matchingIgnoresCase" {
        completionSuggestions(symbols, "count2") shouldBe listOf("Count2")
        completionSuggestions(symbols, "COUN") shouldBe listOf("count", "counter", "Count2")
    }
    "aBlankPrefixOffersTheFirstSymbols" {
        completionSuggestions(symbols, "") shouldBe symbols
        completionSuggestions(symbols, " ", limit = 2) shouldBe listOf("count", "counter")
    }
    "theLimitCapsAndNonPositiveLimitsOfferNothing" {
        completionSuggestions(symbols, "c", limit = 2).size shouldBe 2
        (completionSuggestions(symbols, "c", limit = 0).isEmpty()) shouldBe true
        (completionSuggestions(emptyList(), "c").isEmpty()) shouldBe true
    }
})
