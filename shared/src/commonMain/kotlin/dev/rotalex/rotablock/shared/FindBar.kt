package dev.rotalex.rotablock.shared

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import dev.rotalex.rotablock.ui.block.FindBarState

@Composable
internal fun FindBar(state: FindBarState, modifier: Modifier = Modifier) {
    Surface(
        shape = RoundedCornerShape(10.dp),
        shadowElevation = 8.dp,
        color = MaterialTheme.colorScheme.surface,
        modifier = modifier,
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp),
        ) {
            BasicTextField(
                value = state.query,
                onValueChange = state.onQuery,
                singleLine = true,
                textStyle = MaterialTheme.typography.bodyMedium,
                modifier = Modifier.width(160.dp),
            )
            Text(
                text = if (state.matchCount == 0) "0/0" else "${state.matchIndex}/${state.matchCount}",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(horizontal = 6.dp),
            )
            FindButton(label = "Previous", onClick = state.onPrevious) { tint -> PreviousGlyph(tint) }
            FindButton(label = "Next", onClick = state.onNext) { tint -> NextGlyph(tint) }
            FindButton(label = "Close find", onClick = state.onClose) { tint -> CloseGlyph(tint) }
        }
    }
}

@Composable
private fun FindButton(label: String, onClick: () -> Unit, content: @Composable (Color) -> Unit) {
    Box(
        contentAlignment = Alignment.Center,
        modifier = Modifier
            .size(30.dp)
            .clip(RoundedCornerShape(8.dp))
            .clickable(onClick = onClick)
            .semantics {
                contentDescription = label
                role = Role.Button
            },
    ) {
        content(MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

@Composable
private fun NextGlyph(tint: Color) {
    Canvas(Modifier.size(16.dp)) {
        val u = size.minDimension / 24f
        drawLine(tint, Offset(9f * u, 5f * u), Offset(17f * u, 12f * u), strokeWidth = 1.9f * u, cap = StrokeCap.Round)
        drawLine(tint, Offset(17f * u, 12f * u), Offset(9f * u, 19f * u), strokeWidth = 1.9f * u, cap = StrokeCap.Round)
    }
}

@Composable
private fun PreviousGlyph(tint: Color) {
    Canvas(Modifier.size(16.dp)) {
        val u = size.minDimension / 24f
        drawLine(tint, Offset(15f * u, 5f * u), Offset(7f * u, 12f * u), strokeWidth = 1.9f * u, cap = StrokeCap.Round)
        drawLine(tint, Offset(7f * u, 12f * u), Offset(15f * u, 19f * u), strokeWidth = 1.9f * u, cap = StrokeCap.Round)
    }
}
