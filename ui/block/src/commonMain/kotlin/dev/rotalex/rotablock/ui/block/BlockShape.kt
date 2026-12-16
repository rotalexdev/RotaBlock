package dev.rotalex.rotablock.ui.block

import androidx.compose.ui.geometry.Offset

/**
 * One corner of a block's silhouette: where it sits and how far its edge is rounded there.
 *
 * A radius of zero keeps the corner sharp, which is what the inside of a notch needs.
 *
 * @property point the corner itself.
 * @property radius the distance from [point] at which the curve starts.
 */
class BlockCorner(val point: Offset, val radius: Float)

/**
 * The corners of [block]'s silhouette, walked clockwise from the top left.
 *
 * Statement blocks interlock: a trapezoid notch cut into the top edge and a matching bump hanging below
 * the bottom edge, both inset from the left — except that a jump block carries no bump, because nothing
 * may follow it in its list. A C-block is one continuous outline: each row spans the full width and each
 * mouth leaves only the left arm, with the row above's bump hanging into the mouth where the first
 * child's notch seats. A hat block's top shoulders round at [BlockMetrics.hatCorner]. Value blocks are
 * plain rounded shapes, shaped by their kind in the painter.
 */
fun outlineOf(block: PlacedBlock, metrics: BlockMetrics): List<BlockCorner> {
    val x = block.rect.left
    val y = block.rect.top
    val right = block.rect.right
    val bottom = block.rect.bottom
    val radius = metrics.corner
    val notchLeft = x + metrics.notchOffset
    val notchRight = notchLeft + metrics.notchWidth
    val depth = metrics.notchHeight
    val mouthLeft = x + metrics.mouthIndent
    val openBottom = y + block.openHeight
    val mouthFloor = bottom - block.closeHeight
    val corners = mutableListOf<BlockCorner>()

    if (block.boolean) {
        val cut = metrics.hexCut
        val middle = (y + bottom) / 2f
        corners += BlockCorner(Offset(x + cut, y), radius)
        corners += BlockCorner(Offset(right - cut, y), radius)
        corners += BlockCorner(Offset(right, middle), 0f)
        corners += BlockCorner(Offset(right - cut, bottom), radius)
        corners += BlockCorner(Offset(x + cut, bottom), radius)
        corners += BlockCorner(Offset(x, middle), 0f)
        return corners
    }

    fun corner(atX: Float, atY: Float, rounding: Float = radius) {
        corners += BlockCorner(Offset(atX, atY), rounding)
    }

    val topLeftRadius = if (block.hat) metrics.hatCorner else radius
    val topRightRadius = if (block.hat) metrics.hatCorner else radius
    val bump = block.tab && !block.block.jump
    val armLeft = x + metrics.armWidth
    val innerInset = armLeft + metrics.notchOffset

    corner(x, y, topLeftRadius)
    if (block.notch) {
        corner(notchLeft, y, 0f)
        corner(notchLeft + metrics.notchSlope, y + depth, 0f)
        corner(notchRight - metrics.notchSlope, y + depth, 0f)
        corner(notchRight, y, 0f)
    }
    corner(right, y, topRightRadius)
    if (block.hasMouth) {
        corner(right, openBottom)
        corner(innerInset + metrics.notchWidth, openBottom, 0f)
        corner(innerInset + metrics.notchWidth - metrics.notchSlope, openBottom + depth, 0f)
        corner(innerInset + metrics.notchSlope, openBottom + depth, 0f)
        corner(innerInset, openBottom, 0f)
        corner(armLeft + radius, openBottom)
        corner(armLeft, openBottom + radius)
        corner(armLeft, mouthFloor - radius)
        corner(armLeft + radius, mouthFloor)
        corner(right - radius, mouthFloor)
        corner(right, mouthFloor + radius)
    }
    corner(right, bottom)
    if (bump) {
        corner(notchRight, bottom, 0f)
        corner(notchRight - metrics.notchSlope, bottom + depth, 0f)
        corner(notchLeft + metrics.notchSlope, bottom + depth, 0f)
        corner(notchLeft, bottom, 0f)
    }
    corner(x, bottom)
    return corners
}
