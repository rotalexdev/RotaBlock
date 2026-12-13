package dev.rotalex.rotablock.core.language

import io.kotest.core.spec.style.StringSpec
import io.kotest.matchers.shouldBe
import io.kotest.assertions.throwables.shouldThrow

class LanguageIdSpec : StringSpec({
    "keepsItsStableId" {
        LanguageId("kotlin").id shouldBe "kotlin"

    }
    "idsWithTheSameValueAreEqual" {
        LanguageId("kotlin") shouldBe LanguageId("kotlin")

    }
    "rejectsBlankId" {
        shouldThrow<IllegalArgumentException> { LanguageId("") }

    }
})
