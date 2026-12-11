package dev.rotalex.rotablock.shared

import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.runtime.mutableStateListOf
import androidx.navigation3.runtime.NavEntry
import androidx.navigation3.ui.NavDisplay
import dev.rotalex.rotablock.core.language.LanguageId
import dev.rotalex.rotablock.core.language.TextRange
import dev.rotalex.rotablock.lang.json.TreeSitterJson
import dev.rotalex.rotablock.ui.block.BlockCanvas
import dev.rotalex.rotablock.ui.block.BlockFocus
import io.github.vinceglb.filekit.dialogs.FileKitType
import io.github.vinceglb.filekit.dialogs.compose.rememberFilePickerLauncher
import io.github.vinceglb.filekit.name
import io.github.vinceglb.filekit.readString
import kotlinx.coroutines.launch

/**
 * The embeddable RotaBlock application surface: a document library in front of the block editor,
 * arranged for the width the host gives it.
 *
 * A host renders this composable inside its own window or activity; navigation between the library
 * and an open document is a back stack the host back press pops. Documents live for the session:
 * opening a file copies its text into a session document, creating one starts from a blank template
 * in the chosen format, and leaving the editor commits its text back to the library entry.
 */
@Composable
fun RotaBlockApp() {
    RotaBlockTheme {
        var documents by remember {
            mutableStateOf(
                listOf(SessionDocument("sample", "sample.json", TreeSitterJson.id, SAMPLE_DOCUMENT)),
            )
        }
        var nextId by remember { mutableStateOf(1) }
        val backStack = remember { mutableStateListOf<RotaBlockScreen>(RotaBlockScreen.Documents) }
        val scope = rememberCoroutineScope()
        val openLauncher = rememberFilePickerLauncher(
            type = FileKitType.File("json", "yaml", "yml", "java", "kt", "kts"),
        ) { file ->
            if (file != null) {
                scope.launch {
                    val document = SessionDocument(
                        id = "doc-${nextId++}",
                        name = file.name,
                        language = languageForFileName(file.name),
                        text = file.readString(),
                    )
                    documents = documents + document
                    backStack.add(RotaBlockScreen.Editor(document.id))
                }
            }
        }
        Surface(modifier = Modifier.fillMaxSize()) {
            NavDisplay(
                backStack = backStack,
                onBack = { if (backStack.size > 1) backStack.removeLastOrNull() },
                entryProvider = { key ->
                    when (key) {
                        is RotaBlockScreen.Documents -> NavEntry(key) {
                            DocumentsScreen(
                                documents = documents,
                                onOpen = { id -> backStack.add(RotaBlockScreen.Editor(id)) },
                                onNew = { language ->
                                    val document = newSessionDocument("doc-${nextId++}", language, documents)
                                    documents = documents + document
                                    backStack.add(RotaBlockScreen.Editor(document.id))
                                },
                                onOpenFile = { openLauncher.launch() },
                                onRemove = { id -> documents = documents.filterNot { it.id == id } },
                            )
                        }
                        is RotaBlockScreen.Editor -> NavEntry(key) {
                            val document = documents.firstOrNull { it.id == key.documentId }
                            if (document == null) {
                                DocumentsScreen(
                                    documents = documents,
                                    onOpen = { id -> backStack.add(RotaBlockScreen.Editor(id)) },
                                    onNew = { language ->
                                        val created = newSessionDocument("doc-${nextId++}", language, documents)
                                        documents = documents + created
                                        backStack.add(RotaBlockScreen.Editor(created.id))
                                    },
                                    onOpenFile = { openLauncher.launch() },
                                    onRemove = { id -> documents = documents.filterNot { it.id == id } },
                                )
                            } else {
                                DocumentEditorScreen(
                                    document = document,
                                    onBack = { if (backStack.size > 1) backStack.removeLastOrNull() },
                                    onPersist = { text ->
                                        documents = documents.map { entry ->
                                            if (entry.id == document.id) entry.copy(text = text) else entry
                                        }
                                    },
                                    onRename = { name ->
                                        documents = documents.map { entry ->
                                            if (entry.id == document.id) entry.copy(name = name) else entry
                                        }
                                    },
                                )
                            }
                        }
                    }
                },
            )
        }
    }
}

private fun newSessionDocument(
    id: String,
    language: LanguageId,
    existing: List<SessionDocument>,
): SessionDocument {
    val extension = fileExtension(language)
    var name = "Untitled.$extension"
    var counter = 2
    while (existing.any { it.name == name }) {
        name = "Untitled $counter.$extension"
        counter++
    }
    return SessionDocument(id, name, language, starterText(language))
}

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

@Preview(widthDp = 411, heightDp = 891)
@Composable
private fun RotaBlockAppPhonePreview() {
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
