package dev.rotalex.rotablock.shared

import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.KeyboardArrowLeft
import androidx.compose.material.icons.filled.KeyboardArrowRight
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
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
            FindButton(label = "Previous", icon = Icons.Filled.KeyboardArrowLeft, onClick = state.onPrevious)
            FindButton(label = "Next", icon = Icons.Filled.KeyboardArrowRight, onClick = state.onNext)
            FindButton(label = "Close find", icon = Icons.Filled.Close, onClick = state.onClose)
        }
    }
}

@Composable
private fun FindButton(label: String, icon: ImageVector, onClick: () -> Unit) {
    IconButton(onClick = onClick) {
        Icon(icon, contentDescription = label)
    }
}
