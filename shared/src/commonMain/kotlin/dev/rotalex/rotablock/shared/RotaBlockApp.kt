package dev.rotalex.rotablock.shared

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import io.github.vinceglb.filekit.dialogs.FileKitDialogSettings
import io.github.vinceglb.filekit.dialogs.FileKitType
import io.github.vinceglb.filekit.dialogs.compose.rememberFilePickerLauncher
import io.github.vinceglb.filekit.dialogs.compose.rememberFileSaverLauncher
import io.github.vinceglb.filekit.name
import io.github.vinceglb.filekit.readString
import io.github.vinceglb.filekit.writeString
import kotlinx.coroutines.launch
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import dev.rotalex.rotablock.core.language.TextRange
import dev.rotalex.rotablock.lang.yaml.TreeSitterYaml
import dev.rotalex.rotablock.ui.block.BlockCanvas
import dev.rotalex.rotablock.ui.block.BlockFocus
import dev.rotalex.rotablock.ui.block.BlockOutline
import dev.rotalex.rotablock.ui.block.outlineRows
import androidx.compose.ui.tooling.preview.Preview

/**
 * The embeddable RotaBlock application surface: the document's outline beside the blocks it projects.
 *
 * A host renders this composable inside its own window or activity; everything the framework needs is
 * composed behind it. It never parses source text itself. Open and save go through the platform's native
 * document dialogs, and the document shown is the one the user picked or the sample document.
 */
@Composable
fun RotaBlockApp() {
    MaterialTheme {
        var document by remember { mutableStateOf(SAMPLE_DOCUMENT) }
        var documentLanguage by remember { mutableStateOf(languageForFileName(null)) }
        val store = remember(document, documentLanguage) { EditorStore(document, language = documentLanguage) }
        val scope = rememberCoroutineScope()
        val openLauncher = rememberFilePickerLauncher(type = FileKitType.File("json", "yaml", "yml")) { file ->
            if (file != null) {
                scope.launch {
                    documentLanguage = languageForFileName(file.name)
                    document = file.readString()
                }
            }
        }
        val saveLauncher = rememberFileSaverLauncher(FileKitDialogSettings.createDefault()) { file ->
            if (file != null) scope.launch { file.writeString(store.snapshot.text) }
        }
        Column(modifier = Modifier.fillMaxSize()) {
            DocumentToolbar(
                onOpen = { openLauncher.launch() },
                onSave = {
                    saveLauncher.launch(
                        suggestedName = "document",
                        defaultExtension = if (documentLanguage == TreeSitterYaml.id) "yaml" else "json",
                    )
                },
            )
            Box(modifier = Modifier.fillMaxWidth().weight(1f)) {
                RotaBlockWorkspace(store = store)
            }
        }
    }
}

@Composable
private fun DocumentToolbar(onOpen: () -> Unit, onSave: () -> Unit) {
    Row(
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp),
    ) {
        Button(onClick = onOpen) {
            Text("Open")
        }
        Button(onClick = onSave) {
            Text("Save")
        }
    }
}

@Composable
private fun RotaBlockWorkspace(store: EditorStore) {
    val tree = store.snapshot.tree
    val rows = remember(tree) { outlineRows(tree.root) }
    Row(modifier = Modifier.fillMaxSize()) {
        Surface(
            color = OUTLINE_BACKGROUND,
            modifier = Modifier.fillMaxHeight().weight(0.45f),
        ) {
            BlockOutline(
                rows = rows,
                modifier = Modifier.padding(horizontal = 8.dp, vertical = 12.dp),
            )
        }
        Box(
            modifier = Modifier
                .width(1.dp)
                .fillMaxHeight()
                .background(MaterialTheme.colorScheme.outlineVariant),
        )
        BlockCanvas(
            tree = tree,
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
            modifier = Modifier.fillMaxHeight().weight(0.55f),
        )
    }
}

private val OUTLINE_BACKGROUND = Color(0xFFFAF7EF)

private val SAMPLE_DOCUMENT = """
    {
      "path": "/greeting",
      "cached": true,
      "handler": {
        "status": 200,
        "body": {
          "items": [1, 2]
        }
      }
    }
""".trimIndent()

@Preview(widthDp = 1100, heightDp = 700)
@Composable
private fun RotaBlockAppPreview() {
    RotaBlockApp()
}

@Preview(widthDp = 620, heightDp = 420)
@Composable
private fun BlockFieldFocusPreview() {
    val tree = remember { JsonWorkspace.project(SAMPLE_DOCUMENT) }
    val member = tree.root.slots.first().children.first().slots.first().children.first()
    val key = member.fields.indexOfFirst { field -> field.editable }
    BlockCanvas(tree = tree, focus = BlockFocus.Field(member.id, key))
}

@Preview(widthDp = 620, heightDp = 260)
@Composable
private fun BlockSlotFocusPreview() {
    val tree = remember { JsonWorkspace.project("{}") }
    val container = tree.root.slots.first().children.first()
    BlockCanvas(tree = tree, focus = BlockFocus.Slot(container.id, 0))
}

@Preview(widthDp = 620, heightDp = 420)
@Composable
private fun BlockObjectFocusPreview() {
    val tree = remember { JsonWorkspace.project(SAMPLE_DOCUMENT) }
    val container = tree.root.slots.first().children.first().slots.first().children.first()
    BlockCanvas(tree = tree, focus = BlockFocus.Block(container.id))
}

@Preview(widthDp = 620, heightDp = 260)
@Composable
private fun BlockErrorPreview() {
    val tree = remember { JsonWorkspace.project("""{"path": ???}""") }
    BlockCanvas(tree = tree)
}

@Preview(widthDp = 620, heightDp = 260)
@Composable
private fun BlockMissingValuePreview() {
    val tree = remember { JsonWorkspace.project("""{"path": }""") }
    BlockCanvas(tree = tree)
}

@Preview(widthDp = 620, heightDp = 260)
@Composable
private fun BlockSelectionPreview() {
    val text = """{"path": ???}"""
    val tree = remember { JsonWorkspace.project(text) }
    BlockCanvas(tree = tree, selection = TextRange(0, text.length))
}
