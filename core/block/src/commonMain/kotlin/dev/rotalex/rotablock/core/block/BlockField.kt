package dev.rotalex.rotablock.core.block

import dev.rotalex.rotablock.core.language.TextRange

/**
 * One inline token of a block: either syntax the reader cannot edit or a value they can.
 *
 * An editable field always carries the [range] it occupies; chrome may carry no backing text at all.
 *
 * @property spacing how the field sits against its neighbours, which a delimiter sets so it hugs what it
 * delimits.
 */
class BlockField(
    val role: String,
    val text: String,
    val editable: Boolean,
    val range: TextRange?,
    val spacing: FieldSpacing = FieldSpacing.Normal,
) {
    init {
        require(role.isNotBlank()) { "A field role must not be blank." }
        require(!editable || range != null) { "An editable field must carry a range." }
    }

    /** A read-only field holding syntax, optionally anchored to the text it was carved from. */
    companion object {
        fun chrome(
            role: String,
            text: String,
            range: TextRange? = null,
            spacing: FieldSpacing = FieldSpacing.Normal,
        ): BlockField = BlockField(role = role, text = text, editable = false, range = range, spacing = spacing)
    }
}
