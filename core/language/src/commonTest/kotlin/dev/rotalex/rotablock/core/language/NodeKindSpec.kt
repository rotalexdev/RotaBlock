package dev.rotalex.rotablock.core.language

import io.kotest.core.spec.style.StringSpec
import io.kotest.matchers.shouldBe
import io.kotest.matchers.shouldNotBe
import io.kotest.assertions.throwables.shouldThrow

class NodeKindSpec : StringSpec({
    "ordersByIdForDeterministicOrdering" {
        val kinds = listOf(NodeKind("zzz"), NodeKind("aaa"), NodeKind.ROOT)
        kinds.sorted() shouldBe listOf(NodeKind("aaa"), NodeKind.ROOT, NodeKind("zzz"))

    }
    "comparesByIds" {
        (NodeKind("aaa") < NodeKind("bbb")) shouldBe true
        NodeKind("same").compareTo(NodeKind("same")) shouldBe 0

    }
    "kindsWithTheSameIdAreEqual" {
        NodeKind("CallExpression") shouldBe NodeKind("CallExpression")

    }
    "neutralConstantsAreDistinct" {
        NodeKind.ERROR shouldNotBe NodeKind.ROOT
        NodeKind.ROOT.id shouldBe "root"
        NodeKind.ERROR.id shouldBe "error"

    }
    "rejectsBlankId" {
        shouldThrow<IllegalArgumentException> { NodeKind(" ") }

    }
})
