package dev.rotalex.rotablock.core.block

/**
 * The language-specific name a kind gives its holes.
 *
 * A mapping declares one of these per kind it handles so an empty slot can name what belongs there in the
 * language's own words instead of a generic category, keeping that name with the grammar rather than with a
 * renderer.
 *
 * @property hole the short name an empty slot of this kind shows, such as `member` or `value`.
 */
class KindNotation(val hole: String)
