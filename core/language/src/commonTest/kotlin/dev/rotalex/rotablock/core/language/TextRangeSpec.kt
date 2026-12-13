package dev.rotalex.rotablock.core.language

import io.kotest.core.spec.style.StringSpec
import io.kotest.matchers.shouldBe
import io.kotest.assertions.throwables.shouldThrow

class TextRangeSpec : StringSpec({
    "reportsHalfOpenLengthBetweenStartAndEnd" {
        val range = TextRange(2, 5)
        range.start shouldBe 2
        range.end shouldBe 5
        range.length shouldBe 3
        range.isEmpty shouldBe false

    }
    "emptyRangeHasZeroLength" {
        val range = TextRange(4, 4)
        range.length shouldBe 0
        range.isEmpty shouldBe true

    }
    "containsItsStartAndExcludesItsEnd" {
        val range = TextRange(2, 5)
        range.contains(2) shouldBe true
        range.contains(4) shouldBe true
        range.contains(5) shouldBe false
        range.contains(1) shouldBe false

    }
    "emptyRangeContainsNoOffset" {
        TextRange(3, 3).contains(3) shouldBe false

    }
    "rejectsNegativeStart" {
        shouldThrow<IllegalArgumentException> { TextRange(-1, 0) }

    }
    "rejectsEndBeforeStart" {
        shouldThrow<IllegalArgumentException> { TextRange(4, 3) }

    }
    "rangesWithTheSameBoundsAreEqual" {
        TextRange(1, 2) shouldBe TextRange(1, 2)

    }
})
