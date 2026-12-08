package dev.rotalex.rotablock.core.block

/**
 * How a field sits against the fields beside it in the same bar.
 *
 * A delimiter hugs the field it delimits instead of standing apart from it as a peer token. The spacing
 * stays a property of the mapping: the layout draws what the mapping declares and knows no syntax.
 */
enum class FieldSpacing {
    /** A peer token, separated from both neighbours by one token gap. */
    Normal,

    /** A delimiter that hugs the field after it, such as an opening quote. */
    TightRight,

    /** A delimiter that hugs the field before it, such as a closing quote or a separator. */
    TightLeft,
}
