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
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.mutableStateListOf
import androidx.navigation3.runtime.NavEntry
import androidx.navigation3.ui.NavDisplay
import dev.rotalex.rotablock.core.language.LanguageId
import dev.rotalex.rotablock.core.language.TextRange
import dev.rotalex.rotablock.lang.json.TreeSitterJson
import dev.rotalex.rotablock.ui.block.BlockCanvas
import dev.rotalex.rotablock.ui.block.CanvasBackground
import androidx.datastore.preferences.core.edit
import dev.rotalex.rotablock.ui.block.BlockFocus
import io.github.vinceglb.filekit.PlatformFile
import io.github.vinceglb.filekit.dialogs.FileKitType
import io.github.vinceglb.filekit.dialogs.compose.rememberDirectoryPickerLauncher
import io.github.vinceglb.filekit.dialogs.compose.rememberFilePickerLauncher
import io.github.vinceglb.filekit.extension
import io.github.vinceglb.filekit.isRegularFile
import io.github.vinceglb.filekit.list
import io.github.vinceglb.filekit.name
import io.github.vinceglb.filekit.path
import io.github.vinceglb.filekit.readString
import io.github.vinceglb.filekit.writeString
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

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
    var themeMode by remember { mutableStateOf(ThemeMode.System) }
    var canvasBackground by remember { mutableStateOf(CanvasBackground.None) }
    RotaBlockTheme(themeMode = themeMode) {
        var documents by remember {
            mutableStateOf(
                listOf(SessionDocument("sample", "sample.json", TreeSitterJson.id, SAMPLE_DOCUMENT)),
            )
        }
        var nextId by remember { mutableStateOf(1) }
        var projectFolder by remember { mutableStateOf<PlatformFile?>(null) }
        var projectFiles by remember { mutableStateOf<List<PlatformFile>>(emptyList()) }
        val backStack = remember { mutableStateListOf<RotaBlockScreen>(RotaBlockScreen.Documents) }
        val scope = rememberCoroutineScope()
        val settingsDataStore = rememberSettingsDataStore()
        LaunchedEffect(settingsDataStore) {
            settingsDataStore.data.collect { preferences ->
                themeMode = preferences.themeMode()
                canvasBackground = preferences.canvasBackground()
            }
        }
        fun updateCanvasBackground(background: CanvasBackground) {
            canvasBackground = background
            scope.launch {
                settingsDataStore.edit { preferences ->
                    preferences[CANVAS_BACKGROUND_KEY] = encodeCanvasBackground(background)
                }
            }
        }
        fun updateThemeMode(mode: ThemeMode) {
            themeMode = mode
            scope.launch {
                settingsDataStore.edit { preferences ->
                    preferences[THEME_MODE_KEY] = encodeThemeMode(mode)
                }
            }
        }
        val database = rememberDocumentsDatabase()
        val documentDao = database.documentDao()
        var documentsLoaded by remember { mutableStateOf(false) }
        LaunchedEffect(documentDao) {
            documentDao.observeAll().collect { stored ->
                if (!documentsLoaded) {
                    documentsLoaded = true
                    nextId = stored.fold(nextId) { current, storedDocument ->
                        val number = storedDocument.id.removePrefix("doc-").toIntOrNull()
                        if (number == null) current else maxOf(current, number + 1)
                    }
                    if (stored.isEmpty()) {
                        documentDao.upsert(
                            SessionDocument("sample", "sample.json", TreeSitterJson.id, SAMPLE_DOCUMENT).toStored(),
                        )
                    } else {
                        documents = stored.map { storedDocument -> storedDocument.toSession() }
                    }
                } else {
                    documents = stored.map { storedDocument -> storedDocument.toSession() }
                }
            }
        }
        fun persist(document: SessionDocument) {
            scope.launch { documentDao.upsert(document.toStored()) }
        }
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
                        file = file,
                    )
                    documents = documents + document
                    persist(document)
                    backStack.add(RotaBlockScreen.Editor(document.id))
                }
            }
        }
        fun refreshProjectFiles(folder: PlatformFile) {
            scope.launch {
                projectFiles = withContext(Dispatchers.IO) {
                    folder.list().filter { file ->
                        file.isRegularFile() && file.extension.lowercase() in SUPPORTED_EXTENSIONS
                    }.sortedBy { file -> file.name }
                }
            }
        }
        val directoryLauncher = rememberDirectoryPickerLauncher { folder ->
            if (folder != null) {
                projectFolder = folder
                refreshProjectFiles(folder)
            }
        }
        fun openProjectFile(file: PlatformFile) {
            val existing = documents.firstOrNull { it.file?.path == file.path }
            if (existing != null) {
                backStack.add(RotaBlockScreen.Editor(existing.id))
                return
            }
            scope.launch {
                val document = SessionDocument(
                    id = "doc-${nextId++}",
                    name = file.name,
                    language = languageForFileName(file.name),
                    text = file.readString(),
                    file = file,
                )
                documents = documents + document
                persist(document)
                backStack.add(RotaBlockScreen.Editor(document.id))
            }
        }
        fun createDocument(
            language: LanguageId,
            baseName: String = "Untitled",
            text: String = starterText(language),
        ) {
            val folder = projectFolder
            if (folder == null) {
                val document = SessionDocument(
                    id = "doc-${nextId++}",
                    name = uniqueDocumentName(language, documents.map { it.name }.toSet(), baseName),
                    language = language,
                    text = text,
                )
                documents = documents + document
                persist(document)
                backStack.add(RotaBlockScreen.Editor(document.id))
                return
            }
            scope.launch {
                val taken = documents.map { it.name }.toSet() + projectFiles.map { it.name }.toSet()
                val file = PlatformFile(folder, uniqueDocumentName(language, taken, baseName))
                file.writeString(text)
                val document = SessionDocument(
                    id = "doc-${nextId++}",
                    name = file.name,
                    language = language,
                    text = text,
                    file = file,
                )
                documents = documents + document
                persist(document)
                refreshProjectFiles(folder)
                backStack.add(RotaBlockScreen.Editor(document.id))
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
                                onNew = { language -> createDocument(language) },
                                onOpenFile = { openLauncher.launch() },
                                onRemove = { id ->
                                    documents = documents.filterNot { it.id == id }
                                    scope.launch { documentDao.deleteById(id) }
                                },
                                onNewPattern = { pattern -> createDocument(pattern.language, pattern.name, pattern.text) },
                                onSelectTab = { tab -> selectTab(backStack, tab) },
                                onSettings = { backStack.add(RotaBlockScreen.Settings) },
                                onAbout = { backStack.add(RotaBlockScreen.About) },
                            )
                        }
                        is RotaBlockScreen.Projects -> NavEntry(key) {
                            ProjectsScreen(
                                projectName = projectFolder?.name,
                                projectFiles = projectFiles,
                                onOpenProject = { directoryLauncher.launch() },
                                onCloseProject = {
                                    projectFolder = null
                                    projectFiles = emptyList()
                                },
                                onOpenProjectFile = { file -> openProjectFile(file) },
                                onSelectTab = { tab -> selectTab(backStack, tab) },
                                onSettings = { backStack.add(RotaBlockScreen.Settings) },
                                onAbout = { backStack.add(RotaBlockScreen.About) },
                            )
                        }
                        is RotaBlockScreen.Settings -> NavEntry(key) {
                            SettingsScreen(
                                themeMode = themeMode,
                                onThemeMode = { mode -> updateThemeMode(mode) },
                                canvasBackground = canvasBackground,
                                onCanvasBackground = { background -> updateCanvasBackground(background) },
                                onBack = { if (backStack.size > 1) backStack.removeLastOrNull() },
                                onSettings = { },
                                onAbout = { backStack.add(RotaBlockScreen.About) },
                            )
                        }
                        is RotaBlockScreen.About -> NavEntry(key) {
                            AboutScreen(
                                onBack = { if (backStack.size > 1) backStack.removeLastOrNull() },
                                onSettings = { backStack.add(RotaBlockScreen.Settings) },
                                onAbout = { },
                            )
                        }
                        is RotaBlockScreen.Editor -> NavEntry(key) {
                            val document = documents.firstOrNull { it.id == key.documentId }
                            if (document == null) {
                                DocumentsScreen(
                                    documents = documents,
                                    onOpen = { id -> backStack.add(RotaBlockScreen.Editor(id)) },
                                    onNew = { language -> createDocument(language) },
                                    onOpenFile = { openLauncher.launch() },
                                    onRemove = { id ->
                                    documents = documents.filterNot { it.id == id }
                                    scope.launch { documentDao.deleteById(id) }
                                },
                                    onNewPattern = { pattern -> createDocument(pattern.language, pattern.name, pattern.text) },
                                    onSelectTab = { tab -> selectTab(backStack, tab) },
                                    onSettings = { backStack.add(RotaBlockScreen.Settings) },
                                    onAbout = { backStack.add(RotaBlockScreen.About) },
                                )
                            } else {
                                DocumentEditorScreen(
                                    document = document,
                                    canvasBackground = canvasBackground,
                                    onBack = { if (backStack.size > 1) backStack.removeLastOrNull() },
                                    onSettings = { backStack.add(RotaBlockScreen.Settings) },
                                    onAbout = { backStack.add(RotaBlockScreen.About) },
                                    onPersist = { text ->
                                        documents = documents.map { entry ->
                                            if (entry.id == document.id) entry.copy(text = text) else entry
                                        }
                                        documents.firstOrNull { entry -> entry.id == document.id }
                                            ?.let { persist(it) }
                                    },
                                    onSavedFile = { file ->
                                        documents = documents.map { entry ->
                                            if (entry.id == document.id) {
                                                entry.copy(name = file.name, file = file)
                                            } else {
                                                entry
                                            }
                                        }
                                        documents.firstOrNull { entry -> entry.id == document.id }
                                            ?.let { persist(it) }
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

private val SUPPORTED_EXTENSIONS = setOf("json", "yaml", "yml", "java", "kt", "kts")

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
