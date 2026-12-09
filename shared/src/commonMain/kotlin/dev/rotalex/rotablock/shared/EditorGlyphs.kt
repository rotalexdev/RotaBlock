package dev.rotalex.rotablock.shared

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.dp

@Composable
internal fun FolderOpenGlyph(tint: Color) {
    Canvas(Modifier.size(17.dp)) {
        val u = size.minDimension / 24f
        val path = Path()
        path.moveTo(3f * u, 7f * u)
        path.lineTo(10f * u, 7f * u)
        path.lineTo(12f * u, 9f * u)
        path.lineTo(21f * u, 9f * u)
        path.lineTo(21f * u, 19f * u)
        path.lineTo(3f * u, 19f * u)
        path.close()
        drawPath(path, tint, style = Stroke(width = 1.6f * u))
        drawLine(tint, Offset(3f * u, 11f * u), Offset(21f * u, 11f * u), strokeWidth = 1.4f * u)
    }
}

@Composable
internal fun SaveGlyph(tint: Color) {
    Canvas(Modifier.size(17.dp)) {
        val u = size.minDimension / 24f
        drawRoundRect(
            color = tint,
            topLeft = Offset(4f * u, 3f * u),
            size = Size(16f * u, 18f * u),
            cornerRadius = CornerRadius(2f * u, 2f * u),
            style = Stroke(width = 1.6f * u),
        )
        drawRect(tint, topLeft = Offset(8f * u, 3f * u), size = Size(8f * u, 6f * u), style = Stroke(width = 1.4f * u))
        drawRect(tint, topLeft = Offset(8f * u, 13f * u), size = Size(8f * u, 8f * u), style = Stroke(width = 1.4f * u))
    }
}

@Composable
internal fun BlocksGlyph(tint: Color) {
    Canvas(Modifier.size(17.dp)) {
        val cell = size.width / 2.6f
        val gap = (size.width - cell * 2) / 3f
        var row = 0
        while (row < 2) {
            var column = 0
            while (column < 2) {
                drawRoundRect(
                    color = tint,
                    topLeft = Offset(gap + column * (cell + gap), gap + row * (cell + gap)),
                    size = Size(cell, cell),
                    cornerRadius = CornerRadius(1.6f, 1.6f),
                    style = Stroke(width = 1.5f),
                )
                column += 1
            }
            row += 1
        }
    }
}

@Composable
internal fun CodeGlyph(tint: Color) {
    Canvas(Modifier.size(17.dp)) {
        val u = size.minDimension / 24f
        drawLine(tint, Offset(9f * u, 7f * u), Offset(4f * u, 12f * u), strokeWidth = 1.9f * u, cap = StrokeCap.Round)
        drawLine(tint, Offset(4f * u, 12f * u), Offset(9f * u, 17f * u), strokeWidth = 1.9f * u, cap = StrokeCap.Round)
        drawLine(tint, Offset(15f * u, 7f * u), Offset(20f * u, 12f * u), strokeWidth = 1.9f * u, cap = StrokeCap.Round)
        drawLine(tint, Offset(20f * u, 12f * u), Offset(15f * u, 17f * u), strokeWidth = 1.9f * u, cap = StrokeCap.Round)
    }
}

@Composable
internal fun OutlineGlyph(tint: Color) {
    Canvas(Modifier.size(17.dp)) {
        val u = size.minDimension / 24f
        var row = 0
        while (row < 3) {
            val y = (7f + row * 5f) * u
            drawCircle(tint, radius = 1.2f * u, center = Offset(4f * u, y))
            drawLine(tint, Offset(8f * u, y), Offset((20f - row * 1.5f) * u, y), strokeWidth = 1.6f * u, cap = StrokeCap.Round)
            row += 1
        }
    }
}
