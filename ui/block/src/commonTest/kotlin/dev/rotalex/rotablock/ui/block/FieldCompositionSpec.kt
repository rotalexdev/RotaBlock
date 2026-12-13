package dev.rotalex.rotablock.ui.block

import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.input.TextFieldValue
import io.kotest.core.spec.style.StringSpec
import io.kotest.matchers.shouldBe

class FieldCompositionSpec : StringSpec({
    val composing = TextFieldValue(text = "ab", composition = TextRange(0, 2))
    val settled = TextFieldValue(text = "ab")
    "nothingEmitsWhileACompositionIsActive" {
        fieldEmission(composing) shouldBe null
    }
    "theFinalTextEmitsWhenTheCompositionEnds" {
        fieldEmission(settled) shouldBe "ab"
    }
    "anEmptySettledTextStillEmits" {
        fieldEmission(TextFieldValue()) shouldBe ""
    }
    "aCommitRequestedWhileComposingWaits" {
        (commitWaitsForComposition(composing)) shouldBe true
        (commitWaitsForComposition(settled)) shouldBe false
    }
})
