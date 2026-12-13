package dev.rotalex.rotablock.core.language

import io.kotest.core.spec.style.StringSpec
import io.kotest.matchers.shouldBe
import io.kotest.assertions.throwables.shouldThrow

class DocumentEditSpec : StringSpec({
    "carriesTheThreeWritePrimitives" {
        val edit = DocumentEdit(offset = 4, oldLength = 2, newText = "xy")
        edit.offset shouldBe 4
        edit.oldLength shouldBe 2
        edit.newText shouldBe "xy"

    }
    "acceptsAZeroLengthInsertion" {
        DocumentEdit(offset = 0, oldLength = 0, newText = "a").oldLength shouldBe 0

    }
    "acceptsAnEmptyReplacement" {
        DocumentEdit(offset = 1, oldLength = 1, newText = "").newText shouldBe ""

    }
    "rejectsNegativeOffset" {
        shouldThrow<IllegalArgumentException> { DocumentEdit(offset = -1, oldLength = 0, newText = "a") }

    }
    "rejectsNegativeOldLength" {
        shouldThrow<IllegalArgumentException> { DocumentEdit(offset = 0, oldLength = -1, newText = "a") }

    }
})
