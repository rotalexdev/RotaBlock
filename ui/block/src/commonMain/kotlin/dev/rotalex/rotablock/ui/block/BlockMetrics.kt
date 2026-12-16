package dev.rotalex.rotablock.ui.block

/**
 * How a run of text is drawn: as a plain token on its block, or as a chip, which carries a background.
 */
enum class BlockTextStyle {
    /** Plain block chrome, such as a brace or a separator. */
    TOKEN,

    /** A value or an editable field, drawn on a chip. */
    CHIP,

    /** A ghost inside an empty slot. */
    GHOST,
}

/** Measures the width a text needs when drawn in a style. */
fun interface TextSizer {
    /** The width of [text] drawn in [style], in pixels. */
    fun width(text: String, style: BlockTextStyle): Float
}

/**
 * A [TextSizer] that measures each text in each style at most once.
 *
 * Layout measures every token of every block on every pass, and documents repeat most of their
 * tokens: keys, braces, numbers. Measuring once per distinct text per style keeps a whole-document
 * layout proportional to the number of distinct tokens instead of the document size.
 *
 * @property delegate the sizer consulted on a cache miss.
 */
class CachingTextSizer(private val delegate: TextSizer) : TextSizer {
    private val cache = mutableMapOf<Pair<String, BlockTextStyle>, Float>()

    override fun width(text: String, style: BlockTextStyle): Float =
        cache.getOrPut(text to style) { delegate.width(text, style) }
}

/**
 * The geometry of the block surface, derived from one unit.
 *
 * Every measurement is an integer multiple of [grid], which is the property that makes a stack line up
 * to the pixel and a density change a scalar instead of a redesign. The multiples and their provenance
 * are recorded in `docs/block-visual-language.md`.
 *
 * @property grid the unit every other measurement is a multiple of.
 */
class BlockMetrics(val grid: Float = 4f) {
    /** The space between two tokens of the same bar. */
    val tokenGap: Float = 2 * grid

    /**
     * The space between a delimiter and the field it delimits, which is none: the chip's own padding is
     * the air that remains, so a quote reads as part of the value it wraps.
     */
    val tightGap: Float = 0f

    /** The radius of every corner, including the inside corners of a mouth. */
    val corner: Float = grid

    /** The width of the notch cut into the top of a stacked block and of the tab below it. */
    val notchWidth: Float = 4 * grid

    /** How deep the notch and its tab reach. */
    val notchHeight: Float = 0.875f * grid

    /** The distance from a block's left edge to the left of its notch. */
    val notchOffset: Float = 3 * grid

    /** The distance a mouth's interior is set back from its owner's left edge. */
    val mouthIndent: Float = notchOffset + corner

    /** The narrowest a block may be drawn. */
    val minWidth: Float = 2 * grid

    /** The height of a bar that carries no content. */
    val minBarHeight: Float = 6 * grid

    /** The space between a bar's edge and its content. */
    val barPadding: Float = 4 * grid

    /** The height of a chip, which is also the height of every token box. */
    val chipHeight: Float = 8 * grid

    /** The horizontal padding a chip adds around its text. */
    val chipPaddingX: Float = 2 * grid

    /** The height of a bar that carries content: a chip plus padding above and below. */
    val barHeight: Float = chipHeight + 2 * (2 * grid)

    /** How far the notch and tab walls slope inward, jigsaw style instead of right angles. */
    val notchSlope: Float = 0.75f * grid

    /** The width of the arm a C-block's mouth leaves on its left edge. */
    val armWidth: Float = 3.5f * grid

    /** How far a raised block's light bevel reaches in from its top and left edges. */
    val bevelEdge: Float = 0.35f * grid

    /** The corner radius of a hat block's top shoulders, well above the plain corner. */
    val hatCorner: Float = 3.5f * grid

    /** How far a lifted block's shadow falls below it. */
    val liftShadow: Float = 0.325f * grid

    /** The narrowest a ghost socket may be drawn, so its label never touches the border. */
    val socketMinWidth: Float = 9 * grid

    /** How far a boolean's pointed end reaches past its bar, on each side. */
    val hexCut: Float = notchHeight

    /** The width of a root block's hat. */
    val hatWidth: Float = 24 * grid

    /** The vertical control height of the hat's curve; its visible height is three quarters of it. */
    val hatControl: Float = 5.5f * grid
}
