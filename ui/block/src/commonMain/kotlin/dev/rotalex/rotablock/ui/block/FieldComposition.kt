package dev.rotalex.rotablock.ui.block

import androidx.compose.ui.text.input.TextFieldValue

/**
 * The field text a value change emits, or `null` while an IME composition is active.
 *
 * While composing, the field renders the composing text as it is and no edit leaves it: the projection of
 * the caret block is suspended until the composition commits or cancels, and then the final text emits
 * exactly once.
 */
fun fieldEmission(next: TextFieldValue): String? = if (next.composition == null) next.text else null

/** Whether a commit requested right now must wait for the active composition to end first. */
fun commitWaitsForComposition(value: TextFieldValue): Boolean = value.composition != null
