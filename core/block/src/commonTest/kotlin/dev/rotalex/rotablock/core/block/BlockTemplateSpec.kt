package dev.rotalex.rotablock.core.block

import dev.rotalex.rotablock.core.language.NodeKind
import io.kotest.core.spec.style.StringSpec
import io.kotest.matchers.shouldBe
import io.kotest.assertions.throwables.shouldThrow

class BlockTemplateSpec : StringSpec({
    val kind = NodeKind("IfStatement")
    "keepsIdKindAndSyntax" {
        val template = BlockTemplate("if", kind, "if (", ") {}")
        template.id shouldBe "if"
        template.kind shouldBe kind
        template.prefix shouldBe "if ("
        template.suffix shouldBe ") {}"
    }
    "rejectsBlankId" {
        shouldThrow<IllegalArgumentException> { BlockTemplate(" ", kind, "", "") }
    }
    "insertionTextIsBothSidesTogether" {
        BlockTemplate("for", kind, "for (;;) {", "}").insertionText shouldBe "for (;;) {}"
    }
    "wrappingSplicesTheContentBetweenBothSides" {
        (BlockTemplate("if", kind, "if (", ") {}").wrapped("a > 0")) shouldBe "if (a > 0) {}"
    }
    "anEmptyTemplateChangesNothing" {
        val template = BlockTemplate("none", kind, "", "")
        template.insertionText shouldBe ""
        (template.wrapped("a > 0")) shouldBe "a > 0"
    }
})
