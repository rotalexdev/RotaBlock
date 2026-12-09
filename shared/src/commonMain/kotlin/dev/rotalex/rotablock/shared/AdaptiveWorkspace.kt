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
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.material3.Button
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import dev.rotalex.rotablock.ui.block.BlockCanvas
import dev.rotalex.rotablock.ui.block.BlockOutline
import dev.rotalex.rotablock.ui.block.OutlineRow
import dev.rotalex.rotablock.ui.block.outlineRows

@Composable
internal fun AdaptiveWorkspace(store: EditorStore, modifier: Modifier = Modifier) {
    BoxWithConstraints(modifier) {
        val rows = remember(store.snapshot.tree) { outlineRows(store.snapshot.tree.root) }
        val offer = store.insertOffer()
        var content by remember { mutableStateOf(ContentPane.Blocks) }
        var showOutline by remember { mutableStateOf(false) }
        when (val layout = workspaceLayout(maxWidth.value.toInt())) {
            WorkspaceLayout.Single -> SingleWorkspace(
                store = store,
                rows = rows,
                offer = offer,
                content = content,
                showOutline = showOutline,
                selected = if (showOutline) CompactPane.Outline else content.compact,
                onSelect = { picked ->
                    showOutline = picked == CompactPane.Outline
                    if (picked != CompactPane.Outline) content = picked.content
                },
            )
            is WorkspaceLayout.Side -> SideWorkspace(
                store = store,
                rows = rows,
                offer = offer,
                outlineWidthDp = layout.outlineWidthDp,
                content = content,
                onSelect = { picked -> content = picked },
            )
        }
    }
}

private enum class ContentPane(val label: String) {
    Blocks("Blocks"),
    Code("Code"),
}

private enum class CompactPane(val label: String) {
    Blocks("Blocks"),
    Code("Code"),
    Outline("Outline"),
}

private val ContentPane.compact: CompactPane
    get() = when (this) {
        ContentPane.Blocks -> CompactPane.Blocks
        ContentPane.Code -> CompactPane.Code
    }

private val CompactPane.content: ContentPane
    get() = when (this) {
        CompactPane.Blocks, CompactPane.Outline -> ContentPane.Blocks
        CompactPane.Code -> ContentPane.Code
    }

@Composable
private fun SingleWorkspace(
    store: EditorStore,
    rows: List<OutlineRow>,
    offer: InsertOffer?,
    content: ContentPane,
    showOutline: Boolean,
    selected: CompactPane,
    onSelect: (CompactPane) -> Unit,
) {
    var inserting by remember { mutableStateOf(false) }
    val blocksShown = !showOutline && content == ContentPane.Blocks
    Box(modifier = Modifier.fillMaxSize()) {
        Column(modifier = Modifier.fillMaxSize()) {
            PaneSwitch(
                selected = selected,
                panes = listOf(CompactPane.Blocks, CompactPane.Code, CompactPane.Outline),
                label = { pane -> pane.label },
                onSelect = { picked ->
                    inserting = false
                    onSelect(picked)
                },
            )
            if (showOutline) {
                OutlinePane(rows = rows, modifier = Modifier.fillMaxSize())
            } else {
                when (content) {
                    ContentPane.Blocks -> EditorCanvas(store = store, modifier = Modifier.fillMaxSize())
                    ContentPane.Code -> CodePane(text = store.snapshot.text, modifier = Modifier.fillMaxSize())
                }
            }
        }
        if (blocksShown && offer != null && !inserting) {
            InsertButton(
                onClick = { inserting = true },
                modifier = Modifier.align(Alignment.BottomEnd).padding(end = 18.dp, bottom = 16.dp),
            )
        }
        if (inserting && blocksShown && offer != null) {
            InsertSheet(
                templates = offer.templates,
                onPick = { template ->
                    inserting = false
                    store.insertTemplate(offer, template)
                },
                onDismiss = { inserting = false },
                modifier = Modifier.align(Alignment.BottomCenter),
            )
        }
    }
}

@Composable
private fun SideWorkspace(
    store: EditorStore,
    rows: List<OutlineRow>,
    offer: InsertOffer?,
    outlineWidthDp: Int,
    content: ContentPane,
    onSelect: (ContentPane) -> Unit,
) {
    Row(modifier = Modifier.fillMaxSize()) {
        Column(modifier = Modifier.width(outlineWidthDp.dp).fillMaxHeight()) {
            InsertTray(
                offer = offer,
                onPick = { current, template -> store.insertTemplate(current, template) },
            )
            if (offer != null) HorizontalHairline()
            OutlinePane(rows = rows, modifier = Modifier.weight(1f).fillMaxWidth())
        }
        Hairline()
        Column(modifier = Modifier.weight(1f).fillMaxHeight()) {
            PaneSwitch(
                selected = content,
                panes = listOf(ContentPane.Blocks, ContentPane.Code),
                label = { pane -> pane.label },
                onSelect = onSelect,
            )
            when (content) {
                ContentPane.Blocks -> EditorCanvas(store = store, modifier = Modifier.fillMaxSize())
                ContentPane.Code -> CodePane(text = store.snapshot.text, modifier = Modifier.fillMaxSize())
            }
        }
    }
}

@Composable
private fun <T> PaneSwitch(selected: T, panes: List<T>, label: (T) -> String, onSelect: (T) -> Unit) {
    Column(modifier = Modifier.fillMaxWidth()) {
        Surface(color = RotaBlockColors.chromeSurface) {
            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 6.dp),
            ) {
                for (option in panes) {
                    PaneButton(selected = selected == option, label = label(option)) { onSelect(option) }
                }
            }
        }
        HorizontalHairline()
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
private fun OutlinePane(rows: List<OutlineRow>, modifier: Modifier = Modifier) {
    Surface(color = RotaBlockColors.outlineSurface, modifier = modifier) {
        BlockOutline(rows = rows, modifier = Modifier.padding(horizontal = 8.dp, vertical = 12.dp))
    }
}

@Composable
private fun Hairline() {
    Box(
        modifier = Modifier
            .width(1.dp)
            .fillMaxHeight()
            .background(RotaBlockColors.hairline),
    )
}

@Composable
private fun HorizontalHairline() {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(1.dp)
            .background(RotaBlockColors.hairline),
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

@Preview(widthDp = 411, heightDp = 891)
@Composable
private fun AdaptiveWorkspacePhonePreview() = PreviewWorkspace()

@Preview(widthDp = 720, heightDp = 1024)
@Composable
private fun AdaptiveWorkspaceTabletPreview() = PreviewWorkspace()

@Preview(widthDp = 1280, heightDp = 800)
@Composable
private fun AdaptiveWorkspaceDesktopPreview() = PreviewWorkspace()

@Composable
private fun PreviewWorkspace() {
    val store = remember { EditorStore(PREVIEW_DOCUMENT) }
    RotaBlockTheme {
        AdaptiveWorkspace(store = store, modifier = Modifier.fillMaxSize())
    }
}

private val PREVIEW_DOCUMENT = """
    {
      "name": "RotaBlock",
      "version": 1,
      "blocks": [
        { "kind": "paragraph", "text": "Text is the source" },
        { "kind": "code", "language": "kotlin", "text": "val blocks = project(text)" }
      ]
    }
""".trimIndent()
