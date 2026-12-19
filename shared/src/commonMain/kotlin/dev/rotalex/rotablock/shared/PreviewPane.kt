package dev.rotalex.rotablock.shared

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.unit.dp

/**
 * The generated screen running inside the editor: the supported Compose subset interpreted
 * from the document's blocks, inside a phone frame. Controls are inert in this slice — the
 * preview proves layout and content; behavior arrives with state.
 *
 * A non-Kotlin document, or one without a screen, gets a short note instead of a frame.
 */
@Composable
internal fun PreviewPane(store: EditorStore, bottomInset: androidx.compose.ui.unit.Dp = 0.dp, modifier: Modifier = Modifier) {
    val node = androidx.compose.runtime.remember(store.snapshot.tree) { previewTreeOf(store.snapshot.tree) }
    Box(
        modifier = modifier
            .fillMaxSize()
            .background(RotaBlockColors.codeSurface)
            .padding(bottom = bottomInset + 16.dp),
        contentAlignment = Alignment.TopCenter,
    ) {
        if (node == null) {
            Text(
                text = "No Compose screen to preview yet",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(top = 48.dp),
            )
        } else {
            Box(
                modifier = Modifier
                    .width(360.dp)
                    .fillMaxHeight()
                    .clip(RoundedCornerShape(28.dp))
                    .background(MaterialTheme.colorScheme.background),
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .verticalScroll(rememberScrollState())
                        .padding(20.dp),
                ) {
                    RenderPreview(node)
                }
            }
        }
    }
}

@Composable
private fun RenderPreview(node: PreviewNode) {
    when (node) {
        is PreviewNode.Column -> Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            node.children.forEach { child -> RenderPreview(child) }
        }
        is PreviewNode.Row -> Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            node.children.forEach { child -> RenderPreview(child) }
        }
        is PreviewNode.Box -> Box { node.children.forEach { child -> RenderPreview(child) } }
        is PreviewNode.Text -> Text(text = node.text, style = MaterialTheme.typography.bodyLarge)
        is PreviewNode.Button -> Button(onClick = {}) { Text(text = node.label) }
        is PreviewNode.TextField -> OutlinedTextField(value = node.value, onValueChange = {}, label = { Text("Text") })
        is PreviewNode.Spacer -> Spacer(modifier = Modifier.height(node.heightDp.dp))
        is PreviewNode.Unsupported -> Surface(
            color = MaterialTheme.colorScheme.surfaceContainer,
            shape = RoundedCornerShape(8.dp),
        ) {
            Text(
                text = node.name + " (not in preview yet)",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
            )
        }
    }
}
