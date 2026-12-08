package dev.rotalex.rotablock.ui.block

import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.input.TextFieldValue
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

class FieldCompositionTest {
    private val composing = TextFieldValue(text = "ab", composition = TextRange(0, 2))
    private val settled = TextFieldValue(text = "ab")

    @Test
    fun nothingEmitsWhileACompositionIsActive() {
        assertNull(fieldEmission(composing))
    }

    @Test
    fun theFinalTextEmitsWhenTheCompositionEnds() {
        assertEquals("ab", fieldEmission(settled))
    }

    @Test
    fun anEmptySettledTextStillEmits() {
        assertEquals("", fieldEmission(TextFieldValue()))
    }

    @Test
    fun aCommitRequestedWhileComposingWaits() {
        assertTrue(commitWaitsForComposition(composing))
        assertFalse(commitWaitsForComposition(settled))
    }
}
