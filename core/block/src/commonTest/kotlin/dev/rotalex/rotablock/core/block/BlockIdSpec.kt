package dev.rotalex.rotablock.core.block

import io.kotest.core.spec.style.StringSpec
import io.kotest.matchers.shouldBe
import io.kotest.matchers.shouldNotBe
import io.kotest.assertions.throwables.shouldThrow

class BlockIdSpec : StringSpec({
    "keepsItsValue" {
        BlockId("b1").value shouldBe "b1"
    }
    "idsWithTheSameValueAreEqual" {
        BlockId("b1") shouldBe BlockId("b1")
        BlockId("b2") shouldNotBe BlockId("b1")
    }
    "rejectsBlankValue" {
        shouldThrow<IllegalArgumentException> { BlockId(" ") }
    }
})
