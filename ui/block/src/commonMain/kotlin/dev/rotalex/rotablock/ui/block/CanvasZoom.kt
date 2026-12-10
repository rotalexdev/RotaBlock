package dev.rotalex.rotablock.ui.block

/**
 * The canvas zoom: a multiplier over the density's base grid.
 *
 * Zoom changes the grid the layout is measured with, never a graphics scale, so every hit test,
 * drag offset, text input and drop marker reads the same geometry the painter drew. The limits
 * keep text measurable: below 0.6 the chips stop being readable, above 2.5 the scrollable area
 * stops being useful.
 */
object CanvasZoom {
    /** The smallest zoom that keeps block text readable. */
    const val MIN = 0.6f

    /** The largest zoom before the document stops fitting the scroll area usefully. */
    const val MAX = 2.5f

    /** The zoom every canvas starts at. */
    const val DEFAULT = 1f

    /** [zoom] clamped to the readable range. */
    fun clamp(zoom: Float): Float = zoom.coerceIn(MIN, MAX)

    /** [zoom] scaled by [factor] and clamped. */
    fun scaled(zoom: Float, factor: Float): Float = clamp(zoom * factor)

    /** The grid for [zoom] at [densityGrid] pixels per unit. */
    fun gridFor(zoom: Float, densityGrid: Float): Float = densityGrid * clamp(zoom)
}
