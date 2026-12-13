package dev.rotalex.rotablock.core.block

import dev.rotalex.rotablock.core.language.DomNode
import dev.rotalex.rotablock.core.language.NodeKind
import dev.rotalex.rotablock.core.language.TextRange
import io.kotest.core.spec.style.StringSpec
import io.kotest.matchers.shouldBe
import io.kotest.assertions.throwables.shouldThrow

class BlockFieldSpec : StringSpec({
    "keepsRoleTextEditabilityAndRange" {
        val field = BlockField("value", "42", editable = true, range = TextRange(3, 5))
        field.role shouldBe "value"
        field.text shouldBe "42"
        (field.editable) shouldBe true
        field.range shouldBe TextRange(3, 5)
    }
    "chromeIsReadOnly" {
        (BlockField.chrome("open", "(").editable) shouldBe false
    }
    "chromeMayHaveNoBackingText" {
        BlockField.chrome("open", "(").range shouldBe null
    }
    "chromeMayCarryARange" {
        BlockField.chrome("open", "(", TextRange(0, 1)).range shouldBe TextRange(0, 1)
    }
    "anEditableFieldMustCarryARange" {
        shouldThrow<IllegalArgumentException> { BlockField("value", "42", editable = true, range = null) }
    }
    "rejectsBlankRole" {
        shouldThrow<IllegalArgumentException> { BlockField(" ", "42", editable = false, range = null) }
    }
})
