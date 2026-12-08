package dev.rotalex.rotablock.shared

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.CropSquare
import androidx.compose.material.icons.filled.FilterNone
import androidx.compose.material.icons.filled.FolderOpen
import androidx.compose.material.icons.filled.Minimize
import androidx.compose.material.icons.filled.Save
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import dev.rotalex.rotablock.ui.block.BlockPalette

/** Where a desktop window's controls sit in the app's title bar. */
enum class WindowControlsStyle {
    /** Traffic-light controls at the leading edge, as on macOS. */
    Mac,

    /** Minimize, maximize and close at the trailing edge, as on Windows and Linux. */
    Windows,

    /** No window controls: the entrypoint or platform provides the window chrome. */
    None,
}

/**
 * The window actions the title bar controls invoke, supplied by the entrypoint that owns the window.
 *
 * On a platform without an undecorated window the defaults do nothing and [maximized] is never read.
 *
 * @property maximized whether the window currently fills the screen, drawn on the maximize control.
 */
class WindowActions(
    val onMinimize: () -> Unit = {},
    val onToggleMaximize: () -> Unit = {},
    val onClose: () -> Unit = {},
    val maximized: Boolean = false,
)

@Composable
internal fun AppTitleBar(
    style: WindowControlsStyle,
    actions: WindowActions,
    fileName: String,
    saved: Boolean,
    onOpen: () -> Unit,
    onSave: () -> Unit,
    drag: @Composable (@Composable () -> Unit) -> Unit,
) {
    drag {
        Surface(color = MaterialTheme.colorScheme.surface, shadowElevation = 2.dp) {
            BoxWithConstraints {
            val compact = maxWidth < 600.dp
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp)
                    .padding(horizontal = 12.dp),
            ) {
                if (style == WindowControlsStyle.Mac) {
                    MacWindowControls(actions)
                    Spacer(Modifier.width(14.dp))
                }
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .size(30.dp)
                        .clip(RoundedCornerShape(7.dp))
                        .background(BlockPalette().objectValue),
                ) {
                    Text("R", color = Color.White, fontWeight = FontWeight.Bold)
                }
                Spacer(Modifier.width(10.dp))
                Column {
                    Text("RotaBlock", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                    Text(fileName, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                Spacer(Modifier.weight(1f))
                Box(
                    modifier = Modifier
                        .size(8.dp)
                        .clip(CircleShape)
                        .background(if (saved) Color(0xFF2E7D32) else Color(0xFFC87F1E)),
                )
                Spacer(Modifier.width(6.dp))
                if (compact) {
                    IconButton(onClick = onOpen) {
                        Icon(Icons.Filled.FolderOpen, contentDescription = "Open")
                    }
                    IconButton(onClick = onSave) {
                        Icon(Icons.Filled.Save, contentDescription = "Save")
                    }
                } else {
                    Text(
                        if (saved) "Saved" else "Unsaved",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Spacer(Modifier.width(16.dp))
                    OutlinedButton(onClick = onOpen) {
                        Icon(Icons.Filled.FolderOpen, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Open")
                    }
                    Spacer(Modifier.width(8.dp))
                    Button(onClick = onSave) {
                        Icon(Icons.Filled.Save, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Save")
                    }
                }
                if (style == WindowControlsStyle.Windows) {
                    WindowsWindowControls(actions)
                }
            }
            }
        }
    }
}

@Composable
private fun MacWindowControls(actions: WindowActions) {
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        WindowDot(color = Color(0xFFFF5F57), onClick = actions.onClose)
        WindowDot(color = Color(0xFFFFBD2E), onClick = actions.onMinimize)
        WindowDot(color = Color(0xFF28CA42), onClick = actions.onToggleMaximize)
    }
}

@Composable
private fun WindowDot(color: Color, onClick: () -> Unit) {
    Box(
        modifier = Modifier
            .size(12.dp)
            .clip(CircleShape)
            .background(color)
            .clickable(onClick = onClick),
    )
}

@Composable
private fun WindowsWindowControls(actions: WindowActions) {
    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(start = 8.dp)) {
        WindowIconButton(icon = Icons.Filled.Minimize, onClick = actions.onMinimize)
        WindowIconButton(
            icon = if (actions.maximized) Icons.Filled.FilterNone else Icons.Filled.CropSquare,
            onClick = actions.onToggleMaximize,
        )
        WindowIconButton(icon = Icons.Filled.Close, onClick = actions.onClose)
    }
}

@Composable
private fun WindowIconButton(icon: androidx.compose.ui.graphics.vector.ImageVector, onClick: () -> Unit) {
    Box(
        contentAlignment = Alignment.Center,
        modifier = Modifier
            .clickable(onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 8.dp),
    ) {
        Icon(icon, contentDescription = null, modifier = Modifier.size(16.dp))
    }
}
