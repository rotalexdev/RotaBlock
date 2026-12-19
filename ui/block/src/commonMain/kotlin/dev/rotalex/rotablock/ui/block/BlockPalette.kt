package dev.rotalex.rotablock.ui.block

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import dev.rotalex.rotablock.core.block.SlotCategory
import dev.rotalex.rotablock.core.block.ValueKind

/**
 * The three tones a block is painted with: one fill per block family, and a stroke and a chip tint derived
 * from it.
 *
 * A block carries one hue because a reader recognises a family before reading it; a reporter socketed
 * inside another value darkens per nesting depth so layered values read apart, while statements never
 * darken. The derivation rule is recorded in `docs/block-visual-language.md`.
 *
 * @property onBlock the colour of a block's own text.
 * @property onBlockDim the receded colour of chrome and qualifiers on a block.
 * @property ghostBorder the dashed border of an empty slot.
 * @property ghostText the colour of the words that name what an empty slot accepts.
 * @property focusRing the ring that marks the focused block or field, which is the one hue no family uses.
 * @property focusGhost the emphasis an empty slot carries while it holds the focus.
 * @property error the fill of a block whose text the parser could not read, which no family may reuse.
 * @property canvasGuide the colour of the dot or line guides painted behind the blocks.
 * @property socket the fixed white fill of a literal's socket, in both themes.
 */
class BlockPalette(
    val declaration: Color = Color(0xFFC2185B),
    val objectValue: Color = Color(0xFF2F6CA8),
    val arrayValue: Color = Color(0xFF2E9D8E),
    val booleanValue: Color = Color(0xFFC87F1E),
    val other: Color = Color(0xFF4A4A4A),
    val onBlock: Color = Color(0xFFFFFFFF),
    val onBlockDim: Color = Color(0xFFFFFFFF).copy(alpha = 0.7f),
    val ghostBorder: Color = Color(0xFF9E9E9E),
    val ghostText: Color = Color(0xFF6E6E6E),
    val focusRing: Color = Color(0xFF7C4DFF),
    val focusGhost: Color = Color(0x337C4DFF),
    val error: Color = Color(0xFFB3261E),
    val canvasGuide: Color = Color(0xFF9E9E9E).copy(alpha = 0.35f),
    val socket: Color = Color(0xFFFFFFFF),
    /** The solid fill of an empty socket: the hole a value will occupy, in both themes. */
    val hole: Color = Color(0xFF2B2B33),
) {
    /**
     * The fill of a block with [category] holding a value of [valueKind].
     *
     * A block the parser could not read takes [error] whatever its category says, because its family is
     * unknown and the one thing a reader must know is that the text is not understood.
     */
    fun fill(category: SlotCategory, valueKind: ValueKind, isError: Boolean = false): Color = when {
        isError -> error
        else -> fillOf(category, valueKind)
    }

    private fun fillOf(category: SlotCategory, valueKind: ValueKind): Color = when (valueKind) {
        ValueKind.OBJECT -> objectValue
        ValueKind.ARRAY -> arrayValue
        ValueKind.BOOLEAN -> booleanValue
        else -> when (category) {
            SlotCategory.DECLARATION -> declaration
            SlotCategory.EXPRESSION -> objectValue
            SlotCategory.STATEMENT -> arrayValue
            else -> other
        }
    }

    /** The stroke of a block filled with [fill]. */
    fun stroke(fill: Color): Color = lerp(fill, Color.Black, 0.25f)

    /** The tint a chip is filled with on a block filled with [fill]. */
    fun chip(fill: Color): Color = lerp(fill, Color.White, 0.18f)

    /**
     * The text colour of a literal of [kind] inside its white [socket].
     *
     * The socket stays white in both themes, so its text takes fixed dark tones per kind — green
     * for text, blue for numbers, magenta for booleans — and the socket's own ink for the rest.
     */
    fun socketText(kind: ValueKind): Color = when (kind) {
        ValueKind.STRING -> Color(0xFF067D17)
        ValueKind.NUMBER -> Color(0xFF1750EB)
        ValueKind.BOOLEAN -> Color(0xFF9B2393)
        else -> Color(0xFF37474F)
    }

    /** [fill] darkened by [depth] socket nestings, so layered reporters read apart. */
    fun deepened(fill: Color, depth: Int): Color {
        if (depth <= 0) return fill
        val factor = 1f - 0.07f * depth.coerceAtMost(3)
        return Color(fill.red * factor, fill.green * factor, fill.blue * factor, fill.alpha)
    }
}
