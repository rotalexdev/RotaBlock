package dev.rotalex.rotablock.shared

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import dev.rotalex.rotablock.ui.block.BlockCanvas
import dev.rotalex.rotablock.ui.block.BlockOutline
import dev.rotalex.rotablock.ui.block.OutlineRow
import dev.rotalex.rotablock.ui.block.outlineRows

@Composable
internal fun AdaptiveWorkspace(store: EditorStore, modifier: Modifier = Modifier) {
    BoxWithConstraints(modifier) {
        val rows = remember(store.snapshot.tree) { outlineRows(store.snapshot.tree.root) }
        when (val layout = workspaceLayout(maxWidth.value.toInt())) {
            WorkspaceLayout.Single -> SingleWorkspace(store, rows)
            is WorkspaceLayout.Side -> SideWorkspace(store, rows, layout.outlineWidthDp)
        }
    }
}

private enum class CompactPane { Blocks, Outline }

@Composable
private fun SingleWorkspace(store: EditorStore, rows: List<OutlineRow>) {
    var pane by remember { mutableStateOf(CompactPane.Blocks) }
    Column(modifier = Modifier.fillMaxSize()) {
        PaneSwitch(pane = pane, onSelect = { selected -> pane = selected })
        when (pane) {
            CompactPane.Blocks -> EditorCanvas(store = store, modifier = Modifier.fillMaxSize())
            CompactPane.Outline -> OutlinePane(rows = rows, modifier = Modifier.fillMaxSize())
        }
    }
}

@Composable
private fun PaneSwitch(pane: CompactPane, onSelect: (CompactPane) -> Unit) {
    Row(
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        modifier = Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 6.dp),
    ) {
        PaneButton(selected = pane == CompactPane.Blocks, label = "Blocks") { onSelect(CompactPane.Blocks) }
        PaneButton(selected = pane == CompactPane.Outline, label = "Outline") { onSelect(CompactPane.Outline) }
    }
}

@Composable
private fun PaneButton(selected: Boolean, label: String, onClick: () -> Unit) {
    if (selected) {
        Button(onClick = onClick) { Text(label) }
    } else {
        OutlinedButton(onClick = onClick) { Text(label) }
    }
}

@Composable
private fun SideWorkspace(store: EditorStore, rows: List<OutlineRow>, outlineWidthDp: Int) {
    Row(modifier = Modifier.fillMaxSize()) {
        OutlinePane(rows = rows, modifier = Modifier.width(outlineWidthDp.dp).fillMaxHeight())
        Hairline()
        EditorCanvas(store = store, modifier = Modifier.weight(1f).fillMaxHeight())
    }
}

@Composable
private fun OutlinePane(rows: List<OutlineRow>, modifier: Modifier = Modifier) {
    Surface(color = OUTLINE_BACKGROUND, modifier = modifier) {
        BlockOutline(rows = rows, modifier = Modifier.padding(horizontal = 8.dp, vertical = 12.dp))
    }
}

@Composable
private fun Hairline() {
    Box(
        modifier = Modifier
            .width(1.dp)
            .fillMaxHeight()
            .background(MaterialTheme.colorScheme.outlineVariant),
    )
}

@Composable
private fun EditorCanvas(store: EditorStore, modifier: Modifier = Modifier) {
    BlockCanvas(
        tree = store.snapshot.tree,
        focus = store.focus,
        selection = store.selection,
        onFocus = { next -> store.focusOn(next) },
        onEdit = { edit -> store.edit(edit) },
        onCommit = { store.commit() },
        onInsertAfter = { block -> store.insertAfter(block) },
        onInsertInto = { owner, slot -> store.insertInto(owner, slot) },
        onReplaceWithText = { owner, slot, text -> store.replaceWithText(owner, slot, text) },
        onDelete = { block -> store.delete(block) },
        onUndo = { store.undo() },
        onRedo = { store.redo() },
        onSplit = { caret -> store.splitAt(caret) },
        onMove = { move -> store.move(move) },
        onClearSelection = { store.clearSelection() },
        onSelectAll = { store.selectAll() },
        modifier = modifier,
    )
}

private val OUTLINE_BACKGROUND = Color(0xFFFAF7EF)
